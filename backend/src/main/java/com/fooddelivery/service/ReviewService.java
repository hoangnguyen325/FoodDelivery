package com.fooddelivery.service;

import com.fooddelivery.dto.ReviewRequest;
import com.fooddelivery.dto.ReviewResponse;
import com.fooddelivery.entity.Order;
import com.fooddelivery.entity.Review;
import com.fooddelivery.entity.User;
import com.fooddelivery.enums.OrderStatus;
import com.fooddelivery.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderService orderService;
    private final RestaurantService restaurantService;

    public ReviewService(
            ReviewRepository reviewRepository,
            OrderService orderService,
            RestaurantService restaurantService) {
        this.reviewRepository = reviewRepository;
        this.orderService = orderService;
        this.restaurantService = restaurantService;
    }

    @Transactional
    public ReviewResponse createReview(User customer, Long orderId, ReviewRequest request) {
        Order order = orderService.findOrderById(orderId);
        if (!order.getCustomer().getId().equals(customer.getId())) {
            throw new IllegalArgumentException("Bạn không có quyền đánh giá đơn hàng này");
        }
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new IllegalStateException("Chỉ có thể đánh giá đơn hàng đã giao thành công");
        }
        if (reviewRepository.existsByOrderId(orderId)) {
            throw new IllegalStateException("Đơn hàng này đã được đánh giá trước đó");
        }

        Review review = new Review();
        review.setOrder(order);
        review.setCustomer(customer);
        review.setRestaurant(order.getRestaurant());
        review.setRating(request.getRating());
        review.setComment(request.getComment());

        return ReviewResponse.from(reviewRepository.save(review));
    }

    public List<ReviewResponse> getRestaurantReviews(Long restaurantId) {
        restaurantService.findRestaurantById(restaurantId);
        return reviewRepository.findByRestaurantIdOrderByCreatedAtDesc(restaurantId)
                .stream()
                .map(ReviewResponse::from)
                .toList();
    }
}

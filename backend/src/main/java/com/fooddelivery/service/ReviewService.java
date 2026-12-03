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
    private final RealtimeNotificationService notificationService;

    public ReviewService(
            ReviewRepository reviewRepository,
            OrderService orderService,
            RestaurantService restaurantService,
            RealtimeNotificationService notificationService) {
        this.reviewRepository = reviewRepository;
        this.orderService = orderService;
        this.restaurantService = restaurantService;
        this.notificationService = notificationService;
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

        Review saved = reviewRepository.save(review);
        notificationService.notifyReviewCreated(saved);
        return ReviewResponse.from(saved);
    }

    public List<ReviewResponse> getRestaurantReviews(Long restaurantId) {
        restaurantService.findRestaurantById(restaurantId);
        return reviewRepository.findByRestaurantIdOrderByCreatedAtDesc(restaurantId)
                .stream()
                .map(ReviewResponse::from)
                .toList();
    }
}

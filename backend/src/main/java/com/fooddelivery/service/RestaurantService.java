package com.fooddelivery.service;

import com.fooddelivery.dto.MenuItemRequest;
import com.fooddelivery.dto.MenuItemResponse;
import com.fooddelivery.dto.RestaurantResponse;
import com.fooddelivery.dto.UpdateRestaurantRequest;
import com.fooddelivery.entity.MenuItem;
import com.fooddelivery.entity.Restaurant;
import com.fooddelivery.repository.MenuItemRepository;
import com.fooddelivery.repository.RestaurantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;

    public RestaurantService(RestaurantRepository restaurantRepository, MenuItemRepository menuItemRepository) {
        this.restaurantRepository = restaurantRepository;
        this.menuItemRepository = menuItemRepository;
    }

    public List<RestaurantResponse> searchRestaurants(String keyword) {
        List<Restaurant> restaurants = (keyword == null || keyword.isBlank())
                ? restaurantRepository.findAll()
                : restaurantRepository.findByNameContainingIgnoreCase(keyword.trim());
        return restaurants.stream().map(RestaurantResponse::from).toList();
    }

    public RestaurantResponse getRestaurant(Long restaurantId) {
        Restaurant restaurant = findRestaurantById(restaurantId);
        return RestaurantResponse.from(restaurant);
    }

    public List<MenuItemResponse> getPublicMenu(Long restaurantId) {
        findRestaurantById(restaurantId);
        return menuItemRepository.findByRestaurantIdAndAvailableTrue(restaurantId)
                .stream()
                .map(MenuItemResponse::from)
                .toList();
    }

    public RestaurantResponse getMyRestaurant(Long ownerId) {
        return RestaurantResponse.from(findRestaurantByOwnerId(ownerId));
    }

    @Transactional
    public RestaurantResponse updateMyRestaurant(Long ownerId, UpdateRestaurantRequest request) {
        Restaurant restaurant = findRestaurantByOwnerId(ownerId);
        restaurant.setName(request.getName().trim());
        restaurant.setAddress(request.getAddress().trim());
        restaurant.setLatitude(request.getLatitude());
        restaurant.setLongitude(request.getLongitude());
        if (request.getOpen() != null) {
            restaurant.setOpen(request.getOpen());
        }
        restaurant.setImageUrl(request.getImageUrl());
        return RestaurantResponse.from(restaurantRepository.save(restaurant));
    }

    public List<MenuItemResponse> getMyMenu(Long ownerId) {
        Restaurant restaurant = findRestaurantByOwnerId(ownerId);
        return menuItemRepository.findByRestaurantId(restaurant.getId())
                .stream()
                .map(MenuItemResponse::from)
                .toList();
    }

    @Transactional
    public MenuItemResponse addMenuItem(Long ownerId, MenuItemRequest request) {
        Restaurant restaurant = findRestaurantByOwnerId(ownerId);
        MenuItem item = new MenuItem();
        item.setRestaurant(restaurant);
        applyMenuItemFields(item, request);
        return MenuItemResponse.from(menuItemRepository.save(item));
    }

    @Transactional
    public MenuItemResponse updateMenuItem(Long ownerId, Long itemId, MenuItemRequest request) {
        Restaurant restaurant = findRestaurantByOwnerId(ownerId);
        MenuItem item = menuItemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy món ăn"));
        if (!item.getRestaurant().getId().equals(restaurant.getId())) {
            throw new IllegalArgumentException("Bạn không có quyền chỉnh sửa món ăn này");
        }
        applyMenuItemFields(item, request);
        return MenuItemResponse.from(menuItemRepository.save(item));
    }

    @Transactional
    public void deleteMenuItem(Long ownerId, Long itemId) {
        Restaurant restaurant = findRestaurantByOwnerId(ownerId);
        MenuItem item = menuItemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy món ăn"));
        if (!item.getRestaurant().getId().equals(restaurant.getId())) {
            throw new IllegalArgumentException("Bạn không có quyền xóa món ăn này");
        }
        item.setAvailable(false);
        menuItemRepository.save(item);
    }

    public Restaurant findRestaurantById(Long restaurantId) {
        return restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy nhà hàng"));
    }

    public Restaurant findRestaurantByOwnerId(Long ownerId) {
        return restaurantRepository.findByOwnerId(ownerId)
                .orElseThrow(() -> new IllegalArgumentException("Tài khoản chưa liên kết nhà hàng"));
    }

    private void applyMenuItemFields(MenuItem item, MenuItemRequest request) {
        item.setName(request.getName().trim());
        item.setDescription(request.getDescription());
        item.setPrice(request.getPrice());
        if (request.getAvailable() != null) {
            item.setAvailable(request.getAvailable());
        }
        item.setImageUrl(request.getImageUrl());
    }
}

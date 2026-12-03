package com.fooddelivery.service;

import com.fooddelivery.dto.MenuItemRequest;
import com.fooddelivery.dto.MenuItemResponse;
import com.fooddelivery.dto.RestaurantResponse;
import com.fooddelivery.dto.UpdateRestaurantRequest;
import com.fooddelivery.entity.MenuItem;
import com.fooddelivery.entity.Restaurant;
import com.fooddelivery.repository.MenuItemRepository;
import com.fooddelivery.repository.RestaurantRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class RestaurantService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");

    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;
    private final RealtimeNotificationService notificationService;
    private final String uploadDir;

    public RestaurantService(
            RestaurantRepository restaurantRepository,
            MenuItemRepository menuItemRepository,
            RealtimeNotificationService notificationService,
            @Value("${app.upload.dir:uploads}") String uploadDir) {
        this.restaurantRepository = restaurantRepository;
        this.menuItemRepository = menuItemRepository;
        this.notificationService = notificationService;
        this.uploadDir = uploadDir;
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
        if (request.getImageUrl() != null) {
            restaurant.setImageUrl(request.getImageUrl());
        }
        if (request.getBannerImageUrl() != null) {
            String trimmedUrl = request.getBannerImageUrl().trim();
            restaurant.setBannerImageUrl(trimmedUrl.isEmpty() ? null : trimmedUrl);
        }
        boolean bannerUpdated = false;
        if (request.getBannerText() != null) {
            String trimmedText = request.getBannerText().trim();
            String nextText = trimmedText.isEmpty() ? null : trimmedText;
            if ((nextText != null && !nextText.equals(restaurant.getBannerText()))
                    || (nextText == null && restaurant.getBannerText() != null)) {
                bannerUpdated = true;
            }
            restaurant.setBannerText(nextText);
        }
        Restaurant saved = restaurantRepository.save(restaurant);
        if (bannerUpdated) {
            notificationService.notifyRestaurantBannerUpdated(saved);
        }
        return RestaurantResponse.from(saved);
    }

    @Transactional
    public RestaurantResponse uploadBannerImage(Long ownerId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn file ảnh banner");
        }
        String ext = extractExtension(file.getOriginalFilename(), file.getContentType());
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Chỉ hỗ trợ ảnh PNG, JPG, JPEG hoặc WEBP");
        }

        Restaurant restaurant = findRestaurantByOwnerId(ownerId);
        Path bannerDir = Paths.get(uploadDir, "banners").toAbsolutePath().normalize();
        try {
            Files.createDirectories(bannerDir);
            String filename = "banner_" + restaurant.getId() + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
            Path target = bannerDir.resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            restaurant.setBannerImageUrl("/uploads/banners/" + filename);
            Restaurant saved = restaurantRepository.save(restaurant);
            notificationService.notifyRestaurantBannerUpdated(saved);
            return RestaurantResponse.from(saved);
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể lưu ảnh banner: " + ex.getMessage());
        }
    }

    private String extractExtension(String originalFilename, String contentType) {
        if (originalFilename != null && originalFilename.contains(".")) {
            String ext = originalFilename.substring(originalFilename.lastIndexOf('.') + 1)
                    .toLowerCase(Locale.ROOT)
                    .trim();
            if (!ext.isEmpty()) {
                return ext;
            }
        }
        if (contentType != null) {
            if (contentType.contains("png")) return "png";
            if (contentType.contains("webp")) return "webp";
            if (contentType.contains("jpeg") || contentType.contains("jpg")) return "jpg";
        }
        return "jpg";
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

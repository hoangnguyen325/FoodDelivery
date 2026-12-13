package com.fooddelivery.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fooddelivery.entity.MenuItem;
import com.fooddelivery.entity.Order;
import com.fooddelivery.entity.OrderItem;
import com.fooddelivery.entity.Restaurant;
import com.fooddelivery.entity.Review;
import com.fooddelivery.entity.User;
import com.fooddelivery.enums.OrderStatus;
import com.fooddelivery.enums.PaymentMethod;
import com.fooddelivery.enums.Role;
import com.fooddelivery.repository.MenuItemRepository;
import com.fooddelivery.repository.OrderRepository;
import com.fooddelivery.repository.RestaurantRepository;
import com.fooddelivery.repository.ReviewRepository;
import com.fooddelivery.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Seeds sample accounts, restaurants, menus, and one completed reviewable history order
 * on first startup in non-test environments.
 */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final String SHOPEEFOOD_SEED_PATH = "seed/shopeefood_seed.json";

    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public DataSeeder(
            UserRepository userRepository,
            RestaurantRepository restaurantRepository,
            MenuItemRepository menuItemRepository,
            OrderRepository orderRepository,
            ReviewRepository reviewRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.menuItemRepository = menuItemRepository;
        this.orderRepository = orderRepository;
        this.reviewRepository = reviewRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        User customer = ensureUser("customer@demo.com", "123456", "Nguyễn Minh Khách", "0901000001", Role.CUSTOMER);
        User driver = ensureUser("driver@demo.com", "123456", "Trần Văn Tài Xế", "0903000003", Role.DRIVER);

        User owner1 = ensureUser("quan1@demo.com", "123456", "Chủ Quán Cơm Tấm", "0902000001", Role.RESTAURANT);
        Restaurant rest1 = ensureRestaurant(
                owner1,
                "Cơm Tấm Sài Gòn 68",
                "268 Cầu Giấy, Q. Cầu Giấy, Hà Nội",
                "Cơm tấm sườn nướng than hoa chuẩn vị • Mở cửa 07:00 - 22:00 hằng ngày • Miễn phí trà đá cho đơn từ 2 phần!",
                21.0338,
                105.7945,
                10.7721,
                106.6579,
                List.of(
                        item("Cơm tấm sườn bì chả", "Sườn nướng than hoa, bì giòn, chả trứng hấp", "45000", true),
                        item("Cơm tấm sườn nướng mật ong", "Sườn cốt lết ướp mật ong kèm đồ chua", "38000", true),
                        item("Canh chua cá lóc", "Nấu me chua ngọt, bạc hà, đậu bắp", "25000", true),
                        item("Trà đá chanh", "Ly lớn mát lạnh", "10000", true)
                )
        );

        User owner2 = ensureUser("quan2@demo.com", "123456", "Chủ Quán Phở Bắc", "0902000002", Role.RESTAURANT);
        ensureRestaurant(
                owner2,
                "Phở Bò Hà Nội Xưa",
                "135 Hàng Bông, Q. Hoàn Kiếm, Hà Nội",
                "Nước dùng ninh xương bò 12 giờ gia truyền • Phục vụ nóng hổi, giao nhanh trong 20 phút khu vực Hoàn Kiếm.",
                21.0294,
                105.8473,
                10.7626,
                106.6820,
                List.of(
                        item("Phở bò tái nạm", "Nước dùng hầm xương 12 giờ, thịt bò tươi", "55000", true),
                        item("Phở bò đặc biệt", "Tái, nạm, gầu, gân, bò viên đầy đủ", "70000", true),
                        item("Quẩy giòn", "Đĩa 3 chiếc ăn kèm phở", "10000", true)
                )
        );

        if (orderRepository.count() == 0 && rest1 != null) {
            List<MenuItem> menu1 = menuItemRepository.findByRestaurantId(rest1.getId());
            if (!menu1.isEmpty()) {
                MenuItem sampleDish = menu1.get(0);
                Order sampleOrder = new Order();
                sampleOrder.setCustomer(customer);
                sampleOrder.setRestaurant(rest1);
                sampleOrder.setDriver(driver);
                sampleOrder.setStatus(OrderStatus.COMPLETED);
                sampleOrder.setDeliveryAddress("54 Liễu Giai, Q. Ba Đình, Hà Nội");
                sampleOrder.setDeliveryLat(21.0319);
                sampleOrder.setDeliveryLng(105.8141);
                sampleOrder.setPaymentMethod(PaymentMethod.CASH);

                OrderItem oi = new OrderItem();
                oi.setMenuItem(sampleDish);
                oi.setQuantity(2);
                oi.setUnitPrice(sampleDish.getPrice());
                sampleOrder.addItem(oi);

                BigDecimal foodTotal = sampleDish.getPrice().multiply(BigDecimal.valueOf(2));
                BigDecimal deliveryFee = new BigDecimal("15000");
                sampleOrder.setFoodTotal(foodTotal);
                sampleOrder.setDeliveryFee(deliveryFee);
                sampleOrder.setTotalAmount(foodTotal.add(deliveryFee));

                Order savedOrder = orderRepository.save(sampleOrder);

                Review review = new Review();
                review.setOrder(savedOrder);
                review.setCustomer(customer);
                review.setRestaurant(rest1);
                review.setRating(5);
                review.setComment("Cơm nóng hổi, giao nhanh đúng giờ!");
                reviewRepository.save(review);
            }
        }

        seedScrapedRestaurants();

        log.info("DataSeeder verified demo accounts: customer@demo.com, quan1@demo.com, quan2@demo.com, driver@demo.com (password: 123456)");
        log.info("DataSeeder verified ShopeeFood accounts: lotteria@demo.com, micayseoul@demo.com, nethue@demo.com, pizzahut@demo.com, starbucks@demo.com, thienvuong@demo.com (password: 123456)");
    }

    private void seedScrapedRestaurants() {
        ClassPathResource resource = new ClassPathResource(SHOPEEFOOD_SEED_PATH);
        if (!resource.exists()) {
            log.warn("ShopeeFood seed file not found at classpath:{}", SHOPEEFOOD_SEED_PATH);
            return;
        }

        List<ScrapedRestaurantSeed> seeds;
        try (InputStream is = resource.getInputStream()) {
            seeds = objectMapper.readValue(is, new TypeReference<>() {});
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể đọc dữ liệu seed ShopeeFood từ " + SHOPEEFOOD_SEED_PATH, ex);
        }

        for (ScrapedRestaurantSeed seed : seeds) {
            User owner = ensureUser(
                    seed.ownerEmail(),
                    seed.ownerPassword(),
                    seed.ownerFullName(),
                    seed.ownerPhone(),
                    Role.RESTAURANT
            );
            ensureScrapedRestaurant(owner, seed);
        }
    }

    private void ensureScrapedRestaurant(User owner, ScrapedRestaurantSeed seed) {
        Restaurant restaurant = restaurantRepository.findByOwnerId(owner.getId()).map(existing -> {
            boolean changed = false;
            if ((existing.getImageUrl() == null || existing.getImageUrl().isBlank()) && seed.imageUrl() != null) {
                existing.setImageUrl(seed.imageUrl());
                changed = true;
            }
            if ((existing.getBannerImageUrl() == null || existing.getBannerImageUrl().isBlank()) && seed.bannerImageUrl() != null) {
                existing.setBannerImageUrl(seed.bannerImageUrl());
                changed = true;
            }
            if ((existing.getBannerText() == null || existing.getBannerText().isBlank()) && seed.bannerText() != null) {
                existing.setBannerText(seed.bannerText());
                changed = true;
            }
            return changed ? restaurantRepository.save(existing) : existing;
        }).orElseGet(() -> {
            Restaurant r = new Restaurant();
            r.setOwner(owner);
            r.setName(seed.name());
            r.setAddress(seed.address());
            r.setLatitude(seed.latitude());
            r.setLongitude(seed.longitude());
            r.setOpen(seed.open());
            r.setImageUrl(seed.imageUrl());
            r.setBannerImageUrl(seed.bannerImageUrl());
            r.setBannerText(seed.bannerText());
            return restaurantRepository.save(r);
        });

        if (menuItemRepository.findByRestaurantId(restaurant.getId()).isEmpty()
                && seed.menuItems() != null
                && !seed.menuItems().isEmpty()) {
            List<MenuItem> batch = new ArrayList<>(seed.menuItems().size());
            for (ScrapedMenuItemSeed itemSeed : seed.menuItems()) {
                MenuItem item = new MenuItem();
                item.setRestaurant(restaurant);
                item.setName(itemSeed.name());
                item.setDescription(itemSeed.description());
                item.setPrice(new BigDecimal(itemSeed.price()));
                item.setAvailable(itemSeed.available());
                item.setImageUrl(itemSeed.imageUrl());
                batch.add(item);
            }
            menuItemRepository.saveAll(batch);
        }
    }

    private User ensureUser(String email, String rawPassword, String fullName, String phone, Role role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User user = new User();
            user.setEmail(email);
            user.setPasswordHash(passwordEncoder.encode(rawPassword));
            user.setFullName(fullName);
            user.setPhone(phone);
            user.setRole(role);
            user.setActive(true);
            return userRepository.save(user);
        });
    }

    private Restaurant ensureRestaurant(
            User owner,
            String name,
            String address,
            String bannerText,
            double lat,
            double lng,
            double legacyLat,
            double legacyLng,
            List<MenuItemSeed> menuSeeds) {
        return restaurantRepository.findByOwnerId(owner.getId()).map(existing -> {
            boolean changed = false;
            if (Math.abs(existing.getLatitude() - legacyLat) < 0.0001
                    && Math.abs(existing.getLongitude() - legacyLng) < 0.0001) {
                existing.setAddress(address);
                existing.setLatitude(lat);
                existing.setLongitude(lng);
                changed = true;
            }
            if ((existing.getBannerText() == null || existing.getBannerText().isBlank()) && bannerText != null) {
                existing.setBannerText(bannerText);
                changed = true;
            }
            return changed ? restaurantRepository.save(existing) : existing;
        }).orElseGet(() -> {
            Restaurant r = new Restaurant();
            r.setOwner(owner);
            r.setName(name);
            r.setAddress(address);
            r.setBannerText(bannerText);
            r.setLatitude(lat);
            r.setLongitude(lng);
            r.setOpen(true);
            Restaurant saved = restaurantRepository.save(r);

            for (MenuItemSeed seed : menuSeeds) {
                MenuItem item = new MenuItem();
                item.setRestaurant(saved);
                item.setName(seed.name);
                item.setDescription(seed.description);
                item.setPrice(new BigDecimal(seed.price));
                item.setAvailable(seed.available);
                menuItemRepository.save(item);
            }
            return saved;
        });
    }

    private static MenuItemSeed item(String name, String description, String price, boolean available) {
        return new MenuItemSeed(name, description, price, available);
    }

    private record MenuItemSeed(String name, String description, String price, boolean available) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ScrapedRestaurantSeed(
            String ownerEmail,
            String ownerPassword,
            String ownerFullName,
            String ownerPhone,
            String name,
            String address,
            double latitude,
            double longitude,
            boolean open,
            String imageUrl,
            String bannerImageUrl,
            String bannerText,
            List<ScrapedMenuItemSeed> menuItems) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ScrapedMenuItemSeed(
            String name,
            String description,
            String price,
            boolean available,
            String imageUrl) {
    }
}

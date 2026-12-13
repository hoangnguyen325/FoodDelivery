package com.fooddelivery.config;

import com.fooddelivery.entity.MenuItem;
import com.fooddelivery.entity.Restaurant;
import com.fooddelivery.entity.User;
import com.fooddelivery.repository.MenuItemRepository;
import com.fooddelivery.repository.OrderRepository;
import com.fooddelivery.repository.RestaurantRepository;
import com.fooddelivery.repository.ReviewRepository;
import com.fooddelivery.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DataSeederTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private MenuItemRepository menuItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void dataSeederCreatesDemoDataIdempotently() {
        DataSeeder seeder = new DataSeeder(
                userRepository,
                restaurantRepository,
                menuItemRepository,
                orderRepository,
                reviewRepository,
                passwordEncoder
        );

        seeder.run();
        long usersAfterFirstRun = userRepository.count();
        long restaurantsAfterFirstRun = restaurantRepository.count();
        long menuItemsAfterFirstRun = menuItemRepository.count();
        long ordersAfterFirstRun = orderRepository.count();
        long reviewsAfterFirstRun = reviewRepository.count();

        assertThat(userRepository.existsByEmail("customer@demo.com")).isTrue();
        assertThat(userRepository.existsByEmail("quan1@demo.com")).isTrue();
        assertThat(userRepository.existsByEmail("quan2@demo.com")).isTrue();
        assertThat(userRepository.existsByEmail("driver@demo.com")).isTrue();

        List<String> scrapedEmails = List.of(
                "lotteria@demo.com",
                "micayseoul@demo.com",
                "nethue@demo.com",
                "pizzahut@demo.com",
                "starbucks@demo.com",
                "thienvuong@demo.com"
        );
        for (String email : scrapedEmails) {
            User owner = userRepository.findByEmail(email).orElseThrow();
            assertThat(passwordEncoder.matches("123456", owner.getPasswordHash())).isTrue();
            Restaurant rest = restaurantRepository.findByOwnerId(owner.getId()).orElseThrow();
            assertThat(rest.getImageUrl()).isNotBlank();
            List<MenuItem> items = menuItemRepository.findByRestaurantId(rest.getId());
            assertThat(items).isNotEmpty();
            assertThat(items).anyMatch(item -> item.getImageUrl() != null && !item.getImageUrl().isBlank());
        }

        assertThat(restaurantsAfterFirstRun).isGreaterThanOrEqualTo(8);
        assertThat(menuItemsAfterFirstRun).isGreaterThanOrEqualTo(500);
        assertThat(ordersAfterFirstRun).isGreaterThanOrEqualTo(1);
        assertThat(reviewsAfterFirstRun).isGreaterThanOrEqualTo(1);

        // Running a second time must not duplicate seeded rows
        seeder.run();
        assertThat(userRepository.count()).isEqualTo(usersAfterFirstRun);
        assertThat(restaurantRepository.count()).isEqualTo(restaurantsAfterFirstRun);
        assertThat(menuItemRepository.count()).isEqualTo(menuItemsAfterFirstRun);
        assertThat(orderRepository.count()).isEqualTo(ordersAfterFirstRun);
        assertThat(reviewRepository.count()).isEqualTo(reviewsAfterFirstRun);
    }
}

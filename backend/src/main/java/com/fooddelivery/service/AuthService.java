package com.fooddelivery.service;

import com.fooddelivery.dto.AuthResponse;
import com.fooddelivery.dto.ChangePasswordRequest;
import com.fooddelivery.dto.ForgotPasswordRequest;
import com.fooddelivery.dto.ForgotPasswordResponse;
import com.fooddelivery.dto.LoginRequest;
import com.fooddelivery.dto.RegisterRequest;
import com.fooddelivery.dto.ResetPasswordRequest;
import com.fooddelivery.entity.Restaurant;
import com.fooddelivery.entity.User;
import com.fooddelivery.enums.Role;
import com.fooddelivery.repository.RestaurantRepository;
import com.fooddelivery.repository.UserRepository;
import com.fooddelivery.security.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final long OTP_TTL_SECONDS = 300L;
    private static final int MAX_OTP_ATTEMPTS = 5;

    private static class OtpEntry {
        final String code;
        final Instant expiresAt;
        int attempts;

        OtpEntry(String code, Instant expiresAt) {
            this.code = code;
            this.expiresAt = expiresAt;
            this.attempts = 0;
        }
    }

    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final RealtimeNotificationService notificationService;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<Long, OtpEntry> resetOtpStore = new ConcurrentHashMap<>();

    public AuthService(
            UserRepository userRepository,
            RestaurantRepository restaurantRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil,
            AuthenticationManager authenticationManager,
            RealtimeNotificationService notificationService) {
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.authenticationManager = authenticationManager;
        this.notificationService = notificationService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Email đã được sử dụng");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone());
        user.setRole(request.getRole());
        user.setActive(true);

        User savedUser = userRepository.save(user);

        if (savedUser.getRole() == Role.RESTAURANT) {
            Restaurant restaurant = new Restaurant();
            restaurant.setOwner(savedUser);
            restaurant.setName(
                    request.getRestaurantName() != null && !request.getRestaurantName().isBlank()
                            ? request.getRestaurantName().trim()
                            : "Nhà hàng của " + savedUser.getFullName()
            );
            restaurant.setAddress(
                    request.getRestaurantAddress() != null && !request.getRestaurantAddress().isBlank()
                            ? request.getRestaurantAddress().trim()
                            : "Chưa cập nhật địa chỉ"
            );
            restaurant.setLatitude(request.getRestaurantLat() != null ? request.getRestaurantLat() : 21.028511);
            restaurant.setLongitude(request.getRestaurantLng() != null ? request.getRestaurantLng() : 105.854164);
            restaurant.setOpen(true);
            restaurantRepository.save(restaurant);
        }

        String token = jwtUtil.generateToken(savedUser);
        return new AuthResponse(token, savedUser.getId(), savedUser.getEmail(), savedUser.getFullName(), savedUser.getRole());
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản"));

        String token = jwtUtil.generateToken(user);
        return new AuthResponse(token, user.getId(), user.getEmail(), user.getFullName(), user.getRole());
    }

    public ForgotPasswordResponse requestPasswordResetOtp(ForgotPasswordRequest request) {
        User user = resolveUserByPhoneAndOptionalEmail(request.getPhone(), request.getEmail());
        String otp = String.format("%06d", 100000 + secureRandom.nextInt(900000));
        resetOtpStore.put(user.getId(), new OtpEntry(otp, Instant.now().plusSeconds(OTP_TTL_SECONDS)));

        String maskedPhone = maskPhone(user.getPhone());
        log.info("[DEMO SMS OTP] Mã OTP đặt lại mật khẩu gửi về SĐT {} (tài khoản {}): {} (hiệu lực 5 phút)",
                user.getPhone(), user.getEmail(), otp);

        return new ForgotPasswordResponse(
                "Đã gửi mã OTP 6 số về số điện thoại " + maskedPhone,
                user.getEmail(),
                maskedPhone,
                OTP_TTL_SECONDS,
                otp
        );
    }

    @Transactional
    public void resetPasswordWithOtp(ResetPasswordRequest request) {
        User user = resolveUserByPhoneAndOptionalEmail(request.getPhone(), request.getEmail());
        OtpEntry entry = resetOtpStore.get(user.getId());
        if (entry == null || Instant.now().isAfter(entry.expiresAt)) {
            resetOtpStore.remove(user.getId());
            throw new IllegalArgumentException("Mã OTP không tồn tại hoặc đã hết hạn (5 phút). Vui lòng gửi lại mã mới.");
        }
        entry.attempts++;
        if (entry.attempts > MAX_OTP_ATTEMPTS) {
            resetOtpStore.remove(user.getId());
            throw new IllegalArgumentException("Nhập sai OTP quá số lần cho phép. Vui lòng yêu cầu mã OTP mới.");
        }
        if (!entry.code.equals(request.getOtp().trim())) {
            throw new IllegalArgumentException("Mã OTP không chính xác");
        }

        resetOtpStore.remove(user.getId());
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        User saved = userRepository.save(user);
        notificationService.notifySecurityEvent(
                saved,
                "Đặt lại mật khẩu thành công",
                "Mật khẩu tài khoản của bạn vừa được đặt lại qua xác thực SĐT."
        );
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản"));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        User saved = userRepository.save(user);
        notificationService.notifySecurityEvent(
                saved,
                "Đổi mật khẩu thành công",
                "Mật khẩu đăng nhập của bạn đã được cập nhật."
        );
    }

    private User resolveUserByPhoneAndOptionalEmail(String rawPhone, String rawEmail) {
        String phone = rawPhone != null ? rawPhone.trim() : "";
        if (phone.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập số điện thoại đã đăng ký");
        }

        if (rawEmail != null && !rawEmail.trim().isEmpty()) {
            String email = rawEmail.trim().toLowerCase();
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản với email này"));
            if (user.getPhone() == null || !user.getPhone().trim().equals(phone)) {
                throw new IllegalArgumentException("Số điện thoại không khớp với tài khoản đã đăng ký");
            }
            return user;
        }

        List<User> matches = userRepository.findByPhone(phone);
        if (matches.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy tài khoản nào đăng ký số điện thoại " + phone);
        }
        if (matches.size() > 1) {
            throw new IllegalArgumentException("Có nhiều tài khoản dùng chung SĐT này, vui lòng nhập thêm Email đăng nhập");
        }
        return matches.get(0);
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 6) {
            return phone != null ? phone : "";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 3);
    }
}

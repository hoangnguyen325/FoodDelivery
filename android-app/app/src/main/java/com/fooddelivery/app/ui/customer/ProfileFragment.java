package com.fooddelivery.app.ui.customer;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.local.CartManager;
import com.fooddelivery.app.data.local.TokenManager;
import com.fooddelivery.app.data.model.UpdateProfileRequest;
import com.fooddelivery.app.data.model.UserProfileDto;
import com.fooddelivery.app.data.realtime.WebSocketManager;
import com.fooddelivery.app.service.LocationTrackingService;
import com.fooddelivery.app.ui.auth.LoginActivity;
import com.fooddelivery.app.utils.ApiErrorUtils;
import com.fooddelivery.app.utils.Constants;
import com.fooddelivery.app.utils.LocationPickerHelper;
import com.fooddelivery.app.utils.OsmMapHelper;
import com.fooddelivery.app.utils.PasswordDialogHelper;
import com.google.android.material.textfield.TextInputLayout;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileFragment extends Fragment {

    private TokenManager tokenManager;
    private TextView tvName, tvRole, tvFullNameText, tvEmail, tvPhoneText, tvAddressLabel, tvAddressText, tvCoordsText;

    private Double savedLat;
    private Double savedLng;
    private Runnable pendingPermissionAction;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean fine = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION));
                boolean coarse = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                if (fine || coarse) {
                    if (pendingPermissionAction != null) {
                        Runnable action = pendingPermissionAction;
                        pendingPermissionAction = null;
                        action.run();
                    }
                } else if (isAdded()) {
                    pendingPermissionAction = null;
                    Toast.makeText(requireContext(), "Cần cấp quyền vị trí để lấy GPS", Toast.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tokenManager = new TokenManager(requireContext());

        tvName = view.findViewById(R.id.tvProfileName);
        tvRole = view.findViewById(R.id.tvProfileRole);
        tvFullNameText = view.findViewById(R.id.tvProfileFullNameText);
        tvEmail = view.findViewById(R.id.tvProfileEmail);
        tvPhoneText = view.findViewById(R.id.tvProfilePhoneText);
        tvAddressLabel = view.findViewById(R.id.tvProfileAddressLabel);
        tvAddressText = view.findViewById(R.id.tvProfileAddressText);
        tvCoordsText = view.findViewById(R.id.tvProfileCoordsText);
        Button btnEditProfile = view.findViewById(R.id.btnEditProfile);
        Button btnChangePassword = view.findViewById(R.id.btnChangePassword);
        Button btnLogout = view.findViewById(R.id.btnLogout);

        if (Constants.ROLE_DRIVER.equals(tokenManager.getRole())) {
            tvAddressLabel.setText("Địa chỉ liên hệ / Khu vực hoạt động");
        } else {
            tvAddressLabel.setText("Địa chỉ nhận hàng");
        }

        bindDisplayTexts();

        btnEditProfile.setOnClickListener(v -> showEditProfileDialog());
        btnChangePassword.setOnClickListener(v -> PasswordDialogHelper.showChangePasswordDialog(requireContext()));

        btnLogout.setOnClickListener(v -> {
            LocationTrackingService.stopTracking(requireContext());
            WebSocketManager.getInstance().disconnect();
            tokenManager.clear();
            CartManager.getInstance().clear();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        loadProfileFromServer();
    }

    private void bindDisplayTexts() {
        String name = tokenManager.getFullName();
        String email = tokenManager.getEmail();
        String role = tokenManager.getRole();
        String phone = tokenManager.getPhone();
        String address = tokenManager.getAddress();
        savedLat = tokenManager.getSavedLat();
        savedLng = tokenManager.getSavedLng();

        tvName.setText(name.isEmpty() ? "Người dùng" : name);
        tvFullNameText.setText(name.isEmpty() ? "Chưa cập nhật" : name);
        tvEmail.setText(email.isEmpty() ? "Chưa cập nhật" : email);
        tvRole.setText("Vai trò: " + formatRoleLabel(role));
        tvPhoneText.setText(phone.isEmpty() ? "Chưa cập nhật" : phone);
        tvAddressText.setText(address.isEmpty() ? "Chưa cập nhật" : address);

        if (savedLat != null && savedLng != null) {
            tvCoordsText.setText(LocationPickerHelper.formatCoords(savedLat, savedLng));
        } else {
            tvCoordsText.setText("Chưa định vị");
        }
    }

    private String formatRoleLabel(String role) {
        if (Constants.ROLE_DRIVER.equals(role)) {
            return "Tài xế";
        }
        if (Constants.ROLE_RESTAURANT.equals(role)) {
            return "Nhà hàng";
        }
        return "Khách hàng";
    }

    private void showEditProfileDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_profile, null);
        EditText etFullName = dialogView.findViewById(R.id.etEditProfileFullName);
        EditText etPhone = dialogView.findViewById(R.id.etEditProfilePhone);
        TextInputLayout tilAddress = dialogView.findViewById(R.id.tilEditProfileAddress);
        EditText etAddress = dialogView.findViewById(R.id.etEditProfileAddress);
        TextView tvDialogCoords = dialogView.findViewById(R.id.tvEditProfileCoords);
        Button btnGetGps = dialogView.findViewById(R.id.btnEditProfileGetGps);
        Button btnPickMap = dialogView.findViewById(R.id.btnEditProfilePickMap);

        boolean isDriver = Constants.ROLE_DRIVER.equals(tokenManager.getRole());
        tilAddress.setHint(isDriver ? "Địa chỉ liên hệ / Khu vực hoạt động" : "Địa chỉ nhận hàng mặc định");

        etFullName.setText(tokenManager.getFullName());
        etPhone.setText(tokenManager.getPhone());
        etAddress.setText(tokenManager.getAddress());

        final Double[] dialogLat = {savedLat};
        final Double[] dialogLng = {savedLng};

        if (dialogLat[0] != null && dialogLng[0] != null) {
            tvDialogCoords.setText("GPS: " + LocationPickerHelper.formatCoords(dialogLat[0], dialogLng[0]));
        } else {
            tvDialogCoords.setText("GPS: Chưa định vị");
        }

        Runnable fetchGpsIntoDialog = () -> {
            btnGetGps.setEnabled(false);
            btnGetGps.setText("Đang lấy GPS...");
            LocationPickerHelper.fetchCurrentGps(
                    requireContext(),
                    (lat, lng, addr) -> {
                        if (!isAdded()) return;
                        btnGetGps.setEnabled(true);
                        btnGetGps.setText("Lấy GPS hiện tại");
                        dialogLat[0] = lat;
                        dialogLng[0] = lng;
                        tvDialogCoords.setText("GPS: " + LocationPickerHelper.formatCoords(lat, lng));
                        if (addr != null && !addr.isEmpty()) {
                            etAddress.setText(addr);
                        }
                    },
                    err -> {
                        if (!isAdded()) return;
                        btnGetGps.setEnabled(true);
                        btnGetGps.setText("Lấy GPS hiện tại");
                        Toast.makeText(requireContext(), err, Toast.LENGTH_LONG).show();
                    }
            );
        };

        btnGetGps.setOnClickListener(v -> {
            if (LocationPickerHelper.hasLocationPermission(requireContext())) {
                fetchGpsIntoDialog.run();
            } else {
                pendingPermissionAction = fetchGpsIntoDialog;
                locationPermissionLauncher.launch(LocationPickerHelper.locationPermissions());
            }
        });

        btnPickMap.setOnClickListener(v -> {
            double initLat = dialogLat[0] != null ? dialogLat[0] : OsmMapHelper.HANOI_CENTER_LAT;
            double initLng = dialogLng[0] != null ? dialogLng[0] : OsmMapHelper.HANOI_CENTER_LNG;
            LocationPickerHelper.showMapPickerDialog(
                    requireContext(),
                    isDriver ? "Chọn khu vực hoạt động" : "Chọn vị trí nhận hàng",
                    initLat,
                    initLng,
                    isDriver ? R.drawable.ic_marker_driver : R.drawable.ic_marker_customer,
                    isDriver ? "Vị trí tài xế" : "Điểm nhận hàng",
                    (lat, lng, addr) -> {
                        dialogLat[0] = lat;
                        dialogLng[0] = lng;
                        tvDialogCoords.setText("GPS: " + LocationPickerHelper.formatCoords(lat, lng));
                        if (addr != null && !addr.isEmpty()) {
                            etAddress.setText(addr);
                        }
                    }
            );
        });

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Sửa thông tin cá nhân")
                .setView(dialogView)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Hủy", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button btnPositive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnPositive.setOnClickListener(v -> {
                String fullName = etFullName.getText().toString().trim();
                String phone = etPhone.getText().toString().trim();
                String address = etAddress.getText().toString().trim();

                if (fullName.isEmpty()) {
                    etFullName.setError("Vui lòng nhập họ và tên");
                    return;
                }
                dialog.dismiss();
                saveProfile(fullName, phone, address, dialogLat[0], dialogLng[0]);
            });
        });

        dialog.show();
    }

    private void loadProfileFromServer() {
        ApiClient.getService(requireContext()).getMyProfile().enqueue(new Callback<UserProfileDto>() {
            @Override
            public void onResponse(Call<UserProfileDto> call, Response<UserProfileDto> response) {
                if (!isAdded()) return;
                if (ApiErrorUtils.handleSessionExpiredIfNeeded(requireContext(), response)) {
                    return;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    return;
                }
                UserProfileDto dto = response.body();
                String serverAddress = dto.getAddress() != null && !dto.getAddress().isEmpty()
                        ? dto.getAddress() : tokenManager.getAddress();
                Double serverLat = dto.getLatitude() != null ? dto.getLatitude() : tokenManager.getSavedLat();
                Double serverLng = dto.getLongitude() != null ? dto.getLongitude() : tokenManager.getSavedLng();

                tokenManager.saveProfileDetails(
                        dto.getFullName(),
                        dto.getPhone() != null ? dto.getPhone() : tokenManager.getPhone(),
                        serverAddress,
                        serverLat,
                        serverLng
                );
                bindDisplayTexts();
            }

            @Override
            public void onFailure(Call<UserProfileDto> call, Throwable t) {
            }
        });
    }

    private void saveProfile(String fullName, String phone, String address, Double lat, Double lng) {
        tokenManager.saveProfileDetails(fullName, phone, address, lat, lng);
        bindDisplayTexts();

        UpdateProfileRequest request = new UpdateProfileRequest(fullName, phone, address, lat, lng);
        ApiClient.getService(requireContext()).updateMyProfile(request).enqueue(new Callback<UserProfileDto>() {
            @Override
            public void onResponse(Call<UserProfileDto> call, Response<UserProfileDto> response) {
                if (!isAdded()) return;
                if (ApiErrorUtils.handleSessionExpiredIfNeeded(requireContext(), response)) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    UserProfileDto updated = response.body();
                    tokenManager.saveProfileDetails(
                            updated.getFullName(),
                            updated.getPhone() != null ? updated.getPhone() : phone,
                            updated.getAddress() != null && !updated.getAddress().isEmpty() ? updated.getAddress() : address,
                            updated.getLatitude() != null ? updated.getLatitude() : lat,
                            updated.getLongitude() != null ? updated.getLongitude() : lng
                    );
                    bindDisplayTexts();
                    Toast.makeText(requireContext(), "Đã lưu thông tin thành công", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(),
                            ApiErrorUtils.extractMessage(response, "Lưu thông tin thất bại"),
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<UserProfileDto> call, Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Đã lưu tạm trên máy (lỗi kết nối máy chủ)", Toast.LENGTH_SHORT).show();
            }
        });
    }
}

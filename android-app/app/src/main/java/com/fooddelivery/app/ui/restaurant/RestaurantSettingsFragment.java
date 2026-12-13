package com.fooddelivery.app.ui.restaurant;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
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
import com.fooddelivery.app.data.model.RestaurantDto;
import com.fooddelivery.app.data.model.UpdateProfileRequest;
import com.fooddelivery.app.data.model.UpdateRestaurantRequest;
import com.fooddelivery.app.data.model.UserProfileDto;
import com.fooddelivery.app.data.realtime.WebSocketManager;
import com.fooddelivery.app.ui.auth.LoginActivity;
import com.fooddelivery.app.utils.ApiErrorUtils;
import com.fooddelivery.app.utils.DemoImageUtils;
import com.fooddelivery.app.utils.ImageLoaderHelper;
import com.fooddelivery.app.utils.LocationPickerHelper;
import com.fooddelivery.app.utils.OsmMapHelper;
import com.fooddelivery.app.utils.PasswordDialogHelper;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RestaurantSettingsFragment extends Fragment {

    private TokenManager tokenManager;
    private TextView tvOwnerName, tvOwnerNameText, tvOwnerEmail, tvOwnerPhoneText;
    private TextView tvStoreNameText, tvStoreAddressText, tvStoreCoordsText;
    private ImageView imgCover, imgBannerPreview;
    private EditText etBannerText;
    private Button btnPickBannerImage, btnSaveBanner;
    private SwitchMaterial switchOpen;

    private String currentStoreName = "";
    private String currentStoreAddress = "";
    private String currentBannerImageUrl = null;
    private String currentBannerText = "";
    private double currentStoreLat = OsmMapHelper.HANOI_CENTER_LAT;
    private double currentStoreLng = OsmMapHelper.HANOI_CENTER_LNG;
    private boolean storeLoaded = false;

    private final ActivityResultLauncher<String> pickBannerImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && isAdded()) {
                    uploadSelectedBannerImage(uri);
                }
            });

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
                    Toast.makeText(requireContext(), "Cần cấp quyền vị trí để lấy GPS quán", Toast.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_restaurant_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tokenManager = new TokenManager(requireContext());

        tvOwnerName = view.findViewById(R.id.tvRestOwnerName);
        tvOwnerNameText = view.findViewById(R.id.tvRestOwnerNameText);
        tvOwnerEmail = view.findViewById(R.id.tvRestOwnerEmail);
        tvOwnerPhoneText = view.findViewById(R.id.tvRestOwnerPhoneText);
        Button btnEditOwner = view.findViewById(R.id.btnEditOwnerProfile);
        Button btnRestChangePassword = view.findViewById(R.id.btnRestChangePassword);

        imgCover = view.findViewById(R.id.imgRestSettingsCover);
        imgBannerPreview = view.findViewById(R.id.imgRestBannerPreview);
        etBannerText = view.findViewById(R.id.etRestBannerText);
        btnPickBannerImage = view.findViewById(R.id.btnPickBannerImage);
        btnSaveBanner = view.findViewById(R.id.btnSaveRestaurantBanner);
        switchOpen = view.findViewById(R.id.switchRestaurantOpen);
        tvStoreNameText = view.findViewById(R.id.tvRestStoreNameText);
        tvStoreAddressText = view.findViewById(R.id.tvRestStoreAddressText);
        tvStoreCoordsText = view.findViewById(R.id.tvRestStoreCoordsText);
        Button btnEditRestaurant = view.findViewById(R.id.btnEditRestaurantProfile);
        Button btnLogout = view.findViewById(R.id.btnRestLogout);

        bindOwnerDisplayTexts();

        btnEditOwner.setOnClickListener(v -> showEditOwnerDialog());
        btnRestChangePassword.setOnClickListener(v -> PasswordDialogHelper.showChangePasswordDialog(requireContext()));
        btnEditRestaurant.setOnClickListener(v -> showEditRestaurantDialog());
        btnPickBannerImage.setOnClickListener(v -> pickBannerImageLauncher.launch("image/*"));
        btnSaveBanner.setOnClickListener(v -> {
            if (!storeLoaded || currentStoreName.isEmpty()) {
                Toast.makeText(requireContext(), "Vui lòng chờ tải xong thông tin quán", Toast.LENGTH_SHORT).show();
                return;
            }
            currentBannerText = etBannerText.getText().toString().trim();
            saveRestaurantProfile(currentStoreName, currentStoreAddress, currentStoreLat, currentStoreLng, switchOpen.isChecked(), true);
        });

        switchOpen.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!buttonView.isPressed() || !storeLoaded || currentStoreName.isEmpty()) {
                return;
            }
            saveRestaurantProfile(currentStoreName, currentStoreAddress, currentStoreLat, currentStoreLng, isChecked, false);
        });

        btnLogout.setOnClickListener(v -> {
            WebSocketManager.getInstance().disconnect();
            tokenManager.clear();
            CartManager.getInstance().clear();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        loadOwnerProfile();
        loadRestaurantProfile();
    }

    private void bindOwnerDisplayTexts() {
        String name = tokenManager.getFullName();
        String email = tokenManager.getEmail();
        String phone = tokenManager.getPhone();

        tvOwnerName.setText(name.isEmpty() ? "Chủ quán" : name);
        tvOwnerNameText.setText(name.isEmpty() ? "Chưa cập nhật" : name);
        tvOwnerEmail.setText(email.isEmpty() ? "Chưa cập nhật" : email);
        tvOwnerPhoneText.setText(phone.isEmpty() ? "Chưa cập nhật" : phone);
    }

    private void bindStoreDisplayTexts() {
        int fallbackRes = DemoImageUtils.getRestaurantImage(currentStoreName);
        imgCover.setImageResource(fallbackRes);
        ImageLoaderHelper.loadInto(imgBannerPreview, currentBannerImageUrl, fallbackRes);
        if (etBannerText != null && !etBannerText.hasFocus()) {
            etBannerText.setText(currentBannerText);
        }
        tvStoreNameText.setText(currentStoreName.isEmpty() ? "Chưa cập nhật" : currentStoreName);
        tvStoreAddressText.setText(currentStoreAddress.isEmpty() ? "Chưa cập nhật" : currentStoreAddress);
        tvStoreCoordsText.setText(LocationPickerHelper.formatCoords(currentStoreLat, currentStoreLng));
    }

    private void uploadSelectedBannerImage(Uri uri) {
        byte[] imageBytes;
        String mimeType = requireContext().getContentResolver().getType(uri);
        if (mimeType == null || !mimeType.startsWith("image/")) {
            mimeType = "image/jpeg";
        }
        try (InputStream is = requireContext().getContentResolver().openInputStream(uri);
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            if (is == null) {
                Toast.makeText(requireContext(), "Không đọc được file ảnh", Toast.LENGTH_SHORT).show();
                return;
            }
            byte[] chunk = new byte[8192];
            int len;
            while ((len = is.read(chunk)) != -1) {
                buffer.write(chunk, 0, len);
            }
            imageBytes = buffer.toByteArray();
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Lỗi đọc ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return;
        }

        String ext = mimeType.contains("png") ? "png" : (mimeType.contains("webp") ? "webp" : "jpg");
        RequestBody body = RequestBody.create(imageBytes, MediaType.parse(mimeType));
        MultipartBody.Part part = MultipartBody.Part.createFormData("file", "banner." + ext, body);

        btnPickBannerImage.setEnabled(false);
        btnPickBannerImage.setText("Đang tải ảnh lên...");
        ApiClient.getService(requireContext()).uploadRestaurantBannerImage(part).enqueue(new Callback<RestaurantDto>() {
            @Override
            public void onResponse(Call<RestaurantDto> call, Response<RestaurantDto> response) {
                if (!isAdded()) return;
                btnPickBannerImage.setEnabled(true);
                btnPickBannerImage.setText("Chọn & tải ảnh banner lên");
                if (ApiErrorUtils.handleSessionExpiredIfNeeded(requireContext(), response)) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    currentBannerImageUrl = response.body().getBannerImageUrl();
                    bindStoreDisplayTexts();
                    Toast.makeText(requireContext(), "Đã cập nhật ảnh banner cửa hàng!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(),
                            ApiErrorUtils.extractMessage(response, "Tải ảnh banner thất bại"),
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<RestaurantDto> call, Throwable t) {
                if (!isAdded()) return;
                btnPickBannerImage.setEnabled(true);
                btnPickBannerImage.setText("Chọn & tải ảnh banner lên");
                Toast.makeText(requireContext(), "Lỗi kết nối khi tải ảnh", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showEditOwnerDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_profile, null);
        EditText etFullName = dialogView.findViewById(R.id.etEditProfileFullName);
        EditText etPhone = dialogView.findViewById(R.id.etEditProfilePhone);
        View addressSection = dialogView.findViewById(R.id.layoutEditProfileAddressSection);
        addressSection.setVisibility(View.GONE);

        etFullName.setText(tokenManager.getFullName());
        etPhone.setText(tokenManager.getPhone());

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Sửa thông tin cá nhân")
                .setView(dialogView)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Hủy", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button btnSave = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnSave.setOnClickListener(v -> {
                String fullName = etFullName.getText().toString().trim();
                String phone = etPhone.getText().toString().trim();
                if (fullName.isEmpty()) {
                    etFullName.setError("Vui lòng nhập họ và tên");
                    return;
                }
                dialog.dismiss();
                saveOwnerProfile(fullName, phone);
            });
        });

        dialog.show();
    }

    private void showEditRestaurantDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_restaurant, null);
        EditText etName = dialogView.findViewById(R.id.etEditRestName);
        EditText etAddress = dialogView.findViewById(R.id.etEditRestAddress);
        EditText etLat = dialogView.findViewById(R.id.etEditRestLat);
        EditText etLng = dialogView.findViewById(R.id.etEditRestLng);
        Button btnGetGps = dialogView.findViewById(R.id.btnEditRestGetGps);
        Button btnPickMap = dialogView.findViewById(R.id.btnEditRestPickMap);

        etName.setText(currentStoreName);
        etAddress.setText(currentStoreAddress);
        etLat.setText(String.format(Locale.US, "%.6f", currentStoreLat));
        etLng.setText(String.format(Locale.US, "%.6f", currentStoreLng));

        Runnable fetchGpsIntoDialog = () -> {
            btnGetGps.setEnabled(false);
            btnGetGps.setText("Đang lấy GPS...");
            LocationPickerHelper.fetchCurrentGps(
                    requireContext(),
                    (lat, lng, addr) -> {
                        if (!isAdded()) return;
                        btnGetGps.setEnabled(true);
                        btnGetGps.setText("Lấy GPS quán");
                        etLat.setText(String.format(Locale.US, "%.6f", lat));
                        etLng.setText(String.format(Locale.US, "%.6f", lng));
                        if (addr != null && !addr.isEmpty()) {
                            etAddress.setText(addr);
                        }
                    },
                    err -> {
                        if (!isAdded()) return;
                        btnGetGps.setEnabled(true);
                        btnGetGps.setText("Lấy GPS quán");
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
            double initLat = parseCoordOrDefault(etLat.getText().toString().trim(), currentStoreLat);
            double initLng = parseCoordOrDefault(etLng.getText().toString().trim(), currentStoreLng);
            LocationPickerHelper.showMapPickerDialog(
                    requireContext(),
                    "Chọn vị trí nhà hàng",
                    initLat,
                    initLng,
                    true,
                    (lat, lng, addr) -> {
                        etLat.setText(String.format(Locale.US, "%.6f", lat));
                        etLng.setText(String.format(Locale.US, "%.6f", lng));
                        if (addr != null && !addr.isEmpty()) {
                            etAddress.setText(addr);
                        }
                    }
            );
        });

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Sửa thông tin quán")
                .setView(dialogView)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Hủy", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button btnSave = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnSave.setOnClickListener(v -> {
                String name = etName.getText().toString().trim();
                String address = etAddress.getText().toString().trim();
                String latStr = etLat.getText().toString().trim();
                String lngStr = etLng.getText().toString().trim();

                if (name.isEmpty()) {
                    etName.setError("Vui lòng nhập tên nhà hàng");
                    return;
                }
                if (address.isEmpty()) {
                    etAddress.setError("Vui lòng nhập địa chỉ");
                    return;
                }
                double lat;
                double lng;
                try {
                    lat = Double.parseDouble(latStr);
                    lng = Double.parseDouble(lngStr);
                } catch (NumberFormatException e) {
                    Toast.makeText(requireContext(), "Tọa độ Lat/Lng không hợp lệ", Toast.LENGTH_SHORT).show();
                    return;
                }
                dialog.dismiss();
                saveRestaurantProfile(name, address, lat, lng, switchOpen.isChecked(), true);
            });
        });

        dialog.show();
    }

    private double parseCoordOrDefault(String raw, double fallback) {
        try {
            return raw.isEmpty() ? fallback : Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void loadOwnerProfile() {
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
                tokenManager.saveProfileDetails(
                        dto.getFullName(),
                        dto.getPhone() != null ? dto.getPhone() : tokenManager.getPhone(),
                        dto.getAddress(),
                        dto.getLatitude(),
                        dto.getLongitude()
                );
                bindOwnerDisplayTexts();
            }

            @Override
            public void onFailure(Call<UserProfileDto> call, Throwable t) {
            }
        });
    }

    private void saveOwnerProfile(String fullName, String phone) {
        tokenManager.saveProfileDetails(fullName, phone, null, null, null);
        bindOwnerDisplayTexts();

        ApiClient.getService(requireContext())
                .updateMyProfile(new UpdateProfileRequest(fullName, phone))
                .enqueue(new Callback<UserProfileDto>() {
                    @Override
                    public void onResponse(Call<UserProfileDto> call, Response<UserProfileDto> response) {
                        if (!isAdded()) return;
                        if (ApiErrorUtils.handleSessionExpiredIfNeeded(requireContext(), response)) {
                            return;
                        }
                        if (response.isSuccessful() && response.body() != null) {
                            UserProfileDto dto = response.body();
                            tokenManager.saveProfileDetails(dto.getFullName(), dto.getPhone(), null, null, null);
                            bindOwnerDisplayTexts();
                            Toast.makeText(requireContext(), "Đã lưu thông tin cá nhân", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(requireContext(),
                                    ApiErrorUtils.extractMessage(response, "Lưu thông tin cá nhân thất bại"),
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

    private void loadRestaurantProfile() {
        ApiClient.getService(requireContext()).getMyRestaurantProfile().enqueue(new Callback<RestaurantDto>() {
            @Override
            public void onResponse(Call<RestaurantDto> call, Response<RestaurantDto> response) {
                if (!isAdded()) return;
                if (ApiErrorUtils.handleSessionExpiredIfNeeded(requireContext(), response)) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    RestaurantDto r = response.body();
                    currentStoreName = r.getName() != null ? r.getName() : "";
                    currentStoreAddress = r.getAddress() != null ? r.getAddress() : "";
                    currentBannerImageUrl = r.getBannerImageUrl();
                    currentBannerText = r.getBannerText() != null ? r.getBannerText() : "";
                    currentStoreLat = r.getLatitude();
                    currentStoreLng = r.getLongitude();
                    storeLoaded = true;
                    switchOpen.setChecked(r.isOpen());
                    bindStoreDisplayTexts();
                } else {
                    Toast.makeText(requireContext(),
                            ApiErrorUtils.extractMessage(response, "Không tải được thông tin quán"),
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<RestaurantDto> call, Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Lỗi kết nối khi tải thông tin quán", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveRestaurantProfile(
            String name,
            String address,
            double lat,
            double lng,
            boolean isOpen,
            boolean showFullToast) {
        UpdateRestaurantRequest request = new UpdateRestaurantRequest(
                name,
                address,
                lat,
                lng,
                isOpen,
                currentBannerImageUrl,
                currentBannerText
        );

        ApiClient.getService(requireContext()).updateMyRestaurantProfile(request).enqueue(new Callback<RestaurantDto>() {
            @Override
            public void onResponse(Call<RestaurantDto> call, Response<RestaurantDto> response) {
                if (!isAdded()) return;
                if (ApiErrorUtils.handleSessionExpiredIfNeeded(requireContext(), response)) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    RestaurantDto r = response.body();
                    currentStoreName = r.getName() != null ? r.getName() : name;
                    currentStoreAddress = r.getAddress() != null ? r.getAddress() : address;
                    currentBannerImageUrl = r.getBannerImageUrl();
                    currentBannerText = r.getBannerText() != null ? r.getBannerText() : "";
                    currentStoreLat = r.getLatitude();
                    currentStoreLng = r.getLongitude();
                    storeLoaded = true;
                    bindStoreDisplayTexts();
                    Toast.makeText(
                            requireContext(),
                            showFullToast ? "Đã lưu thông tin nhà hàng" : (isOpen ? "Đã mở cửa nhận đơn" : "Đã tạm đóng cửa quán"),
                            Toast.LENGTH_SHORT
                    ).show();
                } else {
                    Toast.makeText(requireContext(),
                            ApiErrorUtils.extractMessage(response, "Lưu thông tin quán thất bại"),
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<RestaurantDto> call, Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Lỗi kết nối máy chủ", Toast.LENGTH_SHORT).show();
            }
        });
    }
}

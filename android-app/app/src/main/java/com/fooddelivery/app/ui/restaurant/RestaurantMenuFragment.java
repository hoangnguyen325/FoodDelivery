package com.fooddelivery.app.ui.restaurant;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.model.MenuItemDto;
import com.fooddelivery.app.data.model.MenuItemRequest;
import com.fooddelivery.app.utils.ApiErrorUtils;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RestaurantMenuFragment extends Fragment {

    private RestaurantMenuAdapter adapter;
    private TextView tvEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_restaurant_menu, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvEmpty = view.findViewById(R.id.tvEmptyRestaurantMenu);
        RecyclerView rvMenu = view.findViewById(R.id.rvRestaurantMenu);
        Button btnAdd = view.findViewById(R.id.btnAddMenuItem);

        adapter = new RestaurantMenuAdapter(new RestaurantMenuAdapter.OnMenuItemActionListener() {
            @Override
            public void onToggleAvailable(MenuItemDto item, boolean isAvailable) {
                MenuItemRequest request = new MenuItemRequest(
                        item.getName(),
                        item.getDescription(),
                        item.getPrice(),
                        isAvailable
                );
                updateMenuItem(item.getId(), request);
            }

            @Override
            public void onEdit(MenuItemDto item) {
                showMenuItemDialog(item);
            }

            @Override
            public void onDisable(MenuItemDto item) {
                confirmDisableMenuItem(item);
            }
        });

        rvMenu.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvMenu.setAdapter(adapter);

        btnAdd.setOnClickListener(v -> showMenuItemDialog(null));
    }

    @Override
    public void onResume() {
        super.onResume();
        loadMenu();
    }

    private void loadMenu() {
        ApiClient.getService(requireContext()).getMyRestaurantMenu().enqueue(new Callback<List<MenuItemDto>>() {
            @Override
            public void onResponse(Call<List<MenuItemDto>> call, Response<List<MenuItemDto>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    List<MenuItemDto> items = response.body();
                    adapter.setItems(items);
                    tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    Toast.makeText(requireContext(),
                            ApiErrorUtils.extractMessage(response, "Không tải được thực đơn"),
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<MenuItemDto>> call, Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Lỗi kết nối khi tải thực đơn", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showMenuItemDialog(@Nullable MenuItemDto existingItem) {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_menu_item, null);
        EditText etName = dialogView.findViewById(R.id.etDialogDishName);
        EditText etDesc = dialogView.findViewById(R.id.etDialogDishDesc);
        EditText etPrice = dialogView.findViewById(R.id.etDialogDishPrice);
        SwitchMaterial switchAvailable = dialogView.findViewById(R.id.switchDialogDishAvailable);

        if (existingItem != null) {
            etName.setText(existingItem.getName());
            etDesc.setText(existingItem.getDescription() != null ? existingItem.getDescription() : "");
            etPrice.setText(String.valueOf(Math.round(existingItem.getPrice())));
            switchAvailable.setChecked(existingItem.isAvailable());
        }

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(existingItem == null ? "Thêm món mới" : "Chỉnh sửa món ăn")
                .setView(dialogView)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Hủy", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button btnSave = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnSave.setOnClickListener(v -> {
                String name = etName.getText().toString().trim();
                String desc = etDesc.getText().toString().trim();
                String priceStr = etPrice.getText().toString().trim();

                if (name.isEmpty()) {
                    etName.setError("Vui lòng nhập tên món");
                    return;
                }
                double price;
                try {
                    price = Double.parseDouble(priceStr);
                } catch (NumberFormatException e) {
                    etPrice.setError("Giá bán không hợp lệ");
                    return;
                }
                if (price <= 0) {
                    etPrice.setError("Giá bán phải lớn hơn 0");
                    return;
                }

                MenuItemRequest request = new MenuItemRequest(name, desc, price, switchAvailable.isChecked());
                dialog.dismiss();
                if (existingItem == null) {
                    addMenuItem(request);
                } else {
                    updateMenuItem(existingItem.getId(), request);
                }
            });
        });

        dialog.show();
    }

    private void addMenuItem(MenuItemRequest request) {
        ApiClient.getService(requireContext()).addMenuItem(request).enqueue(new Callback<MenuItemDto>() {
            @Override
            public void onResponse(Call<MenuItemDto> call, Response<MenuItemDto> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Đã thêm món mới", Toast.LENGTH_SHORT).show();
                    loadMenu();
                } else {
                    Toast.makeText(requireContext(),
                            ApiErrorUtils.extractMessage(response, "Không thể thêm món"),
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<MenuItemDto> call, Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Lỗi kết nối máy chủ", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateMenuItem(long itemId, MenuItemRequest request) {
        ApiClient.getService(requireContext()).updateMenuItem(itemId, request).enqueue(new Callback<MenuItemDto>() {
            @Override
            public void onResponse(Call<MenuItemDto> call, Response<MenuItemDto> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Đã cập nhật món ăn", Toast.LENGTH_SHORT).show();
                    loadMenu();
                } else {
                    Toast.makeText(requireContext(),
                            ApiErrorUtils.extractMessage(response, "Không thể cập nhật món"),
                            Toast.LENGTH_SHORT).show();
                    loadMenu();
                }
            }

            @Override
            public void onFailure(Call<MenuItemDto> call, Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Lỗi kết nối máy chủ", Toast.LENGTH_SHORT).show();
                loadMenu();
            }
        });
    }

    private void confirmDisableMenuItem(MenuItemDto item) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Ngưng bán món '" + item.getName() + "'?")
                .setMessage("Món sẽ được ẩn khỏi thực đơn công khai của khách hàng. Bạn có thể bật lại bất cứ lúc nào.")
                .setPositiveButton("Ngưng bán", (dialog, which) ->
                        ApiClient.getService(requireContext()).deleteMenuItem(item.getId()).enqueue(new Callback<Void>() {
                            @Override
                            public void onResponse(Call<Void> call, Response<Void> response) {
                                if (!isAdded()) return;
                                if (response.isSuccessful()) {
                                    Toast.makeText(requireContext(), "Đã ngưng bán món", Toast.LENGTH_SHORT).show();
                                    loadMenu();
                                } else {
                                    Toast.makeText(requireContext(),
                                            ApiErrorUtils.extractMessage(response, "Không thể ngưng bán món"),
                                            Toast.LENGTH_SHORT).show();
                                }
                            }

                            @Override
                            public void onFailure(Call<Void> call, Throwable t) {
                                if (!isAdded()) return;
                                Toast.makeText(requireContext(), "Lỗi kết nối máy chủ", Toast.LENGTH_SHORT).show();
                            }
                        }))
                .setNegativeButton("Đóng", null)
                .show();
    }
}

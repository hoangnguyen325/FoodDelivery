package com.fooddelivery.app.ui.restaurant;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
import com.fooddelivery.app.data.model.OrderDto;
import com.fooddelivery.app.data.model.OrderEventDto;
import com.fooddelivery.app.data.model.UpdateOrderStatusRequest;
import com.fooddelivery.app.data.realtime.WebSocketManager;
import com.fooddelivery.app.utils.ApiErrorUtils;
import com.google.android.material.chip.ChipGroup;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RestaurantOrdersFragment extends Fragment implements WebSocketManager.RealtimeListener {

    private RestaurantOrderAdapter adapter;
    private TextView tvEmpty;
    private String currentStatusFilter = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_restaurant_orders, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvEmpty = view.findViewById(R.id.tvEmptyRestaurantOrders);
        RecyclerView rvOrders = view.findViewById(R.id.rvRestaurantOrders);
        Button btnRefresh = view.findViewById(R.id.btnRefreshRestaurantOrders);
        ChipGroup chipGroup = view.findViewById(R.id.chipGroupOrderFilter);

        adapter = new RestaurantOrderAdapter((order, newStatus) -> {
            if ("CANCELLED".equals(newStatus)) {
                confirmCancelOrder(order);
            } else {
                updateOrderStatus(order.getId(), newStatus);
            }
        });

        rvOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvOrders.setAdapter(adapter);

        btnRefresh.setOnClickListener(v -> loadOrders());

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipFilterPending) {
                currentStatusFilter = "PENDING";
            } else if (id == R.id.chipFilterConfirmed) {
                currentStatusFilter = "CONFIRMED";
            } else if (id == R.id.chipFilterReady) {
                currentStatusFilter = "READY_FOR_PICKUP";
            } else {
                currentStatusFilter = null;
            }
            loadOrders();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        WebSocketManager.getInstance().addListener(requireContext(), this);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadOrders();
    }

    @Override
    public void onStop() {
        super.onStop();
        WebSocketManager.getInstance().removeListener(this);
    }

    @Override
    public void onOrderEvent(OrderEventDto event) {
        if (!isAdded()) return;
        if (event != null && "NEW_ORDER".equals(event.getType()) && event.getMessage() != null) {
            Toast.makeText(requireContext(), event.getMessage(), Toast.LENGTH_SHORT).show();
        }
        loadOrders();
    }

    private void loadOrders() {
        ApiClient.getService(requireContext())
                .getRestaurantOrders(currentStatusFilter)
                .enqueue(new Callback<List<OrderDto>>() {
                    @Override
                    public void onResponse(Call<List<OrderDto>> call, Response<List<OrderDto>> response) {
                        if (!isAdded()) return;
                        if (response.isSuccessful() && response.body() != null) {
                            List<OrderDto> orders = response.body();
                            adapter.setItems(orders);
                            tvEmpty.setVisibility(orders.isEmpty() ? View.VISIBLE : View.GONE);
                        } else {
                            Toast.makeText(requireContext(),
                                    ApiErrorUtils.extractMessage(response, "Không tải được đơn hàng"),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<OrderDto>> call, Throwable t) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), "Lỗi kết nối khi tải đơn hàng", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void confirmCancelOrder(OrderDto order) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Xác nhận hủy đơn #" + order.getId())
                .setMessage("Bạn có chắc chắn muốn từ chối/hủy đơn hàng này không?")
                .setPositiveButton("Xác nhận hủy", (dialog, which) -> updateOrderStatus(order.getId(), "CANCELLED"))
                .setNegativeButton("Đóng", null)
                .show();
    }

    private void updateOrderStatus(long orderId, String newStatus) {
        ApiClient.getService(requireContext())
                .updateRestaurantOrderStatus(orderId, new UpdateOrderStatusRequest(newStatus))
                .enqueue(new Callback<OrderDto>() {
                    @Override
                    public void onResponse(Call<OrderDto> call, Response<OrderDto> response) {
                        if (!isAdded()) return;
                        if (response.isSuccessful()) {
                            Toast.makeText(requireContext(), "Đã cập nhật trạng thái đơn #" + orderId, Toast.LENGTH_SHORT).show();
                            loadOrders();
                        } else {
                            Toast.makeText(requireContext(),
                                    ApiErrorUtils.extractMessage(response, "Không thể cập nhật trạng thái"),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<OrderDto> call, Throwable t) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), "Lỗi kết nối máy chủ", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}

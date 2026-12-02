package com.fooddelivery.app.ui.driver;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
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

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DriverActiveOrdersFragment extends Fragment implements WebSocketManager.RealtimeListener {

    private DriverOrderAdapter adapter;
    private TextView tvEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_driver_orders, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvTitle = view.findViewById(R.id.tvDriverSectionTitle);
        tvTitle.setText("Đơn đang giao");

        tvEmpty = view.findViewById(R.id.tvDriverEmpty);
        tvEmpty.setText("Bạn chưa có đơn đang thực hiện");

        Button btnRefresh = view.findViewById(R.id.btnDriverRefresh);
        RecyclerView rvOrders = view.findViewById(R.id.rvDriverOrders);

        adapter = new DriverOrderAdapter(DriverOrderAdapter.MODE_ACTIVE, new DriverOrderAdapter.OnDriverOrderListener() {
            @Override
            public void onItemClick(OrderDto order) {
                Intent intent = new Intent(requireContext(), DriverOrderDetailActivity.class);
                intent.putExtra("orderId", order.getId());
                startActivity(intent);
            }

            @Override
            public void onActionClick(OrderDto order) {
                String nextStatus = DriverOrderAdapter.getNextDriverStatus(order.getStatus());
                if (nextStatus != null) {
                    updateOrderStatus(order.getId(), nextStatus);
                }
            }
        });

        rvOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvOrders.setAdapter(adapter);

        btnRefresh.setOnClickListener(v -> loadActiveOrders());
    }

    @Override
    public void onStart() {
        super.onStart();
        WebSocketManager.getInstance().addListener(requireContext(), this);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadActiveOrders();
    }

    @Override
    public void onStop() {
        super.onStop();
        WebSocketManager.getInstance().removeListener(this);
    }

    @Override
    public void onOrderEvent(OrderEventDto event) {
        if (!isAdded()) return;
        loadActiveOrders();
    }

    private void loadActiveOrders() {
        ApiClient.getService(requireContext()).getDriverHistory().enqueue(new Callback<List<OrderDto>>() {
            @Override
            public void onResponse(Call<List<OrderDto>> call, Response<List<OrderDto>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    List<OrderDto> active = new ArrayList<>();
                    for (OrderDto order : response.body()) {
                        String st = order.getStatus();
                        if (!"COMPLETED".equals(st) && !"CANCELLED".equals(st)) {
                            active.add(order);
                        }
                    }
                    adapter.setItems(active);
                    tvEmpty.setVisibility(active.isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    Toast.makeText(requireContext(),
                            ApiErrorUtils.extractMessage(response, "Không tải được đơn đang giao"),
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<OrderDto>> call, Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Lỗi kết nối máy chủ", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateOrderStatus(long orderId, String nextStatus) {
        ApiClient.getService(requireContext())
                .updateDriverOrderStatus(orderId, new UpdateOrderStatusRequest(nextStatus))
                .enqueue(new Callback<OrderDto>() {
                    @Override
                    public void onResponse(Call<OrderDto> call, Response<OrderDto> response) {
                        if (!isAdded()) return;
                        if (response.isSuccessful()) {
                            Toast.makeText(requireContext(), "Đã cập nhật đơn #" + orderId, Toast.LENGTH_SHORT).show();
                            loadActiveOrders();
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

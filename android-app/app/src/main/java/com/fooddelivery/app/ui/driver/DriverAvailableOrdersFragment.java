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
import com.fooddelivery.app.data.realtime.WebSocketManager;
import com.fooddelivery.app.utils.ApiErrorUtils;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DriverAvailableOrdersFragment extends Fragment implements WebSocketManager.RealtimeListener {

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
        tvTitle.setText("Đơn sẵn sàng giao");

        tvEmpty = view.findViewById(R.id.tvDriverEmpty);
        tvEmpty.setText("Hiện chưa có đơn hàng nào sẵn sàng để nhận");

        Button btnRefresh = view.findViewById(R.id.btnDriverRefresh);
        RecyclerView rvOrders = view.findViewById(R.id.rvDriverOrders);

        adapter = new DriverOrderAdapter(DriverOrderAdapter.MODE_AVAILABLE, new DriverOrderAdapter.OnDriverOrderListener() {
            @Override
            public void onItemClick(OrderDto order) {
                Toast.makeText(requireContext(), "Bấm 'Nhận đơn giao' để xem chi tiết & giao đơn #" + order.getId(), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onActionClick(OrderDto order) {
                acceptOrder(order.getId());
            }
        });

        rvOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvOrders.setAdapter(adapter);

        btnRefresh.setOnClickListener(v -> loadAvailableOrders());
    }

    @Override
    public void onStart() {
        super.onStart();
        WebSocketManager.getInstance().addListener(requireContext(), this);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadAvailableOrders();
    }

    @Override
    public void onStop() {
        super.onStop();
        WebSocketManager.getInstance().removeListener(this);
    }

    @Override
    public void onOrderEvent(OrderEventDto event) {
        if (!isAdded()) return;
        if (event != null && "ORDER_AVAILABLE".equals(event.getType()) && event.getMessage() != null) {
            Toast.makeText(requireContext(), event.getMessage(), Toast.LENGTH_SHORT).show();
        }
        loadAvailableOrders();
    }

    private void loadAvailableOrders() {
        ApiClient.getService(requireContext()).getAvailableDriverOrders().enqueue(new Callback<List<OrderDto>>() {
            @Override
            public void onResponse(Call<List<OrderDto>> call, Response<List<OrderDto>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    List<OrderDto> orders = response.body();
                    adapter.setItems(orders);
                    tvEmpty.setVisibility(orders.isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    Toast.makeText(requireContext(),
                            ApiErrorUtils.extractMessage(response, "Không tải được danh sách đơn"),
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

    private void acceptOrder(long orderId) {
        ApiClient.getService(requireContext()).acceptDriverOrder(orderId).enqueue(new Callback<OrderDto>() {
            @Override
            public void onResponse(Call<OrderDto> call, Response<OrderDto> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(requireContext(), "Đã nhận đơn #" + orderId, Toast.LENGTH_SHORT).show();
                    if (getActivity() instanceof DriverMainActivity) {
                        ((DriverMainActivity) getActivity()).switchToActiveTab();
                    }
                    Intent intent = new Intent(requireContext(), DriverOrderDetailActivity.class);
                    intent.putExtra("orderId", orderId);
                    startActivity(intent);
                } else {
                    Toast.makeText(requireContext(),
                            ApiErrorUtils.extractMessage(response, "Không thể nhận đơn"),
                            Toast.LENGTH_SHORT).show();
                    loadAvailableOrders();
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

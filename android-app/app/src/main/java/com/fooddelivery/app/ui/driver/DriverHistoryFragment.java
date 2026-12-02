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
import com.fooddelivery.app.utils.ApiErrorUtils;
import com.fooddelivery.app.utils.CurrencyUtils;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DriverHistoryFragment extends Fragment {

    private DriverOrderAdapter adapter;
    private TextView tvEmpty, tvSummary;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_driver_orders, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvTitle = view.findViewById(R.id.tvDriverSectionTitle);
        tvTitle.setText("Lịch sử giao hàng");

        tvSummary = view.findViewById(R.id.tvDriverSummary);
        tvSummary.setVisibility(View.VISIBLE);

        tvEmpty = view.findViewById(R.id.tvDriverEmpty);
        tvEmpty.setText("Chưa có chuyến giao hàng nào hoàn tất");

        Button btnRefresh = view.findViewById(R.id.btnDriverRefresh);
        RecyclerView rvOrders = view.findViewById(R.id.rvDriverOrders);

        adapter = new DriverOrderAdapter(DriverOrderAdapter.MODE_HISTORY, new DriverOrderAdapter.OnDriverOrderListener() {
            @Override
            public void onItemClick(OrderDto order) {
                Intent intent = new Intent(requireContext(), DriverOrderDetailActivity.class);
                intent.putExtra("orderId", order.getId());
                startActivity(intent);
            }

            @Override
            public void onActionClick(OrderDto order) {
            }
        });

        rvOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvOrders.setAdapter(adapter);

        btnRefresh.setOnClickListener(v -> loadHistory());
    }

    @Override
    public void onResume() {
        super.onResume();
        loadHistory();
    }

    private void loadHistory() {
        ApiClient.getService(requireContext()).getDriverHistory().enqueue(new Callback<List<OrderDto>>() {
            @Override
            public void onResponse(Call<List<OrderDto>> call, Response<List<OrderDto>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    List<OrderDto> history = new ArrayList<>();
                    int completedCount = 0;
                    double totalEarnings = 0;
                    for (OrderDto order : response.body()) {
                        String st = order.getStatus();
                        if ("COMPLETED".equals(st) || "CANCELLED".equals(st)) {
                            history.add(order);
                            if ("COMPLETED".equals(st)) {
                                completedCount++;
                                totalEarnings += order.getDeliveryFee();
                            }
                        }
                    }
                    tvSummary.setText("Hoàn tất: " + completedCount + " đơn • Thu nhập phí ship: "
                            + CurrencyUtils.formatVnd(totalEarnings));
                    adapter.setItems(history);
                    tvEmpty.setVisibility(history.isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    Toast.makeText(requireContext(),
                            ApiErrorUtils.extractMessage(response, "Không tải được lịch sử"),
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
}

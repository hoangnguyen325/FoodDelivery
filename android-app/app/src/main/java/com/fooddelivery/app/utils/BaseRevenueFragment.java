package com.fooddelivery.app.utils;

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
import com.fooddelivery.app.data.model.OrderDto;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Shared base fragment displaying revenue summary and completed orders list with period filtering.
 */
public abstract class BaseRevenueFragment extends Fragment {

    private static final int PERIOD_ALL = 0;
    private static final int PERIOD_TODAY = 1;
    private static final int PERIOD_MONTH = 2;

    private TextView tvTotalAmount, tvCompletedCount, tvInProgressCount, tvCancelledCount;
    private TextView tvPaymentBreakdown, tvSecondaryStat, tvEmpty;
    private RevenueOrderAdapter adapter;

    private final List<OrderDto> allOrders = new ArrayList<>();
    private int currentPeriod = PERIOD_ALL;

    protected abstract boolean isDriverMode();

    protected abstract String getScreenTitle();

    protected abstract String getPrimaryLabel();

    protected abstract Call<List<OrderDto>> createOrdersCall();

    protected void onOrderClicked(OrderDto order) {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_revenue, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvTitle = view.findViewById(R.id.tvRevenueTitle);
        TextView tvPrimaryLabel = view.findViewById(R.id.tvRevenuePrimaryLabel);
        tvTotalAmount = view.findViewById(R.id.tvRevenueTotalAmount);
        tvCompletedCount = view.findViewById(R.id.tvRevenueCompletedCount);
        tvInProgressCount = view.findViewById(R.id.tvRevenueInProgressCount);
        tvCancelledCount = view.findViewById(R.id.tvRevenueCancelledCount);
        tvPaymentBreakdown = view.findViewById(R.id.tvRevenuePaymentBreakdown);
        tvSecondaryStat = view.findViewById(R.id.tvRevenueSecondaryStat);
        tvEmpty = view.findViewById(R.id.tvEmptyRevenue);
        Button btnRefresh = view.findViewById(R.id.btnRefreshRevenue);
        ChipGroup chipGroupPeriod = view.findViewById(R.id.chipGroupRevenuePeriod);
        RecyclerView rvOrders = view.findViewById(R.id.rvRevenueOrders);

        tvTitle.setText(getScreenTitle());
        tvPrimaryLabel.setText(getPrimaryLabel());

        adapter = new RevenueOrderAdapter(isDriverMode(), this::onOrderClicked);
        rvOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvOrders.setAdapter(adapter);

        btnRefresh.setOnClickListener(v -> loadOrders());

        chipGroupPeriod.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipPeriodToday) {
                currentPeriod = PERIOD_TODAY;
            } else if (id == R.id.chipPeriodMonth) {
                currentPeriod = PERIOD_MONTH;
            } else {
                currentPeriod = PERIOD_ALL;
            }
            renderStatistics();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadOrders();
    }

    protected void loadOrders() {
        createOrdersCall().enqueue(new Callback<List<OrderDto>>() {
            @Override
            public void onResponse(Call<List<OrderDto>> call, Response<List<OrderDto>> response) {
                if (!isAdded()) return;
                if (ApiErrorUtils.handleSessionExpiredIfNeeded(requireContext(), response)) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    allOrders.clear();
                    allOrders.addAll(response.body());
                    renderStatistics();
                } else {
                    Toast.makeText(requireContext(),
                            ApiErrorUtils.extractMessage(response, "Không tải được dữ liệu doanh thu"),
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

    private boolean matchesPeriod(OrderDto order) {
        if (currentPeriod == PERIOD_ALL) {
            return true;
        }
        String createdAt = order.getCreatedAt();
        if (currentPeriod == PERIOD_TODAY) {
            return DateTimeUtils.isToday(createdAt);
        }
        return DateTimeUtils.isThisMonth(createdAt);
    }

    private void renderStatistics() {
        List<OrderDto> completedList = new ArrayList<>();
        int completedCount = 0;
        int inProgressCount = 0;
        int cancelledCount = 0;

        double totalPrimary = 0;
        double cashPrimary = 0;
        double onlinePrimary = 0;
        double totalGrossOrCod = 0;

        for (OrderDto order : allOrders) {
            if (!matchesPeriod(order)) {
                continue;
            }
            String st = order.getStatus();
            if ("COMPLETED".equals(st)) {
                completedCount++;
                completedList.add(order);

                double earning = isDriverMode() ? order.getDeliveryFee() : order.getFoodTotal();
                totalPrimary += earning;

                if ("MOCK_ONLINE".equals(order.getPaymentMethod())) {
                    onlinePrimary += earning;
                } else {
                    cashPrimary += earning;
                    totalGrossOrCod += order.getTotalAmount();
                }
                if (!isDriverMode() && "MOCK_ONLINE".equals(order.getPaymentMethod())) {
                    totalGrossOrCod += order.getTotalAmount();
                }
            } else if ("CANCELLED".equals(st)) {
                cancelledCount++;
            } else {
                inProgressCount++;
            }
        }

        tvTotalAmount.setText(CurrencyUtils.formatVnd(totalPrimary));
        tvCompletedCount.setText("Hoàn tất: " + completedCount);
        tvInProgressCount.setText("Đang xử lý: " + inProgressCount);
        tvCancelledCount.setText("Đã hủy: " + cancelledCount);

        tvPaymentBreakdown.setText("Tiền mặt: " + CurrencyUtils.formatVnd(cashPrimary)
                + "  •  Online: " + CurrencyUtils.formatVnd(onlinePrimary));

        double avg = completedCount > 0 ? totalPrimary / completedCount : 0;
        if (isDriverMode()) {
            tvSecondaryStat.setText("Trung bình/chuyến: " + CurrencyUtils.formatVnd(avg)
                    + "  •  Tổng thu hộ COD: " + CurrencyUtils.formatVnd(totalGrossOrCod));
        } else {
            tvSecondaryStat.setText("Trung bình/đơn: " + CurrencyUtils.formatVnd(avg)
                    + "  •  Tổng giá trị đơn (gồm ship): " + CurrencyUtils.formatVnd(totalGrossOrCod));
        }

        adapter.setItems(completedList);
        tvEmpty.setVisibility(completedList.isEmpty() ? View.VISIBLE : View.GONE);
    }
}

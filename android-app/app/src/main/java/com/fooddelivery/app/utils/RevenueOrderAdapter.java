package com.fooddelivery.app.utils;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.model.OrderDto;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared RecyclerView adapter for completed orders in both Restaurant and Driver revenue screens.
 */
public class RevenueOrderAdapter extends RecyclerView.Adapter<RevenueOrderAdapter.ViewHolder> {

    public interface OnOrderClickListener {
        void onOrderClick(OrderDto order);
    }

    private final List<OrderDto> items = new ArrayList<>();
    private final boolean isDriverMode;
    private final OnOrderClickListener listener;

    public RevenueOrderAdapter(boolean isDriverMode, @Nullable OnOrderClickListener listener) {
        this.isDriverMode = isDriverMode;
        this.listener = listener;
    }

    public void setItems(List<OrderDto> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_revenue_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OrderDto order = items.get(position);
        String payment = OrderStatusUtils.formatPaymentMethod(order.getPaymentMethod());

        if (isDriverMode) {
            holder.tvTitle.setText("Đơn #" + order.getId() + " • " + order.getRestaurantName());
            holder.tvSubtitle.setText("Giao tới: " + order.getDeliveryAddress() + " (" + payment + ")");
            holder.tvAmount.setText("+" + CurrencyUtils.formatVnd(order.getDeliveryFee()));
        } else {
            String customer = order.getCustomerName() != null ? order.getCustomerName() : "Khách hàng";
            holder.tvTitle.setText("Đơn #" + order.getId() + " • " + customer);
            holder.tvSubtitle.setText(OrderStatusUtils.formatItemsSummary(order).replace("\n", ", ")
                    + " (" + payment + ")");
            holder.tvAmount.setText("+" + CurrencyUtils.formatVnd(order.getFoodTotal()));
        }

        holder.tvTime.setText(DateTimeUtils.formatDisplay(order.getCreatedAt()));

        if (listener != null) {
            holder.itemView.setOnClickListener(v -> listener.onOrderClick(order));
        } else {
            holder.itemView.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle, tvSubtitle, tvTime, tvAmount;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvRevOrderTitle);
            tvSubtitle = itemView.findViewById(R.id.tvRevOrderSubtitle);
            tvTime = itemView.findViewById(R.id.tvRevOrderTime);
            tvAmount = itemView.findViewById(R.id.tvRevOrderAmount);
        }
    }
}

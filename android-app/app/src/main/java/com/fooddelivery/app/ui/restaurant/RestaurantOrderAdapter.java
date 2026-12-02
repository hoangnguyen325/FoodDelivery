package com.fooddelivery.app.ui.restaurant;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.model.OrderDto;
import com.fooddelivery.app.utils.CurrencyUtils;
import com.fooddelivery.app.utils.OrderStatusUtils;

import java.util.ArrayList;
import java.util.List;

public class RestaurantOrderAdapter extends RecyclerView.Adapter<RestaurantOrderAdapter.ViewHolder> {

    public interface OnOrderActionListener {
        void onUpdateStatus(OrderDto order, String newStatus);
    }

    private final List<OrderDto> items = new ArrayList<>();
    private final OnOrderActionListener listener;

    public RestaurantOrderAdapter(OnOrderActionListener listener) {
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
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_restaurant_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OrderDto order = items.get(position);
        String status = order.getStatus();

        holder.tvTitle.setText("Đơn #" + order.getId());
        holder.tvStatus.setText(OrderStatusUtils.formatStatus(status));
        holder.tvStatus.setTextColor(OrderStatusUtils.getStatusColor(holder.itemView.getContext(), status));

        String customerLine = "Khách: " + (order.getCustomerName() != null ? order.getCustomerName() : "N/A");
        if (order.getCustomerPhone() != null && !order.getCustomerPhone().isEmpty()) {
            customerLine += " (" + order.getCustomerPhone() + ")";
        }
        holder.tvCustomer.setText(customerLine);
        holder.tvAddress.setText("Giao tới: " + order.getDeliveryAddress());
        holder.tvItems.setText(OrderStatusUtils.formatItemsSummary(order));
        holder.tvMoney.setText("Tiền món: " + CurrencyUtils.formatVnd(order.getFoodTotal())
                + " • Tổng thu: " + CurrencyUtils.formatVnd(order.getTotalAmount())
                + " (" + OrderStatusUtils.formatPaymentMethod(order.getPaymentMethod()) + ")");

        if ("PENDING".equals(status)) {
            holder.layoutActions.setVisibility(View.VISIBLE);
            holder.btnReject.setVisibility(View.VISIBLE);
            holder.btnReject.setText("Từ chối");
            holder.btnConfirm.setVisibility(View.VISIBLE);
            holder.btnReady.setVisibility(View.GONE);
        } else if ("CONFIRMED".equals(status)) {
            holder.layoutActions.setVisibility(View.VISIBLE);
            holder.btnReject.setVisibility(View.VISIBLE);
            holder.btnReject.setText("Hủy đơn");
            holder.btnConfirm.setVisibility(View.GONE);
            holder.btnReady.setVisibility(View.VISIBLE);
        } else {
            holder.layoutActions.setVisibility(View.GONE);
        }

        holder.btnConfirm.setOnClickListener(v -> listener.onUpdateStatus(order, "CONFIRMED"));
        holder.btnReady.setOnClickListener(v -> listener.onUpdateStatus(order, "READY_FOR_PICKUP"));
        holder.btnReject.setOnClickListener(v -> listener.onUpdateStatus(order, "CANCELLED"));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle, tvStatus, tvCustomer, tvAddress, tvItems, tvMoney;
        final LinearLayout layoutActions;
        final Button btnReject, btnConfirm, btnReady;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvRestOrderTitle);
            tvStatus = itemView.findViewById(R.id.tvRestOrderStatus);
            tvCustomer = itemView.findViewById(R.id.tvRestOrderCustomer);
            tvAddress = itemView.findViewById(R.id.tvRestOrderAddress);
            tvItems = itemView.findViewById(R.id.tvRestOrderItems);
            tvMoney = itemView.findViewById(R.id.tvRestOrderMoney);
            layoutActions = itemView.findViewById(R.id.layoutRestOrderActions);
            btnReject = itemView.findViewById(R.id.btnRestReject);
            btnConfirm = itemView.findViewById(R.id.btnRestConfirm);
            btnReady = itemView.findViewById(R.id.btnRestReady);
        }
    }
}

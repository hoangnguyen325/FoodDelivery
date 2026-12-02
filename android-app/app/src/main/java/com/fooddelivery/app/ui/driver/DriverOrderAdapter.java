package com.fooddelivery.app.ui.driver;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.model.OrderDto;
import com.fooddelivery.app.utils.CurrencyUtils;
import com.fooddelivery.app.utils.DemoImageUtils;
import com.fooddelivery.app.utils.OrderStatusUtils;

import java.util.ArrayList;
import java.util.List;

public class DriverOrderAdapter extends RecyclerView.Adapter<DriverOrderAdapter.ViewHolder> {

    public static final int MODE_AVAILABLE = 1;
    public static final int MODE_ACTIVE = 2;
    public static final int MODE_HISTORY = 3;

    public interface OnDriverOrderListener {
        void onItemClick(OrderDto order);

        void onActionClick(OrderDto order);
    }

    private final List<OrderDto> items = new ArrayList<>();
    private final int mode;
    private final OnDriverOrderListener listener;

    public DriverOrderAdapter(int mode, OnDriverOrderListener listener) {
        this.mode = mode;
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
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_driver_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OrderDto order = items.get(position);
        String status = order.getStatus();

        holder.imgThumb.setImageResource(DemoImageUtils.getRestaurantImage(order.getRestaurantName()));
        holder.tvTitle.setText("#" + order.getId() + " - " + order.getRestaurantName());
        holder.tvStatus.setText(OrderStatusUtils.formatStatus(status));
        holder.tvStatus.setTextColor(OrderStatusUtils.getStatusColor(holder.itemView.getContext(), status));

        holder.tvPickup.setText("Lấy tại: " + order.getRestaurantAddress());
        String customerInfo = order.getCustomerName() != null ? order.getCustomerName() : "Khách hàng";
        if (order.getCustomerPhone() != null && !order.getCustomerPhone().isEmpty()) {
            customerInfo += " (" + order.getCustomerPhone() + ")";
        }
        holder.tvDropoff.setText("Giao tới: " + order.getDeliveryAddress() + "\nKhách: " + customerInfo);
        holder.tvFee.setText("Phí ship: " + CurrencyUtils.formatVnd(order.getDeliveryFee())
                + " • Thu khách: " + CurrencyUtils.formatVnd(order.getTotalAmount())
                + " (" + ("MOCK_ONLINE".equals(order.getPaymentMethod()) ? "Đã TT" : "COD") + ")");

        if (mode == MODE_AVAILABLE) {
            holder.btnAction.setVisibility(View.VISIBLE);
            holder.btnAction.setText("Nhận đơn giao");
        } else if (mode == MODE_ACTIVE) {
            String nextLabel = getNextDriverActionLabel(status);
            if (nextLabel != null) {
                holder.btnAction.setVisibility(View.VISIBLE);
                holder.btnAction.setText(nextLabel);
            } else {
                holder.btnAction.setVisibility(View.GONE);
            }
        } else {
            holder.btnAction.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> listener.onItemClick(order));
        holder.btnAction.setOnClickListener(v -> listener.onActionClick(order));
    }

    public static String getNextDriverActionLabel(String status) {
        if ("READY_FOR_PICKUP".equals(status)) {
            return "Xác nhận đã lấy hàng";
        }
        if ("PICKED_UP".equals(status)) {
            return "Bắt đầu giao hàng";
        }
        if ("DELIVERING".equals(status)) {
            return "Hoàn tất giao hàng";
        }
        return null;
    }

    public static String getNextDriverStatus(String status) {
        if ("READY_FOR_PICKUP".equals(status)) {
            return "PICKED_UP";
        }
        if ("PICKED_UP".equals(status)) {
            return "DELIVERING";
        }
        if ("DELIVERING".equals(status)) {
            return "COMPLETED";
        }
        return null;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView imgThumb;
        final TextView tvTitle, tvStatus, tvPickup, tvDropoff, tvFee;
        final Button btnAction;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgThumb = itemView.findViewById(R.id.imgDriverOrderThumb);
            tvTitle = itemView.findViewById(R.id.tvDriverOrderTitle);
            tvStatus = itemView.findViewById(R.id.tvDriverOrderStatus);
            tvPickup = itemView.findViewById(R.id.tvDriverOrderPickup);
            tvDropoff = itemView.findViewById(R.id.tvDriverOrderDropoff);
            tvFee = itemView.findViewById(R.id.tvDriverOrderFee);
            btnAction = itemView.findViewById(R.id.btnDriverOrderAction);
        }
    }
}

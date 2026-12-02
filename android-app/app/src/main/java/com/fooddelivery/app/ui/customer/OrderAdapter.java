package com.fooddelivery.app.ui.customer;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.model.OrderDto;
import com.fooddelivery.app.utils.CurrencyUtils;
import com.fooddelivery.app.utils.DemoImageUtils;

import java.util.ArrayList;
import java.util.List;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.ViewHolder> {

    public interface OnOrderClickListener {
        void onOrderClick(OrderDto order);
    }

    private final List<OrderDto> items = new ArrayList<>();
    private final OnOrderClickListener listener;

    public OrderAdapter(OnOrderClickListener listener) {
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
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OrderDto order = items.get(position);
        holder.imgThumb.setImageResource(DemoImageUtils.getRestaurantImage(order.getRestaurantName()));
        holder.tvTitle.setText("#" + order.getId() + " - " + order.getRestaurantName());
        holder.tvStatus.setText(order.getStatus());
        holder.tvAddress.setText("Giao tới: " + order.getDeliveryAddress());
        holder.tvTotal.setText("Tổng: " + CurrencyUtils.formatVnd(order.getTotalAmount()));
        holder.itemView.setOnClickListener(v -> listener.onOrderClick(order));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView imgThumb;
        final TextView tvTitle, tvStatus, tvAddress, tvTotal;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgThumb = itemView.findViewById(R.id.imgOrderThumb);
            tvTitle = itemView.findViewById(R.id.tvOrderTitle);
            tvStatus = itemView.findViewById(R.id.tvOrderStatus);
            tvAddress = itemView.findViewById(R.id.tvOrderAddress);
            tvTotal = itemView.findViewById(R.id.tvOrderTotal);
        }
    }
}

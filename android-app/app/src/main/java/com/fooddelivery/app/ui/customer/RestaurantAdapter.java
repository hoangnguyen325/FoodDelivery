package com.fooddelivery.app.ui.customer;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.model.RestaurantDto;
import com.fooddelivery.app.utils.DemoImageUtils;
import com.fooddelivery.app.utils.ImageLoaderHelper;

import java.util.ArrayList;
import java.util.List;

public class RestaurantAdapter extends RecyclerView.Adapter<RestaurantAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(RestaurantDto restaurant);
    }

    private final List<RestaurantDto> items = new ArrayList<>();
    private final OnItemClickListener listener;

    public RestaurantAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<RestaurantDto> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_restaurant, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RestaurantDto item = items.get(position);
        ImageLoaderHelper.loadInto(
                holder.imgThumb,
                item.getImageUrl(),
                DemoImageUtils.getRestaurantImage(item.getName()),
                480
        );
        holder.tvName.setText(item.getName());
        holder.tvAddress.setText(item.getAddress());
        holder.tvStatus.setText(item.isOpen() ? "Đang mở cửa" : "Đang đóng cửa");
        holder.tvStatus.setTextColor(ContextCompat.getColor(
                holder.itemView.getContext(),
                item.isOpen() ? R.color.success : R.color.error
        ));
        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView imgThumb;
        final TextView tvName, tvAddress, tvStatus;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgThumb = itemView.findViewById(R.id.imgRestaurantThumb);
            tvName = itemView.findViewById(R.id.tvRestaurantName);
            tvAddress = itemView.findViewById(R.id.tvRestaurantAddress);
            tvStatus = itemView.findViewById(R.id.tvRestaurantStatus);
        }
    }
}

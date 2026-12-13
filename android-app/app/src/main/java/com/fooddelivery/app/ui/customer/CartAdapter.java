package com.fooddelivery.app.ui.customer;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.local.CartManager;
import com.fooddelivery.app.utils.CurrencyUtils;
import com.fooddelivery.app.utils.DemoImageUtils;
import com.fooddelivery.app.utils.ImageLoaderHelper;

import java.util.ArrayList;
import java.util.List;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.ViewHolder> {

    public interface OnQuantityChangeListener {
        void onQuantityChanged(long menuItemId, int delta);
    }

    private final List<CartManager.CartItem> items = new ArrayList<>();
    private final OnQuantityChangeListener listener;

    public CartAdapter(OnQuantityChangeListener listener) {
        this.listener = listener;
    }

    public void setItems(List<CartManager.CartItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CartManager.CartItem item = items.get(position);
        boolean isFirstOfRestaurant = position == 0
                || items.get(position - 1).getRestaurantId() != item.getRestaurantId();

        if (isFirstOfRestaurant) {
            holder.tvRestaurantHeader.setVisibility(View.VISIBLE);
            holder.tvRestaurantHeader.setText("Quán: " + item.getRestaurantName());
        } else {
            holder.tvRestaurantHeader.setVisibility(View.GONE);
        }

        ImageLoaderHelper.loadInto(
                holder.imgThumb,
                item.getMenuItem().getImageUrl(),
                DemoImageUtils.getMenuItemImage(item.getMenuItem().getName()),
                360
        );
        holder.tvName.setText(item.getMenuItem().getName());
        holder.tvRestaurant.setText(item.getRestaurantName());
        holder.tvPrice.setText(CurrencyUtils.formatVnd(item.getSubtotal()));
        holder.tvQty.setText(String.valueOf(item.getQuantity()));
        holder.btnMinus.setOnClickListener(v -> listener.onQuantityChanged(item.getMenuItem().getId(), -1));
        holder.btnPlus.setOnClickListener(v -> listener.onQuantityChanged(item.getMenuItem().getId(), 1));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView imgThumb;
        final TextView tvRestaurantHeader, tvName, tvRestaurant, tvPrice, tvQty;
        final Button btnMinus, btnPlus;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRestaurantHeader = itemView.findViewById(R.id.tvCartRestaurantHeader);
            imgThumb = itemView.findViewById(R.id.imgCartThumb);
            tvName = itemView.findViewById(R.id.tvCartItemName);
            tvRestaurant = itemView.findViewById(R.id.tvCartItemRestaurant);
            tvPrice = itemView.findViewById(R.id.tvCartItemPrice);
            tvQty = itemView.findViewById(R.id.tvQty);
            btnMinus = itemView.findViewById(R.id.btnMinus);
            btnPlus = itemView.findViewById(R.id.btnPlus);
        }
    }
}

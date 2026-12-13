package com.fooddelivery.app.ui.restaurant;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.model.MenuItemDto;
import com.fooddelivery.app.utils.CurrencyUtils;
import com.fooddelivery.app.utils.DemoImageUtils;
import com.fooddelivery.app.utils.ImageLoaderHelper;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.ArrayList;
import java.util.List;

public class RestaurantMenuAdapter extends RecyclerView.Adapter<RestaurantMenuAdapter.ViewHolder> {

    public interface OnMenuItemActionListener {
        void onToggleAvailable(MenuItemDto item, boolean isAvailable);

        void onEdit(MenuItemDto item);

        void onDisable(MenuItemDto item);
    }

    private final List<MenuItemDto> items = new ArrayList<>();
    private final OnMenuItemActionListener listener;

    public RestaurantMenuAdapter(OnMenuItemActionListener listener) {
        this.listener = listener;
    }

    public void setItems(List<MenuItemDto> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_restaurant_menu, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MenuItemDto item = items.get(position);
        ImageLoaderHelper.loadInto(
                holder.imgThumb,
                item.getImageUrl(),
                DemoImageUtils.getMenuItemImage(item.getName()),
                360
        );
        holder.tvName.setText(item.getName());
        holder.tvDesc.setText(item.getDescription() != null && !item.getDescription().isEmpty()
                ? item.getDescription()
                : "Chưa có mô tả");
        holder.tvPrice.setText(CurrencyUtils.formatVnd(item.getPrice()));

        holder.switchAvailable.setOnCheckedChangeListener(null);
        holder.switchAvailable.setChecked(item.isAvailable());
        holder.switchAvailable.setText(item.isAvailable() ? "Còn bán" : "Hết món");
        holder.switchAvailable.setOnCheckedChangeListener((buttonView, isChecked) ->
                listener.onToggleAvailable(item, isChecked));

        holder.btnEdit.setOnClickListener(v -> listener.onEdit(item));
        holder.btnDisable.setVisibility(item.isAvailable() ? View.VISIBLE : View.GONE);
        holder.btnDisable.setOnClickListener(v -> listener.onDisable(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView imgThumb;
        final TextView tvName, tvDesc, tvPrice;
        final SwitchMaterial switchAvailable;
        final Button btnEdit, btnDisable;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgThumb = itemView.findViewById(R.id.imgRestMenuThumb);
            tvName = itemView.findViewById(R.id.tvRestMenuName);
            tvDesc = itemView.findViewById(R.id.tvRestMenuDesc);
            tvPrice = itemView.findViewById(R.id.tvRestMenuPrice);
            switchAvailable = itemView.findViewById(R.id.switchMenuAvailable);
            btnEdit = itemView.findViewById(R.id.btnEditMenuItem);
            btnDisable = itemView.findViewById(R.id.btnDisableMenuItem);
        }
    }
}

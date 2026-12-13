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
import com.fooddelivery.app.data.model.MenuItemDto;
import com.fooddelivery.app.utils.CurrencyUtils;
import com.fooddelivery.app.utils.DemoImageUtils;
import com.fooddelivery.app.utils.ImageLoaderHelper;

import java.util.ArrayList;
import java.util.List;

public class MenuAdapter extends RecyclerView.Adapter<MenuAdapter.ViewHolder> {

    public interface OnAddClickListener {
        void onAddClick(MenuItemDto item);
    }

    private final List<MenuItemDto> items = new ArrayList<>();
    private final OnAddClickListener listener;

    public MenuAdapter(OnAddClickListener listener) {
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
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_menu, parent, false);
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
        holder.tvDesc.setText(item.getDescription() != null ? item.getDescription() : "");
        holder.tvPrice.setText(CurrencyUtils.formatVnd(item.getPrice()));
        holder.btnAdd.setOnClickListener(v -> listener.onAddClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView imgThumb;
        final TextView tvName, tvDesc, tvPrice;
        final Button btnAdd;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgThumb = itemView.findViewById(R.id.imgMenuThumb);
            tvName = itemView.findViewById(R.id.tvMenuName);
            tvDesc = itemView.findViewById(R.id.tvMenuDesc);
            tvPrice = itemView.findViewById(R.id.tvMenuPrice);
            btnAdd = itemView.findViewById(R.id.btnAdd);
        }
    }
}

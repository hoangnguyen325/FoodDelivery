package com.fooddelivery.app.ui.common;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.model.NotificationDto;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClick(NotificationDto notification);
    }

    private final List<NotificationDto> items = new ArrayList<>();
    private final OnNotificationClickListener listener;

    public NotificationAdapter(OnNotificationClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<NotificationDto> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        NotificationDto item = items.get(position);
        holder.tvTitle.setText(item.getTitle());
        holder.tvMessage.setText(item.getMessage());
        holder.tvTime.setText(formatTimestamp(item.getCreatedAt()));

        boolean unread = !item.isRead();
        holder.viewUnreadDot.setVisibility(unread ? View.VISIBLE : View.INVISIBLE);
        holder.layoutContent.setBackgroundColor(unread ? Color.parseColor("#FFF8F5") : Color.WHITE);

        holder.itemView.setOnClickListener(v -> listener.onNotificationClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String formatTimestamp(String iso) {
        if (iso == null || iso.isEmpty()) {
            return "";
        }
        try {
            String normalized = iso.replaceAll("\\.\\d+Z$", "Z");
            SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            parser.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date date = parser.parse(normalized);
            if (date != null) {
                SimpleDateFormat out = new SimpleDateFormat("HH:mm • dd/MM/yyyy", Locale.getDefault());
                return out.format(date);
            }
        } catch (Exception ignored) {
        }
        return iso;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final LinearLayout layoutContent;
        final View viewUnreadDot;
        final TextView tvTitle, tvMessage, tvTime;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutContent = itemView.findViewById(R.id.layoutNotificationContent);
            viewUnreadDot = itemView.findViewById(R.id.viewUnreadDot);
            tvTitle = itemView.findViewById(R.id.tvNotifTitle);
            tvMessage = itemView.findViewById(R.id.tvNotifMessage);
            tvTime = itemView.findViewById(R.id.tvNotifTime);
        }
    }
}

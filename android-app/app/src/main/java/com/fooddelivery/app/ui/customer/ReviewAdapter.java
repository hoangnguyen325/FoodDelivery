package com.fooddelivery.app.ui.customer;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.model.ReviewDto;
import com.fooddelivery.app.utils.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;

public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.ViewHolder> {

    private final List<ReviewDto> items = new ArrayList<>();

    public void setItems(List<ReviewDto> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_review, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ReviewDto review = items.get(position);
        String name = review.getCustomerName() != null && !review.getCustomerName().isEmpty()
                ? review.getCustomerName()
                : "Khách hàng";
        holder.tvCustomer.setText(name);
        holder.tvDate.setText(DateTimeUtils.formatDisplay(review.getCreatedAt()));
        holder.ratingBar.setRating(review.getRating());

        String comment = review.getComment();
        if (comment != null && !comment.trim().isEmpty()) {
            holder.tvComment.setVisibility(View.VISIBLE);
            holder.tvComment.setText(comment.trim());
        } else {
            holder.tvComment.setVisibility(View.VISIBLE);
            holder.tvComment.setText("Khách hàng đã đánh giá " + review.getRating() + " sao.");
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvCustomer, tvDate, tvComment;
        final RatingBar ratingBar;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCustomer = itemView.findViewById(R.id.tvReviewCustomer);
            tvDate = itemView.findViewById(R.id.tvReviewDate);
            tvComment = itemView.findViewById(R.id.tvReviewComment);
            ratingBar = itemView.findViewById(R.id.rbReviewItem);
        }
    }
}

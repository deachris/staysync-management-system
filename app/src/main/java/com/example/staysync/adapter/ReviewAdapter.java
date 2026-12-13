package com.example.staysync.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.model.Review;
import com.example.staysync.network.ReviewListResponse;

import java.util.ArrayList;
import java.util.List;

public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.VH> {

    private final List<ReviewListResponse.ReviewData> items = new ArrayList<>();

    public void setItems(List<ReviewListResponse.ReviewData> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_review, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        ReviewListResponse.ReviewData item = items.get(position);

        holder.tvName.setText(
                item.guest_name != null && !item.guest_name.trim().isEmpty()
                        ? item.guest_name
                        : "Tamu"
        );

        holder.tvStars.setText(Review.ratingStars(item.rating));
        holder.tvComment.setText(item.comment != null ? item.comment : "");

        if (item.photo_url != null && !item.photo_url.trim().isEmpty()) {
            holder.imgPhoto.setVisibility(View.VISIBLE);
            Glide.with(holder.itemView.getContext())
                    .load(item.photo_url)
                    .placeholder(R.drawable.ic_logo)
                    .error(R.drawable.ic_logo)
                    .into(holder.imgPhoto);
        } else {
            Glide.with(holder.itemView.getContext()).clear(holder.imgPhoto);
            holder.imgPhoto.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvStars;
        final TextView tvComment;
        final ImageView imgPhoto;

        VH(View view) {
            super(view);
            tvName = view.findViewById(R.id.tvReviewerName);
            tvStars = view.findViewById(R.id.tvStars);
            tvComment = view.findViewById(R.id.tvComment);
            imgPhoto = view.findViewById(R.id.imgReviewPhoto);
        }
    }
}

package com.example.staysync.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Review;
import com.example.staysync.model.User;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.VH> {

    private final List<Review> items = new ArrayList<>();
    private final AppDatabase db;

    public ReviewAdapter(Context context) {
        this.db = AppDatabase.getInstance(context);
    }

    public void setItems(List<Review> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_review, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Review r = items.get(position);

        User guest = db.userDao().getById(r.guestId);
        h.tvName.setText(guest != null ? guest.name : "Tamu");
        h.tvStars.setText(Review.ratingStars(r.rating));
        h.tvComment.setText(r.comment);

        if (r.photoPath != null && !r.photoPath.isEmpty()) {
            h.imgPhoto.setVisibility(View.VISIBLE);
            Glide.with(h.itemView.getContext()).load(new File(r.photoPath)).into(h.imgPhoto);
        } else {
            h.imgPhoto.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvName, tvStars, tvComment;
        final ImageView imgPhoto;

        VH(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvReviewerName);
            tvStars = v.findViewById(R.id.tvStars);
            tvComment = v.findViewById(R.id.tvComment);
            imgPhoto = v.findViewById(R.id.imgReviewPhoto);
        }
    }
}

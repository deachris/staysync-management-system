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
import com.example.staysync.model.ApiRoomMedia;

import java.util.ArrayList;
import java.util.List;

public class MediaAdapter extends RecyclerView.Adapter<MediaAdapter.VH> {

    public interface Listener {
        void onClick(ApiRoomMedia media);
        void onLongClick(ApiRoomMedia media);
    }

    private List<ApiRoomMedia> items = new ArrayList<>();
    private final Listener listener;

    public MediaAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<ApiRoomMedia> list) {
        this.items = list;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_media, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        ApiRoomMedia m = items.get(position);

        Glide.with(h.itemView.getContext())
                .load(m.url)
                .into(h.img);

        h.tvPlay.setVisibility(
                "VIDEO".equals(m.type) ? View.VISIBLE : View.GONE
        );

        h.tvDate.setText(
                m.createdAt != null ? m.createdAt : ""
        );

        h.itemView.setOnClickListener(v -> listener.onClick(m));

        h.itemView.setOnLongClickListener(v -> {
            listener.onLongClick(m);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView img;
        View tvPlay;
        TextView tvDate;

        VH(@NonNull View v) {
            super(v);
            img = v.findViewById(R.id.imgMedia);
            tvPlay = v.findViewById(R.id.tvPlay);
            tvDate = v.findViewById(R.id.tvMediaDate);
        }
    }
}

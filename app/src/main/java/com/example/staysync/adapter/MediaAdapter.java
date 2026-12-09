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
import com.example.staysync.model.RoomMedia;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MediaAdapter extends RecyclerView.Adapter<MediaAdapter.VH> {

    public interface Listener {
        void onClick(RoomMedia media);
        void onLongClick(RoomMedia media);
    }

    private List<RoomMedia> items = new ArrayList<>();
    private final Listener listener;
    private final SimpleDateFormat fmt =
            new SimpleDateFormat("dd MMM yyyy, HH:mm", new Locale("id", "ID"));

    public MediaAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<RoomMedia> list) {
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
        RoomMedia m = items.get(position);
        // Glide otomatis mengambil frame pertama untuk file video
        Glide.with(h.itemView.getContext()).load(new File(m.path)).into(h.img);
        h.tvPlay.setVisibility("VIDEO".equals(m.type) ? View.VISIBLE : View.GONE);
        h.tvDate.setText(fmt.format(new Date(m.createdAt)));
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
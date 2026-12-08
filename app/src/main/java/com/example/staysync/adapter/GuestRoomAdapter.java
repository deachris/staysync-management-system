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
import com.example.staysync.model.RoomMedia;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.utils.DateUtil;
import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class GuestRoomAdapter extends RecyclerView.Adapter<GuestRoomAdapter.VH> {

    public interface OnBookClick {
        void onBook(RoomUnit room);
    }

    private List<RoomUnit> items = new ArrayList<>();
    private final AppDatabase db;
    private final OnBookClick listener;

    public GuestRoomAdapter(Context context, OnBookClick listener) {
        this.db = AppDatabase.getInstance(context);
        this.listener = listener;
    }

    public void setItems(List<RoomUnit> list) {
        this.items = list;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_guest_room, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        RoomUnit r = items.get(position);
        h.tvName.setText(r.name);
        h.tvInfo.setText(r.capacity + " orang  •  " + DateUtil.rupiah(r.price) + " / malam");
        h.tvStatus.setText(r.status);

        // Thumbnail = foto kamar terbaru (kalau ada)
        String photo = null;
        for (RoomMedia m : db.roomMediaDao().getByRoom(r.id)) {
            if ("PHOTO".equals(m.type)) { photo = m.path; break; }
        }
        if (photo != null) {
            Glide.with(h.itemView.getContext()).load(new File(photo)).into(h.img);
        } else {
            Glide.with(h.itemView.getContext()).clear(h.img);
            h.img.setImageResource(R.drawable.ic_logo);
        }

        boolean available = !"PERBAIKAN".equals(r.status);
        h.btnBook.setEnabled(available);
        h.btnBook.setText(available ? "Pesan" : "Tutup");
        h.btnBook.setOnClickListener(v -> listener.onBook(r));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView img;
        TextView tvName, tvInfo, tvStatus;
        MaterialButton btnBook;

        VH(@NonNull View v) {
            super(v);
            img = v.findViewById(R.id.imgRoom);
            tvName = v.findViewById(R.id.tvRoomName);
            tvInfo = v.findViewById(R.id.tvRoomInfo);
            tvStatus = v.findViewById(R.id.tvRoomStatus);
            btnBook = v.findViewById(R.id.btnBook);
        }
    }
}
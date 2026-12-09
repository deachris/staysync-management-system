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

    public interface Listener {
        void onBook(RoomUnit room);
        void onViewMedia(RoomUnit room);
    }

    private List<RoomUnit> items = new ArrayList<>();
    private final AppDatabase db;
    private final Listener listener;

    public GuestRoomAdapter(Context context, Listener listener) {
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

        List<RoomMedia> mediaList = db.roomMediaDao().getByRoom(r.id);
        int photos = 0;
        int videos = 0;
        String firstPhoto = null;
        String firstVideo = null;
        for (RoomMedia m : mediaList) {
            if ("PHOTO".equals(m.type)) {
                photos++;
                if (firstPhoto == null) firstPhoto = m.path;
            } else if ("VIDEO".equals(m.type)) {
                videos++;
                if (firstVideo == null) firstVideo = m.path;
            }
        }

        if (mediaList.isEmpty()) {
            h.tvMediaCount.setText("Belum ada dokumentasi");
            h.btnViewMedia.setEnabled(false);
            h.btnViewMedia.setAlpha(0.5f);
        } else {
            StringBuilder sb = new StringBuilder();
            if (photos > 0) sb.append(photos).append(" foto");
            if (videos > 0) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(videos).append(" video");
            }
            h.tvMediaCount.setText(sb.toString());
            h.btnViewMedia.setEnabled(true);
            h.btnViewMedia.setAlpha(1.0f);
        }

        String thumb = firstPhoto != null ? firstPhoto : firstVideo;
        if (thumb != null) {
            Glide.with(h.itemView.getContext()).load(new File(thumb)).into(h.img);
        } else {
            Glide.with(h.itemView.getContext()).clear(h.img);
            h.img.setImageResource(R.drawable.ic_logo);
        }

        boolean available = !"PERBAIKAN".equals(r.status);
        h.btnBook.setEnabled(available);
        h.btnBook.setText(available ? "Pesan" : "Tutup");
        h.btnBook.setOnClickListener(v -> listener.onBook(r));
        h.btnViewMedia.setOnClickListener(v -> listener.onViewMedia(r));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView img;
        TextView tvName, tvInfo, tvStatus, tvMediaCount;
        MaterialButton btnBook, btnViewMedia;

        VH(@NonNull View v) {
            super(v);
            img = v.findViewById(R.id.imgRoom);
            tvName = v.findViewById(R.id.tvRoomName);
            tvInfo = v.findViewById(R.id.tvRoomInfo);
            tvStatus = v.findViewById(R.id.tvRoomStatus);
            tvMediaCount = v.findViewById(R.id.tvMediaCount);
            btnBook = v.findViewById(R.id.btnBook);
            btnViewMedia = v.findViewById(R.id.btnViewMedia);
        }
    }
}
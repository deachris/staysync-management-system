package com.example.staysync.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.staysync.R;
import com.example.staysync.model.RoomUnit;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RoomAdapter extends RecyclerView.Adapter<RoomAdapter.VH> {

    public interface OnItemClick {
        void onClick(RoomUnit room);
    }

    private List<RoomUnit> items = new ArrayList<>();
    private final OnItemClick listener;

    public RoomAdapter(OnItemClick listener) {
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
                .inflate(R.layout.item_room, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        RoomUnit r = items.get(position);
        h.tvName.setText(r.name);
        String price = NumberFormat.getInstance(new Locale("id", "ID")).format(r.price);
        h.tvInfo.setText(r.capacity + " orang  •  Rp " + price);
        h.tvStatus.setText(r.status);
        h.itemView.setOnClickListener(v -> listener.onClick(r));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName, tvInfo, tvStatus;

        VH(@NonNull View v) {
            super(v);
            tvName = v.findViewById(R.id.tvRoomName);
            tvInfo = v.findViewById(R.id.tvRoomInfo);
            tvStatus = v.findViewById(R.id.tvRoomStatus);
        }
    }
}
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
import com.example.staysync.network.ApiProperty;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PropertyAdapter extends RecyclerView.Adapter<PropertyAdapter.VH> {

    public interface OnItemClick {
        void onClick(ApiProperty property);
    }

    private List<ApiProperty> items = new ArrayList<>();
    private final OnItemClick listener;

    public PropertyAdapter(OnItemClick listener) {
        this.listener = listener;
    }

    public void setItems(List<ApiProperty> list) {
        this.items = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_property, parent, false);

        return new VH(v);
    }

    @Override
    public void onBindViewHolder(
            @NonNull VH h,
            int position
    ) {
        ApiProperty p = items.get(position);

        h.tvName.setText(p.name);
        h.tvAddress.setText(p.address);
        h.tvType.setText(p.type);

        String price = NumberFormat
                .getInstance(new Locale("id", "ID"))
                .format(p.pricePerNight);

        h.tvPrice.setText("Rp " + price + " / malam");

        // Foto diambil dari URL server, bukan file lokal HP.
        if (p.photoUrl != null && !p.photoUrl.isEmpty()) {

            Glide.with(h.itemView.getContext())
                    .load(p.photoUrl)
                    .placeholder(R.drawable.ic_logo)
                    .error(R.drawable.ic_logo)
                    .into(h.img);

        } else {
            Glide.with(h.itemView.getContext()).clear(h.img);
            h.img.setImageResource(R.drawable.ic_logo);
        }

        h.itemView.setOnClickListener(v -> listener.onClick(p));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {

        ImageView img;
        TextView tvName, tvAddress, tvType, tvPrice;

        VH(@NonNull View v) {
            super(v);

            img = v.findViewById(R.id.imgProperty);
            tvName = v.findViewById(R.id.tvName);
            tvAddress = v.findViewById(R.id.tvAddress);
            tvType = v.findViewById(R.id.tvType);
            tvPrice = v.findViewById(R.id.tvPrice);
        }
    }
}

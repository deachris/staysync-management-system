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
import com.example.staysync.model.Property;
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.LocationHelper;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GuestPropertyAdapter extends RecyclerView.Adapter<GuestPropertyAdapter.VH> {

    public interface Listener {
        void onClick(Property property);
        void onFavoriteClick(Property property);
    }

    private List<Property> items = new ArrayList<>();
    private Set<Integer> favorites = new HashSet<>();
    private Map<Integer, Float> distances = new HashMap<>();
    private final Listener listener;

    public GuestPropertyAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setData(List<Property> list, Set<Integer> favs, Map<Integer, Float> dist) {
        this.items = list;
        this.favorites = favs;
        this.distances = dist;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_guest_property, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Property p = items.get(position);
        h.tvName.setText(p.name);
        h.tvAddress.setText(p.address);
        h.tvType.setText(p.type);
        h.tvPrice.setText(DateUtil.rupiah(p.pricePerNight) + " / malam");

        if (p.photoPath != null && !p.photoPath.isEmpty()) {
            Glide.with(h.itemView.getContext()).load(new File(p.photoPath)).into(h.img);
        } else {
            Glide.with(h.itemView.getContext()).clear(h.img);
            h.img.setImageResource(R.drawable.ic_logo);
        }

        h.btnFavorite.setImageResource(favorites.contains(p.id)
                ? R.drawable.ic_heart_filled : R.drawable.ic_heart);

        Float d = distances.get(p.id);
        if (d != null) {
            h.tvDistance.setVisibility(View.VISIBLE);
            h.tvDistance.setText(LocationHelper.formatDistance(d) + " dari Anda");
        } else {
            h.tvDistance.setVisibility(View.GONE);
        }

        h.itemView.setOnClickListener(v -> listener.onClick(p));
        h.btnFavorite.setOnClickListener(v -> listener.onFavoriteClick(p));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView img, btnFavorite;
        TextView tvName, tvAddress, tvType, tvPrice, tvDistance;

        VH(@NonNull View v) {
            super(v);
            img = v.findViewById(R.id.imgProperty);
            btnFavorite = v.findViewById(R.id.btnFavorite);
            tvName = v.findViewById(R.id.tvName);
            tvAddress = v.findViewById(R.id.tvAddress);
            tvType = v.findViewById(R.id.tvType);
            tvPrice = v.findViewById(R.id.tvPrice);
            tvDistance = v.findViewById(R.id.tvDistance);
        }
    }
}
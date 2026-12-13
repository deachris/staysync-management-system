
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
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.LocationHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GuestPropertyAdapter
        extends RecyclerView.Adapter<GuestPropertyAdapter.VH> {

    public interface Listener {
        void onClick(ApiProperty property);
        void onFavoriteClick(ApiProperty property);
    }

    private List<ApiProperty> items = new ArrayList<>();
    private Set<Integer> favorites = new HashSet<>();
    private Map<Integer, Float> distances = new HashMap<>();

    private final Listener listener;

    public GuestPropertyAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setData(
            List<ApiProperty> list,
            Set<Integer> favs,
            Map<Integer, Float> dist
    ) {
        this.items = list != null ? list : new ArrayList<>();
        this.favorites = favs != null ? favs : new HashSet<>();
        this.distances = dist != null ? dist : new HashMap<>();

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(
                        R.layout.item_guest_property,
                        parent,
                        false
                );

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
        h.tvPrice.setText(
                DateUtil.rupiah(p.pricePerNight) + " / malam"
        );

        // Mengambil foto langsung dari server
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

        // Status favorit
        h.btnFavorite.setImageResource(
                favorites.contains(p.id)
                        ? R.drawable.ic_heart_filled
                        : R.drawable.ic_heart
        );

        // Jarak properti dari lokasi Guest
        Float distance = distances.get(p.id);

        if (distance != null) {
            h.tvDistance.setVisibility(View.VISIBLE);
            h.tvDistance.setText(
                    LocationHelper.formatDistance(distance)
                            + " dari Anda"
            );
        } else {
            h.tvDistance.setVisibility(View.GONE);
        }

        h.itemView.setOnClickListener(
                v -> listener.onClick(p)
        );

        h.btnFavorite.setOnClickListener(
                v -> listener.onFavoriteClick(p)
        );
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

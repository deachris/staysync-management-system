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
import com.example.staysync.model.ApiRoomMedia;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.RoomMediaResponse;
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.SessionManager;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GuestRoomAdapter
        extends RecyclerView.Adapter<GuestRoomAdapter.VH> {

    public interface Listener {
        void onBook(RoomUnit room);
        void onViewMedia(RoomUnit room);
    }

    private final List<RoomUnit> items = new ArrayList<>();

    private final Listener listener;
    private final ApiService apiService;
    private final SessionManager session;

    // Menyimpan dokumentasi berdasarkan ID kamar
    private final Map<Integer, List<ApiRoomMedia>> mediaCache =
            new HashMap<>();

    // Mencegah request berulang untuk kamar yang sama
    private final Set<Integer> loadingRooms = new HashSet<>();

    public GuestRoomAdapter(Context context, Listener listener) {
        this.listener = listener;

        session = new SessionManager(context.getApplicationContext());

        apiService = ApiClient.getClient()
                .create(ApiService.class);
    }

    public void setItems(List<RoomUnit> list) {
        items.clear();

        if (list != null) {
            items.addAll(list);
        }

        notifyDataSetChanged();

        // Ambil dokumentasi setiap kamar dari server
        for (RoomUnit room : items) {
            loadRoomMedia(room.id);
        }
    }

    private void loadRoomMedia(int roomId) {

        if (mediaCache.containsKey(roomId)
                || loadingRooms.contains(roomId)) {
            return;
        }

        String token = session.getToken();

        if (token == null || token.isEmpty()) {
            mediaCache.put(roomId, new ArrayList<>());
            notifyRoomChanged(roomId);
            return;
        }

        loadingRooms.add(roomId);

        apiService.getRoomMedia(
                "Bearer " + token,
                roomId
        ).enqueue(new Callback<RoomMediaResponse>() {

            @Override
            public void onResponse(
                    @NonNull Call<RoomMediaResponse> call,
                    @NonNull Response<RoomMediaResponse> response
            ) {
                loadingRooms.remove(roomId);

                List<ApiRoomMedia> result = new ArrayList<>();

                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().success
                        && response.body().media != null) {

                    result.addAll(response.body().media);
                }

                mediaCache.put(roomId, result);
                notifyRoomChanged(roomId);
            }

            @Override
            public void onFailure(
                    @NonNull Call<RoomMediaResponse> call,
                    @NonNull Throwable t
            ) {
                loadingRooms.remove(roomId);

                // Simpan list kosong agar tidak terus-menerus
                // mengirim request saat RecyclerView di-scroll.
                mediaCache.put(roomId, new ArrayList<>());

                notifyRoomChanged(roomId);
            }
        });
    }

    private void notifyRoomChanged(int roomId) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id == roomId) {
                notifyItemChanged(i);
                break;
            }
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_guest_room, parent, false);

        return new VH(v);
    }

    @Override
    public void onBindViewHolder(
            @NonNull VH h,
            int position
    ) {
        RoomUnit room = items.get(position);

        h.tvName.setText(room.name);

        h.tvInfo.setText(
                room.capacity + " orang  •  "
                        + DateUtil.rupiah(room.price)
                        + " / malam"
        );

        h.tvStatus.setText(room.status);

        // Simpan ID kamar pada ViewHolder untuk mencegah
        // hasil request lama masuk ke ViewHolder kamar lain.
        h.itemView.setTag(room.id);

        List<ApiRoomMedia> mediaList = mediaCache.get(room.id);

        if (mediaList == null) {
            h.tvMediaCount.setText("Memuat dokumentasi...");
            h.btnViewMedia.setEnabled(false);
            h.btnViewMedia.setAlpha(0.5f);

            Glide.with(h.itemView.getContext())
                    .clear(h.img);

            h.img.setImageResource(R.drawable.ic_logo);

        } else {
            int photos = 0;
            int videos = 0;

            String firstPhoto = null;
            String firstVideo = null;

            for (ApiRoomMedia media : mediaList) {

                if ("PHOTO".equalsIgnoreCase(media.type)) {
                    photos++;

                    if (firstPhoto == null) {
                        firstPhoto = media.url;
                    }

                } else if ("VIDEO".equalsIgnoreCase(media.type)) {
                    videos++;

                    if (firstVideo == null) {
                        firstVideo = media.url;
                    }
                }
            }

            if (mediaList.isEmpty()) {
                h.tvMediaCount.setText("Belum ada dokumentasi");
                h.btnViewMedia.setEnabled(false);
                h.btnViewMedia.setAlpha(0.5f);

            } else {
                StringBuilder sb = new StringBuilder();

                if (photos > 0) {
                    sb.append(photos).append(" foto");
                }

                if (videos > 0) {
                    if (sb.length() > 0) {
                        sb.append(", ");
                    }

                    sb.append(videos).append(" video");
                }

                h.tvMediaCount.setText(sb.toString());
                h.btnViewMedia.setEnabled(true);
                h.btnViewMedia.setAlpha(1.0f);
            }

            String thumbnail = firstPhoto != null
                    ? firstPhoto
                    : firstVideo;

            if (thumbnail != null && !thumbnail.isEmpty()) {
                Glide.with(h.itemView.getContext())
                        .load(thumbnail)
                        .placeholder(R.drawable.ic_logo)
                        .error(R.drawable.ic_logo)
                        .into(h.img);

            } else {
                Glide.with(h.itemView.getContext())
                        .clear(h.img);

                h.img.setImageResource(R.drawable.ic_logo);
            }
        }

        boolean available =
                !"PERBAIKAN".equalsIgnoreCase(room.status);

        h.btnBook.setEnabled(available);

        h.btnBook.setText(
                available ? "Pesan" : "Tutup"
        );

        h.btnBook.setOnClickListener(v ->
                listener.onBook(room)
        );

        h.btnViewMedia.setOnClickListener(v -> {
            if (mediaCache.containsKey(room.id)
                    && !mediaCache.get(room.id).isEmpty()) {
                listener.onViewMedia(room);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {

        ImageView img;

        TextView tvName;
        TextView tvInfo;
        TextView tvStatus;
        TextView tvMediaCount;

        MaterialButton btnBook;
        MaterialButton btnViewMedia;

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

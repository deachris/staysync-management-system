package com.example.staysync.adapter;

import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.example.staysync.R;
import com.example.staysync.utils.ZoomTouchListener;
import com.example.staysync.model.ApiRoomMedia;

import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MediaViewerAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_PHOTO = 0;
    private static final int TYPE_VIDEO = 1;

    private final List<ApiRoomMedia> items;
    private final Runnable onSingleTap;
    private final Map<Integer, ExoPlayer> activePlayers = new HashMap<>();

    public MediaViewerAdapter(List<ApiRoomMedia> items, Runnable onSingleTap) {
        this.items = items;
        this.onSingleTap = onSingleTap;
    }

    @Override
    public int getItemViewType(int position) {
        return "VIDEO".equals(items.get(position).type) ? TYPE_VIDEO : TYPE_PHOTO;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_VIDEO) {
            View v = inflater.inflate(R.layout.item_viewer_video, parent, false);
            return new VideoVH(v);
        } else {
            View v = inflater.inflate(R.layout.item_viewer_photo, parent, false);
            return new PhotoVH(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ApiRoomMedia media = items.get(position);
        if (getItemViewType(position) == TYPE_PHOTO) {
            PhotoVH pVh = (PhotoVH) holder;
            ImageView img = pVh.imgPhoto;

            ZoomTouchListener zoomListener = new ZoomTouchListener(img.getContext(), img, onSingleTap);
            img.setOnTouchListener(zoomListener);

            Glide.with(img.getContext())
                    .load(media.url)
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                            img.post(() -> zoomListener.resetMatrix(img));
                            return false;
                        }
                    })
                    .into(img);
        } else {
            VideoVH vVh = (VideoVH) holder;
            PlayerView playerView = vVh.playerView;

            ExoPlayer player = new ExoPlayer.Builder(playerView.getContext()).build();
            activePlayers.put(position, player);
            playerView.setPlayer(player);

            MediaItem mediaItem = MediaItem.fromUri(
                    Uri.parse(media.url)
            );
            player.setMediaItem(mediaItem);
            player.prepare();
        }
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewRecycled(holder);
        int pos = holder.getBindingAdapterPosition();
        if (pos != RecyclerView.NO_POSITION) {
            ExoPlayer player = activePlayers.remove(pos);
            if (player != null) {
                player.stop();
                player.release();
            }
        }
    }

    public void playVideo(int position) {
        stopAllPlayersExcept(position);
        ExoPlayer player = activePlayers.get(position);
        if (player != null) {
            player.seekTo(0);
            player.play();
        }
    }

    public void stopAllPlayers() {
        stopAllPlayersExcept(-1);
    }

    private void stopAllPlayersExcept(int currentPosition) {
        for (Map.Entry<Integer, ExoPlayer> entry : activePlayers.entrySet()) {
            if (entry.getKey() != currentPosition) {
                ExoPlayer player = entry.getValue();
                if (player != null && player.isPlaying()) {
                    player.pause();
                }
            }
        }
    }

    public void releaseAllPlayers() {
        for (ExoPlayer player : activePlayers.values()) {
            if (player != null) {
                player.stop();
                player.release();
            }
        }
        activePlayers.clear();
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class PhotoVH extends RecyclerView.ViewHolder {
        ImageView imgPhoto;
        PhotoVH(@NonNull View itemView) {
            super(itemView);
            imgPhoto = itemView.findViewById(R.id.imgPhoto);
        }
    }

    static class VideoVH extends RecyclerView.ViewHolder {
        PlayerView playerView;
        VideoVH(@NonNull View itemView) {
            super(itemView);
            playerView = itemView.findViewById(R.id.playerView);
        }
    }
}
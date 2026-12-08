package com.example.staysync.activity;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.adapter.MediaAdapter;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.RoomMedia;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.utils.ImageUtil;

import java.io.File;
import java.util.List;

public class RoomMediaActivity extends AppCompatActivity {

    private AppDatabase db;
    private MediaAdapter adapter;
    private TextView tvEmpty;
    private RecyclerView rv;
    private int roomId;

    private File pendingFile;
    private ActivityResultLauncher<Uri> photoLauncher;
    private ActivityResultLauncher<Uri> videoLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_room_media);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        roomId = getIntent().getIntExtra("room_id", -1);
        if (roomId == -1) {
            finish();
            return;
        }

        TextView tvRoomTitle = findViewById(R.id.tvRoomTitle);
        String roomName = getIntent().getStringExtra("room_name");
        tvRoomTitle.setText(roomName != null ? roomName : "Kamar");

        tvEmpty = findViewById(R.id.tvEmptyMedia);
        rv = findViewById(R.id.rvMedia);

        adapter = new MediaAdapter(new MediaAdapter.Listener() {
            @Override
            public void onClick(RoomMedia media) {
                if ("VIDEO".equals(media.type)) playVideo(media);
                else showPhoto(media);
            }

            @Override
            public void onLongClick(RoomMedia media) {
                confirmDelete(media);
            }
        });
        rv.setLayoutManager(new GridLayoutManager(this, 2));
        rv.setAdapter(adapter);

        photoLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(), success -> {
                    if (success && pendingFile != null) saveMedia("PHOTO");
                });

        videoLauncher = registerForActivityResult(
                new ActivityResultContracts.CaptureVideo(), success -> {
                    if (success && pendingFile != null) saveMedia("VIDEO");
                });

        findViewById(R.id.btnAddPhoto).setOnClickListener(v -> {
            pendingFile = ImageUtil.createImageFile(this);
            photoLauncher.launch(uriFor(pendingFile));
        });

        findViewById(R.id.btnAddVideo).setOnClickListener(v -> {
            pendingFile = ImageUtil.createVideoFile(this);
            videoLauncher.launch(uriFor(pendingFile));
        });

        loadMedia();
    }

    private Uri uriFor(File file) {
        return FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
    }

    private void saveMedia(String type) {
        RoomMedia m = new RoomMedia();
        m.roomId = roomId;
        m.type = type;
        m.path = pendingFile.getAbsolutePath();
        m.createdAt = System.currentTimeMillis();
        db.roomMediaDao().insert(m);
        Toast.makeText(this, "Dokumentasi disimpan", Toast.LENGTH_SHORT).show();
        loadMedia();
    }

    private void loadMedia() {
        List<RoomMedia> list = db.roomMediaDao().getByRoom(roomId);
        adapter.setItems(list);
        boolean empty = list.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rv.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void showPhoto(RoomMedia media) {
        FrameLayout container = new FrameLayout(this);

        ImageView img = new ImageView(this);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int height = (int) (getResources().getDisplayMetrics().heightPixels * 0.6f);
        container.addView(img, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, height));

        Glide.with(this).load(new File(media.path)).into(img);

        new AlertDialog.Builder(this)
                .setView(container)
                .setPositiveButton("Tutup", null)
                .show();
    }

    private void playVideo(RoomMedia media) {
        VideoView video = new VideoView(this);
        FrameLayout container = new FrameLayout(this);
        container.addView(video, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 700));

        MediaController controller = new MediaController(this);
        controller.setAnchorView(video);
        video.setMediaController(controller);
        video.setVideoURI(Uri.fromFile(new File(media.path)));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(container)
                .setPositiveButton("Tutup", null)
                .create();
        dialog.setOnDismissListener(d -> video.stopPlayback());
        dialog.show();
        video.start();
    }

    private void confirmDelete(RoomMedia media) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus dokumentasi ini?")
                .setPositiveButton("Hapus", (d, w) -> {
                    new File(media.path).delete();
                    db.roomMediaDao().delete(media);
                    loadMedia();
                })
                .setNegativeButton("Batal", null)
                .show();
    }
}
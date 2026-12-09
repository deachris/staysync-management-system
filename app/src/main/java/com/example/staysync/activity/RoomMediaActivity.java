package com.example.staysync.activity;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.staysync.R;
import com.example.staysync.adapter.MediaAdapter;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.RoomMedia;
import com.example.staysync.utils.DialogUtil;
import com.example.staysync.utils.ImageUtil;
import com.google.android.material.chip.ChipGroup;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class RoomMediaActivity extends AppCompatActivity {

    private AppDatabase db;
    private MediaAdapter adapter;
    private View tvEmpty;
    private RecyclerView rv;
    private int roomId;
    private boolean isReadOnly = false;
    private String mediaFilter = "ALL";
    private final List<RoomMedia> currentMediaList = new ArrayList<>();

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
        Log.e("RoomMedia", "roomId=" + roomId);
        if (roomId == -1) {
            Log.e("RoomMedia", "RoomId tidak valid (-1), menutup activity");
            Toast.makeText(this, "Kamar tidak ditemukan", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        isReadOnly = getIntent().getBooleanExtra("read_only", false);

        TextView tvRoomTitle = findViewById(R.id.tvRoomTitle);
        String roomName = getIntent().getStringExtra("room_name");
        tvRoomTitle.setText(roomName != null ? roomName : "Kamar");

        tvEmpty = findViewById(R.id.tvEmptyMedia);
        rv = findViewById(R.id.rvMedia);

        View layoutButtons = findViewById(R.id.layoutMediaButtons);
        if (isReadOnly && layoutButtons != null) {
            layoutButtons.setVisibility(View.GONE);
        }

        ChipGroup chipGroup = findViewById(R.id.chipGroupMedia);
        if (chipGroup != null) {
            chipGroup.setOnCheckedStateChangeListener((group, ids) -> {
                if (ids.isEmpty()) return;
                int id = ids.get(0);
                if (id == R.id.chipMediaPhoto) mediaFilter = "PHOTO";
                else if (id == R.id.chipMediaVideo) mediaFilter = "VIDEO";
                else mediaFilter = "ALL";
                loadMedia();
            });
        }

        adapter = new MediaAdapter(new MediaAdapter.Listener() {
            @Override
            public void onClick(RoomMedia media) {
                int index = currentMediaList.indexOf(media);
                if (index != -1) {
                    openViewer(index);
                }
            }

            @Override
            public void onLongClick(RoomMedia media) {
                if (!isReadOnly) confirmDelete(media);
            }
        });
        rv.setLayoutManager(new GridLayoutManager(this, 2));
        rv.setAdapter(adapter);

        if (!isReadOnly) {
            photoLauncher = registerForActivityResult(
                    new ActivityResultContracts.TakePicture(), success -> {
                        if (success && pendingFile != null) saveMedia("PHOTO");
                    });

            videoLauncher = registerForActivityResult(
                    new ActivityResultContracts.CaptureVideo(), success -> {
                        if (success && pendingFile != null) saveMedia("VIDEO");
                    });

            View btnPhoto = findViewById(R.id.btnAddPhoto);
            if (btnPhoto != null) {
                btnPhoto.setOnClickListener(v -> {
                    pendingFile = ImageUtil.createImageFile(this);
                    photoLauncher.launch(uriFor(pendingFile));
                });
            }

            View btnVideo = findViewById(R.id.btnAddVideo);
            if (btnVideo != null) {
                btnVideo.setOnClickListener(v -> {
                    pendingFile = ImageUtil.createVideoFile(this);
                    videoLauncher.launch(uriFor(pendingFile));
                });
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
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
        List<RoomMedia> rawList = db.roomMediaDao().getByRoom(roomId);
        currentMediaList.clear();
        for (RoomMedia m : rawList) {
            if ("PHOTO".equals(mediaFilter) && !"PHOTO".equals(m.type)) continue;
            if ("VIDEO".equals(mediaFilter) && !"VIDEO".equals(m.type)) continue;
            currentMediaList.add(m);
        }

        adapter.setItems(currentMediaList);
        boolean empty = currentMediaList.isEmpty();
        if (tvEmpty != null) tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (rv != null) rv.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void openViewer(int position) {
        if (currentMediaList.isEmpty()) return;
        int[] mediaIds = new int[currentMediaList.size()];
        for (int i = 0; i < currentMediaList.size(); i++) {
            mediaIds[i] = currentMediaList.get(i).id;
        }

        Intent intent = new Intent(this, MediaViewerActivity.class);
        intent.putExtra("media_ids", mediaIds);
        intent.putExtra("start_index", position);
        intent.putExtra("read_only", isReadOnly);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void confirmDelete(RoomMedia media) {
        DialogUtil.showConfirm(this, "Hapus dokumentasi ini?", "Dokumentasi yang dihapus tidak dapat dikembalikan.", "Hapus", () -> {
            new File(media.path).delete();
            db.roomMediaDao().delete(media);
            loadMedia();
        });
    }
}
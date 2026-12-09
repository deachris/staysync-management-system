package com.example.staysync.activity;

import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.example.staysync.R;
import com.example.staysync.adapter.MediaViewerAdapter;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.RoomMedia;
import com.example.staysync.utils.DialogUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MediaViewerActivity extends AppCompatActivity {

    private AppDatabase db;
    private ViewPager2 viewPager;
    private View layoutTopOverlay;
    private TextView tvCounter;
    private ImageView btnDeleteMedia;

    private MediaViewerAdapter adapter;
    private final List<RoomMedia> mediaList = new ArrayList<>();
    private boolean isReadOnly = false;
    private boolean isOverlayVisible = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_media_viewer);

        db = AppDatabase.getInstance(this);

        int[] mediaIds = getIntent().getIntArrayExtra("media_ids");
        int startIndex = getIntent().getIntExtra("start_index", 0);
        isReadOnly = getIntent().getBooleanExtra("read_only", false);

        if (mediaIds != null) {
            for (int id : mediaIds) {
                RoomMedia m = db.roomMediaDao().getById(id);
                if (m != null) {
                    mediaList.add(m);
                }
            }
        }

        if (mediaList.isEmpty()) {
            Toast.makeText(this, "Media tidak ditemukan", Toast.LENGTH_SHORT).show();
            finishWithFade();
            return;
        }

        viewPager = findViewById(R.id.viewPager);
        layoutTopOverlay = findViewById(R.id.layoutTopOverlay);
        tvCounter = findViewById(R.id.tvCounter);
        ImageView btnClose = findViewById(R.id.btnClose);
        btnDeleteMedia = findViewById(R.id.btnDeleteMedia);

        btnClose.setOnClickListener(v -> finishWithFade());

        if (!isReadOnly) {
            btnDeleteMedia.setVisibility(View.VISIBLE);
            btnDeleteMedia.setOnClickListener(v -> confirmDeleteCurrentMedia());
        } else {
            btnDeleteMedia.setVisibility(View.GONE);
        }

        adapter = new MediaViewerAdapter(mediaList, this::toggleOverlay);
        viewPager.setAdapter(adapter);

        if (startIndex >= 0 && startIndex < mediaList.size()) {
            viewPager.setCurrentItem(startIndex, false);
        }

        updateCounter(viewPager.getCurrentItem());

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                updateCounter(position);
                adapter.playVideo(position);
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finishWithFade();
            }
        });

        hideSystemUI();
    }

    private void updateCounter(int position) {
        if (mediaList.isEmpty()) return;
        int current = position + 1;
        int total = mediaList.size();
        tvCounter.setText(current + " / " + total);
    }

    private void toggleOverlay() {
        if (isOverlayVisible) {
            layoutTopOverlay.setVisibility(View.GONE);
            hideSystemUI();
            isOverlayVisible = false;
        } else {
            layoutTopOverlay.setVisibility(View.VISIBLE);
            showSystemUI();
            isOverlayVisible = true;
        }
    }

    private void hideSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN);
        }
    }

    private void showSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.show(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }
    }

    private void confirmDeleteCurrentMedia() {
        int currentPos = viewPager.getCurrentItem();
        if (currentPos < 0 || currentPos >= mediaList.size()) return;

        RoomMedia media = mediaList.get(currentPos);
        DialogUtil.showConfirm(this, "Hapus dokumentasi ini?", "Dokumentasi yang dihapus tidak dapat dikembalikan.", "Hapus", () -> {
            new File(media.path).delete();
            db.roomMediaDao().delete(media);
            mediaList.remove(currentPos);
            if (mediaList.isEmpty()) {
                Toast.makeText(this, "Dokumentasi dihapus", Toast.LENGTH_SHORT).show();
                finishWithFade();
            } else {
                adapter.notifyItemRemoved(currentPos);
                int nextPos = Math.min(currentPos, mediaList.size() - 1);
                viewPager.setCurrentItem(nextPos, false);
                updateCounter(nextPos);
                adapter.playVideo(nextPos);
                Toast.makeText(this, "Dokumentasi dihapus", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void finishWithFade() {
        if (adapter != null) {
            adapter.releaseAllPlayers();
        }
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (adapter != null) {
            adapter.releaseAllPlayers();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (adapter != null) {
            adapter.releaseAllPlayers();
        }
    }
}
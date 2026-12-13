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
import androidx.viewpager2.widget.ViewPager2;

import com.example.staysync.R;
import com.example.staysync.adapter.MediaViewerAdapter;
import com.example.staysync.model.ApiRoomMedia;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.RoomMediaResponse;
import com.example.staysync.network.ApiMessageResponse;
import com.example.staysync.utils.DialogUtil;
import com.example.staysync.utils.SessionManager;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MediaViewerActivity extends BaseActivity {

    private ApiService apiService;
    private SessionManager session;

    private int roomId;
    private int startIndex;

    private ViewPager2 viewPager;
    private View layoutTopOverlay;
    private TextView tvCounter;
    private ImageView btnDeleteMedia;

    private MediaViewerAdapter adapter;

    private final List<ApiRoomMedia> mediaList = new ArrayList<>();

    private boolean isReadOnly = false;
    private boolean isOverlayVisible = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_media_viewer);

        // Inisialisasi API dan session
        apiService = ApiClient.getClient()
                .create(ApiService.class);

        session = new SessionManager(this);

        // Mengambil data dari Intent
        roomId = getIntent().getIntExtra("room_id", -1);
        startIndex = getIntent().getIntExtra("start_index", 0);
        isReadOnly = getIntent().getBooleanExtra("read_only", false);

        if (roomId <= 0) {
            Toast.makeText(
                    this,
                    "ID kamar tidak valid",
                    Toast.LENGTH_SHORT
            ).show();

            finishWithFade();
            return;
        }

        if (!session.isLoggedIn()) {
            Toast.makeText(
                    this,
                    "Silakan login kembali",
                    Toast.LENGTH_SHORT
            ).show();

            finishWithFade();
            return;
        }

        // Inisialisasi komponen
        viewPager = findViewById(R.id.viewPager);
        layoutTopOverlay = findViewById(R.id.layoutTopOverlay);
        tvCounter = findViewById(R.id.tvCounter);

        ImageView btnClose = findViewById(R.id.btnClose);
        btnDeleteMedia = findViewById(R.id.btnDeleteMedia);

        // Tombol kembali
        btnClose.setOnClickListener(v -> finishWithFade());

        // Tombol hapus hanya untuk Owner
        if (!isReadOnly) {
            btnDeleteMedia.setVisibility(View.VISIBLE);
            btnDeleteMedia.setOnClickListener(
                    v -> confirmDeleteCurrentMedia()
            );
        } else {
            btnDeleteMedia.setVisibility(View.GONE);
        }

        // Listener ViewPager
        viewPager.registerOnPageChangeCallback(
                new ViewPager2.OnPageChangeCallback() {

                    @Override
                    public void onPageSelected(int position) {
                        super.onPageSelected(position);

                        updateCounter(position);

                        if (adapter != null) {
                            adapter.playVideo(position);
                        }
                    }
                }
        );

        // Tombol back Android
        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {

                    @Override
                    public void handleOnBackPressed() {
                        finishWithFade();
                    }
                }
        );

        hideSystemUI();

        // Ambil dokumentasi dari server
        loadMediaFromServer();
    }

    // =====================================
    // MENGAMBIL DOKUMENTASI DARI SERVER
    // =====================================

    private void loadMediaFromServer() {

        apiService.getRoomMedia(
                "Bearer " + session.getToken(),
                roomId
        ).enqueue(new Callback<RoomMediaResponse>() {

            @Override
            public void onResponse(
                    Call<RoomMediaResponse> call,
                    Response<RoomMediaResponse> response
            ) {

                if (!response.isSuccessful()
                        || response.body() == null
                        || !response.body().success
                        || response.body().media == null) {

                    Toast.makeText(
                            MediaViewerActivity.this,
                            "Gagal mengambil dokumentasi",
                            Toast.LENGTH_SHORT
                    ).show();

                    finishWithFade();
                    return;
                }

                mediaList.clear();
                mediaList.addAll(response.body().media);

                if (mediaList.isEmpty()) {

                    Toast.makeText(
                            MediaViewerActivity.this,
                            "Belum ada dokumentasi kamar",
                            Toast.LENGTH_SHORT
                    ).show();

                    finishWithFade();
                    return;
                }

                // Membuat adapter setelah data diterima
                adapter = new MediaViewerAdapter(
                        mediaList,
                        MediaViewerActivity.this::toggleOverlay
                );

                viewPager.setAdapter(adapter);

                // Menentukan foto pertama yang dibuka
                int position = Math.max(
                        0,
                        Math.min(startIndex, mediaList.size() - 1)
                );

                viewPager.setCurrentItem(position, false);

                updateCounter(position);

                adapter.playVideo(position);
            }

            @Override
            public void onFailure(
                    Call<RoomMediaResponse> call,
                    Throwable t
            ) {

                Toast.makeText(
                        MediaViewerActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();

                finishWithFade();
            }
        });
    }

    // =====================================
    // COUNTER DOKUMENTASI
    // =====================================

    private void updateCounter(int position) {

        if (mediaList.isEmpty()) return;

        int current = position + 1;
        int total = mediaList.size();

        tvCounter.setText(current + " / " + total);
    }

    // =====================================
    // MENAMPILKAN / MENYEMBUNYIKAN OVERLAY
    // =====================================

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

    // =====================================
    // FULLSCREEN
    // =====================================

    private void hideSystemUI() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {

            WindowInsetsController controller =
                    getWindow().getInsetsController();

            if (controller != null) {

                controller.hide(
                        WindowInsets.Type.statusBars()
                                | WindowInsets.Type.navigationBars()
                );

                controller.setSystemBarsBehavior(
                        WindowInsetsController
                                .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }

        } else {

            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
            );
        }
    }

    private void showSystemUI() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {

            WindowInsetsController controller =
                    getWindow().getInsetsController();

            if (controller != null) {
                controller.show(
                        WindowInsets.Type.statusBars()
                                | WindowInsets.Type.navigationBars()
                );
            }

        } else {

            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            );
        }
    }

    // =====================================
    // MENGHAPUS DOKUMENTASI DARI SERVER
    // =====================================

    private void confirmDeleteCurrentMedia() {

        int currentPos = viewPager.getCurrentItem();

        if (currentPos < 0 || currentPos >= mediaList.size()) {
            return;
        }

        ApiRoomMedia media = mediaList.get(currentPos);

        DialogUtil.showConfirm(
                this,
                "Hapus dokumentasi ini?",
                "Dokumentasi yang dihapus tidak dapat dikembalikan.",
                "Hapus",
                () -> deleteMediaFromServer(media, currentPos)
        );
    }

    private void deleteMediaFromServer(
            ApiRoomMedia media,
            int position
    ) {

        RequestBody mediaIdBody = RequestBody.create(
                MediaType.parse("text/plain"),
                String.valueOf(media.id)
        );

        apiService.deleteRoomMedia(
                "Bearer " + session.getToken(),
                mediaIdBody
        ).enqueue(new Callback<ApiMessageResponse>() {

            @Override
            public void onResponse(
                    Call<ApiMessageResponse> call,
                    Response<ApiMessageResponse> response
            ) {

                if (!response.isSuccessful()
                        || response.body() == null
                        || !response.body().success) {

                    Toast.makeText(
                            MediaViewerActivity.this,
                            "Gagal menghapus dokumentasi",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                // Hapus dari daftar setelah server berhasil
                mediaList.remove(position);

                Toast.makeText(
                        MediaViewerActivity.this,
                        "Dokumentasi berhasil dihapus",
                        Toast.LENGTH_SHORT
                ).show();

                if (mediaList.isEmpty()) {
                    finishWithFade();
                    return;
                }

                adapter.notifyItemRemoved(position);

                int nextPosition = Math.min(
                        position,
                        mediaList.size() - 1
                );

                viewPager.setCurrentItem(nextPosition, false);

                updateCounter(nextPosition);

                adapter.playVideo(nextPosition);
            }

            @Override
            public void onFailure(
                    Call<ApiMessageResponse> call,
                    Throwable t
            ) {

                Toast.makeText(
                        MediaViewerActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    // =====================================
    // MENUTUP ACTIVITY
    // =====================================

    private void finishWithFade() {

        if (adapter != null) {
            adapter.releaseAllPlayers();
        }

        finish();

        overridePendingTransition(
                android.R.anim.fade_in,
                android.R.anim.fade_out
        );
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

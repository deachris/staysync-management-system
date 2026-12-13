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
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.staysync.R;
import com.example.staysync.adapter.MediaAdapter;
import com.example.staysync.model.ApiRoomMedia;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiMessageResponse;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.RoomMediaResponse;
import com.example.staysync.network.RoomMediaUploadResponse;
import com.example.staysync.utils.DialogUtil;
import com.example.staysync.utils.ImageUtil;
import com.example.staysync.utils.SessionManager;
import com.google.android.material.chip.ChipGroup;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RoomMediaActivity extends BaseActivity {

    // =====================================
    // VARIABEL
    // =====================================

    private static final String TAG = "ROOM_DEBUG";

    private final List<ApiRoomMedia> currentMediaList =
            new ArrayList<>();

    private ApiService apiService;
    private SessionManager session;

    private MediaAdapter adapter;

    // tvEmptyMedia pada XML adalah FrameLayout,
    // sehingga menggunakan View, bukan TextView.
    private View tvEmpty;

    private RecyclerView rv;

    private int roomId = -1;

    private boolean isReadOnly = false;

    private String mediaFilter = "ALL";

    private File pendingFile;

    private ActivityResultLauncher<Uri> photoLauncher;
    private ActivityResultLauncher<Uri> videoLauncher;


    // =====================================
    // ON CREATE
    // =====================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Log.e(TAG, "CHECKPOINT 1: RoomMediaActivity dibuka");

        // =====================================
        // INISIALISASI API DAN SESSION
        // =====================================

        apiService = ApiClient.getClient()
                .create(ApiService.class);

        session = new SessionManager(this);

        Log.e(TAG, "CHECKPOINT 2: API dan Session berhasil");

        // =====================================
        // MEMUAT LAYOUT
        // =====================================

        setContentView(R.layout.activity_room_media);

        Log.e(TAG, "CHECKPOINT 3: Layout berhasil dimuat");

        // =====================================
        // MENGAMBIL DATA KAMAR
        // =====================================

        roomId = getIntent()
                .getIntExtra("room_id", -1);

        isReadOnly = getIntent()
                .getBooleanExtra("read_only", false);

        String roomName = getIntent()
                .getStringExtra("room_name");

        Log.e(TAG, "CHECKPOINT 4: Data Intent diterima");
        Log.e(TAG, "room_id = " + roomId);
        Log.e(TAG, "room_name = " + roomName);
        Log.e(TAG, "read_only = " + isReadOnly);

        if (roomId <= 0) {

            Log.e(TAG, "ERROR: ID kamar tidak valid");

            Toast.makeText(
                    this,
                    "ID kamar tidak valid: " + roomId,
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        // =====================================
        // TOMBOL KEMBALI
        // =====================================

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());

        // =====================================
        // JUDUL KAMAR
        // =====================================

        TextView tvRoomTitle =
                findViewById(R.id.tvRoomTitle);

        tvRoomTitle.setText(
                roomName != null ? roomName : "Kamar"
        );

        Log.e(TAG, "CHECKPOINT 5: Judul kamar berhasil");

        // =====================================
        // RECYCLERVIEW DAN EMPTY STATE
        // =====================================

        tvEmpty = findViewById(R.id.tvEmptyMedia);

        rv = findViewById(R.id.rvMedia);

        rv.setLayoutManager(
                new GridLayoutManager(this, 2)
        );

        Log.e(TAG, "CHECKPOINT 6: RecyclerView berhasil");

        // =====================================
        // TOMBOL UPLOAD
        // =====================================

        View layoutButtons =
                findViewById(R.id.layoutMediaButtons);

        // Guest hanya boleh melihat dokumentasi.
        if (isReadOnly && layoutButtons != null) {
            layoutButtons.setVisibility(View.GONE);
        }

        Log.e(TAG, "CHECKPOINT 7: Pengaturan tombol upload berhasil");

        // =====================================
        // FILTER FOTO DAN VIDEO
        // =====================================

        ChipGroup chipGroup =
                findViewById(R.id.chipGroupMedia);

        if (chipGroup != null) {

            chipGroup.setOnCheckedStateChangeListener(
                    (group, ids) -> {

                        if (ids.isEmpty()) {
                            return;
                        }

                        int id = ids.get(0);

                        if (id == R.id.chipMediaPhoto) {

                            mediaFilter = "PHOTO";

                        } else if (id == R.id.chipMediaVideo) {

                            mediaFilter = "VIDEO";

                        } else {

                            mediaFilter = "ALL";
                        }

                        Log.e(
                                TAG,
                                "Filter dipilih: " + mediaFilter
                        );

                        loadMedia();
                    }
            );
        }

        Log.e(TAG, "CHECKPOINT 8: Filter berhasil");

        // =====================================
        // ADAPTER
        // =====================================

        adapter = new MediaAdapter(
                new MediaAdapter.Listener() {

                    @Override
                    public void onClick(ApiRoomMedia media) {

                        int index =
                                currentMediaList.indexOf(media);

                        if (index != -1) {
                            openViewer(index);
                        }
                    }

                    @Override
                    public void onLongClick(ApiRoomMedia media) {

                        if (!isReadOnly) {
                            confirmDelete(media);
                        }
                    }
                }
        );

        rv.setAdapter(adapter);

        Log.e(TAG, "CHECKPOINT 9: Adapter berhasil dibuat");

        // =====================================
        // KAMERA DAN VIDEO
        // =====================================

        if (!isReadOnly) {

            // =================================
            // LAUNCHER FOTO
            // =================================

            photoLauncher = registerForActivityResult(
                    new ActivityResultContracts.TakePicture(),

                    success -> {

                        Log.e(
                                TAG,
                                "Hasil kamera foto: " + success
                        );

                        if (success && pendingFile != null) {

                            saveMedia("PHOTO");

                        } else {

                            Log.e(
                                    TAG,
                                    "Pengambilan foto dibatalkan"
                            );
                        }
                    }
            );

            // =================================
            // LAUNCHER VIDEO
            // =================================

            videoLauncher = registerForActivityResult(
                    new ActivityResultContracts.CaptureVideo(),

                    success -> {

                        Log.e(
                                TAG,
                                "Hasil kamera video: " + success
                        );

                        if (success && pendingFile != null) {

                            saveMedia("VIDEO");

                        } else {

                            Log.e(
                                    TAG,
                                    "Pengambilan video dibatalkan"
                            );
                        }
                    }
            );

            // =================================
            // TOMBOL TAMBAH FOTO
            // =================================

            View btnPhoto =
                    findViewById(R.id.btnAddPhoto);

            if (btnPhoto != null) {

                btnPhoto.setOnClickListener(v -> {

                    try {

                        pendingFile =
                                ImageUtil.createImageFile(this);

                        Uri photoUri = uriFor(pendingFile);

                        photoLauncher.launch(photoUri);

                    } catch (Exception e) {

                        Log.e(
                                TAG,
                                "Gagal membuka kamera foto",
                                e
                        );

                        Toast.makeText(
                                this,
                                "Gagal membuka kamera: "
                                        + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
            }

            // =================================
            // TOMBOL TAMBAH VIDEO
            // =================================

            View btnVideo =
                    findViewById(R.id.btnAddVideo);

            if (btnVideo != null) {

                btnVideo.setOnClickListener(v -> {

                    try {

                        pendingFile =
                                ImageUtil.createVideoFile(this);

                        Uri videoUri = uriFor(pendingFile);

                        videoLauncher.launch(videoUri);

                    } catch (Exception e) {

                        Log.e(
                                TAG,
                                "Gagal membuka kamera video",
                                e
                        );

                        Toast.makeText(
                                this,
                                "Gagal membuka video: "
                                        + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
            }
        }

        Log.e(TAG, "CHECKPOINT 10: Inisialisasi onCreate selesai");
    }


    // =====================================
    // URI FILE CAMERA
    // =====================================

    private Uri uriFor(File file) {

        if (file == null) {
            throw new IllegalArgumentException(
                    "File kamera tidak tersedia"
            );
        }

        return FileProvider.getUriForFile(
                this,
                getPackageName() + ".fileprovider",
                file
        );
    }


    // =====================================
    // UPLOAD FOTO / VIDEO KE SERVER
    // =====================================

    private void saveMedia(String type) {

        Log.e(TAG, "Mulai upload dokumentasi: " + type);

        if (pendingFile == null || !pendingFile.exists()) {

            Toast.makeText(
                    this,
                    "File tidak ditemukan",
                    Toast.LENGTH_SHORT
            ).show();

            Log.e(TAG, "ERROR: File dokumentasi tidak ditemukan");

            return;
        }

        String token = session.getToken();

        if (token == null || token.isEmpty()) {

            Toast.makeText(
                    this,
                    "Sesi login tidak valid. Silakan login kembali.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        // =====================================
        // MIME TYPE
        // =====================================

        String mimeType = type.equals("PHOTO")
                ? "image/jpeg"
                : "video/mp4";

        RequestBody requestFile = RequestBody.create(
                MediaType.parse(mimeType),
                pendingFile
        );

        // =====================================
        // MULTIPART FILE
        // =====================================

        MultipartBody.Part mediaPart =
                MultipartBody.Part.createFormData(
                        "media",
                        pendingFile.getName(),
                        requestFile
                );

        // =====================================
        // ROOM ID
        // =====================================

        RequestBody roomIdBody = RequestBody.create(
                MediaType.parse("text/plain"),
                String.valueOf(roomId)
        );

        // =====================================
        // TYPE
        // =====================================

        RequestBody typeBody = RequestBody.create(
                MediaType.parse("text/plain"),
                type
        );

        // =====================================
        // REQUEST UPLOAD KE SERVER
        // =====================================

        apiService.uploadRoomMedia(
                "Bearer " + token,
                roomIdBody,
                typeBody,
                mediaPart

        ).enqueue(new Callback<RoomMediaUploadResponse>() {

            @Override
            public void onResponse(
                    Call<RoomMediaUploadResponse> call,
                    Response<RoomMediaUploadResponse> response
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().success) {

                    Log.e(TAG, "Upload dokumentasi berhasil");

                    Toast.makeText(
                            RoomMediaActivity.this,
                            "Dokumentasi berhasil diunggah",
                            Toast.LENGTH_SHORT
                    ).show();

                    pendingFile = null;

                    // Memuat ulang dokumentasi dari server.
                    loadMedia();

                } else {

                    String message =
                            "Gagal mengunggah dokumentasi";

                    message += " (HTTP " + response.code() + ")";

                    Log.e(
                            TAG,
                            "Upload gagal: " + message
                    );

                    Toast.makeText(
                            RoomMediaActivity.this,
                            message,
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<RoomMediaUploadResponse> call,
                    Throwable t
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                Log.e(
                        TAG,
                        "Koneksi upload gagal",
                        t
                );

                Toast.makeText(
                        RoomMediaActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }


    // =====================================
    // MENGAMBIL DOKUMENTASI DARI SERVER
    // =====================================

    private void loadMedia() {

        Log.e(
                TAG,
                "Memuat dokumentasi untuk room_id: " + roomId
        );

        if (roomId <= 0 || apiService == null || session == null) {

            Log.e(
                    TAG,
                    "loadMedia dibatalkan: data belum siap"
            );

            return;
        }

        String token = session.getToken();

        if (token == null || token.isEmpty()) {

            tvEmpty.setVisibility(View.VISIBLE);
            rv.setVisibility(View.GONE);

            Toast.makeText(
                    this,
                    "Sesi login tidak valid",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        apiService.getRoomMedia(
                "Bearer " + token,
                roomId

        ).enqueue(new Callback<RoomMediaResponse>() {

            @Override
            public void onResponse(
                    Call<RoomMediaResponse> call,
                    Response<RoomMediaResponse> response
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                // =================================
                // CEK RESPONSE
                // =================================

                if (!response.isSuccessful()
                        || response.body() == null
                        || !response.body().success) {

                    Log.e(
                            TAG,
                            "Gagal mengambil dokumentasi. HTTP "
                                    + response.code()
                    );

                    tvEmpty.setVisibility(View.VISIBLE);
                    rv.setVisibility(View.GONE);

                    Toast.makeText(
                            RoomMediaActivity.this,
                            "Gagal mengambil dokumentasi",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                // =================================
                // DATA DARI SERVER
                // =================================

                List<ApiRoomMedia> rawList =
                        response.body().media;

                currentMediaList.clear();

                if (rawList != null) {

                    for (ApiRoomMedia media : rawList) {

                        if ("PHOTO".equalsIgnoreCase(mediaFilter)
                                && !"PHOTO".equalsIgnoreCase(media.type)) {
                            continue;
                        }

                        if ("VIDEO".equalsIgnoreCase(mediaFilter)
                                && !"VIDEO".equalsIgnoreCase(media.type)) {
                            continue;
                        }

                        currentMediaList.add(media);
                    }
                }

                // =================================
                // UPDATE ADAPTER
                // =================================

                adapter.setItems(
                        new ArrayList<>(currentMediaList)
                );

                boolean empty =
                        currentMediaList.isEmpty();

                tvEmpty.setVisibility(
                        empty ? View.VISIBLE : View.GONE
                );

                rv.setVisibility(
                        empty ? View.GONE : View.VISIBLE
                );

                Log.e(
                        TAG,
                        "Dokumentasi berhasil dimuat. Total: "
                                + currentMediaList.size()
                );
            }

            @Override
            public void onFailure(
                    Call<RoomMediaResponse> call,
                    Throwable t
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                Log.e(
                        TAG,
                        "Gagal mengambil dokumentasi dari server",
                        t
                );

                tvEmpty.setVisibility(View.VISIBLE);
                rv.setVisibility(View.GONE);

                Toast.makeText(
                        RoomMediaActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }


    // =====================================
    // MEMBUKA MEDIA VIEWER
    // =====================================

    private void openViewer(int position) {

        if (position < 0 || position >= currentMediaList.size()) {
            Log.e(TAG, "Posisi media tidak valid: " + position);
            return;
        }

        Intent intent = new Intent(
                this,
                MediaViewerActivity.class
        );

        intent.putExtra("room_id", roomId);

        intent.putExtra(
                "start_index",
                position
        );

        intent.putExtra(
                "read_only",
                isReadOnly
        );

        startActivity(intent);

        overridePendingTransition(
                android.R.anim.fade_in,
                android.R.anim.fade_out
        );
    }


    // =====================================
    // KONFIRMASI HAPUS DOKUMENTASI
    // =====================================

    private void confirmDelete(ApiRoomMedia media) {

        DialogUtil.showConfirm(
                this,
                "Hapus dokumentasi ini?",
                "Dokumentasi yang dihapus tidak dapat dikembalikan.",
                "Hapus",
                () -> deleteMediaFromServer(media)
        );
    }


    // =====================================
    // HAPUS DOKUMENTASI DARI SERVER
    // =====================================

    private void deleteMediaFromServer(ApiRoomMedia media) {

        if (media == null) {
            return;
        }

        String token = session.getToken();

        if (token == null || token.isEmpty()) {

            Toast.makeText(
                    this,
                    "Sesi login tidak valid",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Log.e(
                TAG,
                "Menghapus media dengan ID: " + media.id
        );

        RequestBody mediaIdBody = RequestBody.create(
                MediaType.parse("text/plain"),
                String.valueOf(media.id)
        );

        apiService.deleteRoomMedia(
                "Bearer " + token,
                mediaIdBody

        ).enqueue(new Callback<ApiMessageResponse>() {

            @Override
            public void onResponse(
                    Call<ApiMessageResponse> call,
                    Response<ApiMessageResponse> response
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().success) {

                    Log.e(TAG, "Dokumentasi berhasil dihapus");

                    Toast.makeText(
                            RoomMediaActivity.this,
                            "Dokumentasi berhasil dihapus",
                            Toast.LENGTH_SHORT
                    ).show();

                    // Muat ulang daftar dokumentasi.
                    loadMedia();

                } else {

                    Log.e(
                            TAG,
                            "Gagal menghapus media. HTTP "
                                    + response.code()
                    );

                    Toast.makeText(
                            RoomMediaActivity.this,
                            "Gagal menghapus dokumentasi",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<ApiMessageResponse> call,
                    Throwable t
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                Log.e(
                        TAG,
                        "Koneksi hapus media gagal",
                        t
                );

                Toast.makeText(
                        RoomMediaActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }


    // =====================================
    // REFRESH SAAT KEMBALI KE ACTIVITY
    // =====================================

    @Override
    protected void onResume() {
        super.onResume();

        Log.e(
                TAG,
                "CHECKPOINT 11: onResume dijalankan"
        );

        if (roomId > 0 && apiService != null && session != null) {
            loadMedia();
        }
    }
}

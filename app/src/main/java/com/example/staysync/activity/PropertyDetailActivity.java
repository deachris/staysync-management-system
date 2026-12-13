package com.example.staysync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.adapter.GuestRoomAdapter;
import com.example.staysync.adapter.ReviewAdapter;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Review;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.model.Wishlist;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiProperty;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.PropertyDetailResponse;
import com.example.staysync.network.RoomResponse;
import com.example.staysync.network.ReviewListResponse;
import com.example.staysync.utils.AiSummaryService;
import com.example.staysync.utils.BuildConfigHolder;
import com.example.staysync.utils.CompassSensorManager;
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.LocationHelper;
import com.example.staysync.utils.QiblaCalculator;
import com.example.staysync.utils.SessionManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PropertyDetailActivity extends BaseActivity {

    private AppDatabase db;
    private SessionManager session;

    // Properti dari API
    private ApiProperty property;

    private ImageView btnFavorite;

    // API
    private ApiService apiService;

    // Kompas kiblat
    private ImageView imgNeedle;
    private TextView tvQiblaDirection;
    private TextView tvQiblaInfo;
    private CompassSensorManager compass;

    // Kamar
    private GuestRoomAdapter roomAdapter;

    // Review & AI
    private ReviewAdapter reviewAdapter;
    private List<ReviewListResponse.ReviewData> reviewItems = new ArrayList<>();
    private TextView tvAvgRating;
    private TextView tvAiSummary;
    private View btnAskAi;
    private AiSummaryService aiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_property_detail);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        apiService = ApiClient.getClient()
                .create(ApiService.class);

        int propertyId = getIntent().getIntExtra(
                "property_id",
                -1
        );

        if (propertyId <= 0) {
            Toast.makeText(
                    this,
                    "ID properti tidak valid",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        // Inisialisasi RecyclerView kamar
        setupRoomRecyclerView();

        // Inisialisasi review
        setupReviews();

        // Mengambil detail properti dari MySQL
        loadPropertyDetail(propertyId);
    }

    // ==========================================
    // DETAIL PROPERTI DARI MYSQL
    // ==========================================

    private void loadPropertyDetail(int propertyId) {

        apiService.getPropertyDetail(propertyId)
                .enqueue(new Callback<PropertyDetailResponse>() {

                    @Override
                    public void onResponse(
                            Call<PropertyDetailResponse> call,
                            Response<PropertyDetailResponse> response
                    ) {

                        if (!response.isSuccessful()) {

                            Toast.makeText(
                                    PropertyDetailActivity.this,
                                    "Gagal mengambil detail properti. HTTP "
                                            + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        PropertyDetailResponse result = response.body();

                        if (result == null
                                || !result.success
                                || result.property == null) {

                            Toast.makeText(
                                    PropertyDetailActivity.this,
                                    result != null
                                            ? result.message
                                            : "Data properti tidak valid",
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        property = result.property;

                        // Menampilkan detail properti
                        displayProperty();

                        // Memperbarui ikon favorit
                        updateFavoriteIcon();

                        // Menyiapkan kompas kiblat
                        setupCompass();

                        // Mengambil kamar dari MySQL
                        loadRooms();

                        // Mengambil review lokal
                        loadReviews();
                    }

                    @Override
                    public void onFailure(
                            Call<PropertyDetailResponse> call,
                            Throwable t
                    ) {

                        Toast.makeText(
                                PropertyDetailActivity.this,
                                "Koneksi server gagal: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // ==========================================
    // MENAMPILKAN DETAIL PROPERTI
    // ==========================================

    private void displayProperty() {

        ((TextView) findViewById(R.id.tvName))
                .setText(property.name);

        ((TextView) findViewById(R.id.tvAddress))
                .setText(property.address);

        ((TextView) findViewById(R.id.tvType))
                .setText(property.type);

        ((TextView) findViewById(R.id.tvPrice))
                .setText(
                        "Mulai "
                                + DateUtil.rupiah(property.pricePerNight)
                                + " / malam"
                );

        ((TextView) findViewById(R.id.tvDescription))
                .setText(
                        property.description == null
                                || property.description.isEmpty()
                                ? "Belum ada deskripsi."
                                : property.description
                );

        ImageView img = findViewById(R.id.imgProperty);

        if (property.photoUrl != null
                && !property.photoUrl.isEmpty()) {

            Glide.with(this)
                    .load(property.photoUrl)
                    .placeholder(R.drawable.ic_logo)
                    .error(R.drawable.ic_logo)
                    .into(img);

        } else {

            Glide.with(this).clear(img);
            img.setImageResource(R.drawable.ic_logo);
        }

        // Tombol favorit
        btnFavorite = findViewById(R.id.btnFavorite);

        btnFavorite.setOnClickListener(v -> toggleFavorite());

        // Tombol rute
        findViewById(R.id.btnRoute).setOnClickListener(v -> {

            LocationHelper.openRoute(
                    this,
                    property.latitude,
                    property.longitude
            );
        });

        // Tombol peta
        findViewById(R.id.btnViewMap).setOnClickListener(v -> {

            Intent i = new Intent(
                    PropertyDetailActivity.this,
                    GuestMapActivity.class
            );

            i.putExtra(
                    "focus_property_id",
                    property.id
            );

            startActivity(i);
        });
    }

    // ==========================================
    // FAVORIT
    // ==========================================

    private void toggleFavorite() {

        if (property == null) return;

        int uid = session.getUserId();

        if (db.wishlistDao().count(uid, property.id) > 0) {

            db.wishlistDao().remove(uid, property.id);

        } else {

            Wishlist w = new Wishlist();

            w.guestId = uid;
            w.propertyId = property.id;

            db.wishlistDao().insert(w);
        }

        updateFavoriteIcon();
    }

    private void updateFavoriteIcon() {

        if (property == null || btnFavorite == null) {
            return;
        }

        boolean fav = db.wishlistDao().count(
                session.getUserId(),
                property.id
        ) > 0;

        btnFavorite.setImageResource(
                fav
                        ? R.drawable.ic_heart_filled
                        : R.drawable.ic_heart
        );
    }

    // ==========================================
    // KAMAR - RECYCLERVIEW
    // ==========================================

    private void setupRoomRecyclerView() {

        RecyclerView rv = findViewById(R.id.rvRooms);

        roomAdapter = new GuestRoomAdapter(
                this,
                new GuestRoomAdapter.Listener() {

                    @Override
                    public void onBook(RoomUnit room) {

                        if (property == null) return;

                        Intent i = new Intent(
                                PropertyDetailActivity.this,
                                BookingActivity.class
                        );

                        i.putExtra(
                                "property_id",
                                property.id
                        );

                        i.putExtra(
                                "room_id",
                                room.id
                        );

                        startActivity(i);
                    }

                    @Override
                    public void onViewMedia(RoomUnit room) {

                        Intent i = new Intent(
                                PropertyDetailActivity.this,
                                RoomMediaActivity.class
                        );

                        i.putExtra(
                                "room_id",
                                room.id
                        );

                        i.putExtra(
                                "room_name",
                                room.name
                        );

                        i.putExtra(
                                "read_only",
                                true
                        );

                        startActivity(i);
                    }
                }
        );

        rv.setLayoutManager(
                new LinearLayoutManager(this)
        );

        rv.setAdapter(roomAdapter);
    }

    // ==========================================
    // MENGAMBIL KAMAR DARI MYSQL
    // ==========================================

    private void loadRooms() {

        if (property == null) return;

        apiService.getRooms(property.id)
                .enqueue(new Callback<RoomResponse>() {

                    @Override
                    public void onResponse(
                            Call<RoomResponse> call,
                            Response<RoomResponse> response
                    ) {

                        if (!response.isSuccessful()
                                || response.body() == null
                                || !response.body().success) {

                            Toast.makeText(
                                    PropertyDetailActivity.this,
                                    "Gagal mengambil kamar dari server",
                                    Toast.LENGTH_SHORT
                            ).show();

                            showCachedRooms();
                            return;
                        }

                        List<RoomUnit> rooms = response.body().rooms;

                        if (rooms == null) {
                            rooms = new ArrayList<>();
                        }

                        // Hapus cache lama untuk properti ini
                        db.roomUnitDao().deleteByProperty(property.id);

                        // Simpan data MySQL ke cache lokal
                        for (RoomUnit room : rooms) {

                            db.roomUnitDao().insertFromServer(room);
                        }

                        // Tampilkan data kamar dari MySQL
                        roomAdapter.setItems(rooms);

                        updateEmptyRoomVisibility(rooms);
                    }

                    @Override
                    public void onFailure(
                            Call<RoomResponse> call,
                            Throwable t
                    ) {

                        Toast.makeText(
                                PropertyDetailActivity.this,
                                "Koneksi kamar gagal: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();

                        // Jika server tidak tersedia,
                        // gunakan cache lokal
                        showCachedRooms();
                    }
                });
    }

    // ==========================================
    // MENAMPILKAN CACHE KAMAR
    // ==========================================

    private void showCachedRooms() {

        if (property == null) return;

        List<RoomUnit> rooms =
                db.roomUnitDao().getByProperty(property.id);

        roomAdapter.setItems(rooms);

        updateEmptyRoomVisibility(rooms);
    }

    // ==========================================
    // STATUS KAMAR KOSONG / TERSEDIA
    // ==========================================

    private void updateEmptyRoomVisibility(
            List<RoomUnit> rooms
    ) {

        findViewById(R.id.tvEmptyRoom).setVisibility(
                rooms.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );
    }

    // ==========================================
    // KOMPAS KIBLAT
    // ==========================================

    private void setupCompass() {

        imgNeedle = findViewById(R.id.imgNeedle);

        tvQiblaDirection =
                findViewById(R.id.tvQiblaDirection);

        tvQiblaInfo =
                findViewById(R.id.tvQiblaInfo);

        if (property.latitude == 0
                && property.longitude == 0) {

            tvQiblaInfo.setText(
                    "Lokasi penginapan belum diatur, arah kiblat tidak bisa dihitung."
            );

            imgNeedle.setVisibility(View.GONE);

            return;
        }

        imgNeedle.setVisibility(View.VISIBLE);

        double qibla =
                QiblaCalculator.calculateQiblaBearing(
                        property.latitude,
                        property.longitude
                );

        tvQiblaDirection.setText(
                String.format(
                        Locale.US,
                        "Arah kiblat dari sini: %.0f° (%s)",
                        qibla,
                        QiblaCalculator.cardinalDirection(qibla)
                )
        );

        compass = new CompassSensorManager(
                this,
                (trueAzimuth, accuracy) -> {

                    float needle = (float) (
                            (qibla - trueAzimuth + 360) % 360
                    );

                    imgNeedle.setRotation(needle);
                }
        );

        compass.updateDeclination(
                property.latitude,
                property.longitude
        );

        compass.start();
    }

    // ==========================================
    // LIFECYCLE
    // ==========================================

    @Override
    protected void onResume() {
        super.onResume();

        if (compass != null) {
            compass.start();
        }

        if (property != null && reviewAdapter != null) {
            loadReviews();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (compass != null) {
            compass.stop();
        }
    }

    // ==========================================
    // REVIEW & AI
    // ==========================================

    private void setupReviews() {

        tvAvgRating = findViewById(R.id.tvAvgRating);
        tvAiSummary = findViewById(R.id.tvAiSummary);
        btnAskAi = findViewById(R.id.btnAskAi);

        RecyclerView rvReviews = findViewById(R.id.rvReviews);

        // Adapter sekarang menampilkan data review dari API/MySQL.
        reviewAdapter = new ReviewAdapter();

        rvReviews.setLayoutManager(new LinearLayoutManager(this));
        rvReviews.setAdapter(reviewAdapter);
        rvReviews.setNestedScrollingEnabled(false);

        aiService = new AiSummaryService(BuildConfigHolder.aiApiKey(this));

        btnAskAi.setOnClickListener(v -> {

            if (property == null) {
                Toast.makeText(this, "Detail properti belum dimuat", Toast.LENGTH_SHORT).show();
                return;
            }

            if (reviewItems.isEmpty()) {
                Toast.makeText(this, "Belum ada review untuk dirangkum", Toast.LENGTH_SHORT).show();
                return;
            }

            tvAiSummary.setText("AI sedang merangkum review...");
            tvAiSummary.setVisibility(View.VISIBLE);

            // AiSummaryService menggunakan model Review lokal,
            // jadi data dari API dipetakan ke model tersebut hanya untuk proses ringkasan.
            List<Review> reviewsForAi = new ArrayList<>();

            for (ReviewListResponse.ReviewData item : reviewItems) {
                Review review = new Review();
                review.rating = item.rating;
                review.comment = item.comment;
                reviewsForAi.add(review);
            }

            aiService.summarizeReviews(
                    reviewsForAi,
                    property.name,
                    (summary, fromAi) -> {
                        tvAiSummary.setText(
                                (fromAi ? "Ringkasan AI: " : "Ringkasan: ") + summary
                        );
                        tvAiSummary.setVisibility(View.VISIBLE);
                    }
            );
        });
    }

    // Mengambil review dari API PHP, bukan dari Room/SQLite.
    private void loadReviews() {

        if (property == null || reviewAdapter == null) {
            return;
        }

        apiService.getPropertyReviews(property.id)
                .enqueue(new Callback<ReviewListResponse>() {

                    @Override
                    public void onResponse(
                            Call<ReviewListResponse> call,
                            Response<ReviewListResponse> response
                    ) {

                        if (!response.isSuccessful() || response.body() == null
                                || !response.body().success) {

                            String message = "Gagal mengambil review dari server (HTTP "
                                    + response.code() + ")";

                            if (response.body() != null && response.body().message != null) {
                                message = response.body().message;
                            }

                            Toast.makeText(
                                    PropertyDetailActivity.this,
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();
                            return;
                        }

                        ReviewListResponse result = response.body();

                        reviewItems.clear();
                        if (result.reviews != null) {
                            reviewItems.addAll(result.reviews);
                        }

                        reviewAdapter.setItems(reviewItems);

                        findViewById(R.id.tvEmptyReview).setVisibility(
                                reviewItems.isEmpty() ? View.VISIBLE : View.GONE
                        );

                        if (!reviewItems.isEmpty()) {
                            double totalRating = 0;

                            for (ReviewListResponse.ReviewData item : reviewItems) {
                                totalRating += item.rating;
                            }

                            double average = totalRating / reviewItems.size();

                            tvAvgRating.setText(String.format(
                                    Locale.US,
                                    "%.1f Rating (%d review)",
                                    average,
                                    reviewItems.size()
                            ));
                            tvAvgRating.setVisibility(View.VISIBLE);
                        } else {
                            tvAvgRating.setVisibility(View.GONE);
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ReviewListResponse> call,
                            Throwable t
                    ) {
                        Toast.makeText(
                                PropertyDetailActivity.this,
                                "Koneksi review gagal: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

}

package com.example.staysync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.adapter.GuestRoomAdapter;
import com.example.staysync.adapter.ReviewAdapter;
import com.example.staysync.utils.BuildConfigHolder;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Property;
import com.example.staysync.model.Review;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.model.Wishlist;
import com.example.staysync.utils.AiSummaryService;
import com.example.staysync.utils.CompassSensorManager;
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.LocationHelper;
import com.example.staysync.utils.QiblaCalculator;
import com.example.staysync.utils.SessionManager;

import java.io.File;
import java.util.List;
import java.util.Locale;

public class PropertyDetailActivity extends AppCompatActivity {

    private AppDatabase db;
    private SessionManager session;
    private Property property;
    private ImageView btnFavorite;

    // Kompas kiblat
    private View compassCard;
    private ImageView imgNeedle;
    private TextView tvQiblaDirection, tvQiblaInfo;
    private CompassSensorManager compass;

    // Review & AI
    private ReviewAdapter reviewAdapter;
    private TextView tvAvgRating, tvAiSummary;
    private View btnAskAi;
    private AiSummaryService aiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_property_detail);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        int propertyId = getIntent().getIntExtra("property_id", -1);
        property = db.propertyDao().getById(propertyId);
        if (property == null) {
            finish();
            return;
        }

        ((TextView) findViewById(R.id.tvName)).setText(property.name);
        ((TextView) findViewById(R.id.tvAddress)).setText(property.address);
        ((TextView) findViewById(R.id.tvType)).setText(property.type);
        ((TextView) findViewById(R.id.tvPrice)).setText(
                "Mulai " + DateUtil.rupiah(property.pricePerNight) + " / malam");
        ((TextView) findViewById(R.id.tvDescription)).setText(
                (property.description == null || property.description.isEmpty())
                        ? "Belum ada deskripsi." : property.description);

        ImageView img = findViewById(R.id.imgProperty);
        if (property.photoPath != null && !property.photoPath.isEmpty()) {
            Glide.with(this).load(new File(property.photoPath)).into(img);
        }

        btnFavorite = findViewById(R.id.btnFavorite);
        updateFavoriteIcon();
        btnFavorite.setOnClickListener(v -> {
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
        });

        findViewById(R.id.btnRoute).setOnClickListener(v ->
                LocationHelper.openRoute(this, property));

        findViewById(R.id.btnViewMap).setOnClickListener(v -> {
            Intent i = new Intent(this, GuestMapActivity.class);
            i.putExtra("focus_property_id", property.id);
            startActivity(i);
        });

        RecyclerView rv = findViewById(R.id.rvRooms);
        GuestRoomAdapter adapter = new GuestRoomAdapter(this, new GuestRoomAdapter.Listener() {
            @Override
            public void onBook(RoomUnit room) {
                Intent i = new Intent(PropertyDetailActivity.this, BookingActivity.class);
                i.putExtra("property_id", property.id);
                i.putExtra("room_id", room.id);
                startActivity(i);
            }

            @Override
            public void onViewMedia(RoomUnit room) {
                Intent i = new Intent(PropertyDetailActivity.this, RoomMediaActivity.class);
                i.putExtra("room_id", room.id);
                i.putExtra("room_name", room.name);
                i.putExtra("read_only", true);
                startActivity(i);
            }
        });
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        List<RoomUnit> rooms = db.roomUnitDao().getByProperty(property.id);
        adapter.setItems(rooms);
        findViewById(R.id.tvEmptyRoom).setVisibility(rooms.isEmpty() ? View.VISIBLE : View.GONE);

        setupCompass();
        setupReviews();
    }

    // ---------- Kompas kiblat ----------

    private void setupCompass() {
        compassCard = findViewById(R.id.cardCompass);
        imgNeedle = findViewById(R.id.imgNeedle);
        tvQiblaDirection = findViewById(R.id.tvQiblaDirection);
        tvQiblaInfo = findViewById(R.id.tvQiblaInfo);

        if (property.latitude == 0 && property.longitude == 0) {
            tvQiblaInfo.setText("Lokasi penginapan belum diatur, arah kiblat tidak bisa dihitung.");
            imgNeedle.setVisibility(View.GONE);
            return;
        }

        double qibla = QiblaCalculator.calculateQiblaBearing(property.latitude, property.longitude);
        tvQiblaDirection.setText(String.format(Locale.US,
                "Arah kiblat dari sini: %.0f° (%s)",
                qibla, QiblaCalculator.cardinalDirection(qibla)));

        compass = new CompassSensorManager(this, (trueAzimuth, accuracy) -> {
            float needle = (float) ((qibla - trueAzimuth + 360) % 360);
            imgNeedle.setRotation(-needle);
        });
        compass.updateDeclination(property.latitude, property.longitude);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (compass != null && property != null
                && !(property.latitude == 0 && property.longitude == 0)) {
            compass.start();
        }
        loadReviews();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (compass != null) compass.stop();
    }

    // ---------- Review & AI ----------

    private void setupReviews() {
        tvAvgRating = findViewById(R.id.tvAvgRating);
        tvAiSummary = findViewById(R.id.tvAiSummary);
        btnAskAi = findViewById(R.id.btnAskAi);

        RecyclerView rvReviews = findViewById(R.id.rvReviews);
        reviewAdapter = new ReviewAdapter(this);
        rvReviews.setLayoutManager(new LinearLayoutManager(this));
        rvReviews.setAdapter(reviewAdapter);
        rvReviews.setNestedScrollingEnabled(false);

        aiService = new AiSummaryService(BuildConfigHolder.aiApiKey(this));

        btnAskAi.setOnClickListener(v -> {
            tvAiSummary.setText("AI sedang merangkum review...");
            tvAiSummary.setVisibility(View.VISIBLE);
            List<Review> reviews = db.reviewDao().getByProperty(property.id);
            aiService.summarizeReviews(reviews, property.name, (summary, fromAi) -> {
                tvAiSummary.setText((fromAi ? "Ringkasan AI: " : "Ringkasan: ") + summary);
                tvAiSummary.setVisibility(View.VISIBLE);
            });
        });
    }

    private void loadReviews() {
        List<Review> reviews = db.reviewDao().getByProperty(property.id);
        reviewAdapter.setItems(reviews);
        findViewById(R.id.tvEmptyReview).setVisibility(
                reviews.isEmpty() ? View.VISIBLE : View.GONE);

        Double avg = db.reviewDao().avgRating(property.id);
        if (avg != null && reviews.size() > 0) {
            tvAvgRating.setText(String.format(Locale.US, "%.1f Rating (%d review)",
                    avg, reviews.size()));
            tvAvgRating.setVisibility(View.VISIBLE);
        } else {
            tvAvgRating.setVisibility(View.GONE);
        }
    }

    private void updateFavoriteIcon() {
        boolean fav = db.wishlistDao().count(session.getUserId(), property.id) > 0;
        btnFavorite.setImageResource(fav ? R.drawable.ic_heart_filled : R.drawable.ic_heart);
    }
}
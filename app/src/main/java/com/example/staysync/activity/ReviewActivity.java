package com.example.staysync.activity;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Booking;
import com.example.staysync.model.Payment;
import com.example.staysync.model.Property;
import com.example.staysync.model.Review;
import com.example.staysync.utils.DialogUtil;
import com.example.staysync.utils.ImageUtil;
import com.example.staysync.utils.SessionManager;

import java.io.File;
import java.util.Locale;

/**
 * Review dan rating penginapan (hanya untuk pesanan berstatus SELESAI).
 * Foto review diambil dari kamera (opsional).
 *
 * Sensor cahaya: memantau pencahayaan sekitar — kalau terlalu gelap,
 * pengguna diperingatkan sebelum memotret supaya foto review tetap jelas.
 */
public class ReviewActivity extends AppCompatActivity
        implements SensorEventListener {

    /** Batas lux: di bawah ini foto berisiko gelap. */
    private static final float DARK_LUX = 50f;
    /** Batas lux: di atas ini kondisi ideal untuk memotret. */
    private static final float BRIGHT_LUX = 300f;

    private AppDatabase db;
    private SessionManager session;
    private Booking booking;
    private Property property;

    private RatingBar ratingBar;
    private TextView etComment;
    private ImageView imgPhoto;

    private File pendingPhotoFile;
    private String photoPath = "";
    private ActivityResultLauncher<Uri> cameraLauncher;

    // Sensor cahaya untuk kualitas foto review
    private SensorManager sensorManager;
    private Sensor lightSensor;
    private TextView tvLightHint;
    private float lastLux = -1f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_review);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        booking = db.bookingDao().getById(getIntent().getIntExtra("booking_id", -1));
        if (booking == null) {
            finish();
            return;
        }
        property = db.propertyDao().getById(booking.propertyId);

        // Review hanya boleh untuk pesanan SELESAI
        if (!Booking.STATUS_SELESAI.equals(booking.status)) {
            Toast.makeText(this, "Review hanya bisa dibuat untuk pesanan selesai", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // Satu pesanan hanya boleh satu review
        if (db.reviewDao().getByBooking(booking.id) != null) {
            Toast.makeText(this, "Pesanan ini sudah direview", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        TextView tvProperty = findViewById(R.id.tvProperty);
        tvProperty.setText(property != null ? property.name : "Penginapan");

        ratingBar = findViewById(R.id.ratingBar);
        etComment = findViewById(R.id.etComment);
        imgPhoto = findViewById(R.id.imgPhoto);
        tvLightHint = findViewById(R.id.tvLightHint);

        // Sensor cahaya: hint kualitas foto sebelum memotret
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
        }
        if (lightSensor == null) {
            tvLightHint.setVisibility(View.GONE);
        } else {
            tvLightHint.setVisibility(View.VISIBLE);
            tvLightHint.setText("💡 Membaca sensor cahaya sekitar...");
        }

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(), success -> {
                    if (success && pendingPhotoFile != null) {
                        photoPath = pendingPhotoFile.getAbsolutePath();
                        Glide.with(this).load(new File(photoPath)).into(imgPhoto);
                        imgPhoto.setVisibility(View.VISIBLE);
                    }
                });

        findViewById(R.id.btnTakePhoto).setOnClickListener(v -> {
            // Sensor cahaya: ingatkan kalau ruangan terlalu gelap untuk foto review
            if (lastLux >= 0 && lastLux < DARK_LUX) {
                Toast.makeText(this, "Cahaya sekitar redup (" + Math.round(lastLux)
                        + " lux). Foto bisa gelap — pertimbangkan menyalakan lampu.", Toast.LENGTH_LONG).show();
            }
            pendingPhotoFile = ImageUtil.createImageFile(this);
            Uri uri = FileProvider.getUriForFile(this,
                    getPackageName() + ".fileprovider", pendingPhotoFile);
            cameraLauncher.launch(uri);
        });

        findViewById(R.id.btnSubmitReview).setOnClickListener(v -> submit());
    }

    // ---- Sensor cahaya (kualitas foto review) ----

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor.getType() != Sensor.TYPE_LIGHT) return;
        lastLux = event.values[0];
        renderLightHint();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // tidak dipakai
    }

    /** Tampilkan kondisi cahaya sebagai petunjuk kecil di bawah tombol foto. */
    private void renderLightHint() {
        if (tvLightHint == null || lightSensor == null) return;
        tvLightHint.setVisibility(View.VISIBLE);
        if (lastLux < 0) {
            tvLightHint.setText("💡 Membaca sensor cahaya sekitar...");
            tvLightHint.setTextColor(0xFF6D4C00);
            return;
        }
        int luxInt = Math.round(lastLux);
        if (lastLux < DARK_LUX) {
            tvLightHint.setText(String.format(Locale.US, "💡 Cahaya redup (%d lux) — foto berisiko gelap", luxInt));
            tvLightHint.setTextColor(0xFFC62828);
        } else if (lastLux < BRIGHT_LUX) {
            tvLightHint.setText(String.format(Locale.US, "💡 Cahaya cukup (%d lux) untuk foto", luxInt));
            tvLightHint.setTextColor(0xFF6D4C00);
        } else {
            tvLightHint.setText(String.format(Locale.US, "💡 Cahaya terang (%d lux) — kondisi ideal untuk foto", luxInt));
            tvLightHint.setTextColor(0xFF2E7D32);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null && lightSensor != null) {
            sensorManager.registerListener(this, lightSensor,
                    SensorManager.SENSOR_DELAY_NORMAL);
        }
        renderLightHint();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) sensorManager.unregisterListener(this, lightSensor);
    }

    private void submit() {
        int rating = (int) ratingBar.getRating();
        if (rating < 1) {
            Toast.makeText(this, "Berikan minimal 1 bintang", Toast.LENGTH_SHORT).show();
            return;
        }

        String comment = etComment.getText().toString().trim();
        if (comment.isEmpty()) {
            etComment.setError("Tulis kesan Anda selama menginap");
            return;
        }

        Review review = new Review();
        review.propertyId = booking.propertyId;
        review.bookingId = booking.id;
        review.guestId = session.getUserId();
        review.rating = rating;
        review.comment = comment;
        review.photoPath = photoPath;
        review.createdAt = System.currentTimeMillis();
        db.reviewDao().insert(review);

        DialogUtil.showAlert(this, "Terima kasih!", "Review Anda tersimpan.", this::finish);
    }
}

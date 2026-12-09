package com.example.staysync.activity;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Booking;
import com.example.staysync.model.Payment;
import com.example.staysync.model.Property;
import com.example.staysync.model.Review;
import com.example.staysync.utils.ImageUtil;
import com.example.staysync.utils.SessionManager;

import java.io.File;

/**
 * Review dan rating penginapan (hanya untuk pesanan berstatus SELESAI).
 * Foto review diambil dari kamera (opsional).
 */
public class ReviewActivity extends AppCompatActivity {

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

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(), success -> {
                    if (success && pendingPhotoFile != null) {
                        photoPath = pendingPhotoFile.getAbsolutePath();
                        Glide.with(this).load(new File(photoPath)).into(imgPhoto);
                        imgPhoto.setVisibility(View.VISIBLE);
                    }
                });

        findViewById(R.id.btnTakePhoto).setOnClickListener(v -> {
            pendingPhotoFile = ImageUtil.createImageFile(this);
            Uri uri = FileProvider.getUriForFile(this,
                    getPackageName() + ".fileprovider", pendingPhotoFile);
            cameraLauncher.launch(uri);
        });

        findViewById(R.id.btnSubmitReview).setOnClickListener(v -> submit());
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

        new AlertDialog.Builder(this)
                .setTitle("Terima kasih!")
                .setMessage("Review Anda tersimpan.")
                .setCancelable(false)
                .setPositiveButton("OK", (d, w) -> finish())
                .show();
    }
}

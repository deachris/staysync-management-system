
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
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.BookingListResponse;
import com.example.staysync.network.ReviewCreateResponse;
import com.example.staysync.utils.DialogUtil;
import com.example.staysync.utils.ImageUtil;
import com.example.staysync.utils.SessionManager;

import org.json.JSONObject;

import java.io.File;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ReviewActivity extends BaseActivity
        implements SensorEventListener {

    private static final float DARK_LUX = 50f;
    private static final float BRIGHT_LUX = 300f;

    private SessionManager session;
    private ApiService apiService;

    private BookingListResponse.BookingData booking;

    private RatingBar ratingBar;
    private TextView etComment;
    private ImageView imgPhoto;
    private TextView tvLightHint;

    private File pendingPhotoFile;
    private String photoPath = "";

    private ActivityResultLauncher<Uri> cameraLauncher;

    private SensorManager sensorManager;
    private Sensor lightSensor;
    private float lastLux = -1f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_review);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        session = new SessionManager(this);

        apiService = ApiClient.getClient()
                .create(ApiService.class);

        ratingBar = findViewById(R.id.ratingBar);
        etComment = findViewById(R.id.etComment);
        imgPhoto = findViewById(R.id.imgPhoto);
        tvLightHint = findViewById(R.id.tvLightHint);

        setupLightSensor();
        setupCamera();

        findViewById(R.id.btnSubmitReview)
                .setOnClickListener(v -> submit());

        loadBookingFromServer();
    }

    // ==========================================
    // MENGAMBIL BOOKING DARI SERVER
    // ==========================================

    private void loadBookingFromServer() {

        int bookingId = getIntent()
                .getIntExtra("booking_id", -1);

        if (bookingId <= 0) {
            Toast.makeText(this,
                    "ID booking tidak valid",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        apiService.getMyBookings(
                "Bearer " + session.getToken()
        ).enqueue(new Callback<BookingListResponse>() {

            @Override
            public void onResponse(
                    Call<BookingListResponse> call,
                    Response<BookingListResponse> response
            ) {

                if (!response.isSuccessful()
                        || response.body() == null
                        || !response.body().success) {

                    Toast.makeText(
                            ReviewActivity.this,
                            "Gagal mengambil booking dari server",
                            Toast.LENGTH_LONG
                    ).show();

                    finish();
                    return;
                }

                BookingListResponse result = response.body();

                booking = null;

                if (result.bookings != null) {
                    for (BookingListResponse.BookingData item
                            : result.bookings) {

                        if (item.id == bookingId) {
                            booking = item;
                            break;
                        }
                    }
                }

                if (booking == null) {
                    Toast.makeText(
                            ReviewActivity.this,
                            "Booking tidak ditemukan",
                            Toast.LENGTH_LONG
                    ).show();

                    finish();
                    return;
                }

                if (!"SELESAI".equals(booking.status)) {
                    Toast.makeText(
                            ReviewActivity.this,
                            "Review hanya bisa dibuat untuk pesanan selesai",
                            Toast.LENGTH_LONG
                    ).show();

                    finish();
                    return;
                }

                if (booking.has_review) {
                    Toast.makeText(
                            ReviewActivity.this,
                            "Pesanan ini sudah memiliki review",
                            Toast.LENGTH_LONG
                    ).show();

                    finish();
                    return;
                }

                TextView tvProperty =
                        findViewById(R.id.tvProperty);

                tvProperty.setText(
                        booking.property_name != null
                                ? booking.property_name
                                : "Penginapan"
                );
            }

            @Override
            public void onFailure(
                    Call<BookingListResponse> call,
                    Throwable t
            ) {
                Toast.makeText(
                        ReviewActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();

                finish();
            }
        });
    }

    // ==========================================
    // KAMERA
    // ==========================================

    private void setupCamera() {

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {

                    if (success && pendingPhotoFile != null) {

                        photoPath = pendingPhotoFile.getAbsolutePath();

                        Glide.with(this)
                                .load(pendingPhotoFile)
                                .into(imgPhoto);

                        imgPhoto.setVisibility(View.VISIBLE);
                    }
                }
        );

        findViewById(R.id.btnTakePhoto)
                .setOnClickListener(v -> {

                    if (lastLux >= 0 && lastLux < DARK_LUX) {
                        Toast.makeText(
                                this,
                                "Cahaya sekitar redup. Foto mungkin gelap.",
                                Toast.LENGTH_LONG
                        ).show();
                    }

                    pendingPhotoFile =
                            ImageUtil.createImageFile(this);

                    Uri uri = FileProvider.getUriForFile(
                            this,
                            getPackageName() + ".fileprovider",
                            pendingPhotoFile
                    );

                    cameraLauncher.launch(uri);
                });
    }

    // ==========================================
    // SENSOR CAHAYA
    // ==========================================

    private void setupLightSensor() {

        sensorManager = (SensorManager)
                getSystemService(SENSOR_SERVICE);

        if (sensorManager != null) {
            lightSensor = sensorManager.getDefaultSensor(
                    Sensor.TYPE_LIGHT
            );
        }

        if (lightSensor == null) {
            tvLightHint.setVisibility(View.GONE);
        } else {
            tvLightHint.setVisibility(View.VISIBLE);
            tvLightHint.setText(
                    "Membaca sensor cahaya sekitar..."
            );
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {

        if (event == null
                || event.sensor.getType() != Sensor.TYPE_LIGHT) {
            return;
        }

        lastLux = event.values[0];
        renderLightHint();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void renderLightHint() {

        if (tvLightHint == null || lightSensor == null) {
            return;
        }

        if (lastLux < 0) {
            tvLightHint.setText(
                    "Membaca sensor cahaya sekitar..."
            );
        } else if (lastLux < DARK_LUX) {

            tvLightHint.setText(
                    "Cahaya redup, foto berisiko gelap"
            );

            tvLightHint.setTextColor(0xFFC62828);

        } else if (lastLux < BRIGHT_LUX) {

            tvLightHint.setText(
                    "Cahaya cukup untuk foto"
            );

            tvLightHint.setTextColor(0xFF6D4C00);

        } else {

            tvLightHint.setText(
                    "Cahaya terang, kondisi ideal untuk foto"
            );

            tvLightHint.setTextColor(0xFF2E7D32);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (sensorManager != null && lightSensor != null) {
            sensorManager.registerListener(
                    this,
                    lightSensor,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    // ==========================================
    // MENGIRIM REVIEW KE MYSQL
    // ==========================================

    private void submit() {

        if (booking == null) {
            Toast.makeText(
                    this,
                    "Data booking belum tersedia",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        int rating = (int) ratingBar.getRating();

        if (rating < 1 || rating > 5) {
            Toast.makeText(
                    this,
                    "Berikan rating 1 sampai 5 bintang",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String comment = etComment.getText()
                .toString()
                .trim();

        if (comment.isEmpty()) {
            etComment.setError(
                    "Tulis kesan Anda selama menginap"
            );
            return;
        }

        findViewById(R.id.btnSubmitReview)
                .setEnabled(false);

        MediaType textType =
                MediaType.parse("text/plain");

        RequestBody bookingIdBody =
                RequestBody.create(
                        textType,
                        String.valueOf(booking.id)
                );

        RequestBody ratingBody =
                RequestBody.create(
                        textType,
                        String.valueOf(rating)
                );

        RequestBody commentBody =
                RequestBody.create(
                        textType,
                        comment
                );

        MultipartBody.Part photoPart = null;

        if (pendingPhotoFile != null
                && pendingPhotoFile.exists()) {

            RequestBody photoBody =
                    RequestBody.create(
                            MediaType.parse("image/jpeg"),
                            pendingPhotoFile
                    );

            photoPart = MultipartBody.Part.createFormData(
                    "photo",
                    pendingPhotoFile.getName(),
                    photoBody
            );
        }

        apiService.createReview(
                "Bearer " + session.getToken(),
                bookingIdBody,
                ratingBody,
                commentBody,
                photoPart
        ).enqueue(new Callback<ReviewCreateResponse>() {

            @Override
            public void onResponse(
                    Call<ReviewCreateResponse> call,
                    Response<ReviewCreateResponse> response
            ) {

                findViewById(R.id.btnSubmitReview)
                        .setEnabled(true);

                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().success) {

                    DialogUtil.showAlert(
                            ReviewActivity.this,
                            "Terima kasih!",
                            "Review berhasil disimpan ke database.",
                            () -> finish()
                    );

                } else {

                    String message =
                            getErrorMessage(response);

                    Toast.makeText(
                            ReviewActivity.this,
                            message,
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<ReviewCreateResponse> call,
                    Throwable t
            ) {

                findViewById(R.id.btnSubmitReview)
                        .setEnabled(true);

                Toast.makeText(
                        ReviewActivity.this,
                        "Gagal mengirim review: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private String getErrorMessage(
            Response<ReviewCreateResponse> response
    ) {

        try {
            if (response.errorBody() != null) {

                JSONObject json = new JSONObject(
                        response.errorBody().string()
                );

                return json.optString(
                        "message",
                        "Gagal menyimpan review"
                );
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return "Gagal menyimpan review. HTTP "
                + response.code();
    }
}

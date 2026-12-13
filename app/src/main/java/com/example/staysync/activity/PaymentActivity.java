
package com.example.staysync.activity;

import android.animation.ObjectAnimator;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.ProgressBar;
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
import com.example.staysync.network.PaymentUploadResponse;
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.DialogUtil;
import com.example.staysync.utils.ImageUtil;
import com.example.staysync.utils.SessionManager;

import java.io.File;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PaymentActivity extends BaseActivity
        implements SensorEventListener {

    // ==========================================
    // KONFIGURASI PEMBAYARAN
    // ==========================================

    public static final long DEADLINE_MILLIS =
            24L * 60 * 60 * 1000;

    public static final String BANK_NAME =
            "Bank Rakyat Indonesia (BRI)";

    public static final String ACCOUNT_NUMBER =
            "0123456789012";

    public static final String ACCOUNT_HOLDER =
            "StaySync Accommodation";

    // Harus sama dengan BASE_URL ApiClient
    private static final String API_BASE_URL =
            "http://10.160.242.113/staysync_api/";

    // ==========================================
    // API DAN SESSION
    // ==========================================

    private SessionManager session;
    private ApiService apiService;

    // Data booking berasal dari MySQL
    private BookingListResponse.BookingData booking;

    private int bookingId;

    // ==========================================
    // KOMPONEN UI
    // ==========================================

    private TextView tvAmount;
    private TextView tvDeadline;
    private TextView tvStatus;
    private TextView tvBank;
    private TextView tvAccount;
    private TextView tvCode;

    private ProgressBar progressTime;

    private ImageView imgProof;

    private View btnUpload;
    private View btnCamera;
    private View btnGallery;
    private View btnSubmitProof;

    // ==========================================
    // FOTO BUKTI TRANSFER
    // ==========================================

    private File pendingPhotoFile;

    private String proofPath = "";

    private ActivityResultLauncher<Uri> cameraLauncher;

    private ActivityResultLauncher<String> galleryLauncher;

    // ==========================================
    // COUNTDOWN
    // ==========================================

    private CountDownTimer countdown;

    // ==========================================
    // SENSOR PROXIMITY
    // ==========================================

    private SensorManager sensorManager;

    private Sensor proximitySensor;

    private boolean accountMasked = false;

    // Mencegah request API berulang
    private boolean isLoading = false;

    // ==========================================
    // ON CREATE
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_payment);

        // Tombol kembali
        findViewById(R.id.btnBack).setOnClickListener(v ->
                finish()
        );

        // Inisialisasi session
        session = new SessionManager(this);

        // Inisialisasi API
        apiService = ApiClient.getClient()
                .create(ApiService.class);

        // Mengambil ID booking dari Intent
        bookingId = getIntent()
                .getIntExtra("booking_id", -1);

        if (bookingId <= 0) {
            showMessageAndFinish(
                    "ID pesanan tidak valid"
            );
            return;
        }

        // ======================================
        // INISIALISASI VIEW
        // ======================================

        tvCode = findViewById(R.id.tvCode);

        tvAmount = findViewById(R.id.tvAmount);

        tvDeadline = findViewById(R.id.tvDeadline);

        tvStatus = findViewById(R.id.tvStatus);

        tvBank = findViewById(R.id.tvBank);

        tvAccount = findViewById(R.id.tvAccount);

        progressTime = findViewById(R.id.progressTime);

        imgProof = findViewById(R.id.imgProof);

        btnUpload = findViewById(R.id.btnUploadProof);

        btnCamera = findViewById(R.id.btnCamera);

        btnGallery = findViewById(R.id.btnGallery);

        btnSubmitProof = findViewById(R.id.btnSubmitProof);

        // Sembunyikan tombol sampai data server dimuat
        btnUpload.setVisibility(View.GONE);

        btnCamera.setVisibility(View.GONE);

        btnGallery.setVisibility(View.GONE);

        btnSubmitProof.setVisibility(View.GONE);

        // ======================================
        // INFORMASI REKENING
        // ======================================

        tvBank.setText(BANK_NAME);

        renderAccountPrivacy();

        View.OnClickListener togglePrivacy = v -> {

            accountMasked = !accountMasked;

            renderAccountPrivacy();

        };

        tvAccount.setOnClickListener(togglePrivacy);

        View hintView = findViewById(R.id.tvPrivacyHint);

        if (hintView != null) {
            hintView.setOnClickListener(togglePrivacy);
        }

        // ======================================
        // SENSOR PROXIMITY
        // ======================================

        sensorManager = (SensorManager)
                getSystemService(SENSOR_SERVICE);

        if (sensorManager != null) {

            proximitySensor = sensorManager.getDefaultSensor(
                    Sensor.TYPE_PROXIMITY
            );

        }

        // ======================================
        // KAMERA
        // ======================================

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),

                success -> {

                    if (success && pendingPhotoFile != null) {

                        proofPath =
                                pendingPhotoFile.getAbsolutePath();

                        showProof();

                    }

                }
        );

        // ======================================
        // GALERI
        // ======================================

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),

                uri -> {

                    if (uri != null) {

                        String path =
                                ImageUtil.copyUriToInternal(
                                        this,
                                        uri
                                );

                        if (path != null) {

                            proofPath = path;

                            showProof();

                        } else {

                            Toast.makeText(
                                    this,
                                    "Gagal membaca gambar",
                                    Toast.LENGTH_SHORT
                            ).show();

                        }

                    }

                }
        );

        // ======================================
        // EVENT TOMBOL
        // ======================================

        btnCamera.setOnClickListener(v -> openCamera());

        btnGallery.setOnClickListener(v ->
                galleryLauncher.launch("image/*")
        );

        btnSubmitProof.setOnClickListener(v ->
                submitProof()
        );

        // ======================================
        // AMBIL DATA BOOKING DARI SERVER
        // ======================================

        loadBookingFromServer();

    }

    // ==========================================
    // ON RESUME
    // ==========================================

    @Override
    protected void onResume() {
        super.onResume();

        if (sensorManager != null
                && proximitySensor != null) {

            sensorManager.registerListener(
                    this,
                    proximitySensor,
                    SensorManager.SENSOR_DELAY_NORMAL
            );

        }

        // Refresh data dari server
        if (bookingId > 0 && booking != null) {
            loadBookingFromServer();
        }

    }

    // ==========================================
    // ON PAUSE
    // ==========================================

    @Override
    protected void onPause() {
        super.onPause();

        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }

        accountMasked = false;

        renderAccountPrivacy();

        stopCountdown();

    }

    // ==========================================
    // MENGAMBIL BOOKING DARI MYSQL
    // ==========================================

    private void loadBookingFromServer() {

        String token = session.getToken();

        if (token == null || token.trim().isEmpty()) {

            showMessageAndFinish(
                    "Sesi login tidak ditemukan. Silakan login kembali."
            );

            return;

        }

        if (isLoading) {
            return;
        }

        isLoading = true;

        apiService.getMyBookings(
                "Bearer " + token

        ).enqueue(new Callback<BookingListResponse>() {

            @Override
            public void onResponse(
                    Call<BookingListResponse> call,
                    Response<BookingListResponse> response
            ) {

                isLoading = false;

                BookingListResponse result = response.body();

                if (!response.isSuccessful()
                        || result == null
                        || !result.success
                        || result.bookings == null) {

                    showMessageAndFinish(
                            "Gagal mengambil data pesanan dari server. HTTP "
                                    + response.code()
                    );

                    return;

                }

                booking = null;

                // Cari booking berdasarkan ID MySQL
                for (
                        BookingListResponse.BookingData item
                        : result.bookings
                ) {

                    if (item != null && item.id == bookingId) {

                        booking = item;

                        break;

                    }

                }

                // Booking tidak ditemukan
                if (booking == null) {

                    showMessageAndFinish(
                            "Pesanan tidak ditemukan pada akun Guest ini."
                    );

                    return;

                }

                // Tampilkan data booking
                renderBooking();

            }

            @Override
            public void onFailure(
                    Call<BookingListResponse> call,
                    Throwable t
            ) {

                isLoading = false;

                Toast.makeText(
                        PaymentActivity.this,
                        "Koneksi ke server gagal: "
                                + errorMessage(t),
                        Toast.LENGTH_LONG
                ).show();

            }

        });

    }

    // ==========================================
    // MENAMPILKAN DATA BOOKING
    // ==========================================

    private void renderBooking() {

        tvCode.setText(
                "Pesanan "
                        + bookingCode(booking.id)
                        + " • "
                        + safe(booking.property_name)
                        + " • "
                        + safe(booking.room_name)
        );

        tvAmount.setText(
                DateUtil.rupiah(booking.total_price)
        );

        String paymentStatus = safe(
                booking.payment_status
        );

        tvStatus.setText(
                paymentLabel(paymentStatus)
        );

        // Warna status pembayaran
        if ("DIUPLOAD".equals(paymentStatus)) {

            tvStatus.setTextColor(0xFFB8860B);

        } else if ("DITERIMA".equals(paymentStatus)) {

            tvStatus.setTextColor(0xFF2E7D32);

        } else if ("DITOLAK".equals(paymentStatus)) {

            tvStatus.setTextColor(0xFFC62828);

        } else {

            tvStatus.setTextColor(0xFF37474F);

        }

        // ======================================
        // CEK STATUS BOOKING DAN PAYMENT
        // ======================================

        boolean bookingCanPay =
                "MENUNGGU_PEMBAYARAN".equals(booking.status)
                        || "MENUNGGU_KONFIRMASI".equals(booking.status);

        boolean paymentCanUpload =
                "MENUNGGU".equals(paymentStatus)
                        || "DITOLAK".equals(paymentStatus);

        boolean canUpload =
                bookingCanPay && paymentCanUpload;

        btnUpload.setVisibility(
                canUpload ? View.VISIBLE : View.GONE
        );

        btnCamera.setVisibility(
                canUpload ? View.VISIBLE : View.GONE
        );

        btnGallery.setVisibility(
                canUpload ? View.VISIBLE : View.GONE
        );

        btnUpload.setOnClickListener(v ->

                DialogUtil.showConfirm(
                        this,
                        "Unggah bukti transfer",
                        "Pilih sumber gambar bukti transfer.",
                        "Kamera",
                        "Galeri",
                        () -> btnCamera.performClick(),
                        () -> btnGallery.performClick()
                )

        );

        // ======================================
        // MENAMPILKAN BUKTI TRANSFER DARI SERVER
        // ======================================

        if (booking.proof_path != null
                && !booking.proof_path.trim().isEmpty()) {

            imgProof.setVisibility(View.VISIBLE);

            String imageUrl;

            if (booking.proof_path.startsWith("http")) {

                imageUrl = booking.proof_path;

            } else {

                imageUrl = API_BASE_URL
                        + booking.proof_path;

            }

            Glide.with(this)
                    .load(imageUrl)
                    .into(imgProof);

        } else {

            imgProof.setVisibility(View.GONE);

        }

        // ======================================
        // COUNTDOWN PEMBAYARAN
        // ======================================

        if (canUpload) {

            startCountdown();

        } else {

            stopCountdown();

            tvDeadline.setVisibility(View.GONE);

            progressTime.setVisibility(View.GONE);

        }

    }

    // ==========================================
    // COUNTDOWN PEMBAYARAN
    // ==========================================

    private void startCountdown() {

        stopCountdown();

        // Timestamp dari database menggunakan milidetik
        long createdAt = booking.payment_created_at > 0
                ? booking.payment_created_at
                : booking.created_at;

        long remaining =
                createdAt
                        + DEADLINE_MILLIS
                        - System.currentTimeMillis();

        tvDeadline.setVisibility(View.VISIBLE);

        progressTime.setVisibility(View.VISIBLE);

        if (remaining <= 0) {

            tvDeadline.setText(
                    "Batas waktu pembayaran terlampaui. Silakan periksa status pesanan."
            );

            progressTime.setProgress(0);

            btnUpload.setVisibility(View.GONE);

            btnCamera.setVisibility(View.GONE);

            btnGallery.setVisibility(View.GONE);

            return;

        }

        countdown = new CountDownTimer(
                remaining,
                1000
        ) {

            @Override
            public void onTick(long millisUntilFinished) {

                long h = millisUntilFinished / 3600000;

                long m = (millisUntilFinished % 3600000) / 60000;

                long s = (millisUntilFinished % 60000) / 1000;

                tvDeadline.setText(
                        String.format(
                                Locale.US,
                                "Sisa waktu pembayaran: %02d:%02d:%02d",
                                h,
                                m,
                                s
                        )
                );

                int percent = (int) (
                        millisUntilFinished
                                * 100
                                / DEADLINE_MILLIS
                );

                ObjectAnimator anim =
                        ObjectAnimator.ofInt(
                                progressTime,
                                "progress",
                                percent
                        );

                anim.setDuration(400);

                anim.setInterpolator(
                        new LinearInterpolator()
                );

                anim.start();

            }

            @Override
            public void onFinish() {

                tvDeadline.setText(
                        "Batas waktu pembayaran terlampaui. Silakan periksa status pesanan."
                );

                progressTime.setProgress(0);

                btnUpload.setVisibility(View.GONE);

                btnCamera.setVisibility(View.GONE);

                btnGallery.setVisibility(View.GONE);

                stopCountdown();

            }

        }.start();

    }

    // ==========================================
    // MENGHENTIKAN COUNTDOWN
    // ==========================================

    private void stopCountdown() {

        if (countdown != null) {

            countdown.cancel();

            countdown = null;

        }

    }

    // ==========================================
    // MEMBUKA KAMERA
    // ==========================================

    private void openCamera() {

        pendingPhotoFile =
                ImageUtil.createImageFile(this);

        if (pendingPhotoFile == null) {

            Toast.makeText(
                    this,
                    "Gagal menyiapkan file foto",
                    Toast.LENGTH_SHORT
            ).show();

            return;

        }

        Uri uri = FileProvider.getUriForFile(
                this,
                getPackageName() + ".fileprovider",
                pendingPhotoFile
        );

        cameraLauncher.launch(uri);

    }

    // ==========================================
    // MENAMPILKAN FOTO BUKTI
    // ==========================================

    private void showProof() {

        if (proofPath == null || proofPath.isEmpty()) {
            return;
        }

        imgProof.setVisibility(View.VISIBLE);

        Glide.with(this)
                .load(new File(proofPath))
                .into(imgProof);

        btnSubmitProof.setVisibility(View.VISIBLE);

    }

    // ==========================================
    // UPLOAD BUKTI TRANSFER KE SERVER
    // ==========================================

    private void submitProof() {

        if (booking == null) {

            Toast.makeText(
                    this,
                    "Data pesanan belum dimuat",
                    Toast.LENGTH_SHORT
            ).show();

            return;

        }

        if (proofPath == null || proofPath.isEmpty()) {

            Toast.makeText(
                    this,
                    "Ambil atau pilih foto bukti transfer dulu",
                    Toast.LENGTH_SHORT
            ).show();

            return;

        }

        File proofFile = new File(proofPath);

        if (!proofFile.exists()) {

            Toast.makeText(
                    this,
                    "File bukti transfer tidak ditemukan",
                    Toast.LENGTH_LONG
            ).show();

            return;

        }

        String token = session.getToken();

        if (token == null || token.trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Sesi login tidak ditemukan. Silakan login ulang.",
                    Toast.LENGTH_LONG
            ).show();

            return;

        }

        btnSubmitProof.setEnabled(false);

        Toast.makeText(
                this,
                "Mengunggah bukti transfer...",
                Toast.LENGTH_SHORT
        ).show();

        // ======================================
        // REQUEST BODY BOOKING ID
        // ======================================

        RequestBody bookingIdBody =
                RequestBody.create(
                        MediaType.parse("text/plain"),
                        String.valueOf(booking.id)
                );

        // ======================================
        // REQUEST BODY FILE
        // ======================================

        RequestBody fileBody =
                RequestBody.create(
                        MediaType.parse("image/jpeg"),
                        proofFile
                );

        MultipartBody.Part proofPart =
                MultipartBody.Part.createFormData(
                        "proof",
                        proofFile.getName(),
                        fileBody
                );

        // ======================================
        // REQUEST KE PHP API
        // ======================================

        apiService.uploadPaymentProof(
                "Bearer " + token,
                bookingIdBody,
                proofPart

        ).enqueue(new Callback<PaymentUploadResponse>() {

            @Override
            public void onResponse(
                    Call<PaymentUploadResponse> call,
                    Response<PaymentUploadResponse> response
            ) {

                btnSubmitProof.setEnabled(true);

                PaymentUploadResponse result =
                        response.body();

                if (response.isSuccessful()
                        && result != null
                        && result.success) {

                    stopCountdown();

                    btnSubmitProof.setVisibility(View.GONE);

                    Toast.makeText(
                            PaymentActivity.this,
                            "Bukti pembayaran berhasil dikirim ke server",
                            Toast.LENGTH_LONG
                    ).show();

                    DialogUtil.showAlert(
                            PaymentActivity.this,
                            "Bukti terkirim",
                            "Bukti transfer berhasil diunggah. "
                                    + "Menunggu konfirmasi pemilik.\n"
                                    + "Pesanan: "
                                    + bookingCode(booking.id),

                            () -> {

                                setResult(RESULT_OK);

                                finish();

                            }
                    );

                } else {

                    String message =
                            "Gagal mengunggah bukti pembayaran";

                    if (result != null
                            && result.message != null) {

                        message = result.message;

                    } else {

                        message += " (HTTP "
                                + response.code()
                                + ")";

                    }

                    Toast.makeText(
                            PaymentActivity.this,
                            message,
                            Toast.LENGTH_LONG
                    ).show();

                }

            }

            @Override
            public void onFailure(
                    Call<PaymentUploadResponse> call,
                    Throwable t
            ) {

                btnSubmitProof.setEnabled(true);

                Toast.makeText(
                        PaymentActivity.this,
                        "Koneksi gagal: "
                                + errorMessage(t),
                        Toast.LENGTH_LONG
                ).show();

            }

        });

    }

    // ==========================================
    // LABEL STATUS PEMBAYARAN
    // ==========================================

    private String paymentLabel(String status) {

        if ("MENUNGGU".equals(status)) {

            return "Menunggu Pembayaran";

        }

        if ("DIUPLOAD".equals(status)) {

            return "Menunggu Konfirmasi";

        }

        if ("DITERIMA".equals(status)) {

            return "Pembayaran Diterima";

        }

        if ("DITOLAK".equals(status)) {

            return "Pembayaran Ditolak";

        }

        return status.isEmpty() ? "-" : status;

    }

    // ==========================================
    // FORMAT KODE BOOKING
    // ==========================================

    private String bookingCode(int id) {

        return String.format(
                Locale.US,
                "SS-%05d",
                id
        );

    }

    // ==========================================
    // MENGHINDARI NILAI NULL
    // ==========================================

    private String safe(String value) {

        return value == null || value.trim().isEmpty()
                ? "-"
                : value;

    }

    // ==========================================
    // PESAN ERROR
    // ==========================================

    private String errorMessage(Throwable t) {

        return t == null || t.getMessage() == null
                ? "Tidak diketahui"
                : t.getMessage();

    }

    // ==========================================
    // MENAMPILKAN PESAN DAN KELUAR
    // ==========================================

    private void showMessageAndFinish(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();

        finish();

    }

    // ==========================================
    // SENSOR PROXIMITY
    // ==========================================

    @Override
    public void onSensorChanged(SensorEvent event) {

        if (event == null
                || event.sensor.getType() != Sensor.TYPE_PROXIMITY) {

            return;

        }

        float value = event.values[0];

        float maxRange = proximitySensor != null
                ? proximitySensor.getMaximumRange()
                : 5f;

        boolean near = maxRange > 0
                ? value < maxRange
                : value < 5f;

        if (near != accountMasked) {

            accountMasked = near;

            renderAccountPrivacy();

        }

    }

    @Override
    public void onAccuracyChanged(
            Sensor sensor,
            int accuracy
    ) {
        // Tidak digunakan.
    }

    // ==========================================
    // MODE PRIVASI NOMOR REKENING
    // ==========================================

    private void renderAccountPrivacy() {

        if (tvAccount == null) {
            return;
        }

        if (accountMasked) {

            tvAccount.setText(
                    "No. Rek. •••••••••••• (mode privasi aktif)"
            );

        } else {

            tvAccount.setText(
                    "No. Rek. "
                            + ACCOUNT_NUMBER
                            + " a.n. "
                            + ACCOUNT_HOLDER
            );

        }

    }

    // ==========================================
    // ON DESTROY
    // ==========================================

    @Override
    protected void onDestroy() {

        super.onDestroy();

        stopCountdown();

    }

}

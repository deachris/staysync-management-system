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
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Booking;
import com.example.staysync.model.Payment;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.DialogUtil;
import com.example.staysync.utils.ImageUtil;
import com.example.staysync.utils.SessionManager;

import java.io.File;
import java.util.Locale;

/**
 * Pembayaran: tampilkan rekening tujuan, unggah bukti transfer (kamera/galeri),
 * dan hitung mundur 24 jam — lewat batas berarti pesanan dibatalkan otomatis.
 *
 * Sensor proximity: menutup sensor jarak (bagian atas ponsel) menyamarkan
 * nomor rekening supaya tidak terlihat orang di sekitar (mode privasi).
 */
public class PaymentActivity extends AppCompatActivity
        implements SensorEventListener {

    public static final long DEADLINE_MILLIS = 24L * 60 * 60 * 1000; // 24 jam
    public static final String BANK_NAME = "Bank Rakyat Indonesia (BRI)";
    public static final String ACCOUNT_NUMBER = "0123456789012";
    public static final String ACCOUNT_HOLDER = "StaySync Accommodation";

    private AppDatabase db;
    private SessionManager session;
    private Booking booking;
    private Payment payment;

    private TextView tvAmount, tvDeadline, tvStatus, tvBank, tvAccount, tvCode;
    private ProgressBar progressTime;
    private ImageView imgProof;
    private View btnUpload, btnCamera, btnGallery, btnSubmitProof;

    private File pendingPhotoFile;
    private String proofPath = "";
    private CountDownTimer countdown;
    private ActivityResultLauncher<Uri> cameraLauncher;
    private ActivityResultLauncher<String> galleryLauncher;

    // Sensor proximity untuk mode privasi nomor rekening
    private SensorManager sensorManager;
    private Sensor proximitySensor;
    private boolean accountMasked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        booking = db.bookingDao().getById(getIntent().getIntExtra("booking_id", -1));
        if (booking == null) {
            finish();
            return;
        }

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

        Property p = db.propertyDao().getById(booking.propertyId);
        RoomUnit r = db.roomUnitDao().getById(booking.roomId);
        tvCode.setText("Pesanan " + Booking.code(booking) + " • "
                + (p != null ? p.name : "-") + " • " + (r != null ? r.name : "-"));
        tvAmount.setText(DateUtil.rupiah(booking.totalPrice));
        tvBank.setText(BANK_NAME);
        tvAccount.setText("No. Rek. " + ACCOUNT_NUMBER + " a.n. " + ACCOUNT_HOLDER);

        // Ketuk nomor rekening / petunjuk untuk toggle privasi secara manual
        View.OnClickListener togglePrivacy = v -> {
            accountMasked = !accountMasked;
            renderAccountPrivacy();
        };
        tvAccount.setOnClickListener(togglePrivacy);
        View hintView = findViewById(R.id.tvPrivacyHint);
        if (hintView != null) hintView.setOnClickListener(togglePrivacy);

        // Sensor proximity: mode privasi rekening
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        }

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(), success -> {
                    if (success && pendingPhotoFile != null) {
                        proofPath = pendingPhotoFile.getAbsolutePath();
                        showProof();
                    }
                });
        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(), uri -> {
                    if (uri != null) {
                        String path = ImageUtil.copyUriToInternal(this, uri);
                        if (path != null) {
                            proofPath = path;
                            showProof();
                        } else {
                            Toast.makeText(this, "Gagal membaca gambar", Toast.LENGTH_SHORT).show();
                        }
                    }
                });

        btnCamera.setOnClickListener(v -> {
            pendingPhotoFile = ImageUtil.createImageFile(this);
            Uri uri = FileProvider.getUriForFile(this,
                    getPackageName() + ".fileprovider", pendingPhotoFile);
            cameraLauncher.launch(uri);
        });
        btnGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));

        btnSubmitProof.setOnClickListener(v -> submitProof());

        loadPayment();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null && proximitySensor != null) {
            sensorManager.registerListener(this, proximitySensor,
                    SensorManager.SENSOR_DELAY_NORMAL);
        }
        loadPayment();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) sensorManager.unregisterListener(this, proximitySensor);
        accountMasked = false;
        renderAccountPrivacy();
        stopCountdown();
    }

    private void loadPayment() {
        cancelExpiredPayments();
        payment = db.paymentDao().getByBooking(booking.id);

        if (payment == null) {
            payment = new Payment();
            payment.bookingId = booking.id;
            payment.amount = booking.totalPrice;
            payment.status = Payment.STATUS_MENUNGGU;
            payment.createdAt = System.currentTimeMillis();
            payment.id = (int) db.paymentDao().insert(payment);
        }

        // Booking bisa saja sudah berpindah status lewat layar lain
        booking = db.bookingDao().getById(booking.id);
        render();
    }

    private void render() {
        boolean canUpload = Payment.STATUS_MENUNGGU.equals(payment.status)
                && Booking.STATUS_MENUNGGU_PEMBAYARAN.equals(booking.status);
        btnUpload.setVisibility(canUpload ? View.VISIBLE : View.GONE);
        btnUpload.setOnClickListener(v -> DialogUtil.showConfirm(this, "Unggah bukti transfer", "Pilih sumber gambar bukti transfer.", "Kamera", "Galeri", () -> btnCamera.performClick(), () -> btnGallery.performClick()));

        tvStatus.setText(Payment.label(payment.status));
        if (Payment.STATUS_DIUPLOAD.equals(payment.status)) {
            tvStatus.setTextColor(0xFFB8860B);
        } else if (Payment.STATUS_DITERIMA.equals(payment.status)) {
            tvStatus.setTextColor(0xFF2E7D32);
        } else if (Payment.STATUS_DITOLAK.equals(payment.status)) {
            tvStatus.setTextColor(0xFFC62828);
        } else {
            tvStatus.setTextColor(0xFF37474F);
        }

        if (payment.proofPath != null && !payment.proofPath.isEmpty()) {
            imgProof.setVisibility(View.VISIBLE);
            Glide.with(this).load(new File(payment.proofPath)).into(imgProof);
        } else {
            imgProof.setVisibility(View.GONE);
        }

        if (canUpload) startCountdown();
        else stopCountdown();
    }

    /** Hitung mundur sisa waktu pembayaran (maks 24 jam sejak pesanan dibuat). */
    private void startCountdown() {
        stopCountdown();
        long remaining = payment.createdAt + DEADLINE_MILLIS - System.currentTimeMillis();
        if (remaining <= 0) {
            onDeadlinePassed();
            return;
        }

        tvDeadline.setVisibility(View.VISIBLE);
        progressTime.setVisibility(View.VISIBLE);
        countdown = new CountDownTimer(remaining, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long h = millisUntilFinished / 3600000;
                long m = (millisUntilFinished % 3600000) / 60000;
                long s = (millisUntilFinished % 60000) / 1000;
                tvDeadline.setText(String.format(Locale.US,
                        "Sisa waktu pembayaran: %02d:%02d:%02d", h, m, s));
                int percent = (int) (millisUntilFinished * 100 / DEADLINE_MILLIS);
                ObjectAnimator anim = ObjectAnimator.ofInt(progressTime, "progress", percent);
                anim.setDuration(400);
                anim.setInterpolator(new LinearInterpolator());
                anim.start();
            }

            @Override
            public void onFinish() {
                onDeadlinePassed();
            }
        }.start();
    }

    private void stopCountdown() {
        if (countdown != null) {
            countdown.cancel();
            countdown = null;
        }
    }

    private void onDeadlinePassed() {
        // 24 jam lewat tanpa bukti: batalkan pesanan otomatis
        if (Booking.STATUS_MENUNGGU_PEMBAYARAN.equals(booking.status)) {
            booking.status = Booking.STATUS_DIBATALKAN;
            db.bookingDao().update(booking);
            Toast.makeText(this, "Batas pembayaran 24 jam terlampaui, pesanan dibatalkan", Toast.LENGTH_LONG).show();
        }
        tvDeadline.setText("Batas waktu pembayaran terlampaui");
        tvDeadline.setVisibility(View.VISIBLE);
        tvStatus.setText(Payment.label(payment.status));
        loadPayment();
    }

    /** Batalkan pesanan MENUNGGU_PEMBAYARAN yang pembayarannya sudah kedaluwarsa. */
    private void cancelExpiredPayments() {
        long deadline = System.currentTimeMillis() - DEADLINE_MILLIS;
        for (Payment expired : db.paymentDao().getExpired(deadline)) {
            Booking b = db.bookingDao().getById(expired.bookingId);
            if (b != null && Booking.STATUS_MENUNGGU_PEMBAYARAN.equals(b.status)) {
                b.status = Booking.STATUS_DIBATALKAN;
                db.bookingDao().update(b);
            }
        }
    }

    private void showProof() {
        imgProof.setVisibility(View.VISIBLE);
        Glide.with(this).load(new File(proofPath)).into(imgProof);
        btnSubmitProof.setVisibility(View.VISIBLE);
    }

    private void submitProof() {
        if (proofPath.isEmpty()) {
            Toast.makeText(this, "Ambil atau pilih foto bukti transfer dulu", Toast.LENGTH_SHORT).show();
            return;
        }

        payment.proofPath = proofPath;
        payment.status = Payment.STATUS_DIUPLOAD;
        payment.uploadedAt = System.currentTimeMillis();
        db.paymentDao().update(payment);

        booking.status = Booking.STATUS_MENUNGGU_KONFIRMASI;
        db.bookingDao().update(booking);

        stopCountdown();
        DialogUtil.showAlert(this, "Bukti terkirim", "Bukti transfer berhasil diunggah. Menunggu konfirmasi pemilik.\n"
                + "Pesanan: " + Booking.code(booking), () -> finish());
        loadPayment();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopCountdown();
    }

    // ---- Sensor proximity (mode privasi rekening) ----

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor.getType() != Sensor.TYPE_PROXIMITY) return;

        // Nilai lebih kecil dari maxRange mengindikasikan objek menutup sensor (mis. telinga/tangan/kamera)
        float val = event.values[0];
        float maxRange = proximitySensor != null ? proximitySensor.getMaximumRange() : 5f;
        boolean near = (maxRange > 0 ? val < maxRange : val < 5f);
        if (near != accountMasked) {
            accountMasked = near;
            renderAccountPrivacy();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // tidak dipakai
    }

    /** Tampilkan/samarkan nomor rekening sesuai mode privasi. */
    private void renderAccountPrivacy() {
        if (accountMasked) {
            tvAccount.setText("No. Rek. •••••••••••• (mode privasi aktif)");
            Toast.makeText(this, "Mode privasi: rekening disembunyikan",
                    Toast.LENGTH_SHORT).show();
        } else {
            tvAccount.setText("No. Rek. " + ACCOUNT_NUMBER + " a.n. " + ACCOUNT_HOLDER);
        }
    }
}

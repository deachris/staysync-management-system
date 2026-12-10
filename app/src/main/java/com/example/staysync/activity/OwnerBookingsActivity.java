
package com.example.staysync.activity;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ScrollView;
import android.view.WindowManager;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.adapter.OwnerBookingAdapter;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Booking;
import com.example.staysync.model.Payment;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.model.User;
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.DialogUtil;
import com.example.staysync.utils.SessionManager;
import com.google.android.material.chip.ChipGroup;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class OwnerBookingsActivity extends BaseActivity {

    private AppDatabase db;
    private SessionManager session;
    private OwnerBookingAdapter adapter;
    private RecyclerView rv;
    private View layoutEmpty;

    private String currentFilter =
            Booking.STATUS_MENUNGGU_KONFIRMASI;

    private SharedPreferences checkInPrefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_bookings);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        checkInPrefs = getSharedPreferences(
                "staysync_checkin", MODE_PRIVATE);

        rv = findViewById(R.id.rvBookings);
        layoutEmpty = findViewById(R.id.layoutEmpty);

        findViewById(R.id.btnScanCheckIn)
                .setOnClickListener(v -> startQrScanner());

        adapter = new OwnerBookingAdapter(this,
                new OwnerBookingAdapter.Listener() {

                    @Override
                    public void onConfirm(Booking booking, Payment payment) {

                        if (payment == null) {
                            DialogUtil.showAlert(
                                    OwnerBookingsActivity.this,
                                    "Pembayaran Tidak Ditemukan",
                                    "Pesanan belum memiliki data pembayaran.",
                                    null
                            );
                            return;
                        }

                        DialogUtil.showConfirm(
                                OwnerBookingsActivity.this,
                                "Konfirmasi Pesanan",
                                "Terima pesanan " + Booking.code(booking) + "?",
                                "Konfirmasi",
                                () -> {
                                    payment.status = Payment.STATUS_DITERIMA;
                                    db.paymentDao().update(payment);

                                    booking.status =
                                            Booking.STATUS_DIKONFIRMASI;
                                    db.bookingDao().update(booking);

                                    Toast.makeText(
                                            OwnerBookingsActivity.this,
                                            "Pesanan dikonfirmasi",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    loadBookings();
                                }
                        );
                    }

                    @Override
                    public void onReject(Booking booking, Payment payment) {

                        DialogUtil.showConfirm(
                                OwnerBookingsActivity.this,
                                "Tolak Pesanan",
                                "Tolak pesanan " + Booking.code(booking)
                                        + "? Tamu dapat mengunggah ulang bukti transfer.",
                                "Tolak",
                                () -> {
                                    if (payment != null) {
                                        payment.status = Payment.STATUS_DITOLAK;
                                        db.paymentDao().update(payment);
                                    }

                                    booking.status =
                                            Booking.STATUS_MENUNGGU_PEMBAYARAN;
                                    db.bookingDao().update(booking);

                                    Toast.makeText(
                                            OwnerBookingsActivity.this,
                                            "Pesanan ditolak",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    loadBookings();
                                }
                        );
                    }

                    @Override
                    public void onMarkFinished(Booking booking) {

                        DialogUtil.showConfirm(
                                OwnerBookingsActivity.this,
                                "Selesaikan Pesanan",
                                "Tandai pesanan " + Booking.code(booking)
                                        + " sebagai selesai?",
                                "Selesai",
                                () -> {
                                    booking.status = Booking.STATUS_SELESAI;
                                    db.bookingDao().update(booking);
                                    loadBookings();
                                }
                        );
                    }

                    @Override
                    public void onViewProof(String path) {
                        showProofDialog(path);
                    }
                });

        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        ChipGroup chipGroup = findViewById(R.id.chipGroupFilter);

        chipGroup.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;

            int id = ids.get(0);

            if (id == R.id.chipPending) {
                currentFilter = Booking.STATUS_MENUNGGU_KONFIRMASI;
            } else if (id == R.id.chipConfirmed) {
                currentFilter = Booking.STATUS_DIKONFIRMASI;
            } else if (id == R.id.chipFinished) {
                currentFilter = Booking.STATUS_SELESAI;
            } else {
                currentFilter = "ALL";
            }

            loadBookings();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        autoCompleteExpiredBookings();
        loadBookings();
    }

    private void autoCompleteExpiredBookings() {
        int ownerId = session.getUserId();
        List<Booking> all = db.bookingDao().getByOwner(ownerId);
        long now = System.currentTimeMillis();

        for (Booking b : all) {
            if (Booking.STATUS_DIKONFIRMASI.equals(b.status)
                    && now > b.checkOut) {

                b.status = Booking.STATUS_SELESAI;
                db.bookingDao().update(b);
            }
        }
    }

    private void loadBookings() {
        int ownerId = session.getUserId();
        List<Booking> all = db.bookingDao().getByOwner(ownerId);
        List<Booking> filtered = new ArrayList<>();

        for (Booking b : all) {
            if ("ALL".equals(currentFilter)
                    || currentFilter.equals(b.status)) {
                filtered.add(b);
            }
        }

        adapter.setItems(filtered);

        boolean empty = filtered.isEmpty();

        layoutEmpty.setVisibility(
                empty ? View.VISIBLE : View.GONE);

        rv.setVisibility(
                empty ? View.GONE : View.VISIBLE);
    }

    private void startQrScanner() {

        GmsBarcodeScannerOptions options =
                new GmsBarcodeScannerOptions.Builder()
                        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                        .enableAutoZoom()
                        .build();

        GmsBarcodeScanning.getClient(this, options)
                .startScan()
                .addOnSuccessListener(barcode -> {
                    String value = barcode.getRawValue();
                    handleScannedQr(value);
                })
                .addOnCanceledListener(() ->
                        Toast.makeText(
                                this,
                                "Pemindaian dibatalkan",
                                Toast.LENGTH_SHORT
                        ).show())
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "Gagal memindai QR: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show());
    }

    private void handleScannedQr(String raw) {

        if (raw == null) {
            showScanError("QR tidak berisi data.");
            return;
        }

        String[] parts = raw.split("\\|");

        if (parts.length != 3 || !"STAYSYNC".equals(parts[0])) {
            showScanError("QR bukan QR check-in StaySync.");
            return;
        }

        String orderCode = parts[1];
        int bookingId;

        try {
            bookingId = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            showScanError("ID pesanan pada QR tidak valid.");
            return;
        }

        Booking booking = db.bookingDao().getById(bookingId);

        if (booking == null
                || !Booking.code(booking).equals(orderCode)) {
            showScanError("Pesanan tidak ditemukan atau QR tidak valid.");
            return;
        }

        Property property =
                db.propertyDao().getById(booking.propertyId);

        if (property == null
                || property.ownerId != session.getUserId()) {
            showScanError("Pesanan bukan milik properti Anda.");
            return;
        }

        // Validasi pembayaran
        Payment payment = db.paymentDao().getByBooking(booking.id);

        if (payment == null
                || !Payment.STATUS_DITERIMA.equals(payment.status)) {
            showScanError("Pembayaran belum diterima. Check-in ditolak.");
            return;
        }

        // Validasi status booking
        if (!Booking.STATUS_DIKONFIRMASI.equals(booking.status)) {
            showScanError("Pesanan belum dikonfirmasi atau sudah selesai.");
            return;
        }

        // Cek apakah sudah check-in
        if (isAlreadyCheckedIn(booking.id)) {
            showScanError("Pesanan ini sudah check-in sebelumnya.");
            return;
        }

        showCheckInDialog(booking, property);
    }

    private boolean isAlreadyCheckedIn(int bookingId) {

        Set<String> ids = checkInPrefs.getStringSet(
                "checked_in_ids", new HashSet<>());

        return ids != null
                && ids.contains(String.valueOf(bookingId));
    }

    private void saveCheckIn(int bookingId) {

        Set<String> oldIds = checkInPrefs.getStringSet(
                "checked_in_ids", new HashSet<>());

        Set<String> newIds = oldIds == null
                ? new HashSet<>()
                : new HashSet<>(oldIds);

        newIds.add(String.valueOf(bookingId));

        checkInPrefs.edit()
                .putStringSet("checked_in_ids", newIds)
                .apply();
    }


    private void showCheckInDialog(
            Booking booking, Property property) {

        User guest = db.userDao().getById(booking.guestId);
        RoomUnit room = db.roomUnitDao().getById(booking.roomId);

        int navy = Color.rgb(43, 58, 103);
        int blue = Color.rgb(108, 143, 232);
        int gray = Color.rgb(115, 126, 150);

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        // Container utama
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(24), dp(24), dp(20));

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(24));
        root.setBackground(background);

        // Scroll agar tetap aman di layar kecil
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(false);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        // Header
        TextView title = new TextView(this);
        title.setText("Verifikasi Check-in");
        title.setTextSize(21);
        title.setTextColor(navy);
        title.setTypeface(null, Typeface.BOLD);

        TextView subtitle = new TextView(this);
        subtitle.setText("Periksa informasi tamu sebelum mengonfirmasi kehadiran.");
        subtitle.setTextSize(13);
        subtitle.setTextColor(gray);
        subtitle.setPadding(0, dp(6), 0, dp(20));

        content.addView(title);
        content.addView(subtitle);

        // Informasi booking
        LinearLayout infoCard = new LinearLayout(this);
        infoCard.setOrientation(LinearLayout.VERTICAL);
        infoCard.setPadding(dp(16), dp(8), dp(16), dp(8));

        GradientDrawable infoBackground = new GradientDrawable();
        infoBackground.setColor(Color.rgb(246, 248, 253));
        infoBackground.setCornerRadius(dp(16));
        infoCard.setBackground(infoBackground);

        infoCard.addView(makeDetail("Kode pesanan",
                Booking.code(booking)));

        infoCard.addView(makeDetail("Nama tamu",
                guest != null ? guest.name : "-"));

        infoCard.addView(makeDetail("Penginapan",
                property.name));

        infoCard.addView(makeDetail("Kamar",
                room != null ? room.name : "-"));

        infoCard.addView(makeDetail("Tanggal menginap",
                com.example.staysync.utils.DateUtil.format(booking.checkIn)
                        + " - "
                        + com.example.staysync.utils.DateUtil.format(
                        booking.checkOut)));

        content.addView(infoCard);

        scrollView.addView(content);
        root.addView(scrollView);

        // Jarak sebelum tombol
        View spacer = new View(this);
        root.addView(spacer, new LinearLayout.LayoutParams(
                1, dp(20)));

        // Tombol aksi
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END);

        Button cancel = new Button(this);
        cancel.setText("Batal");
        cancel.setTextSize(13);
        cancel.setTextColor(navy);
        cancel.setAllCaps(false);
        cancel.setTypeface(null, Typeface.BOLD);
        cancel.setPadding(dp(18), 0, dp(18), 0);

        GradientDrawable cancelBackground = new GradientDrawable();
        cancelBackground.setColor(Color.rgb(240, 243, 250));
        cancelBackground.setCornerRadius(dp(12));
        cancel.setBackground(cancelBackground);

        Button confirm = new Button(this);
        confirm.setText("Tandai Hadir");
        confirm.setTextSize(13);
        confirm.setTextColor(Color.WHITE);
        confirm.setAllCaps(false);
        confirm.setTypeface(null, Typeface.BOLD);
        confirm.setPadding(dp(18), 0, dp(18), 0);

        GradientDrawable confirmBackground = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{
                        Color.rgb(75, 119, 220),
                        Color.rgb(108, 143, 232)
                }
        );
        confirmBackground.setCornerRadius(dp(12));
        confirm.setBackground(confirmBackground);

        cancel.setOnClickListener(v -> dialog.dismiss());

        confirm.setOnClickListener(v -> {

            if (isAlreadyCheckedIn(booking.id)) {
                dialog.dismiss();
                showScanError("Pesanan ini sudah check-in sebelumnya.");
                return;
            }

            saveCheckIn(booking.id);
            dialog.dismiss();

            Toast.makeText(
                    this,
                    "Check-in " + Booking.code(booking)
                            + " berhasil dicatat.",
                    Toast.LENGTH_LONG
            ).show();

            loadBookings();
        });

        LinearLayout.LayoutParams cancelParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        dp(48));

        cancelParams.setMarginEnd(dp(10));

        LinearLayout.LayoutParams confirmParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        dp(48));

        actions.addView(cancel, cancelParams);
        actions.addView(confirm, confirmParams);

        root.addView(actions);

        dialog.setContentView(root);
        dialog.setCancelable(false);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT));
        }

        dialog.show();

        if (dialog.getWindow() != null) {

            int width = (int) (getResources()
                    .getDisplayMetrics().widthPixels * 0.90);

            dialog.getWindow().setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT));

            dialog.getWindow().setLayout(
                    width,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );

            android.view.WindowManager.LayoutParams params =
                    dialog.getWindow().getAttributes();

            params.dimAmount = 0.65f;
            params.gravity = Gravity.CENTER;

            dialog.getWindow().setAttributes(params);
            dialog.getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
    }

    private TextView createDetailView(
            TextView labelView, TextView valueView) {

        TextView result = new TextView(this);
        result.setText(labelView.getText() + "\n" + valueView.getText());
        result.setTextSize(14);
        result.setTextColor(Color.rgb(43, 58, 103));
        result.setPadding(0, dp(9), 0, dp(9));
        return result;
    }

    private TextView makeDetail(String label, String value) {

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(0, dp(9), 0, dp(9));

        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextSize(12);
        labelView.setTextColor(Color.rgb(125, 137, 160));

        TextView valueView = new TextView(this);
        valueView.setText(value);
        valueView.setTextSize(15);
        valueView.setTextColor(Color.rgb(43, 58, 103));
        valueView.setTypeface(null, Typeface.BOLD);
        valueView.setPadding(0, dp(3), 0, 0);

        container.addView(labelView);
        container.addView(valueView);

        // Menggunakan TextView sebagai return type
        TextView result = new TextView(this);
        result.setVisibility(View.GONE);

        container.setTag(result);

        return createDetailView(labelView, valueView);
    }

    private void showScanError(String message) {

        DialogUtil.showAlert(
                this,
                "Check-in tidak dapat diproses",
                message,
                null
        );
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private void showProofDialog(String path) {

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        ImageView img = new ImageView(this);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);

        int size = (int) (getResources()
                .getDisplayMetrics().widthPixels * 0.85);

        dialog.setContentView(
                img,
                new ViewGroup.LayoutParams(size, size));

        Glide.with(this)
                .load(new File(path))
                .into(img);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT));
        }

        dialog.show();
    }
}

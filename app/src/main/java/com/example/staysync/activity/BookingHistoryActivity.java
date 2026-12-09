
package com.example.staysync.activity;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.staysync.R;
import com.example.staysync.adapter.BookingAdapter;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Booking;
import com.example.staysync.model.Payment;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.model.User;
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.DialogUtil;
import com.example.staysync.utils.InvoicePdf;
import com.example.staysync.utils.QrUtil;
import com.example.staysync.utils.SessionManager;
import com.example.staysync.utils.ShakeDetector;

import java.util.List;

public class BookingHistoryActivity extends BaseActivity {

    private AppDatabase db;
    private SessionManager session;
    private BookingAdapter adapter;
    private TextView tvEmpty;
    private RecyclerView rv;
    private ShakeDetector shakeDetector;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_history);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        tvEmpty = findViewById(R.id.tvEmpty);
        rv = findViewById(R.id.rvBookings);

        adapter = new BookingAdapter(this, new BookingAdapter.Listener() {

            @Override
            public void onShare(Booking b) {
                shareInvoice(b);
            }

            @Override
            public void onCancel(Booking b) {
                confirmCancel(b);
            }

            @Override
            public void onPay(Booking b) {
                Intent i = new Intent(
                        BookingHistoryActivity.this,
                        PaymentActivity.class
                );
                i.putExtra("booking_id", b.id);
                startActivity(i);
            }

            @Override
            public void onReview(Booking b) {
                Intent i = new Intent(
                        BookingHistoryActivity.this,
                        ReviewActivity.class
                );
                i.putExtra("booking_id", b.id);
                startActivity(i);
            }

            @Override
            public void onShowQr(Booking b) {
                showQrDialog(b);
            }
        });

        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        shakeDetector = new ShakeDetector(this, () ->
                runOnUiThread(() -> {
                    Toast.makeText(
                            this,
                            "Daftar pesanan dimuat ulang",
                            Toast.LENGTH_SHORT
                    ).show();

                    loadData();
                })
        );
    }

    @Override
    protected void onResume() {
        super.onResume();

        shakeDetector.start();
        autoCancelExpiredBookings();
        loadData();
    }

    @Override
    protected void onPause() {
        super.onPause();
        shakeDetector.stop();
    }

    private void autoCancelExpiredBookings() {
        long deadline = System.currentTimeMillis()
                - PaymentActivity.DEADLINE_MILLIS;

        for (Payment expired : db.paymentDao().getExpired(deadline)) {

            Booking b = db.bookingDao().getById(expired.bookingId);

            if (b != null
                    && Booking.STATUS_MENUNGGU_PEMBAYARAN.equals(b.status)
                    && b.createdAt < deadline) {

                b.status = Booking.STATUS_DIBATALKAN;
                db.bookingDao().update(b);
            }
        }
    }

    private void loadData() {
        List<Booking> list =
                db.bookingDao().getByGuest(session.getUserId());

        adapter.setItems(list);

        boolean empty = list.isEmpty();

        View layoutEmpty = findViewById(R.id.layoutEmpty);

        if (layoutEmpty != null) {
            layoutEmpty.setVisibility(
                    empty ? View.VISIBLE : View.GONE
            );
        }

        rv.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void confirmCancel(Booking b) {
        DialogUtil.showConfirm(
                this,
                "Batalkan pesanan?",
                "Pesanan " + Booking.code(b) + " akan dibatalkan.",
                "Batalkan",
                () -> {
                    b.status = Booking.STATUS_DIBATALKAN;
                    db.bookingDao().update(b);

                    Toast.makeText(
                            this,
                            "Pesanan dibatalkan",
                            Toast.LENGTH_SHORT
                    ).show();

                    loadData();
                }
        );
    }

    private void shareInvoice(Booking b) {
        try {
            Property p = db.propertyDao().getById(b.propertyId);
            RoomUnit r = db.roomUnitDao().getById(b.roomId);
            User guest = db.userDao().getById(b.guestId);

            java.io.File pdf = InvoicePdf.create(
                    this,
                    b,
                    guest,
                    p,
                    r
            );

            Uri uri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    pdf
            );

            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("application/pdf");

            send.putExtra(
                    Intent.EXTRA_SUBJECT,
                    "Invoice " + Booking.code(b)
            );

            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            startActivity(
                    Intent.createChooser(send, "Bagikan invoice")
            );

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Gagal membuat invoice: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void showQrDialog(Booking booking) {
        try {
            android.app.Dialog dialog =
                    new android.app.Dialog(this);

            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

            LinearLayout content = new LinearLayout(this);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setGravity(Gravity.CENTER);
            content.setPadding(28, 28, 28, 24);
            content.setBackground(new ColorDrawable(Color.WHITE));

            TextView title = new TextView(this);
            title.setText("QR Check-in");
            title.setTextColor(Color.rgb(43, 58, 103));
            title.setTextSize(20);
            title.setTypeface(null, android.graphics.Typeface.BOLD);
            title.setGravity(Gravity.CENTER);

            content.addView(title,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    )
            );

            TextView code = new TextView(this);
            code.setText(Booking.code(booking));
            code.setTextColor(Color.rgb(108, 143, 232));
            code.setTextSize(14);
            code.setGravity(Gravity.CENTER);

            LinearLayout.LayoutParams codeParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            codeParams.topMargin = 8;
            content.addView(code, codeParams);

            ImageView image = new ImageView(this);

            Bitmap qr = QrUtil.generate(
                    QrUtil.payload(booking),
                    640
            );

            image.setImageBitmap(qr);
            image.setAdjustViewBounds(true);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);

            LinearLayout.LayoutParams imageParams =
                    new LinearLayout.LayoutParams(560, 560);

            imageParams.topMargin = 16;
            content.addView(image, imageParams);

            TextView caption = new TextView(this);
            caption.setText("Tunjukkan QR ini saat check-in");
            caption.setTextColor(Color.rgb(107, 123, 168));
            caption.setTextSize(12);
            caption.setGravity(Gravity.CENTER);

            LinearLayout.LayoutParams captionParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            captionParams.topMargin = 8;
            content.addView(caption, captionParams);

            dialog.setContentView(content);

            dialog.getWindow().setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT)
            );

            dialog.show();

            int width = (int) (
                    getResources().getDisplayMetrics().widthPixels
                            * 0.88f
            );

            dialog.getWindow().setLayout(
                    width,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "QR tidak dapat dibuat",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}

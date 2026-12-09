package com.example.staysync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.staysync.R;
import com.example.staysync.adapter.BookingAdapter;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Booking;
import com.example.staysync.model.Payment;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.DialogUtil;
import com.example.staysync.utils.SessionManager;
import com.example.staysync.utils.ShakeDetector;

import java.util.List;

public class BookingHistoryActivity extends AppCompatActivity {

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
                Intent i = new Intent(BookingHistoryActivity.this, PaymentActivity.class);
                i.putExtra("booking_id", b.id);
                startActivity(i);
            }

            @Override
            public void onReview(Booking b) {
                Intent i = new Intent(BookingHistoryActivity.this, ReviewActivity.class);
                i.putExtra("booking_id", b.id);
                startActivity(i);
            }
        });
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        // Sensor accelerometer: guncang ponsel untuk memuat ulang daftar pesanan
        shakeDetector = new ShakeDetector(this, () -> runOnUiThread(() -> {
            Toast.makeText(this, "Daftar pesanan dimuat ulang", Toast.LENGTH_SHORT).show();
            loadData();
        }));
    }

    @Override
    protected void onResume() {
        super.onResume();
        shakeDetector.start();
        autoCancelExpiredBookings();
        autoCompleteFinishedBookings();
        loadData();
    }

    private void autoCompleteFinishedBookings() {
        List<Booking> list = db.bookingDao().getByGuest(session.getUserId());
        long now = System.currentTimeMillis();
        for (Booking b : list) {
            if (Booking.STATUS_DIKONFIRMASI.equals(b.status) && now > b.checkOut) {
                b.status = Booking.STATUS_SELESAI;
                db.bookingDao().update(b);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        shakeDetector.stop();
    }

    /** Batalkan otomatis pesanan MENUNGGU_PEMBAYARAN yang sudah lewat 24 jam. */
    private void autoCancelExpiredBookings() {
        long deadline = System.currentTimeMillis() - PaymentActivity.DEADLINE_MILLIS;
        for (Payment expired : db.paymentDao().getExpired(deadline)) {
            Booking b = db.bookingDao().getById(expired.bookingId);
            if (b != null && Booking.STATUS_MENUNGGU_PEMBAYARAN.equals(b.status)
                    && b.createdAt < deadline) {
                b.status = Booking.STATUS_DIBATALKAN;
                db.bookingDao().update(b);
            }
        }
    }

    private void loadData() {
        List<Booking> list = db.bookingDao().getByGuest(session.getUserId());
        adapter.setItems(list);
        boolean empty = list.isEmpty();
        View layoutEmpty = findViewById(R.id.layoutEmpty);
        if (layoutEmpty != null) layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rv.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void confirmCancel(Booking b) {
        DialogUtil.showConfirm(this, "Batalkan pesanan?", "Pesanan " + Booking.code(b) + " akan dibatalkan.", "Batalkan", () -> {
            b.status = Booking.STATUS_DIBATALKAN;
            db.bookingDao().update(b);
            Toast.makeText(this, "Pesanan dibatalkan", Toast.LENGTH_SHORT).show();
            loadData();
        });
    }

    /** Bagikan invoice sebagai teks lewat implicit Intent ACTION_SEND. */
    private void shareInvoice(Booking b) {
        Property p = db.propertyDao().getById(b.propertyId);
        RoomUnit r = db.roomUnitDao().getById(b.roomId);

        String text = "INVOICE STAYSYNC\n"
                + "------------------------------\n"
                + "No. Pesanan : " + Booking.code(b) + "\n"
                + "Penginapan  : " + (p != null ? p.name : "-") + "\n"
                + "Alamat      : " + (p != null ? p.address : "-") + "\n"
                + "Kamar       : " + (r != null ? r.name : "-") + "\n"
                + "Check-in    : " + DateUtil.format(b.checkIn) + "\n"
                + "Check-out   : " + DateUtil.format(b.checkOut) + "\n"
                + "Lama        : " + b.nights + " malam\n"
                + "Jumlah tamu : " + b.guestCount + "\n"
                + "------------------------------\n"
                + "TOTAL       : " + DateUtil.rupiah(b.totalPrice) + "\n"
                + "Status      : " + Booking.label(b.status);

        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "Invoice " + Booking.code(b));
        send.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, "Bagikan invoice"));
    }
}

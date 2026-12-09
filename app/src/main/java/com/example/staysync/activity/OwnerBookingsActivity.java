package com.example.staysync.activity;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.adapter.OwnerBookingAdapter;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Booking;
import com.example.staysync.model.Payment;
import com.example.staysync.utils.DialogUtil;
import com.example.staysync.utils.SessionManager;
import com.google.android.material.chip.ChipGroup;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class OwnerBookingsActivity extends AppCompatActivity {

    private AppDatabase db;
    private SessionManager session;
    private OwnerBookingAdapter adapter;
    private RecyclerView rv;
    private View layoutEmpty;
    private String currentFilter = Booking.STATUS_MENUNGGU_KONFIRMASI;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_bookings);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        rv = findViewById(R.id.rvBookings);
        layoutEmpty = findViewById(R.id.layoutEmpty);

        adapter = new OwnerBookingAdapter(this, new OwnerBookingAdapter.Listener() {
            @Override
            public void onConfirm(Booking booking, Payment payment) {
                DialogUtil.showConfirm(OwnerBookingsActivity.this, "Konfirmasi Pesanan", "Terima pesanan " + Booking.code(booking) + "?", "Konfirmasi", () -> {
                    if (payment != null) {
                        payment.status = Payment.STATUS_DITERIMA;
                        db.paymentDao().update(payment);
                    }
                    booking.status = Booking.STATUS_DIKONFIRMASI;
                    db.bookingDao().update(booking);
                    Toast.makeText(OwnerBookingsActivity.this, "Pesanan dikonfirmasi", Toast.LENGTH_SHORT).show();
                    loadBookings();
                });
            }

            @Override
            public void onReject(Booking booking, Payment payment) {
                DialogUtil.showConfirm(OwnerBookingsActivity.this, "Tolak Pesanan", "Tolak pesanan " + Booking.code(booking) + "? Tamu dapat mengunggah ulang bukti transfer.", "Tolak", () -> {
                    if (payment != null) {
                        payment.status = Payment.STATUS_DITOLAK;
                        db.paymentDao().update(payment);
                    }
                    booking.status = Booking.STATUS_MENUNGGU_PEMBAYARAN;
                    db.bookingDao().update(booking);
                    Toast.makeText(OwnerBookingsActivity.this, "Pesanan ditolak", Toast.LENGTH_SHORT).show();
                    loadBookings();
                });
            }

            @Override
            public void onMarkFinished(Booking booking) {
                DialogUtil.showConfirm(OwnerBookingsActivity.this, "Selesaikan Pesanan", "Tandai pesanan " + Booking.code(booking) + " sebagai selesai?", "Selesai", () -> {
                    booking.status = Booking.STATUS_SELESAI;
                    db.bookingDao().update(booking);
                    Toast.makeText(OwnerBookingsActivity.this, "Pesanan diselesaikan", Toast.LENGTH_SHORT).show();
                    loadBookings();
                });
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
            if (id == R.id.chipPending) currentFilter = Booking.STATUS_MENUNGGU_KONFIRMASI;
            else if (id == R.id.chipConfirmed) currentFilter = Booking.STATUS_DIKONFIRMASI;
            else if (id == R.id.chipFinished) currentFilter = Booking.STATUS_SELESAI;
            else currentFilter = "ALL";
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
            if (Booking.STATUS_DIKONFIRMASI.equals(b.status) && now > b.checkOut) {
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
            if ("ALL".equals(currentFilter) || currentFilter.equals(b.status)) {
                filtered.add(b);
            }
        }

        adapter.setItems(filtered);
        boolean empty = filtered.isEmpty();
        if (layoutEmpty != null) layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rv.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void showProofDialog(String path) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ImageView img = new ImageView(this);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int size = (int) (getResources().getDisplayMetrics().widthPixels * 0.85);
        dialog.setContentView(img, new ViewGroup.LayoutParams(size, size));
        Glide.with(this).load(new File(path)).into(img);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }
}
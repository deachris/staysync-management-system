package com.example.staysync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.util.Pair;

import com.example.staysync.R;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Booking;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.SessionManager;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class BookingActivity extends AppCompatActivity {

    private AppDatabase db;
    private SessionManager session;
    private Property property;
    private RoomUnit room;

    private long checkIn = -1;
    private long checkOut = -1;

    private TextView tvDateRange, tvNights, tvTotal;
    private TextInputLayout tilGuests;
    private TextInputEditText etGuests;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        property = db.propertyDao().getById(getIntent().getIntExtra("property_id", -1));
        room = db.roomUnitDao().getById(getIntent().getIntExtra("room_id", -1));
        if (property == null || room == null) {
            finish();
            return;
        }

        tvDateRange = findViewById(R.id.tvDateRange);
        tvNights = findViewById(R.id.tvNights);
        tvTotal = findViewById(R.id.tvTotal);
        tilGuests = findViewById(R.id.tilGuests);
        etGuests = findViewById(R.id.etGuests);

        ((TextView) findViewById(R.id.tvPropertyName)).setText(property.name);
        ((TextView) findViewById(R.id.tvRoomName)).setText(room.name);
        ((TextView) findViewById(R.id.tvRoomInfo)).setText(
                DateUtil.rupiah(room.price) + " / malam  •  maks. " + room.capacity + " orang");

        findViewById(R.id.btnPickDates).setOnClickListener(v -> showDatePicker());
        findViewById(R.id.btnBook).setOnClickListener(v -> submit());
    }

    private void showDatePicker() {
        // Tanggal sebelum hari ini tidak bisa dipilih
        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setValidator(DateValidatorPointForward.from(
                        MaterialDatePicker.todayInUtcMilliseconds()))
                .build();

        MaterialDatePicker<Pair<Long, Long>> picker = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText("Pilih check-in dan check-out")
                .setCalendarConstraints(constraints)
                .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            checkIn = selection.first;
            checkOut = selection.second;
            updateSummary();
        });
        picker.show(getSupportFragmentManager(), "date_range");
    }

    private void updateSummary() {
        if (checkIn < 0) return;
        int nights = DateUtil.nights(checkIn, checkOut);
        tvDateRange.setText(DateUtil.format(checkIn) + "  →  " + DateUtil.format(checkOut));
        tvNights.setText(nights + " malam");
        tvTotal.setText(DateUtil.rupiah(room.price * nights));
    }

    private void submit() {
        tilGuests.setError(null);

        // Ambil data kamar terbaru (status bisa berubah oleh pemilik)
        room = db.roomUnitDao().getById(room.id);
        if (room == null || "PERBAIKAN".equals(room.status)) {
            Toast.makeText(this, "Kamar sedang tidak tersedia", Toast.LENGTH_SHORT).show();
            return;
        }

        if (checkIn < 0) {
            Toast.makeText(this, "Pilih tanggal menginap dulu", Toast.LENGTH_SHORT).show();
            return;
        }
        int nights = DateUtil.nights(checkIn, checkOut);
        if (nights < 1) {
            Toast.makeText(this, "Minimal menginap 1 malam", Toast.LENGTH_SHORT).show();
            return;
        }

        String guestStr = etGuests.getText() == null ? "" : etGuests.getText().toString().trim();
        if (guestStr.isEmpty()) {
            tilGuests.setError("Jumlah tamu wajib diisi");
            return;
        }
        int guests;
        try {
            guests = Integer.parseInt(guestStr);
        } catch (NumberFormatException e) {
            tilGuests.setError("Angka tidak valid");
            return;
        }
        if (guests < 1) {
            tilGuests.setError("Minimal 1 tamu");
            return;
        }
        if (guests > room.capacity) {
            tilGuests.setError("Kapasitas kamar maksimal " + room.capacity + " orang");
            return;
        }

        // Cek bentrok tanggal dengan pesanan lain
        if (db.bookingDao().countConflicts(room.id, checkIn, checkOut) > 0) {
            new AlertDialog.Builder(this)
                    .setTitle("Tanggal tidak tersedia")
                    .setMessage("Kamar ini sudah dipesan pada tanggal tersebut. Silakan pilih tanggal lain.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        Booking b = new Booking();
        b.guestId = session.getUserId();
        b.propertyId = property.id;
        b.roomId = room.id;
        b.checkIn = checkIn;
        b.checkOut = checkOut;
        b.guestCount = guests;
        b.nights = nights;
        b.totalPrice = room.price * nights;
        b.status = Booking.STATUS_MENUNGGU_PEMBAYARAN;
        b.createdAt = System.currentTimeMillis();
        b.id = (int) db.bookingDao().insert(b);

        new AlertDialog.Builder(this)
                .setTitle("Pesanan dibuat")
                .setMessage("Pesanan " + Booking.code(b) + " berhasil dibuat.\n"
                        + "Total: " + DateUtil.rupiah(b.totalPrice) + "\n"
                        + "Status: " + Booking.label(b.status))
                .setCancelable(false)
                .setPositiveButton("Lihat Riwayat", (d, w) -> {
                    startActivity(new Intent(this, BookingHistoryActivity.class));
                    finish();
                })
                .show();
    }
}
package com.example.staysync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.util.Pair;

import com.example.staysync.R;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiProperty;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.BookingCreateResponse;
import com.example.staysync.network.PropertyDetailResponse;
import com.example.staysync.network.RoomResponse;
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.SessionManager;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BookingActivity extends BaseActivity {

    // =====================================
    // SESSION DAN API
    // =====================================

    private SessionManager session;
    private ApiService apiService;

    // =====================================
    // DATA DARI MYSQL
    // =====================================

    private ApiProperty property;
    private RoomUnit room;

    private int propertyId = -1;
    private int roomId = -1;

    private boolean isDataLoaded = false;

    // =====================================
    // TANGGAL PEMESANAN
    // =====================================

    private long checkIn = -1;
    private long checkOut = -1;

    // =====================================
    // KOMPONEN UI
    // =====================================

    private TextView tvDateRange;
    private TextView tvNights;
    private TextView tvTotal;

    private TextInputLayout tilGuests;
    private TextInputEditText etGuests;

    private boolean isSubmitting = false;

    // =====================================
    // ON CREATE
    // =====================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);

        session = new SessionManager(this);

        apiService = ApiClient.getClient()
                .create(ApiService.class);

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());

        // Ambil ID dari PropertyDetailActivity
        propertyId = getIntent()
                .getIntExtra("property_id", -1);

        roomId = getIntent()
                .getIntExtra("room_id", -1);

        if (propertyId <= 0 || roomId <= 0) {
            Toast.makeText(
                    this,
                    "ID properti atau kamar tidak valid",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        // Inisialisasi komponen UI
        tvDateRange = findViewById(R.id.tvDateRange);
        tvNights = findViewById(R.id.tvNights);
        tvTotal = findViewById(R.id.tvTotal);

        tilGuests = findViewById(R.id.tilGuests);
        etGuests = findViewById(R.id.etGuests);

        // Nonaktifkan tombol sampai data server selesai dimuat
        findViewById(R.id.btnBook).setEnabled(false);

        findViewById(R.id.btnPickDates)
                .setOnClickListener(v -> {
                    if (isDataLoaded) {
                        showDatePicker();
                    }
                });

        findViewById(R.id.btnBook)
                .setOnClickListener(v -> submit());

        // Ambil properti dan kamar dari MySQL
        loadPropertyDetail();
    }

    // =====================================
    // MENGAMBIL DETAIL PROPERTI DARI MYSQL
    // =====================================

    private void loadPropertyDetail() {

        apiService.getPropertyDetail(propertyId)
                .enqueue(new Callback<PropertyDetailResponse>() {

                    @Override
                    public void onResponse(
                            Call<PropertyDetailResponse> call,
                            Response<PropertyDetailResponse> response
                    ) {

                        if (!response.isSuccessful()) {
                            showLoadError(
                                    "Gagal mengambil properti. HTTP "
                                            + response.code()
                            );
                            return;
                        }

                        PropertyDetailResponse result = response.body();

                        if (result == null
                                || !result.success
                                || result.property == null) {

                            showLoadError(
                                    result != null && result.message != null
                                            ? result.message
                                            : "Data properti tidak ditemukan"
                            );
                            return;
                        }

                        property = result.property;

                        // Setelah properti didapat, ambil kamar
                        loadRooms();
                    }

                    @Override
                    public void onFailure(
                            Call<PropertyDetailResponse> call,
                            Throwable t
                    ) {

                        showLoadError(
                                "Koneksi properti gagal: "
                                        + getErrorMessage(t)
                        );
                    }
                });
    }

    // =====================================
    // MENGAMBIL KAMAR DARI MYSQL
    // =====================================

    private void loadRooms() {

        apiService.getRooms(propertyId)
                .enqueue(new Callback<RoomResponse>() {

                    @Override
                    public void onResponse(
                            Call<RoomResponse> call,
                            Response<RoomResponse> response
                    ) {

                        if (!response.isSuccessful()) {
                            showLoadError(
                                    "Gagal mengambil kamar. HTTP "
                                            + response.code()
                            );
                            return;
                        }

                        RoomResponse result = response.body();

                        if (result == null || !result.success) {
                            showLoadError(
                                    result != null && result.message != null
                                            ? result.message
                                            : "Data kamar tidak ditemukan"
                            );
                            return;
                        }

                        List<RoomUnit> rooms = result.rooms;

                        if (rooms == null || rooms.isEmpty()) {
                            showLoadError(
                                    "Belum ada kamar pada properti ini"
                            );
                            return;
                        }

                        // Cari kamar berdasarkan ID dari Intent
                        room = null;

                        for (RoomUnit item : rooms) {

                            if (item != null && item.id == roomId) {
                                room = item;
                                break;
                            }
                        }

                        if (room == null) {
                            showLoadError(
                                    "Kamar yang dipilih tidak ditemukan pada properti ini"
                            );
                            return;
                        }

                        // Pastikan kamar memang milik properti tersebut
                        if (room.propertyId != propertyId) {
                            showLoadError(
                                    "Data kamar tidak sesuai dengan properti"
                            );
                            return;
                        }

                        // Data siap digunakan
                        isDataLoaded = true;

                        displayBookingInfo();

                        findViewById(R.id.btnBook)
                                .setEnabled(true);
                    }

                    @Override
                    public void onFailure(
                            Call<RoomResponse> call,
                            Throwable t
                    ) {

                        showLoadError(
                                "Koneksi kamar gagal: "
                                        + getErrorMessage(t)
                        );
                    }
                });
    }

    // =====================================
    // MENAMPILKAN INFORMASI BOOKING
    // =====================================

    private void displayBookingInfo() {

        ((TextView) findViewById(R.id.tvPropertyName))
                .setText(property.name);

        ((TextView) findViewById(R.id.tvRoomName))
                .setText(room.name);

        ((TextView) findViewById(R.id.tvRoomInfo))
                .setText(
                        DateUtil.rupiah(room.price)
                                + " / malam  •  maks. "
                                + room.capacity
                                + " orang"
                );
    }

    // =====================================
    // MENAMPILKAN ERROR SAAT MEMUAT DATA
    // =====================================

    private void showLoadError(String message) {

        isDataLoaded = false;

        findViewById(R.id.btnBook)
                .setEnabled(false);

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();

        // Kembali jika data booking tidak dapat dimuat
        finish();
    }

    private String getErrorMessage(Throwable t) {

        if (t == null || t.getMessage() == null) {
            return "Tidak diketahui";
        }

        return t.getMessage();
    }

    // =====================================
    // MEMBUKA DATE PICKER
    // =====================================

    private void showDatePicker() {

        CalendarConstraints constraints =
                new CalendarConstraints.Builder()
                        .setValidator(
                                DateValidatorPointForward.from(
                                        MaterialDatePicker
                                                .todayInUtcMilliseconds()
                                )
                        )
                        .build();

        MaterialDatePicker<Pair<Long, Long>> picker =
                MaterialDatePicker.Builder
                        .dateRangePicker()
                        .setTitleText(
                                "Pilih check-in dan check-out"
                        )
                        .setCalendarConstraints(constraints)
                        .build();

        picker.addOnPositiveButtonClickListener(selection -> {

            if (selection == null
                    || selection.first == null
                    || selection.second == null) {
                return;
            }

            checkIn = selection.first;
            checkOut = selection.second;

            updateSummary();
        });

        picker.show(
                getSupportFragmentManager(),
                "date_range"
        );
    }

    // =====================================
    // MEMPERBARUI RINGKASAN PEMESANAN
    // =====================================

    private void updateSummary() {

        if (!isDataLoaded || checkIn < 0 || checkOut < 0) {
            return;
        }

        int nights = DateUtil.nights(
                checkIn,
                checkOut
        );

        tvDateRange.setText(
                DateUtil.format(checkIn)
                        + "  →  "
                        + DateUtil.format(checkOut)
        );

        tvNights.setText(
                nights + " malam"
        );

        tvTotal.setText(
                DateUtil.rupiah(room.price * nights)
        );
    }

    // =====================================
    // VALIDASI DAN PROSES BOOKING
    // =====================================

    private void submit() {

        if (isSubmitting) {
            return;
        }

        if (!isDataLoaded || property == null || room == null) {

            Toast.makeText(
                    this,
                    "Data properti dan kamar belum siap",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        tilGuests.setError(null);

        // 1. Periksa session
        String token = session.getToken();

        if (token == null || token.trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Sesi login tidak ditemukan. Silakan login kembali.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        // 2. Periksa tanggal
        if (checkIn < 0 || checkOut < 0) {

            Toast.makeText(
                    this,
                    "Pilih tanggal menginap terlebih dahulu",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        int nights = DateUtil.nights(
                checkIn,
                checkOut
        );

        if (nights < 1) {

            Toast.makeText(
                    this,
                    "Minimal menginap satu malam",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // 3. Periksa jumlah tamu
        String guestStr = etGuests.getText() == null
                ? ""
                : etGuests.getText().toString().trim();

        if (guestStr.isEmpty()) {

            tilGuests.setError(
                    "Jumlah tamu wajib diisi"
            );

            return;
        }

        int guests;

        try {
            guests = Integer.parseInt(guestStr);

        } catch (NumberFormatException e) {

            tilGuests.setError(
                    "Jumlah tamu harus berupa angka"
            );

            return;
        }

        if (guests < 1) {

            tilGuests.setError(
                    "Minimal satu tamu"
            );

            return;
        }

        // 4. Periksa kapasitas kamar
        if (guests > room.capacity) {

            tilGuests.setError(
                    "Kapasitas kamar maksimal "
                            + room.capacity
                            + " orang"
            );

            return;
        }

        // 5. Periksa ID
        if (property.id < 1 || room.id < 1) {

            Toast.makeText(
                    this,
                    "ID properti atau kamar tidak valid",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        // 6. Nonaktifkan tombol agar tidak diklik berkali-kali
        isSubmitting = true;

        findViewById(R.id.btnBook)
                .setEnabled(false);

        Toast.makeText(
                this,
                "Mengirim pemesanan ke server...",
                Toast.LENGTH_SHORT
        ).show();

        // 7. Kirim booking ke MySQL
        apiService.createBooking(
                "Bearer " + token,
                property.id,
                room.id,
                checkIn,
                checkOut,
                guests
        ).enqueue(new Callback<BookingCreateResponse>() {

            @Override
            public void onResponse(
                    Call<BookingCreateResponse> call,
                    Response<BookingCreateResponse> response
            ) {

                isSubmitting = false;

                findViewById(R.id.btnBook)
                        .setEnabled(true);

                // Periksa response HTTP
                if (!response.isSuccessful()) {

                    String message =
                            "Gagal membuat pemesanan. HTTP "
                                    + response.code();

                    if (response.errorBody() != null) {

                        try {
                            message = response.errorBody().string();

                        } catch (Exception ignored) {
                        }
                    }

                    Toast.makeText(
                            BookingActivity.this,
                            message,
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                BookingCreateResponse result = response.body();

                if (result == null) {

                    Toast.makeText(
                            BookingActivity.this,
                            "Server tidak memberikan respons",
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                if (!result.success) {

                    Toast.makeText(
                            BookingActivity.this,
                            result.message != null
                                    ? result.message
                                    : "Pemesanan gagal",
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                // Booking berhasil
                String bookingCode =
                        result.bookingCode != null
                                ? result.bookingCode
                                : "SS-" + result.bookingId;

                String message =
                        "Pesanan berhasil disimpan ke server.\n\n"
                                + "Kode: " + bookingCode + "\n"
                                + "Total: "
                                + DateUtil.rupiah(result.totalPrice)
                                + "\n"
                                + "Durasi: " + result.nights
                                + " malam\n"
                                + "Status: " + result.status;

                new androidx.appcompat.app.AlertDialog.Builder(
                        BookingActivity.this
                )
                        .setTitle("Pemesanan Berhasil")
                        .setMessage(message)
                        .setCancelable(false)
                        .setPositiveButton(
                                "Lihat Riwayat",
                                (dialog, which) -> {

                                    Intent intent = new Intent(
                                            BookingActivity.this,
                                            BookingHistoryActivity.class
                                    );

                                    intent.putExtra(
                                            "booking_id",
                                            result.bookingId
                                    );

                                    startActivity(intent);
                                    finish();
                                }
                        )
                        .setNegativeButton(
                                "Tutup",
                                (dialog, which) -> finish()
                        )
                        .show();
            }

            @Override
            public void onFailure(
                    Call<BookingCreateResponse> call,
                    Throwable t
            ) {

                isSubmitting = false;

                findViewById(R.id.btnBook)
                        .setEnabled(true);

                Toast.makeText(
                        BookingActivity.this,
                        "Tidak dapat terhubung ke server: "
                                + getErrorMessage(t),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }
}

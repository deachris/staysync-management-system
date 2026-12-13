package com.example.staysync.activity;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.staysync.R;
import com.example.staysync.adapter.BookingAdapter;
import com.example.staysync.model.Booking;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.model.User;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiMessageResponse;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.BookingListResponse;
import com.example.staysync.network.CheckInResponse;
import com.example.staysync.utils.InvoicePdf;
import com.example.staysync.utils.QrUtil;
import com.example.staysync.utils.SessionManager;
import com.example.staysync.utils.ShakeDetector;
import com.example.staysync.utils.DialogUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.RequestBody;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BookingHistoryActivity extends BaseActivity {

    private SessionManager session;
    private ApiService api;
    private BookingAdapter adapter;

    private TextView tvEmpty;
    private RecyclerView rv;
    private View layoutEmpty;

    private ShakeDetector shakeDetector;

    private boolean loading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_booking_history);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        session = new SessionManager(this);

        api = ApiClient.getClient().create(ApiService.class);

        tvEmpty = findViewById(R.id.tvEmpty);
        rv = findViewById(R.id.rvBookings);
        layoutEmpty = findViewById(R.id.layoutEmpty);

        adapter = new BookingAdapter(
                new BookingAdapter.Listener() {

                    @Override
                    public void onShare(
                            BookingListResponse.BookingData booking
                    ) {
                        shareInvoice(booking);
                    }

                    @Override
                    public void onCancel(
                            BookingListResponse.BookingData booking
                    ) {
                        confirmCancel(booking);
                    }

                    @Override
                    public void onPay(
                            BookingListResponse.BookingData booking
                    ) {
                        Intent intent = new Intent(
                                BookingHistoryActivity.this,
                                PaymentActivity.class
                        );

                        intent.putExtra("booking_id", booking.id);

                        startActivity(intent);
                    }

                    @Override
                    public void onReview(
                            BookingListResponse.BookingData booking
                    ) {
                        Intent intent = new Intent(
                                BookingHistoryActivity.this,
                                ReviewActivity.class
                        );

                        intent.putExtra("booking_id", booking.id);

                        startActivity(intent);
                    }

                    @Override
                    public void onShowQr(
                            BookingListResponse.BookingData booking
                    ) {
                        generateQrFromServer(booking);
                    }
                }
        );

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

        if (shakeDetector != null) {
            shakeDetector.start();
        }

        loadData();
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (shakeDetector != null) {
            shakeDetector.stop();
        }
    }

    // ==========================================
    // MENGAMBIL RIWAYAT BOOKING
    // ==========================================

    private void loadData() {

        if (loading) {
            return;
        }

        if (!session.isLoggedIn()) {

            Toast.makeText(
                    this,
                    "Sesi login tidak ditemukan",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        loading = true;

        api.getMyBookings(getAuthorizationToken()).enqueue(
                new Callback<BookingListResponse>() {

                    @Override
                    public void onResponse(
                            Call<BookingListResponse> call,
                            Response<BookingListResponse> response
                    ) {

                        loading = false;

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            Toast.makeText(
                                    BookingHistoryActivity.this,
                                    "Gagal mengambil riwayat booking. HTTP "
                                            + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        BookingListResponse result = response.body();

                        if (!result.success) {

                            Toast.makeText(
                                    BookingHistoryActivity.this,
                                    "Server gagal mengambil booking",
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        List<BookingListResponse.BookingData> bookings =
                                result.bookings != null
                                        ? result.bookings
                                        : new ArrayList<>();

                        adapter.setItems(bookings);

                        boolean empty = bookings.isEmpty();

                        layoutEmpty.setVisibility(
                                empty ? View.VISIBLE : View.GONE
                        );

                        rv.setVisibility(
                                empty ? View.GONE : View.VISIBLE
                        );
                    }

                    @Override
                    public void onFailure(
                            Call<BookingListResponse> call,
                            Throwable t
                    ) {

                        loading = false;

                        Toast.makeText(
                                BookingHistoryActivity.this,
                                "Tidak dapat terhubung ke server: "
                                        + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    // ==========================================
    // TOKEN AUTENTIKASI
    // ==========================================

    private String getAuthorizationToken() {

        String token = session.getToken();

        if (token == null || token.trim().isEmpty()) {
            return "";
        }

        token = token.trim();

        if (token.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return token;
        }

        return "Bearer " + token;
    }

    // ==========================================
    // MEMBATALKAN BOOKING
    // ==========================================

    private void confirmCancel(
            BookingListResponse.BookingData booking
    ) {

        DialogUtil.showConfirm(
                this,
                "Batalkan pesanan?",
                "Pesanan SS-" + String.format(
                        java.util.Locale.US,
                        "%05d",
                        booking.id
                ) + " akan dibatalkan.",
                "Batalkan",
                () -> cancelBooking(booking)
        );
    }

    private void cancelBooking(
            BookingListResponse.BookingData booking
    ) {

        RequestBody bookingIdBody = RequestBody.create(
                MediaType.parse("text/plain"),
                String.valueOf(booking.id)
        );

        api.cancelBooking(
                getAuthorizationToken(),
                bookingIdBody
        ).enqueue(new Callback<ApiMessageResponse>() {

            @Override
            public void onResponse(
                    Call<ApiMessageResponse> call,
                    Response<ApiMessageResponse> response
            ) {

                if (!response.isSuccessful()
                        || response.body() == null) {

                    Toast.makeText(
                            BookingHistoryActivity.this,
                            "Pembatalan gagal. HTTP " + response.code(),
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                ApiMessageResponse result = response.body();

                if (result.success) {

                    Toast.makeText(
                            BookingHistoryActivity.this,
                            result.message != null
                                    ? result.message
                                    : "Pesanan berhasil dibatalkan",
                            Toast.LENGTH_SHORT
                    ).show();

                    loadData();

                } else {

                    Toast.makeText(
                            BookingHistoryActivity.this,
                            result.message != null
                                    ? result.message
                                    : "Booking gagal dibatalkan",
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<ApiMessageResponse> call,
                    Throwable t
            ) {

                Toast.makeText(
                        BookingHistoryActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // ==========================================
    // KONVERSI DATA API KE MODEL BOOKING
    // ==========================================

    private Booking toBooking(
            BookingListResponse.BookingData data
    ) {

        Booking booking = new Booking();

        booking.id = data.id;
        booking.guestId = data.guest_id;
        booking.propertyId = data.property_id;
        booking.roomId = data.room_id;

        booking.checkIn = data.check_in;
        booking.checkOut = data.check_out;

        booking.guestCount = data.guest_count;
        booking.nights = data.nights;

        booking.totalPrice = data.total_price;
        booking.status = data.status;
        booking.createdAt = data.created_at;

        return booking;
    }

    // ==========================================
    // MEMBUAT DATA TAMU, PROPERTY, DAN KAMAR
    // ==========================================

    private User toGuest(
            BookingListResponse.BookingData data
    ) {

        User guest = new User();

        guest.id = data.guest_id;
        guest.name = session.getName();

        return guest;
    }

    private Property toProperty(
            BookingListResponse.BookingData data
    ) {

        Property property = new Property();

        property.id = data.property_id;
        property.name = data.property_name;
        property.address = "-";

        return property;
    }

    private RoomUnit toRoom(
            BookingListResponse.BookingData data
    ) {

        RoomUnit room = new RoomUnit();

        room.id = data.room_id;
        room.propertyId = data.property_id;
        room.name = data.room_name;

        return room;
    }

    // ==========================================
    // MEMBAGIKAN INVOICE DENGAN QR SERVER
    // ==========================================

    private void shareInvoice(
            BookingListResponse.BookingData booking
    ) {

        if (!session.isLoggedIn()) {

            Toast.makeText(
                    this,
                    "Silakan login kembali.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Toast.makeText(
                this,
                "Menyiapkan invoice dan QR...",
                Toast.LENGTH_SHORT
        ).show();

        requestQrToken(booking, true);
    }

    // ==========================================
    // MEMINTA TOKEN QR DARI SERVER
    // ==========================================

    private void generateQrFromServer(
            BookingListResponse.BookingData booking
    ) {

        requestQrToken(booking, false);
    }

    private void requestQrToken(
            BookingListResponse.BookingData booking,
            boolean createInvoice
    ) {

        Map<String, Integer> body = new HashMap<>();
        body.put("booking_id", booking.id);

        api.generateCheckInQR(
                getAuthorizationToken(),
                body
        ).enqueue(new Callback<CheckInResponse>() {

            @Override
            public void onResponse(
                    Call<CheckInResponse> call,
                    Response<CheckInResponse> response
            ) {

                if (!response.isSuccessful()
                        || response.body() == null) {

                    Toast.makeText(
                            BookingHistoryActivity.this,
                            "Gagal membuat QR. HTTP " + response.code(),
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                CheckInResponse result = response.body();

                if (!result.success
                        || result.qr_token == null
                        || result.qr_token.trim().isEmpty()) {

                    Toast.makeText(
                            BookingHistoryActivity.this,
                            result.message != null
                                    ? result.message
                                    : "Token QR tidak tersedia.",
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                String serverToken = result.qr_token.trim();

                if (createInvoice) {
                    createAndShareInvoice(booking, serverToken);
                } else {
                    showQrDialog(booking, serverToken);
                }
            }

            @Override
            public void onFailure(
                    Call<CheckInResponse> call,
                    Throwable t
            ) {

                Toast.makeText(
                        BookingHistoryActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // ==========================================
    // MEMBUAT PDF INVOICE DENGAN TOKEN QR
    // ==========================================

    private void createAndShareInvoice(
            BookingListResponse.BookingData data,
            String serverToken
    ) {

        try {

            Booking booking = toBooking(data);
            User guest = toGuest(data);
            Property property = toProperty(data);
            RoomUnit room = toRoom(data);

            // Token QR dari server diteruskan ke InvoicePdf.
            File pdf = InvoicePdf.create(
                    this,
                    booking,
                    guest,
                    property,
                    room,
                    serverToken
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
                    "Invoice SS-" + String.format(
                            java.util.Locale.US,
                            "%05d",
                            data.id
                    )
            );

            send.putExtra(Intent.EXTRA_STREAM, uri);

            send.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            startActivity(
                    Intent.createChooser(
                            send,
                            "Bagikan invoice"
                    )
            );

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Gagal membuat invoice: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // ==========================================
    // MENAMPILKAN QR DARI TOKEN SERVER
    // ==========================================

    private void showQrDialog(
            BookingListResponse.BookingData booking,
            String serverToken
    ) {

        try {

            Dialog dialog = new Dialog(this);

            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

            LinearLayout content = new LinearLayout(this);

            content.setOrientation(LinearLayout.VERTICAL);
            content.setGravity(Gravity.CENTER);
            content.setPadding(28, 28, 28, 24);

            content.setBackground(
                    new ColorDrawable(Color.WHITE)
            );

            TextView title = new TextView(this);

            title.setText("QR Check-in");
            title.setTextColor(Color.rgb(43, 58, 103));
            title.setTextSize(20);
            title.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
            );
            title.setGravity(Gravity.CENTER);

            content.addView(title);

            TextView code = new TextView(this);

            code.setText(
                    "SS-" + String.format(
                            java.util.Locale.US,
                            "%05d",
                            booking.id
                    )
            );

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
                    QrUtil.payload(serverToken),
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

            caption.setText(
                    "Tunjukkan QR ini kepada Owner saat check-in."
            );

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
            dialog.show();

            if (dialog.getWindow() != null) {

                dialog.getWindow().setBackgroundDrawable(
                        new ColorDrawable(Color.TRANSPARENT)
                );

                int width = (int) (
                        getResources().getDisplayMetrics().widthPixels
                                * 0.88f
                );

                dialog.getWindow().setLayout(
                        width,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
            }

            dialog.setOnDismissListener(d -> {
                if (!qr.isRecycled()) {
                    qr.recycle();
                }
            });

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "QR tidak dapat dibuat: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}

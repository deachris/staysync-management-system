
package com.example.staysync.activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.adapter.OwnerBookingAdapter;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiMessageResponse;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.PaymentListResponse;
import com.example.staysync.utils.SessionManager;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OwnerBookingsActivity extends AppCompatActivity
        implements OwnerBookingAdapter.Listener {

    private static final String BASE_URL =
            "http://10.160.242.113/staysync_api/";

    private RecyclerView rvBookings;
    private View layoutEmpty;
    private ChipGroup chipGroupFilter;

    private Chip chipPending;
    private Chip chipConfirmed;
    private Chip chipFinished;
    private Chip chipAll;

    private View btnBack;
    private View btnScanCheckIn;

    private OwnerBookingAdapter adapter;
    private ApiService apiService;
    private SessionManager session;

    private final List<PaymentListResponse.PaymentData> allPayments =
            new ArrayList<>();

    private String currentFilter = "MENUNGGU_KONFIRMASI";

    private Call<PaymentListResponse> paymentsCall;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_bookings);

        session = new SessionManager(this);
        apiService = ApiClient.getClient().create(ApiService.class);

        initViews();
        setupRecyclerView();
        setupFilters();
        setupButtons();

        if (!session.isLoggedIn()) {
            Toast.makeText(
                    this,
                    "Sesi login tidak ditemukan. Silakan login kembali.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }
    }

    private void initViews() {
        rvBookings = findViewById(R.id.rvBookings);
        layoutEmpty = findViewById(R.id.layoutEmpty);

        chipGroupFilter = findViewById(R.id.chipGroupFilter);

        chipPending = findViewById(R.id.chipPending);
        chipConfirmed = findViewById(R.id.chipConfirmed);
        chipFinished = findViewById(R.id.chipFinished);
        chipAll = findViewById(R.id.chipAll);

        btnBack = findViewById(R.id.btnBack);
        btnScanCheckIn = findViewById(R.id.btnScanCheckIn);
    }

    private void setupRecyclerView() {
        adapter = new OwnerBookingAdapter(this, this);

        rvBookings.setLayoutManager(
                new LinearLayoutManager(this)
        );

        rvBookings.setAdapter(adapter);
    }

    private void setupFilters() {

        chipGroupFilter.setSingleSelection(true);
        chipGroupFilter.setSelectionRequired(true);

        chipGroupFilter.setOnCheckedStateChangeListener(
                (group, checkedIds) -> {

                    if (checkedIds == null || checkedIds.isEmpty()) {
                        return;
                    }

                    int selectedId = checkedIds.get(0);

                    if (selectedId == R.id.chipPending) {
                        currentFilter = "MENUNGGU_KONFIRMASI";

                    } else if (selectedId == R.id.chipConfirmed) {
                        currentFilter = "DIKONFIRMASI";

                    } else if (selectedId == R.id.chipFinished) {
                        currentFilter = "SELESAI";

                    } else if (selectedId == R.id.chipAll) {
                        currentFilter = "SEMUA";
                    }

                    applyFilter();
                }
        );

        // Filter awal ketika halaman dibuka.
        chipPending.setChecked(true);
    }

    private void setupButtons() {

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        if (btnScanCheckIn != null) {
            btnScanCheckIn.setOnClickListener(v -> {

                if (!session.isLoggedIn()) {
                    Toast.makeText(
                            this,
                            "Silakan login kembali.",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                Intent intent = new Intent(
                        OwnerBookingsActivity.this,
                        ScanCheckInActivity.class
                );

                startActivity(intent);
            });
        }
    }

    private String getAuthorizationToken() {

        if (session == null || !session.isLoggedIn()) {
            return "";
        }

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

    private void loadOwnerPayments() {

        String token = getAuthorizationToken();

        if (token.isEmpty()) {
            Toast.makeText(
                    this,
                    "Token login tidak ditemukan. Silakan login kembali.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        if (paymentsCall != null) {
            paymentsCall.cancel();
        }

        paymentsCall = apiService.getOwnerPayments(token);

        paymentsCall.enqueue(new Callback<PaymentListResponse>() {

            @Override
            public void onResponse(
                    @NonNull Call<PaymentListResponse> call,
                    @NonNull Response<PaymentListResponse> response
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().success) {

                    allPayments.clear();

                    if (response.body().payments != null) {
                        allPayments.addAll(
                                response.body().payments
                        );
                    }

                    applyFilter();

                } else {

                    showLoadError(
                            getErrorMessage(
                                    response,
                                    "Gagal mengambil data pesanan."
                            )
                    );
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<PaymentListResponse> call,
                    @NonNull Throwable t
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (call.isCanceled()) {
                    return;
                }

                showLoadError(
                        "Koneksi gagal: " + t.getMessage()
                );
            }
        });
    }

    private void applyFilter() {

        List<PaymentListResponse.PaymentData> filtered =
                new ArrayList<>();

        for (PaymentListResponse.PaymentData item : allPayments) {

            if (item == null) {
                continue;
            }

            String bookingStatus = item.booking_status;

            if (bookingStatus == null) {
                continue;
            }

            if ("SEMUA".equals(currentFilter)
                    || currentFilter.equals(bookingStatus)) {

                filtered.add(item);
            }
        }

        adapter.setItems(filtered);

        boolean isEmpty = filtered.isEmpty();

        layoutEmpty.setVisibility(
                isEmpty ? View.VISIBLE : View.GONE
        );

        rvBookings.setVisibility(
                isEmpty ? View.GONE : View.VISIBLE
        );
    }

    private void showLoadError(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();

        // Data sebelumnya tetap ditampilkan jika tersedia.
        applyFilter();
    }

    @Override
    public void onConfirm(
            PaymentListResponse.PaymentData item
    ) {

        if (item == null) {
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Konfirmasi Pembayaran")
                .setMessage(
                        "Terima pembayaran untuk Booking #"
                                + item.booking_id + "?"
                )
                .setNegativeButton("Batal", null)
                .setPositiveButton(
                        "Konfirmasi",
                        (dialog, which) ->
                                decidePayment(
                                        item.payment_id,
                                        "DITERIMA"
                                )
                )
                .show();
    }

    @Override
    public void onReject(
            PaymentListResponse.PaymentData item
    ) {

        if (item == null) {
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Tolak Pembayaran")
                .setMessage(
                        "Apakah kamu yakin ingin menolak pembayaran "
                                + "Booking #" + item.booking_id + "?"
                )
                .setNegativeButton("Batal", null)
                .setPositiveButton(
                        "Tolak",
                        (dialog, which) ->
                                decidePayment(
                                        item.payment_id,
                                        "DITOLAK"
                                )
                )
                .show();
    }

    private void decidePayment(
            int paymentId,
            String decision
    ) {

        if (paymentId <= 0) {
            Toast.makeText(
                    this,
                    "ID pembayaran tidak valid.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String token = getAuthorizationToken();

        if (token.isEmpty()) {
            return;
        }

        RequestBody paymentIdBody = RequestBody.create(
                MediaType.parse("text/plain"),
                String.valueOf(paymentId)
        );

        RequestBody decisionBody = RequestBody.create(
                MediaType.parse("text/plain"),
                decision
        );

        apiService.decidePayment(
                token,
                paymentIdBody,
                decisionBody
        ).enqueue(new Callback<ApiMessageResponse>() {

            @Override
            public void onResponse(
                    @NonNull Call<ApiMessageResponse> call,
                    @NonNull Response<ApiMessageResponse> response
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                ApiMessageResponse result = response.body();

                if (response.isSuccessful()
                        && result != null
                        && result.success) {

                    Toast.makeText(
                            OwnerBookingsActivity.this,
                            result.message != null
                                    ? result.message
                                    : "Status pembayaran berhasil diperbarui.",
                            Toast.LENGTH_LONG
                    ).show();

                    if ("DITERIMA".equals(decision)) {
                        chipConfirmed.setChecked(true);
                    }

                    loadOwnerPayments();

                } else {

                    showApiError(
                            response,
                            "Gagal memproses pembayaran."
                    );
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<ApiMessageResponse> call,
                    @NonNull Throwable t
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (call.isCanceled()) {
                    return;
                }

                Toast.makeText(
                        OwnerBookingsActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    @Override
    public void onMarkFinished(
            PaymentListResponse.PaymentData item
    ) {

        if (item == null) {
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Selesaikan Booking")
                .setMessage(
                        "Tandai Booking #" + item.booking_id
                                + " sebagai selesai?"
                )
                .setNegativeButton("Batal", null)
                .setPositiveButton(
                        "Ya, Selesaikan",
                        (dialog, which) ->
                                completeBooking(item.booking_id)
                )
                .show();
    }

    private void completeBooking(int bookingId) {

        if (bookingId <= 0) {
            return;
        }

        String token = getAuthorizationToken();

        if (token.isEmpty()) {
            return;
        }

        RequestBody bookingIdBody = RequestBody.create(
                MediaType.parse("text/plain"),
                String.valueOf(bookingId)
        );

        apiService.completeBooking(
                token,
                bookingIdBody
        ).enqueue(new Callback<ApiMessageResponse>() {

            @Override
            public void onResponse(
                    @NonNull Call<ApiMessageResponse> call,
                    @NonNull Response<ApiMessageResponse> response
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                ApiMessageResponse result = response.body();

                if (response.isSuccessful()
                        && result != null
                        && result.success) {

                    Toast.makeText(
                            OwnerBookingsActivity.this,
                            result.message != null
                                    ? result.message
                                    : "Booking berhasil diselesaikan.",
                            Toast.LENGTH_LONG
                    ).show();

                    loadOwnerPayments();

                } else {

                    showApiError(
                            response,
                            "Gagal menyelesaikan booking."
                    );
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<ApiMessageResponse> call,
                    @NonNull Throwable t
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (call.isCanceled()) {
                    return;
                }

                Toast.makeText(
                        OwnerBookingsActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    @Override
    public void onViewProof(String path) {

        if (path == null || path.trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Bukti pembayaran tidak tersedia.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String imageUrl = makeProofUrl(path);

        ImageView imageView = new ImageView(this);

        imageView.setAdjustViewBounds(true);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);

        int padding = (int) (12 * getResources()
                .getDisplayMetrics().density);

        FrameLayout container = new FrameLayout(this);

        container.setPadding(
                padding,
                padding,
                padding,
                padding
        );

        container.addView(
                imageView,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.CENTER
                )
        );

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Bukti Pembayaran")
                .setView(container)
                .setPositiveButton("Tutup", null)
                .create();

        Glide.with(this)
                .load(imageUrl)
                .placeholder(R.drawable.ic_image_placeholder)
                .error(R.drawable.ic_image_placeholder)
                .into(imageView);

        dialog.show();
    }

    private String makeProofUrl(String path) {

        String value = path.trim();

        if (value.startsWith("http://")
                || value.startsWith("https://")) {
            return value;
        }

        if (value.startsWith("/")) {
            value = value.substring(1);
        }

        return BASE_URL + value;
    }

    private String getErrorMessage(
            Response<?> response,
            String defaultMessage
    ) {

        try {
            if (response.errorBody() != null) {

                String errorJson = response.errorBody().string();

                JSONObject json = new JSONObject(errorJson);

                if (json.has("message")) {
                    return json.getString("message");
                }
            }

        } catch (Exception ignored) {
            // Gunakan pesan default.
        }

        return defaultMessage + " (HTTP " + response.code() + ")";
    }

    private void showApiError(
            Response<ApiMessageResponse> response,
            String defaultMessage
    ) {

        String message = defaultMessage;

        try {
            if (response.errorBody() != null) {

                String errorJson = response.errorBody().string();

                JSONObject json = new JSONObject(errorJson);

                if (json.has("message")) {
                    message = json.getString("message");
                }

            } else if (response.body() != null
                    && response.body().message != null) {

                message = response.body().message;
            }

        } catch (Exception ignored) {
            // Gunakan pesan default.
        }

        Toast.makeText(
                this,
                message + " (HTTP " + response.code() + ")",
                Toast.LENGTH_LONG
        ).show();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (adapter != null
                && session != null
                && session.isLoggedIn()) {

            loadOwnerPayments();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (paymentsCall != null) {
            paymentsCall.cancel();
        }
    }
}

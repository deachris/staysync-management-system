
package com.example.staysync.activity;

import android.animation.ValueAnimator;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.staysync.R;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.PaymentListResponse;
import com.example.staysync.utils.SessionManager;
import com.example.staysync.view.BarChartView;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OwnerDashboardActivity extends BaseActivity {

    private static final long DAY_MS = 24L * 60L * 60L * 1000L;

    private static final String STATUS_PENDING = "MENUNGGU_KONFIRMASI";
    private static final String STATUS_CONFIRMED = "DIKONFIRMASI";
    private static final String STATUS_FINISHED = "SELESAI";
    private static final String PAYMENT_ACCEPTED = "DITERIMA";

    private final Locale locale = new Locale("id", "ID");
    private final TimeZone timeZone =
            TimeZone.getTimeZone("Asia/Jakarta");

    private AppDatabase db;
    private SessionManager session;

    private ApiService apiService;
    private Call<PaymentListResponse> paymentCall;

    private int ownerId;

    private LinearLayout topPropertiesContainer;
    private TextView tvEmpty;
    private BarChartView chart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_dashboard);

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        ownerId = session.getUserId();

        apiService = ApiClient.getClient()
                .create(ApiService.class);

        findViewById(R.id.btnDashboardBack)
                .setOnClickListener(v -> finish());

        TextView greeting =
                findViewById(R.id.tvDashboardGreeting);

        String ownerName = session.getName();

        greeting.setText(
                ownerName != null && !ownerName.trim().isEmpty()
                        ? "Ringkasan performa penginapan, "
                          + ownerName.trim()
                        : "Ringkasan performa penginapan Anda"
        );

        topPropertiesContainer =
                findViewById(R.id.layoutTopProperties);

        tvEmpty = findViewById(R.id.tvDashboardEmpty);

        chart = findViewById(R.id.dashboardBarChart);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboard();
    }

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

    private void loadDashboard() {

        if (paymentCall != null) {
            paymentCall.cancel();
        }

        String token = getAuthorizationToken();

        if (token.isEmpty()) {
            Toast.makeText(
                    this,
                    "Token login tidak ditemukan. Silakan login kembali.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        paymentCall = apiService.getOwnerPayments(token);

        paymentCall.enqueue(new Callback<PaymentListResponse>() {

            @Override
            public void onResponse(
                    Call<PaymentListResponse> call,
                    Response<PaymentListResponse> response
            ) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (!response.isSuccessful()) {
                    Toast.makeText(
                            OwnerDashboardActivity.this,
                            "Gagal mengambil transaksi. Kode: "
                                    + response.code(),
                            Toast.LENGTH_LONG
                    ).show();
                    return;
                }

                PaymentListResponse result = response.body();

                if (result == null || !result.success) {
                    Toast.makeText(
                            OwnerDashboardActivity.this,
                            "Data transaksi tidak dapat dibaca.",
                            Toast.LENGTH_LONG
                    ).show();
                    return;
                }

                List<PaymentListResponse.PaymentData> payments =
                        result.payments;

                if (payments == null) {
                    payments = new ArrayList<>();
                }

                renderDashboard(payments);
            }

            @Override
            public void onFailure(
                    Call<PaymentListResponse> call,
                    Throwable t
            ) {

                if (call.isCanceled()
                        || isFinishing()
                        || isDestroyed()) {
                    return;
                }

                Toast.makeText(
                        OwnerDashboardActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void renderDashboard(
            List<PaymentListResponse.PaymentData> payments
    ) {

        List<Property> properties =
                db.propertyDao().getByOwner(ownerId);

        if (properties == null) {
            properties = new ArrayList<>();
        }

        Calendar now = Calendar.getInstance(timeZone);

        Calendar currentMonth = (Calendar) now.clone();

        currentMonth.set(Calendar.DAY_OF_MONTH, 1);
        currentMonth.set(Calendar.HOUR_OF_DAY, 0);
        currentMonth.set(Calendar.MINUTE, 0);
        currentMonth.set(Calendar.SECOND, 0);
        currentMonth.set(Calendar.MILLISECOND, 0);

        long monthStart = currentMonth.getTimeInMillis();

        Calendar nextMonth = (Calendar) currentMonth.clone();
        nextMonth.add(Calendar.MONTH, 1);

        long monthEnd = nextMonth.getTimeInMillis();

        int daysInMonth =
                currentMonth.getActualMaximum(Calendar.DAY_OF_MONTH);

        Calendar sixMonthsStart =
                (Calendar) currentMonth.clone();

        sixMonthsStart.add(Calendar.MONTH, -5);

        Calendar sixMonthsEnd =
                (Calendar) currentMonth.clone();

        sixMonthsEnd.add(Calendar.MONTH, 1);

        long sixStart = sixMonthsStart.getTimeInMillis();
        long sixEnd = sixMonthsEnd.getTimeInMillis();

        Set<Integer> allBookingIds = new HashSet<>();
        Set<Integer> pendingBookingIds = new HashSet<>();

        double monthIncome = 0;
        double[] income = new double[6];

        // Jumlah semua kamar yang tersedia di database lokal.
        int totalRooms = 0;

        for (Property property : properties) {

            List<RoomUnit> rooms =
                    db.roomUnitDao().getByProperty(property.id);

            if (rooms != null) {
                totalRooms += rooms.size();
            }
        }

        // Menyimpan kamar yang sudah dihitung pada setiap tanggal.
        Set<String> occupiedRoomDays = new HashSet<>();

        Map<Integer, PropertySummary> propertyOrders =
                new HashMap<>();

        for (PaymentListResponse.PaymentData payment : payments) {

            if (payment == null) {
                continue;
            }

            String bookingStatus =
                    normalizeStatus(payment.booking_status);

            String paymentStatus =
                    normalizeStatus(payment.payment_status);

            allBookingIds.add(payment.booking_id);

            if (STATUS_PENDING.equals(bookingStatus)) {
                pendingBookingIds.add(payment.booking_id);
            }

            // Data properti terlaris.
            if (!"DIBATALKAN".equals(bookingStatus)) {

                PropertySummary summary =
                        propertyOrders.get(payment.property_id);

                if (summary == null) {

                    summary = new PropertySummary();

                    summary.id = payment.property_id;
                    summary.name = payment.property_name;

                    propertyOrders.put(
                            payment.property_id,
                            summary
                    );
                }

                summary.bookingIds.add(payment.booking_id);
            }

            // Pendapatan.
            if (PAYMENT_ACCEPTED.equals(paymentStatus)) {

                double amount = payment.total_price > 0
                        ? payment.total_price
                        : payment.amount;

                long paymentDate =
                        normalizeTimestamp(payment.payment_created_at);

                if (paymentDate >= monthStart
                        && paymentDate < monthEnd) {
                    monthIncome += amount;
                }

                if (paymentDate >= sixStart
                        && paymentDate < sixEnd) {

                    Calendar paymentCalendar =
                            Calendar.getInstance(timeZone);

                    paymentCalendar.setTimeInMillis(paymentDate);

                    int monthOffset =
                            (paymentCalendar.get(Calendar.YEAR)
                                    - sixMonthsStart.get(Calendar.YEAR))
                                    * 12
                                    + paymentCalendar.get(Calendar.MONTH)
                                    - sixMonthsStart.get(Calendar.MONTH);

                    if (monthOffset >= 0 && monthOffset < 6) {
                        income[monthOffset] += amount;
                    }
                }
            }

            // Hitung hunian hanya untuk booking terkonfirmasi/selesai.
            if (!isCountedStatus(bookingStatus)) {
                continue;
            }

            long checkIn =
                    normalizeTimestamp(payment.check_in);

            long checkOut =
                    normalizeTimestamp(payment.check_out);

            if (checkIn <= 0 || checkOut <= checkIn) {
                continue;
            }

            long overlapStart = Math.max(checkIn, monthStart);
            long overlapEnd = Math.min(checkOut, monthEnd);

            if (overlapEnd <= overlapStart) {
                continue;
            }

            // Identitas kamar. Jika room_id tidak tersedia,
            // gunakan booking_id sebagai identitas sementara.
            String roomKey = payment.room_id > 0
                    ? "ROOM_" + payment.room_id
                    : "BOOKING_" + payment.booking_id;

            Calendar occupiedDay =
                    Calendar.getInstance(timeZone);

            occupiedDay.setTimeInMillis(overlapStart);

            occupiedDay.set(Calendar.HOUR_OF_DAY, 0);
            occupiedDay.set(Calendar.MINUTE, 0);
            occupiedDay.set(Calendar.SECOND, 0);
            occupiedDay.set(Calendar.MILLISECOND, 0);

            while (occupiedDay.getTimeInMillis() < overlapEnd) {

                String dayKey = roomKey + "_"
                        + occupiedDay.getTimeInMillis();

                // Set mencegah kamar yang sama dihitung dua kali.
                occupiedRoomDays.add(dayKey);

                occupiedDay.add(Calendar.DAY_OF_MONTH, 1);
            }
        }

        int totalOrders = allBookingIds.size();
        int pending = pendingBookingIds.size();

        // Total kamar terisi per hari.
        long occupiedNights = occupiedRoomDays.size();

        // Tingkat hunian dalam satu bulan.
        double occupancy = 0;

        if (totalRooms > 0 && daysInMonth > 0) {

            occupancy =
                    (occupiedNights * 100d)
                            / (totalRooms * (double) daysInMonth);

            occupancy = Math.min(100d, occupancy);
        }

        animateNumber(
                findViewById(R.id.tvIncomeValue),
                monthIncome,
                true
        );

        animateNumber(
                findViewById(R.id.tvOrdersValue),
                totalOrders,
                false
        );

        animateNumber(
                findViewById(R.id.tvPendingValue),
                pending,
                false
        );

        animateNumber(
                findViewById(R.id.tvOccupancyValue),
                occupancy,
                false
        );

        // Grafik enam bulan.
        String[] monthLabels = new String[6];

        String[] monthNames = {
                "Jan", "Feb", "Mar", "Apr",
                "Mei", "Jun", "Jul", "Agu",
                "Sep", "Okt", "Nov", "Des"
        };

        Calendar labelCalendar =
                (Calendar) sixMonthsStart.clone();

        for (int i = 0; i < 6; i++) {

            monthLabels[i] =
                    monthNames[labelCalendar.get(Calendar.MONTH)];

            labelCalendar.add(Calendar.MONTH, 1);
        }

        chart.setData(monthLabels, income, 5);

        renderTopProperties(propertyOrders);

        tvEmpty.setVisibility(
                payments.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );
    }

    // Mendukung timestamp Unix dalam detik maupun milidetik.
    private long normalizeTimestamp(long timestamp) {

        if (timestamp <= 0) {
            return 0;
        }

        // Timestamp 10 digit biasanya dalam detik.
        if (timestamp < 100000000000L) {
            return timestamp * 1000L;
        }

        return timestamp;
    }

    private String normalizeStatus(String status) {

        return status == null
                ? ""
                : status.trim().toUpperCase(Locale.ROOT);
    }

    private boolean isCountedStatus(String status) {

        return STATUS_CONFIRMED.equals(status)
                || STATUS_FINISHED.equals(status);
    }

    private void animateNumber(
            TextView target,
            double endValue,
            boolean currency
    ) {

        ValueAnimator animator = ValueAnimator.ofFloat(
                0f,
                (float) Math.max(0d, endValue)
        );

        animator.setDuration(600);

        animator.addUpdateListener(a -> {

            double value = (float) a.getAnimatedValue();

            String formatted;

            if (currency) {

                formatted = formatRupiah(Math.round(value));

            } else if (target.getId() == R.id.tvOccupancyValue) {

                formatted = String.format(
                        locale,
                        "%.1f%%",
                        value
                );

            } else {

                formatted = NumberFormat
                        .getIntegerInstance(locale)
                        .format(Math.round(value));
            }

            target.setText(formatted);
        });

        animator.start();
    }

    private String formatRupiah(long amount) {

        return "Rp " + NumberFormat
                .getIntegerInstance(locale)
                .format(amount);
    }

    private void renderTopProperties(
            Map<Integer, PropertySummary> counts
    ) {

        topPropertiesContainer.removeAllViews();

        List<PropertySummary> sorted =
                new ArrayList<>(counts.values());

        Collections.sort(sorted, (a, b) ->
                Integer.compare(
                        b.bookingIds.size(),
                        a.bookingIds.size()
                )
        );

        int max = 0;

        for (PropertySummary item : sorted) {
            max = Math.max(max, item.bookingIds.size());
        }

        int shown = Math.min(3, sorted.size());

        for (int i = 0; i < shown; i++) {

            PropertySummary property = sorted.get(i);

            int count = property.bookingIds.size();

            View row = getLayoutInflater().inflate(
                    R.layout.item_dashboard_property,
                    topPropertiesContainer,
                    false
            );

            TextView rank =
                    row.findViewById(R.id.tvPropertyRank);

            TextView name =
                    row.findViewById(R.id.tvPropertyName);

            TextView orders =
                    row.findViewById(R.id.tvPropertyOrders);

            View progress =
                    row.findViewById(R.id.viewPropertyProgress);

            rank.setText(String.valueOf(i + 1));

            name.setText(
                    property.name == null
                            || property.name.trim().isEmpty()
                            ? "Properti tanpa nama"
                            : property.name
            );

            orders.setText(count + " pesanan");

            float fraction = max == 0
                    ? 0f
                    : count / (float) max;

            progress.post(() -> {

                android.view.ViewGroup.LayoutParams params =
                        progress.getLayoutParams();

                View parent = (View) progress.getParent();

                int available = parent.getWidth();

                params.width = Math.max(
                        0,
                        (int) (available * fraction)
                );

                progress.setLayoutParams(params);
            });

            topPropertiesContainer.addView(row);
        }

        if (shown == 0) {

            TextView empty = new TextView(this);

            empty.setText("Belum ada transaksi properti.");
            empty.setTextColor(0xFF6B7BA8);
            empty.setTextSize(13);

            topPropertiesContainer.addView(empty);
        }
    }

    private static class PropertySummary {

        int id;
        String name;

        Set<Integer> bookingIds = new HashSet<>();
    }

    @Override
    protected void onDestroy() {

        if (paymentCall != null) {
            paymentCall.cancel();
        }

        super.onDestroy();
    }
}

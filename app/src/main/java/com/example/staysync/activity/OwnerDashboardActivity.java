package com.example.staysync.activity;

import android.animation.ValueAnimator;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.staysync.R;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Booking;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.model.User;
import com.example.staysync.utils.SessionManager;
import com.example.staysync.view.BarChartView;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public class OwnerDashboardActivity extends BaseActivity {

    private static final long DAY_MS =
            24L * 60L * 60L * 1000L;

    private final Locale locale = new Locale("id", "ID");

    private AppDatabase db;
    private int ownerId;

    private LinearLayout topPropertiesContainer;
    private TextView tvEmpty;
    private BarChartView chart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_dashboard);

        db = AppDatabase.getInstance(this);
        ownerId = new SessionManager(this).getUserId();

        findViewById(R.id.btnDashboardBack)
                .setOnClickListener(v -> finish());

        TextView greeting =
                findViewById(R.id.tvDashboardGreeting);

        User owner = db.userDao().getById(ownerId);

        greeting.setText(
                owner != null
                        && owner.name != null
                        && !owner.name.trim().isEmpty()
                        ? "Ringkasan performa penginapan, "
                          + owner.name.trim()
                        : "Ringkasan performa penginapan Anda"
        );

        topPropertiesContainer =
                findViewById(R.id.layoutTopProperties);

        tvEmpty = findViewById(R.id.tvDashboardEmpty);

        chart = findViewById(R.id.dashboardBarChart);

        loadDashboard();
    }

    private void loadDashboard() {

        List<Property> properties =
                db.propertyDao().getByOwner(ownerId);

        List<Booking> bookings =
                db.bookingDao().getByOwner(ownerId);

        Calendar now = Calendar.getInstance(
                TimeZone.getTimeZone("UTC")
        );

        int totalOrders = bookings.size();
        int pending = 0;

        double monthIncome = 0;
        double[] income = new double[6];

        // Awal bulan ini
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
                currentMonth.getActualMaximum(
                        Calendar.DAY_OF_MONTH
                );

        // Rentang enam bulan
        Calendar sixMonthsStart =
                (Calendar) currentMonth.clone();

        sixMonthsStart.add(Calendar.MONTH, -5);

        long sixStart =
                sixMonthsStart.getTimeInMillis();

        Calendar sixMonthsEnd =
                (Calendar) currentMonth.clone();

        sixMonthsEnd.add(Calendar.MONTH, 1);

        long sixEnd =
                sixMonthsEnd.getTimeInMillis();

        // Hitung total kamar dan inisialisasi properti
        Map<Integer, Integer> propertyOrders =
                new HashMap<>();

        int totalRooms = 0;

        for (Property property : properties) {

            List<RoomUnit> rooms =
                    db.roomUnitDao().getByProperty(property.id);

            totalRooms += rooms == null ? 0 : rooms.size();

            propertyOrders.put(property.id, 0);
        }

        long occupiedNights = 0;

        // Proses pesanan
        for (Booking booking : bookings) {

            if (Booking.STATUS_MENUNGGU_KONFIRMASI
                    .equals(booking.status)) {
                pending++;
            }

            if (!isCountedStatus(booking.status)) {
                continue;
            }

            // Pendapatan bulan ini
            if (booking.checkIn >= monthStart
                    && booking.checkIn < monthEnd) {

                monthIncome += booking.totalPrice;
            }

            // Pendapatan enam bulan terakhir
            if (booking.checkIn >= sixStart
                    && booking.checkIn < sixEnd) {

                Calendar checkInCal = Calendar.getInstance(
                        TimeZone.getTimeZone("UTC")
                );

                checkInCal.setTimeInMillis(booking.checkIn);

                int monthOffset =
                        (checkInCal.get(Calendar.YEAR)
                                - sixMonthsStart.get(Calendar.YEAR))
                                * 12
                                + checkInCal.get(Calendar.MONTH)
                                - sixMonthsStart.get(Calendar.MONTH);

                if (monthOffset >= 0 && monthOffset < 6) {
                    income[monthOffset] += booking.totalPrice;
                }
            }

            // Hitung malam yang beririsan dengan bulan ini
            long overlapStart =
                    Math.max(booking.checkIn, monthStart);

            long overlapEnd =
                    Math.min(booking.checkOut, monthEnd);

            if (overlapEnd > overlapStart) {
                occupiedNights += Math.max(
                        0L,
                        (overlapEnd - overlapStart) / DAY_MS
                );
            }

            // Jumlah pesanan per properti
            Integer count =
                    propertyOrders.get(booking.propertyId);

            if (count != null) {
                propertyOrders.put(
                        booking.propertyId,
                        count + 1
                );
            }
        }

        // Tingkat hunian
        double occupancy = totalRooms <= 0
                ? 0d
                : Math.min(
                100d,
                occupiedNights * 100d
                / (totalRooms * (double) daysInMonth)
        );

        // Tampilkan kartu statistik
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

        // Label enam bulan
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

        // Indeks 5 adalah bulan berjalan
        chart.setData(monthLabels, income, 5);

        renderTopProperties(properties, propertyOrders);

        // Empty state
        tvEmpty.setVisibility(
                bookings.isEmpty() ? View.VISIBLE : View.GONE
        );
    }

    private boolean isCountedStatus(String status) {

        return Booking.STATUS_DIKONFIRMASI.equals(status)
                || Booking.STATUS_SELESAI.equals(status);
    }

    // Animasi angka 600 ms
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

    // Tampilkan tiga properti dengan pesanan terbanyak
    private void renderTopProperties(
            List<Property> properties,
            Map<Integer, Integer> counts
    ) {

        topPropertiesContainer.removeAllViews();

        List<Property> sorted =
                new ArrayList<>(properties);

        Collections.sort(sorted, (a, b) ->
                Integer.compare(
                        counts.containsKey(b.id)
                                ? counts.get(b.id) : 0,
                        counts.containsKey(a.id)
                                ? counts.get(a.id) : 0
                )
        );

        int max = 0;

        for (Property property : sorted) {
            max = Math.max(
                    max,
                    counts.containsKey(property.id)
                            ? counts.get(property.id) : 0
            );
        }

        int shown = Math.min(3, sorted.size());

        for (int i = 0; i < shown; i++) {

            Property property = sorted.get(i);

            int count = counts.containsKey(property.id)
                    ? counts.get(property.id) : 0;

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
                            ? "Properti tanpa nama"
                            : property.name
            );

            orders.setText(count + " pesanan");

            float fraction =
                    max == 0 ? 0f : count / (float) max;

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

            empty.setText("Belum ada properti.");
            empty.setTextColor(0xFF6B7BA8);
            empty.setTextSize(13);

            topPropertiesContainer.addView(empty);
        }
    }
}
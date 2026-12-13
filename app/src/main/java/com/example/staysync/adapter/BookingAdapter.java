package com.example.staysync.adapter;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.staysync.R;
import com.example.staysync.activity.PaymentActivity;
import com.example.staysync.model.Booking;
import com.example.staysync.network.BookingListResponse;
import com.example.staysync.utils.DateUtil;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BookingAdapter
        extends RecyclerView.Adapter<BookingAdapter.VH> {

    public interface Listener {
        void onShare(BookingListResponse.BookingData booking);

        void onCancel(BookingListResponse.BookingData booking);

        void onPay(BookingListResponse.BookingData booking);

        void onReview(BookingListResponse.BookingData booking);

        void onShowQr(BookingListResponse.BookingData booking);
    }

    private List<BookingListResponse.BookingData> items =
            new ArrayList<>();

    private final Listener listener;

    public BookingAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(
            List<BookingListResponse.BookingData> list
    ) {
        items = list != null
                ? list
                : new ArrayList<>();

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_booking, parent, false);

        return new VH(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull VH h,
            int position
    ) {

        BookingListResponse.BookingData b = items.get(position);

        // Informasi booking dari MySQL
        h.tvCode.setText(code(b.id));

        h.tvProperty.setText(
                b.property_name != null
                        ? b.property_name
                        : "(Penginapan tidak tersedia)"
        );

        h.tvRoom.setText(
                b.room_name != null
                        ? b.room_name
                        : "(Kamar tidak tersedia)"
        );

        h.tvCheckIn.setText(DateUtil.format(b.check_in));

        h.tvCheckOut.setText(DateUtil.format(b.check_out));

        h.tvGuests.setText(b.guest_count + " tamu");

        h.tvNights.setText(b.nights + " malam");

        h.tvTotal.setText(DateUtil.rupiah(b.total_price));

        h.tvStatus.setText(Booking.label(b.status));

        applyStatusStyle(h.tvStatus, b.status);

        // Tombol batalkan
        boolean canCancel =
                Booking.STATUS_MENUNGGU_PEMBAYARAN.equals(b.status);

        h.btnCancel.setVisibility(
                canCancel ? View.VISIBLE : View.GONE
        );

        h.btnCancel.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCancel(b);
            }
        });

        // Tombol bayar hanya sebelum batas waktu pembayaran
        long deadline = b.created_at
                + PaymentActivity.DEADLINE_MILLIS;

        boolean canPay = canCancel
                && System.currentTimeMillis() < deadline;

        h.btnPay.setVisibility(
                canPay ? View.VISIBLE : View.GONE
        );

        h.btnPay.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPay(b);
            }
        });

        // Tombol review hanya jika booking selesai
        // dan belum pernah direview
        boolean canReview =
                Booking.STATUS_SELESAI.equals(b.status)
                        && !b.has_review;

        h.btnReview.setVisibility(
                canReview ? View.VISIBLE : View.GONE
        );

        h.btnReview.setOnClickListener(v -> {
            if (listener != null) {
                listener.onReview(b);
            }
        });

        // QR hanya tampil jika pembayaran diterima
        // dan booking sudah dikonfirmasi
        boolean paymentAccepted =
                "DITERIMA".equals(b.payment_status);

        boolean canShowQr =
                paymentAccepted
                        && Booking.STATUS_DIKONFIRMASI.equals(b.status);

        h.btnQr.setVisibility(
                canShowQr ? View.VISIBLE : View.GONE
        );

        h.btnQr.setOnClickListener(v -> {
            if (listener != null && canShowQr) {
                listener.onShowQr(b);
            }
        });

        // Bagikan invoice
        h.btnShare.setText("Bagikan Invoice");

        h.btnShare.setOnClickListener(v -> {
            if (listener != null) {
                listener.onShare(b);
            }
        });
    }

    private String code(int bookingId) {
        return String.format(
                Locale.US,
                "SS-%05d",
                bookingId
        );
    }

    private void applyStatusStyle(
            TextView tv,
            String status
    ) {

        String bgColor;
        String textColor;

        if (Booking.STATUS_DIKONFIRMASI.equals(status)
                || Booking.STATUS_SELESAI.equals(status)) {

            bgColor = "#D7F3EA";
            textColor = "#1B6B4F";

        } else if (Booking.STATUS_DIBATALKAN.equals(status)) {

            bgColor = "#FDE2E4";
            textColor = "#A12B35";

        } else {

            bgColor = "#FFF1CC";
            textColor = "#8A6100";
        }

        tv.setTextColor(Color.parseColor(textColor));

        GradientDrawable shape = new GradientDrawable();

        shape.setShape(GradientDrawable.RECTANGLE);

        shape.setColor(Color.parseColor(bgColor));

        shape.setCornerRadius(
                20 * tv.getResources()
                        .getDisplayMetrics().density
        );

        tv.setBackground(shape);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {

        TextView tvCode;
        TextView tvStatus;
        TextView tvProperty;
        TextView tvRoom;

        TextView tvCheckIn;
        TextView tvCheckOut;
        TextView tvGuests;
        TextView tvNights;
        TextView tvTotal;

        MaterialButton btnShare;
        MaterialButton btnCancel;
        MaterialButton btnPay;
        MaterialButton btnReview;
        MaterialButton btnQr;

        VH(@NonNull View v) {
            super(v);

            tvCode = v.findViewById(R.id.tvCode);
            tvStatus = v.findViewById(R.id.tvStatus);

            tvProperty = v.findViewById(R.id.tvProperty);
            tvRoom = v.findViewById(R.id.tvRoom);

            tvCheckIn = v.findViewById(R.id.tvCheckIn);
            tvCheckOut = v.findViewById(R.id.tvCheckOut);

            tvGuests = v.findViewById(R.id.tvGuests);
            tvNights = v.findViewById(R.id.tvNights);
            tvTotal = v.findViewById(R.id.tvTotal);

            btnShare = v.findViewById(R.id.btnShare);
            btnCancel = v.findViewById(R.id.btnCancel);
            btnPay = v.findViewById(R.id.btnPay);
            btnReview = v.findViewById(R.id.btnReview);
            btnQr = v.findViewById(R.id.btnQr);
        }
    }
}

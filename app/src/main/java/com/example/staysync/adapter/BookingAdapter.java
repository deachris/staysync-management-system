package com.example.staysync.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.staysync.R;
import com.example.staysync.activity.PaymentActivity;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Booking;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.utils.DateUtil;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.VH> {

    public interface Listener {
        void onShare(Booking booking);
        void onCancel(Booking booking);
        void onPay(Booking booking);
        void onReview(Booking booking);
    }

    private List<Booking> items = new ArrayList<>();
    private final AppDatabase db;
    private final Listener listener;

    public BookingAdapter(Context context, Listener listener) {
        this.db = AppDatabase.getInstance(context);
        this.listener = listener;
    }

    public void setItems(List<Booking> list) {
        this.items = list;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_booking, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Booking b = items.get(position);
        Property p = db.propertyDao().getById(b.propertyId);
        RoomUnit r = db.roomUnitDao().getById(b.roomId);

        h.tvCode.setText(Booking.code(b));
        h.tvProperty.setText(p != null ? p.name : "(Penginapan dihapus)");
        h.tvRoom.setText(r != null ? r.name : "(Kamar dihapus)");
        h.tvDates.setText(DateUtil.format(b.checkIn) + " → " + DateUtil.format(b.checkOut)
                + "  •  " + b.nights + " malam  •  " + b.guestCount + " tamu");
        h.tvTotal.setText(DateUtil.rupiah(b.totalPrice));

        h.tvStatus.setText(Booking.label(b.status));
        h.tvStatus.setBackgroundColor(Color.parseColor(statusColor(b.status)));

        boolean canCancel = Booking.STATUS_MENUNGGU_PEMBAYARAN.equals(b.status);
        h.btnCancel.setVisibility(canCancel ? View.VISIBLE : View.GONE);
        h.btnCancel.setOnClickListener(v -> listener.onCancel(b));

        // Tombol bayar muncul saat pesanan menunggu pembayaran (belum terlambat 24 jam)
        boolean canPay = Booking.STATUS_MENUNGGU_PEMBAYARAN.equals(b.status)
                && b.createdAt > System.currentTimeMillis() - PaymentActivity.DEADLINE_MILLIS;
        h.btnPay.setVisibility(canPay ? View.VISIBLE : View.GONE);
        h.btnPay.setOnClickListener(v -> listener.onPay(b));

        // Review hanya untuk pesanan selesai yang belum direview
        boolean canReview = Booking.STATUS_SELESAI.equals(b.status)
                && db.reviewDao().getByBooking(b.id) == null;
        h.btnReview.setVisibility(canReview ? View.VISIBLE : View.GONE);
        h.btnReview.setOnClickListener(v -> listener.onReview(b));

        h.btnShare.setOnClickListener(v -> listener.onShare(b));
    }

    private String statusColor(String status) {
        if (Booking.STATUS_DIKONFIRMASI.equals(status)
                || Booking.STATUS_SELESAI.equals(status)) return "#C8E6C9"; // hijau muda
        if (Booking.STATUS_DIBATALKAN.equals(status)) return "#FFCDD2";     // merah muda
        return "#FFE082";                                                   // kuning (menunggu)
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvCode, tvStatus, tvProperty, tvRoom, tvDates, tvTotal;
        MaterialButton btnShare, btnCancel, btnPay, btnReview;

        VH(@NonNull View v) {
            super(v);
            tvCode = v.findViewById(R.id.tvCode);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvProperty = v.findViewById(R.id.tvProperty);
            tvRoom = v.findViewById(R.id.tvRoom);
            tvDates = v.findViewById(R.id.tvDates);
            tvTotal = v.findViewById(R.id.tvTotal);
            btnShare = v.findViewById(R.id.btnShare);
            btnCancel = v.findViewById(R.id.btnCancel);
            btnPay = v.findViewById(R.id.btnPay);
            btnReview = v.findViewById(R.id.btnReview);
        }
    }
}

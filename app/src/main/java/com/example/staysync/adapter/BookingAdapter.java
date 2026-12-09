package com.example.staysync.adapter;

import android.content.Context;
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

        h.tvCheckIn.setText(DateUtil.format(b.checkIn));
        h.tvCheckOut.setText(DateUtil.format(b.checkOut));
        h.tvGuests.setText(b.guestCount + " tamu");
        h.tvNights.setText(b.nights + " malam");

        h.tvTotal.setText(DateUtil.rupiah(b.totalPrice));

        h.tvStatus.setText(Booking.label(b.status));
        applyStatusStyle(h.tvStatus, b.status);

        boolean canCancel = Booking.STATUS_MENUNGGU_PEMBAYARAN.equals(b.status);
        h.btnCancel.setVisibility(canCancel ? View.VISIBLE : View.GONE);
        h.btnCancel.setOnClickListener(v -> listener.onCancel(b));

        boolean canPay = Booking.STATUS_MENUNGGU_PEMBAYARAN.equals(b.status)
                && b.createdAt > System.currentTimeMillis() - PaymentActivity.DEADLINE_MILLIS;
        h.btnPay.setVisibility(canPay ? View.VISIBLE : View.GONE);
        h.btnPay.setOnClickListener(v -> listener.onPay(b));

        boolean canReview = Booking.STATUS_SELESAI.equals(b.status)
                && db.reviewDao().getByBooking(b.id) == null;
        h.btnReview.setVisibility(canReview ? View.VISIBLE : View.GONE);
        h.btnReview.setOnClickListener(v -> listener.onReview(b));

        h.btnShare.setOnClickListener(v -> listener.onShare(b));
    }

    private void applyStatusStyle(TextView tv, String status) {
        String bgColor;
        String textColor;

        if (status != null) {
            switch (status) {
                case Booking.STATUS_DIKONFIRMASI:
                    bgColor = "#D7F3EA";
                    textColor = "#1B6B4F";
                    break;
                case Booking.STATUS_SELESAI:
                    bgColor = "#DCE8FF";
                    textColor = "#2B3A67";
                    break;
                case Booking.STATUS_DIBATALKAN:
                    bgColor = "#FDE2E4";
                    textColor = "#A12B35";
                    break;
                case Booking.STATUS_MENUNGGU_PEMBAYARAN:
                case Booking.STATUS_MENUNGGU_KONFIRMASI:
                default:
                    bgColor = "#FFF1CC";
                    textColor = "#8A6100";
                    break;
            }
        } else {
            bgColor = "#FFF1CC";
            textColor = "#8A6100";
        }

        tv.setTextColor(Color.parseColor(textColor));
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor(Color.parseColor(bgColor));
        shape.setCornerRadius(20 * tv.getResources().getDisplayMetrics().density);
        tv.setBackground(shape);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvCode, tvStatus, tvProperty, tvRoom, tvCheckIn, tvCheckOut, tvGuests, tvNights, tvTotal;
        MaterialButton btnShare, btnCancel, btnPay, btnReview;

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
        }
    }
}

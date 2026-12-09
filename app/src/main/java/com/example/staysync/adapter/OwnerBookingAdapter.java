package com.example.staysync.adapter;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Booking;
import com.example.staysync.model.Payment;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.model.User;
import com.example.staysync.utils.DateUtil;
import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class OwnerBookingAdapter extends RecyclerView.Adapter<OwnerBookingAdapter.VH> {

    public interface Listener {
        void onConfirm(Booking booking, Payment payment);
        void onReject(Booking booking, Payment payment);
        void onMarkFinished(Booking booking);
        void onViewProof(String path);
    }

    private List<Booking> items = new ArrayList<>();
    private final AppDatabase db;
    private final Listener listener;

    public OwnerBookingAdapter(Context context, Listener listener) {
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
                .inflate(R.layout.item_owner_booking, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Booking b = items.get(position);
        h.tvOrderCode.setText(Booking.code(b));

        h.tvStatus.setText(Booking.label(b.status));
        applyStatusColor(h.tvStatus, b.status);

        User guest = db.userDao().getById(b.guestId);
        h.tvGuestName.setText(guest != null ? guest.name : "Tamu");

        Property p = db.propertyDao().getById(b.propertyId);
        RoomUnit r = db.roomUnitDao().getById(b.roomId);
        String propName = p != null ? p.name : "Penginapan";
        String roomName = r != null ? r.name : "Kamar";
        h.tvPropertyAndRoom.setText(propName + " • " + roomName);

        h.tvCheckIn.setText(DateUtil.format(b.checkIn));
        h.tvCheckOut.setText(DateUtil.format(b.checkOut));
        h.tvGuests.setText(b.guestCount + " orang");

        h.tvTotalPrice.setText(DateUtil.rupiah(b.totalPrice));

        Payment pay = db.paymentDao().getByBooking(b.id);
        if (pay != null && pay.proofPath != null && !pay.proofPath.isEmpty()) {
            h.layoutProof.setVisibility(View.VISIBLE);
            Glide.with(h.itemView.getContext()).load(new File(pay.proofPath)).into(h.imgProof);
            h.imgProof.setOnClickListener(v -> listener.onViewProof(pay.proofPath));
        } else {
            h.layoutProof.setVisibility(View.GONE);
        }

        if (Booking.STATUS_MENUNGGU_KONFIRMASI.equals(b.status)) {
            h.layoutActions.setVisibility(View.VISIBLE);
            h.btnReject.setVisibility(View.VISIBLE);
            h.btnAction.setText("Konfirmasi");
            h.btnAction.setOnClickListener(v -> listener.onConfirm(b, pay));
            h.btnReject.setOnClickListener(v -> listener.onReject(b, pay));
        } else if (Booking.STATUS_DIKONFIRMASI.equals(b.status)) {
            h.layoutActions.setVisibility(View.VISIBLE);
            h.btnReject.setVisibility(View.GONE);
            h.btnAction.setText("Tandai Selesai");
            h.btnAction.setOnClickListener(v -> listener.onMarkFinished(b));
        } else {
            h.layoutActions.setVisibility(View.GONE);
        }
    }

    private void applyStatusColor(TextView tv, String status) {
        int bgColor;
        int textColor;
        if (status != null) {
            switch (status) {
                case Booking.STATUS_DIKONFIRMASI:
                    bgColor = Color.parseColor("#D7F3EA");
                    textColor = Color.parseColor("#1B6B4F");
                    break;
                case Booking.STATUS_SELESAI:
                    bgColor = Color.parseColor("#DCE8FF");
                    textColor = Color.parseColor("#2B3A67");
                    break;
                case Booking.STATUS_DIBATALKAN:
                    bgColor = Color.parseColor("#FDE2E4");
                    textColor = Color.parseColor("#A12B35");
                    break;
                case Booking.STATUS_MENUNGGU_PEMBAYARAN:
                case Booking.STATUS_MENUNGGU_KONFIRMASI:
                default:
                    bgColor = Color.parseColor("#FFF1CC");
                    textColor = Color.parseColor("#8A6100");
                    break;
            }
        } else {
            bgColor = Color.parseColor("#FFF1CC");
            textColor = Color.parseColor("#8A6100");
        }
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(16f);
        gd.setColor(bgColor);
        tv.setBackground(gd);
        tv.setTextColor(textColor);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvOrderCode, tvStatus, tvGuestName, tvPropertyAndRoom, tvCheckIn, tvCheckOut, tvGuests, tvTotalPrice;
        View layoutProof;
        ImageView imgProof;
        View layoutActions;
        MaterialButton btnAction, btnReject;

        VH(@NonNull View v) {
            super(v);
            tvOrderCode = v.findViewById(R.id.tvOrderCode);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvGuestName = v.findViewById(R.id.tvGuestName);
            tvPropertyAndRoom = v.findViewById(R.id.tvPropertyAndRoom);
            tvCheckIn = v.findViewById(R.id.tvCheckIn);
            tvCheckOut = v.findViewById(R.id.tvCheckOut);
            tvGuests = v.findViewById(R.id.tvGuests);
            tvTotalPrice = v.findViewById(R.id.tvTotalPrice);
            layoutProof = v.findViewById(R.id.layoutProof);
            imgProof = v.findViewById(R.id.imgProofThumbnail);
            layoutActions = v.findViewById(R.id.layoutActions);
            btnAction = v.findViewById(R.id.btnAction);
            btnReject = v.findViewById(R.id.btnReject);
        }
    }
}
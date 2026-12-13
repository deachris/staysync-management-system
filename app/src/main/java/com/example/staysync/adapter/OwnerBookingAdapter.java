
package com.example.staysync.adapter;

import android.content.Context;
import android.content.SharedPreferences;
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
import com.example.staysync.network.PaymentListResponse;
import com.example.staysync.utils.DateUtil;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class OwnerBookingAdapter
        extends RecyclerView.Adapter<OwnerBookingAdapter.VH> {

    private static final String BASE_URL =
            "http://10.160.242.113/staysync_api/";

    public interface Listener {

        void onConfirm(PaymentListResponse.PaymentData item);

        void onReject(PaymentListResponse.PaymentData item);

        void onMarkFinished(PaymentListResponse.PaymentData item);

        void onViewProof(String path);
    }

    private final List<PaymentListResponse.PaymentData> items =
            new ArrayList<>();

    private final Listener listener;

    private final SharedPreferences checkInPrefs;

    public OwnerBookingAdapter(
            Context context,
            Listener listener
    ) {

        this.listener = listener;

        checkInPrefs = context.getSharedPreferences(
                "staysync_checkin",
                Context.MODE_PRIVATE
        );
    }

    public void setItems(
            List<PaymentListResponse.PaymentData> list
    ) {

        items.clear();

        if (list != null) {
            items.addAll(list);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(
                        R.layout.item_owner_booking,
                        parent,
                        false
                );

        return new VH(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull VH h,
            int position
    ) {

        PaymentListResponse.PaymentData item =
                items.get(position);

        if (item == null) {
            return;
        }

        String bookingStatus = item.booking_status;

        // =========================
        // BOOKING INFORMATION
        // =========================

        h.tvOrderCode.setText(
                "Booking #" + item.booking_id
        );

        h.tvStatus.setText(
                getStatusLabel(bookingStatus)
        );

        applyStatusColor(
                h.tvStatus,
                bookingStatus
        );

        // =========================
        // GUEST INFORMATION
        // =========================

        h.tvGuestName.setText(
                item.guest_name != null
                        && !item.guest_name.trim().isEmpty()
                        ? item.guest_name
                        : "Tamu"
        );

        // =========================
        // PROPERTY AND ROOM
        // =========================

        String propertyName =
                item.property_name != null
                        ? item.property_name
                        : "Penginapan";

        String roomName =
                item.room_name != null
                        ? item.room_name
                        : "Kamar";

        h.tvPropertyAndRoom.setText(
                propertyName + " • " + roomName
        );

        // =========================
        // BOOKING DATE
        // =========================

        h.tvCheckIn.setText(
                DateUtil.format(item.check_in)
        );

        h.tvCheckOut.setText(
                DateUtil.format(item.check_out)
        );

        h.tvGuests.setText(
                item.guest_count + " orang"
        );

        // =========================
        // TOTAL PRICE
        // =========================

        double total = item.total_price > 0
                ? item.total_price
                : item.amount;

        h.tvTotalPrice.setText(
                DateUtil.rupiah(total)
        );

        // =========================
        // CHECK-IN STATUS
        // =========================

        Set<String> checkedIds = checkInPrefs.getStringSet(
                "checked_in_ids",
                new HashSet<>()
        );

        boolean checkedIn = checkedIds != null
                && checkedIds.contains(
                String.valueOf(item.booking_id)
        );

        h.tvCheckInState.setVisibility(
                checkedIn ? View.VISIBLE : View.GONE
        );

        // =========================
        // PAYMENT PROOF
        // =========================

        if (item.proof_path != null
                && !item.proof_path.trim().isEmpty()) {

            h.layoutProof.setVisibility(View.VISIBLE);

            String imageUrl = makeProofUrl(item.proof_path);

            Glide.with(h.itemView.getContext())
                    .load(imageUrl)
                    .placeholder(
                            R.drawable.ic_image_placeholder
                    )
                    .error(
                            R.drawable.ic_image_placeholder
                    )
                    .into(h.imgProof);

            h.imgProof.setOnClickListener(
                    v -> listener.onViewProof(item.proof_path)
            );

        } else {

            h.layoutProof.setVisibility(View.GONE);

            h.imgProof.setImageResource(
                    R.drawable.ic_image_placeholder
            );

            h.imgProof.setOnClickListener(null);
        }

        // =========================
        // ACTION BUTTONS
        // =========================

        if ("MENUNGGU_KONFIRMASI".equals(bookingStatus)) {

            h.layoutActions.setVisibility(View.VISIBLE);

            h.btnReject.setVisibility(View.VISIBLE);

            h.btnAction.setText("Konfirmasi");

            h.btnAction.setOnClickListener(
                    v -> listener.onConfirm(item)
            );

            h.btnReject.setOnClickListener(
                    v -> listener.onReject(item)
            );

        } else if ("DIKONFIRMASI".equals(bookingStatus)) {

            h.layoutActions.setVisibility(View.VISIBLE);

            h.btnReject.setVisibility(View.GONE);

            h.btnAction.setText("Tandai Selesai");

            h.btnAction.setOnClickListener(
                    v -> listener.onMarkFinished(item)
            );

            h.btnReject.setOnClickListener(null);

        } else {

            h.layoutActions.setVisibility(View.GONE);

            h.btnAction.setOnClickListener(null);

            h.btnReject.setOnClickListener(null);
        }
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

    private String getStatusLabel(String status) {

        if (status == null) {
            return "Tidak diketahui";
        }

        switch (status) {

            case "MENUNGGU_KONFIRMASI":
                return "Menunggu Konfirmasi";

            case "DIKONFIRMASI":
                return "Dikonfirmasi";

            case "SELESAI":
                return "Selesai";

            case "DIBATALKAN":
                return "Dibatalkan";

            case "MENUNGGU_PEMBAYARAN":
                return "Menunggu Pembayaran";

            default:
                return status.replace("_", " ");
        }
    }

    private void applyStatusColor(
            TextView tv,
            String status
    ) {

        int bgColor;
        int textColor;

        if ("DIKONFIRMASI".equals(status)) {

            bgColor = Color.parseColor("#D7F3EA");
            textColor = Color.parseColor("#1B6B4F");

        } else if ("SELESAI".equals(status)) {

            bgColor = Color.parseColor("#DCE8FF");
            textColor = Color.parseColor("#2B3A67");

        } else if ("DIBATALKAN".equals(status)) {

            bgColor = Color.parseColor("#FDE2E4");
            textColor = Color.parseColor("#A12B35");

        } else {

            bgColor = Color.parseColor("#FFF1CC");
            textColor = Color.parseColor("#8A6100");
        }

        GradientDrawable background = new GradientDrawable();

        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(16f);
        background.setColor(bgColor);

        tv.setBackground(background);
        tv.setTextColor(textColor);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {

        TextView tvOrderCode;
        TextView tvStatus;
        TextView tvGuestName;

        TextView tvPropertyAndRoom;
        TextView tvCheckIn;
        TextView tvCheckOut;

        TextView tvGuests;
        TextView tvTotalPrice;
        TextView tvCheckInState;

        View layoutProof;
        View layoutActions;

        ImageView imgProof;

        MaterialButton btnAction;
        MaterialButton btnReject;

        VH(@NonNull View view) {

            super(view);

            tvOrderCode =
                    view.findViewById(R.id.tvOrderCode);

            tvStatus =
                    view.findViewById(R.id.tvStatus);

            tvGuestName =
                    view.findViewById(R.id.tvGuestName);

            tvPropertyAndRoom =
                    view.findViewById(R.id.tvPropertyAndRoom);

            tvCheckIn =
                    view.findViewById(R.id.tvCheckIn);

            tvCheckOut =
                    view.findViewById(R.id.tvCheckOut);

            tvGuests =
                    view.findViewById(R.id.tvGuests);

            tvTotalPrice =
                    view.findViewById(R.id.tvTotalPrice);

            tvCheckInState =
                    view.findViewById(R.id.tvCheckInState);

            layoutProof =
                    view.findViewById(R.id.layoutProof);

            imgProof =
                    view.findViewById(R.id.imgProofThumbnail);

            layoutActions =
                    view.findViewById(R.id.layoutActions);

            btnAction =
                    view.findViewById(R.id.btnAction);

            btnReject =
                    view.findViewById(R.id.btnReject);
        }
    }
}

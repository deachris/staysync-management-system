package com.example.staysync.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.Locale;

@Entity(tableName = "bookings")
public class Booking {
    public static final String STATUS_MENUNGGU_PEMBAYARAN = "MENUNGGU_PEMBAYARAN";
    public static final String STATUS_MENUNGGU_KONFIRMASI = "MENUNGGU_KONFIRMASI";
    public static final String STATUS_DIKONFIRMASI = "DIKONFIRMASI";
    public static final String STATUS_SELESAI = "SELESAI";
    public static final String STATUS_DIBATALKAN = "DIBATALKAN";

    @PrimaryKey(autoGenerate = true)
    public int id;
    public int guestId;
    public int propertyId;
    public int roomId;
    public long checkIn;      // milidetik UTC (tengah malam)
    public long checkOut;     // milidetik UTC (tengah malam)
    public int guestCount;
    public int nights;
    public double totalPrice;
    public String status;
    public long createdAt;

    public static String label(String status) {
        if (status == null) return "-";
        switch (status) {
            case STATUS_MENUNGGU_PEMBAYARAN: return "Menunggu Pembayaran";
            case STATUS_MENUNGGU_KONFIRMASI: return "Menunggu Konfirmasi";
            case STATUS_DIKONFIRMASI: return "Dikonfirmasi";
            case STATUS_SELESAI: return "Selesai";
            case STATUS_DIBATALKAN: return "Dibatalkan";
            default: return status;
        }
    }

    public static String code(Booking b) {
        return String.format(Locale.US, "SS-%05d", b.id);
    }
}
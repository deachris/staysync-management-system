package com.example.staysync.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "payments")
public class Payment {
    public static final String STATUS_MENUNGGU = "MENUNGGU";     // menunggu tamu upload bukti
    public static final String STATUS_DIUPLOAD = "DIUPLOAD";     // bukti sudah diunggah, menunggu konfirmasi pemilik
    public static final String STATUS_DITERIMA = "DITERIMA";    // pemilik menerima pembayaran
    public static final String STATUS_DITOLAK = "DITOLAK";      // pemilik menolak bukti transfer

    @PrimaryKey(autoGenerate = true)
    public int id;
    public int bookingId;
    public double amount;
    public String proofPath;   // path foto bukti transfer di penyimpanan internal
    public String status;
    public long createdAt;    // waktu pembayaran dibuat (mulai hitung mundur 24 jam)
    public long uploadedAt;  // waktu bukti diunggah

    public static String label(String status) {
        if (status == null) return "-";
        switch (status) {
            case STATUS_MENUNGGU: return "Menunggu Bukti Transfer";
            case STATUS_DIUPLOAD: return "Menunggu Konfirmasi";
            case STATUS_DITERIMA: return "Pembayaran Diterima";
            case STATUS_DITOLAK: return "Pembayaran Ditolak";
            default: return status;
        }
    }
}

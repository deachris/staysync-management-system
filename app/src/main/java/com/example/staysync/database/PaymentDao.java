package com.example.staysync.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.example.staysync.model.Payment;
import java.util.List;

@Dao
public interface PaymentDao {
    @Insert
    long insert(Payment payment);

    @Update
    void update(Payment payment);

    @Query("SELECT * FROM payments WHERE id = :id LIMIT 1")
    Payment getById(int id);

    @Query("SELECT * FROM payments WHERE bookingId = :bookingId LIMIT 1")
    Payment getByBooking(int bookingId);

    @Query("SELECT * FROM payments WHERE status = 'DIUPLOAD' ORDER BY createdAt DESC")
    List<Payment> getPendingConfirmation();

    // Pembayaran MENUNGGU yang sudah melewati batas waktu (untuk pembatalan otomatis)
    @Query("SELECT * FROM payments WHERE (status = 'MENUNGGU' OR status = 'DITOLAK') AND createdAt < :deadlineBefore")
    List<Payment> getExpired(long deadlineBefore);
}

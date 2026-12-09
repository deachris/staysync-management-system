package com.example.staysync.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.example.staysync.model.Booking;
import java.util.List;

@Dao
public interface BookingDao {
    @Insert
    long insert(Booking booking);

    @Update
    void update(Booking booking);

    @Query("SELECT * FROM bookings WHERE id = :id LIMIT 1")
    Booking getById(int id);

    @Query("SELECT * FROM bookings WHERE guestId = :guestId ORDER BY createdAt DESC")
    List<Booking> getByGuest(int guestId);

    // Bentrok jika rentang tanggal beririsan dengan pesanan lain yang belum dibatalkan.
    // Check-out hari X boleh dipakai check-in hari X oleh tamu lain (pakai < dan >, bukan <= dan >=).
    @Query("SELECT COUNT(*) FROM bookings WHERE roomId = :roomId " +
            "AND status != 'DIBATALKAN' " +
            "AND checkIn < :checkOut AND checkOut > :checkIn")
    int countConflicts(int roomId, long checkIn, long checkOut);

    @Query("SELECT b.* FROM bookings b INNER JOIN properties p ON b.propertyId = p.id WHERE p.ownerId = :ownerId ORDER BY b.createdAt DESC")
    List<Booking> getByOwner(int ownerId);

    @Query("SELECT COUNT(*) FROM bookings b INNER JOIN properties p ON b.propertyId = p.id WHERE p.ownerId = :ownerId AND b.status = :status")
    int countByOwnerAndStatus(int ownerId, String status);
}
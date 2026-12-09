package com.example.staysync.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.example.staysync.model.Review;
import java.util.List;

@Dao
public interface ReviewDao {
    @Insert
    long insert(Review review);

    @Query("SELECT * FROM reviews WHERE propertyId = :propertyId ORDER BY createdAt DESC")
    List<Review> getByProperty(int propertyId);

    @Query("SELECT * FROM reviews WHERE bookingId = :bookingId LIMIT 1")
    Review getByBooking(int bookingId);

    @Query("SELECT COUNT(*) FROM reviews WHERE propertyId = :propertyId")
    int countByProperty(int propertyId);

    @Query("SELECT AVG(rating) FROM reviews WHERE propertyId = :propertyId")
    Double avgRating(int propertyId);
}

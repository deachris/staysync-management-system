package com.example.staysync.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.staysync.model.Wishlist;
import java.util.List;

@Dao
public interface WishlistDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insert(Wishlist wishlist);

    @Query("DELETE FROM wishlist WHERE guestId = :guestId AND propertyId = :propertyId")
    void remove(int guestId, int propertyId);

    @Query("SELECT COUNT(*) FROM wishlist WHERE guestId = :guestId AND propertyId = :propertyId")
    int count(int guestId, int propertyId);

    @Query("SELECT propertyId FROM wishlist WHERE guestId = :guestId")
    List<Integer> getPropertyIds(int guestId);
}
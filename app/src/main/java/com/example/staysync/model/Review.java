package com.example.staysync.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "reviews")
public class Review {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int propertyId;
    public int bookingId;
    public int guestId;
    public int rating;        // 1..5
    public String comment;
    public String photoPath;  // foto opsional dari kamera
    public long createdAt;

    public static String ratingStars(int rating) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 5; i++) sb.append(i <= rating ? "★" : "☆");
        return sb.toString();
    }
}

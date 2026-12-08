package com.example.staysync.model;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "wishlist",
        indices = {@Index(value = {"guestId", "propertyId"}, unique = true)})
public class Wishlist {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int guestId;
    public int propertyId;
}
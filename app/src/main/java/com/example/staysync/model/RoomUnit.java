package com.example.staysync.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "rooms")
public class RoomUnit {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int propertyId;
    public String name;
    public double price;
    public int capacity;
    public String status; // "KOSONG", "TERISI", "PERBAIKAN"
}
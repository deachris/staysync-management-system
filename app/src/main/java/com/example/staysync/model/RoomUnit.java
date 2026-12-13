package com.example.staysync.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.google.gson.annotations.SerializedName;

@Entity(tableName = "rooms")
public class RoomUnit {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @SerializedName("property_id")
    public int propertyId;

    public String name;
    public double price;
    public int capacity;
    public String status;
}

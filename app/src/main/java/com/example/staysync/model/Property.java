package com.example.staysync.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "properties")
public class Property {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int ownerId;
    public String name;
    public String address;
    public String type;
    public double pricePerNight;
    public String description;
    public double latitude;
    public double longitude;
    public String photoPath;
}
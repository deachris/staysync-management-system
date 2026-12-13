package com.example.staysync.network;

import com.google.gson.annotations.SerializedName;

public class ApiProperty {

    public int id;

    @SerializedName("owner_id")
    public int ownerId;

    public String name;

    public String address;

    public String type;

    @SerializedName("price_per_night")
    public double pricePerNight;

    public String description;

    public double latitude;

    public double longitude;

    @SerializedName("photo_path")
    public String photoPath;

    @SerializedName("photo_url")
    public String photoUrl;
}

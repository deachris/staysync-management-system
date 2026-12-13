package com.example.staysync.model;

import com.google.gson.annotations.SerializedName;

public class ApiRoomMedia {

    public int id;

    @SerializedName("room_id")
    public int roomId;

    public String type;
    public String path;
    public String url;

    @SerializedName("created_at")
    public String createdAt;
}
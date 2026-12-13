package com.example.staysync.network;

import com.example.staysync.model.ApiRoomMedia;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class RoomMediaResponse {

    public boolean success;
    public String message;
    public int total;

    @SerializedName("media")
    public List<ApiRoomMedia> media;
}

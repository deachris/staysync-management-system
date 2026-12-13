package com.example.staysync.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.google.gson.annotations.SerializedName;

@Entity(tableName = "room_media")
public class RoomMedia {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @SerializedName("room_id")
    public int roomId;

    public String type;

    public String path;

    @SerializedName("created_at")
    public String createdAt;
}

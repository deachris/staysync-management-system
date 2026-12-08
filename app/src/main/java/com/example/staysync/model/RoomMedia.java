package com.example.staysync.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "room_media")
public class RoomMedia {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int roomId;
    public String type;   // "PHOTO" atau "VIDEO"
    public String path;
    public long createdAt;
}
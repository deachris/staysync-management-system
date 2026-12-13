package com.example.staysync.network;

import com.example.staysync.model.RoomUnit;
import java.util.List;

public class RoomResponse {

    public boolean success;
    public String message;
    public int total;
    public List<RoomUnit> rooms;
}

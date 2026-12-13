package com.example.staysync.network;

public class ApiMessageResponse {

    public boolean success;
    public String message;
    public RoomData room;

    public static class RoomData {
        public int id;
        public int property_id;
        public String name;
        public double price;
        public int capacity;
        public String status;
    }
}

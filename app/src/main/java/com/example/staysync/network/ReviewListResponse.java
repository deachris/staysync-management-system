package com.example.staysync.network;

import java.util.List;

public class ReviewListResponse {

    public boolean success;
    public String message;
    public int total;

    public List<ReviewData> reviews;

    public static class ReviewData {

        public int id;
        public int property_id;
        public int booking_id;
        public int guest_id;

        public int rating;

        public String comment;

        public String photo_path;
        public String photo_url;

        public String guest_name;

        public long created_at;
    }
}
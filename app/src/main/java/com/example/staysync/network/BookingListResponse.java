        package com.example.staysync.network;

        import java.util.List;

        public class BookingListResponse {

            public boolean success;
            public int total;
            public List<BookingData> bookings;

            public static class BookingData {

                public int id;
                public int guest_id;
                public int property_id;
                public int room_id;

                public long check_in;
                public long check_out;

                public int guest_count;
                public int nights;

                public double total_price;

                public String status;
                public long created_at;

                public String property_name;
                public String room_name;

                public int payment_id;
                public Double amount;

                public String proof_path;
                public String payment_status;

                public long payment_created_at;
                public long uploaded_at;

                public boolean has_review;
            }
        }

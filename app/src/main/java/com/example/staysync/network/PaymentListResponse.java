
package com.example.staysync.network;

import java.util.List;

public class PaymentListResponse {

    public boolean success;
    public int total;
    public List<PaymentData> payments;

    public static class PaymentData {
        public int payment_id;
        public int booking_id;
        public int guest_id;
        public int property_id;
        public int room_id;

        public double amount;
        public double total_price;

        public String proof_path;
        public String payment_status;
        public String booking_status;

        public String guest_name;
        public String guest_email;
        public String property_name;
        public String room_name;

        public long check_in;
        public long check_out;
        public long payment_created_at;
        public Long uploaded_at;

        public int guest_count;
        public int nights;
    }
}

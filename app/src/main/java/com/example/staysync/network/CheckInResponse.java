
package com.example.staysync.network;

public class CheckInResponse {
    public boolean success;
    public String message;

    public String qr_token;

    public int booking_id;
    public int guest_id;
    public int property_id;
    public int room_id;

    public String checkin_status;
    public long checked_in_at;
}

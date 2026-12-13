package com.example.staysync.network;

import com.google.gson.annotations.SerializedName;

public class BookingCreateResponse {

    public boolean success;

    public String message;

    @SerializedName("booking_id")
    public int bookingId;

    @SerializedName("payment_id")
    public int paymentId;

    @SerializedName("booking_code")
    public String bookingCode;

    @SerializedName("total_price")
    public double totalPrice;

    public int nights;

    public String status;
}

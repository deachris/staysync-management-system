package com.example.staysync.network;

import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Query;

public interface ApiService {

    // =========================
    // AUTHENTICATION
    // =========================

    @POST("auth/login.php")
    Call<AuthResponse> login(
            @Body LoginRequest request
    );

    @POST("auth/register.php")
    Call<AuthResponse> register(
            @Body RegisterRequest request
    );


    // =========================
    // PROPERTY
    // =========================

    @GET("properties/list.php")
    Call<PropertyListResponse> getProperties();

    @GET("properties/my-list.php")
    Call<PropertyListResponse> getMyProperties(
            @Header("Authorization") String token
    );

    @GET("properties/detail.php")
    Call<PropertyDetailResponse> getPropertyDetail(
            @Query("id") int propertyId
    );

    @Multipart
    @POST("properties/create.php")
    Call<CreatePropertyResponse> createProperty(
            @Header("Authorization") String token,
            @Part("name") RequestBody name,
            @Part("address") RequestBody address,
            @Part("type") RequestBody type,
            @Part("price_per_night") RequestBody price,
            @Part("description") RequestBody description,
            @Part("latitude") RequestBody latitude,
            @Part("longitude") RequestBody longitude,
            @Part MultipartBody.Part photo
    );


    // =========================
    // ROOM
    // =========================

    @GET("rooms/list.php")
    Call<RoomResponse> getRooms(
            @Query("property_id") int propertyId
    );

    @Multipart
    @POST("rooms/create.php")
    Call<ApiMessageResponse> createRoom(
            @Header("Authorization") String token,
            @Part("property_id") RequestBody propertyId,
            @Part("name") RequestBody name,
            @Part("price") RequestBody price,
            @Part("capacity") RequestBody capacity,
            @Part("status") RequestBody status
    );

    @Multipart
    @POST("rooms/update.php")
    Call<ApiMessageResponse> updateRoom(
            @Header("Authorization") String token,
            @Part("id") RequestBody id,
            @Part("property_id") RequestBody propertyId,
            @Part("name") RequestBody name,
            @Part("price") RequestBody price,
            @Part("capacity") RequestBody capacity,
            @Part("status") RequestBody status
    );

    @Multipart
    @POST("rooms/delete.php")
    Call<ApiMessageResponse> deleteRoom(
            @Header("Authorization") String token,
            @Part("id") RequestBody id,
            @Part("property_id") RequestBody propertyId
    );


    // =========================
    // ROOM MEDIA
    // =========================

    @GET("rooms/media-list.php")
    Call<RoomMediaResponse> getRoomMedia(
            @Header("Authorization") String token,
            @Query("room_id") int roomId
    );

    @Multipart
    @POST("rooms/media-upload.php")
    Call<RoomMediaUploadResponse> uploadRoomMedia(
            @Header("Authorization") String token,
            @Part("room_id") RequestBody roomId,
            @Part("type") RequestBody type,
            @Part MultipartBody.Part media
    );

    @Multipart
    @POST("rooms/media-delete.php")
    Call<ApiMessageResponse> deleteRoomMedia(
            @Header("Authorization") String token,
            @Part("media_id") RequestBody mediaId
    );


    // =========================
    // BOOKING
    // =========================

    /*
     * Gunakan FormUrlEncoded.
     * Ini adalah metode yang dipakai BookingActivity.java.
     */
    @FormUrlEncoded
    @POST("bookings/create.php")
    Call<BookingCreateResponse> createBooking(
            @Header("Authorization") String token,
            @Field("property_id") int propertyId,
            @Field("room_id") int roomId,
            @Field("check_in") long checkIn,
            @Field("check_out") long checkOut,
            @Field("guest_count") int guestCount
    );

    @GET("bookings/my-list.php")
    Call<BookingListResponse> getMyBookings(
            @Header("Authorization") String token
    );

    @Multipart
    @POST("bookings/cancel.php")
    Call<ApiMessageResponse> cancelBooking(
            @Header("Authorization") String token,
            @Part("booking_id") RequestBody bookingId
    );

    /*
     * Owner menyelesaikan booking.
     * Endpoint baru: bookings/complete.php
     */
    @Multipart
    @POST("bookings/complete.php")
    Call<ApiMessageResponse> completeBooking(
            @Header("Authorization") String token,
            @Part("booking_id") RequestBody bookingId
    );


    // =========================
    // PAYMENT
    // =========================

    @Multipart
    @POST("payments/upload-proof.php")
    Call<PaymentUploadResponse> uploadPaymentProof(
            @Header("Authorization") String token,
            @Part("booking_id") RequestBody bookingId,
            @Part MultipartBody.Part proof
    );

    @GET("payments/owner-list.php")
    Call<PaymentListResponse> getOwnerPayments(
            @Header("Authorization") String token
    );

    @Multipart
    @POST("payments/decision.php")
    Call<ApiMessageResponse> decidePayment(
            @Header("Authorization") String token,
            @Part("payment_id") RequestBody paymentId,
            @Part("decision") RequestBody decision
    );


    // =========================
    // REVIEW
    // =========================

    @Multipart
    @POST("reviews/create.php")
    Call<ReviewCreateResponse> createReview(
            @Header("Authorization") String token,
            @Part("booking_id") RequestBody bookingId,
            @Part("rating") RequestBody rating,
            @Part("comment") RequestBody comment,
            @Part MultipartBody.Part photo
    );

    @GET("reviews/property-list.php")
    Call<ReviewListResponse> getPropertyReviews(
            @Query("property_id") int propertyId
    );
    @Multipart
    @POST("properties/update.php")
    Call<CreatePropertyResponse> updateProperty(
            @Header("Authorization") String token,
            @Part("property_id") RequestBody propertyId,
            @Part("name") RequestBody name,
            @Part("address") RequestBody address,
            @Part("type") RequestBody type,
            @Part("price_per_night") RequestBody price,
            @Part("description") RequestBody description,
            @Part("latitude") RequestBody latitude,
            @Part("longitude") RequestBody longitude,
            @Part MultipartBody.Part photo
    );

    @POST("bookings/qr-generate.php")
    Call<CheckInResponse> generateCheckInQR(
            @Header("Authorization") String token,
            @Body Map<String, Integer> body
    );

    @POST("bookings/check-in.php")
    Call<CheckInResponse> checkIn(
            @Header("Authorization") String token,
            @Body Map<String, String> body
    );
}
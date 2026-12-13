package com.example.staysync.network;

import com.google.gson.annotations.SerializedName;

public class PaymentUploadResponse {

    public boolean success;
    public String message;

    @SerializedName("proof_path")
    public String proofPath;

    @SerializedName("uploaded_at")
    public long uploadedAt;
}
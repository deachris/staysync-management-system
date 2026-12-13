
package com.example.staysync.activity;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.CheckInResponse;
import com.example.staysync.utils.SessionManager;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ScanCheckInActivity extends AppCompatActivity {

    private SessionManager session;
    private ApiService apiService;

    private Button btnScan;
    private TextView tvStatus;

    private boolean isSubmitting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);
        apiService = ApiClient.getClient()
                .create(ApiService.class);

        createLayout();

        if (!session.isLoggedIn()) {
            showMessage("Silakan login kembali.");
            finish();
            return;
        }

        if (!"OWNER".equalsIgnoreCase(session.getRole())) {
            showMessage("Fitur ini hanya untuk Owner.");
            finish();
            return;
        }

        btnScan.setOnClickListener(v -> startScanner());
    }

    private void createLayout() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(32, 32, 32, 32);

        TextView title = new TextView(this);
        title.setText("QR Check-In StaySync");
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER);

        tvStatus = new TextView(this);
        tvStatus.setText(
                "Tekan tombol di bawah untuk memindai QR tamu."
        );
        tvStatus.setTextSize(16);
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setPadding(0, 32, 0, 32);

        btnScan = new Button(this);
        btnScan.setText("SCAN QR CHECK-IN");

        layout.addView(title);
        layout.addView(tvStatus);
        layout.addView(btnScan);

        setContentView(layout);
    }

    private void startScanner() {

        if (isSubmitting) {
            return;
        }

        GmsBarcodeScannerOptions options =
                new GmsBarcodeScannerOptions.Builder()
                        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                        .build();

        GmsBarcodeScanner scanner =
                GmsBarcodeScanning.getClient(this, options);

        btnScan.setEnabled(false);
        tvStatus.setText("Membuka scanner...");

        scanner.startScan()
                .addOnSuccessListener(barcode -> {

                    String qrToken = barcode.getRawValue();

                    btnScan.setEnabled(true);

                    if (qrToken == null ||
                            !qrToken.trim().matches("(?i)[a-f0-9]{64}")) {

                        showMessage("QR Code tidak valid.");
                        tvStatus.setText("QR Code tidak valid.");
                        return;
                    }

                    sendCheckInToServer(qrToken.trim());
                })
                .addOnCanceledListener(() -> {

                    btnScan.setEnabled(true);
                    tvStatus.setText("Pemindaian dibatalkan.");
                })
                .addOnFailureListener(e -> {

                    btnScan.setEnabled(true);
                    tvStatus.setText("Gagal membuka scanner.");

                    showMessage(
                            "Scanner error: " + e.getMessage()
                    );
                });
    }

    private void sendCheckInToServer(String qrToken) {

        if (isSubmitting) {
            return;
        }

        if (session.getToken() == null ||
                session.getToken().trim().isEmpty()) {

            showMessage("Token login tidak ditemukan.");
            return;
        }

        isSubmitting = true;

        btnScan.setEnabled(false);
        tvStatus.setText("Memproses check-in...");

        String token = session.getToken().trim();

        if (!token.regionMatches(
                true, 0, "Bearer ", 0, 7)) {

            token = "Bearer " + token;
        }

        Map<String, String> body = new HashMap<>();
        body.put("qr_token", qrToken);

        apiService.checkIn(token, body).enqueue(
                new Callback<CheckInResponse>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<CheckInResponse> call,
                            @NonNull Response<CheckInResponse> response
                    ) {

                        isSubmitting = false;
                        btnScan.setEnabled(true);

                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().success) {

                            String message = response.body().message;

                            if (message == null ||
                                    message.trim().isEmpty()) {

                                message = "Check-in berhasil.";
                            }

                            tvStatus.setText(message);
                            showMessage(message);

                        } else {

                            String message = readErrorMessage(response);

                            tvStatus.setText(message);
                            showMessage(message);
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<CheckInResponse> call,
                            @NonNull Throwable t
                    ) {

                        isSubmitting = false;
                        btnScan.setEnabled(true);

                        String message =
                                "Gagal terhubung ke server: "
                                        + t.getMessage();

                        tvStatus.setText(message);
                        showMessage(message);
                    }
                }
        );
    }

    private String readErrorMessage(
            Response<CheckInResponse> response
    ) {

        try {

            if (response.errorBody() != null) {

                String errorJson =
                        response.errorBody().string();

                JSONObject json =
                        new JSONObject(errorJson);

                if (json.has("message")) {
                    return json.getString("message");
                }
            }

            if (response.body() != null &&
                    response.body().message != null) {

                return response.body().message;
            }

        } catch (Exception e) {

            return "Gagal membaca respons server.";
        }

        return "Check-in gagal. HTTP " + response.code();
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}

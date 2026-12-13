package com.example.staysync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import com.example.staysync.R;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.RegisterRequest;
import com.example.staysync.network.AuthResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends BaseActivity {

    private EditText etName, etEmail, etPhone, etPassword;
    private RadioButton rbOwner;
    private Button btnRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);

        rbOwner = findViewById(R.id.rbOwner);

        btnRegister = findViewById(R.id.btnRegister);

        TextView tvToLogin =
                findViewById(R.id.tvToLogin);

        btnRegister.setOnClickListener(v -> register());

        tvToLogin.setOnClickListener(v -> {
            startActivity(
                    new Intent(this, LoginActivity.class)
            );
            finish();
        });
    }

    private void register() {

        String name =
                etName.getText().toString().trim();

        String email =
                etEmail.getText().toString().trim();

        String phone =
                etPhone.getText().toString().trim();

        String password =
                etPassword.getText().toString();

        String role = rbOwner.isChecked()
                ? "OWNER"
                : "GUEST";

        if (name.isEmpty() || email.isEmpty()
                || phone.isEmpty() || password.isEmpty()) {

            Toast.makeText(
                    this,
                    "Semua kolom wajib diisi",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Format email tidak valid");
            return;
        }

        // Server menggunakan minimal 8 karakter
        if (password.length() < 8) {
            etPassword.setError(
                    "Password minimal 8 karakter"
            );
            return;
        }

        btnRegister.setEnabled(false);

        ApiService apiService =
                ApiClient.getClient().create(ApiService.class);

        RegisterRequest request = new RegisterRequest(
                name,
                email,
                phone,
                password,
                role
        );

        apiService.register(request).enqueue(
                new Callback<AuthResponse>() {

                    @Override
                    public void onResponse(
                            Call<AuthResponse> call,
                            Response<AuthResponse> response
                    ) {

                        btnRegister.setEnabled(true);

                        AuthResponse result = response.body();

                        if (response.isSuccessful()
                                && result != null
                                && result.success) {

                            Toast.makeText(
                                    RegisterActivity.this,
                                    "Registrasi berhasil. Silakan login.",
                                    Toast.LENGTH_LONG
                            ).show();

                            Intent intent = new Intent(
                                    RegisterActivity.this,
                                    LoginActivity.class
                            );

                            startActivity(intent);
                            finish();

                        } else {

                            String message = result != null
                                    ? result.message
                                    : "Registrasi gagal. HTTP "
                                      + response.code();

                            Toast.makeText(
                                    RegisterActivity.this,
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<AuthResponse> call,
                            Throwable t
                    ) {

                        btnRegister.setEnabled(true);

                        Toast.makeText(
                                RegisterActivity.this,
                                "Koneksi gagal: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}

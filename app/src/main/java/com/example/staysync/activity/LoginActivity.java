package com.example.staysync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.example.staysync.R;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.LoginRequest;
import com.example.staysync.network.AuthResponse;
import com.example.staysync.utils.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends BaseActivity {

    private EditText etEmail, etPassword;
    private Button btnLogin;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        session = new SessionManager(this);

        if (session.isLoggedIn()) {
            goToHome(session.getRole());
            return;
        }

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        btnLogin = findViewById(R.id.btnLogin);

        TextView tvToRegister =
                findViewById(R.id.tvToRegister);

        btnLogin.setOnClickListener(v -> login());

        tvToRegister.setOnClickListener(v ->
                startActivity(
                        new Intent(this, RegisterActivity.class)
                )
        );
    }

    private void login() {

        String email =
                etEmail.getText().toString().trim();

        String password =
                etPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(
                    this,
                    "Email dan password wajib diisi",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        btnLogin.setEnabled(false);

        ApiService apiService =
                ApiClient.getClient().create(ApiService.class);

        LoginRequest request =
                new LoginRequest(email, password);

        apiService.login(request).enqueue(
                new Callback<AuthResponse>() {

                    @Override
                    public void onResponse(
                            Call<AuthResponse> call,
                            Response<AuthResponse> response
                    ) {

                        btnLogin.setEnabled(true);

                        AuthResponse result = response.body();

                        if (response.isSuccessful()
                                && result != null
                                && result.success
                                && result.user != null
                                && result.token != null) {

                            session.saveLogin(
                                    result.user.id,
                                    result.user.role,
                                    result.token,
                                    result.user.name,
                                    result.user.email
                            );

                            Toast.makeText(
                                    LoginActivity.this,
                                    "Login berhasil",
                                    Toast.LENGTH_SHORT
                            ).show();

                            goToHome(result.user.role);

                        } else {

                            String message = result != null
                                    ? result.message
                                    : "Login gagal. HTTP "
                                      + response.code();

                            Toast.makeText(
                                    LoginActivity.this,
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

                        btnLogin.setEnabled(true);

                        Toast.makeText(
                                LoginActivity.this,
                                "Koneksi gagal: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void goToHome(String role) {

        Intent intent = "OWNER".equalsIgnoreCase(role)
                ? new Intent(this, OwnerHomeActivity.class)
                : new Intent(this, GuestHomeActivity.class);

        startActivity(intent);
        finish();
    }
}

package com.example.staysync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.staysync.R;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.User;
import com.example.staysync.utils.HashUtil;
import com.example.staysync.utils.SessionManager;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private AppDatabase db;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        // Kalau sudah login, langsung ke beranda
        if (session.isLoggedIn()) {
            goToHome(session.getRole());
            return;
        }

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        Button btnLogin = findViewById(R.id.btnLogin);
        TextView tvToRegister = findViewById(R.id.tvToRegister);

        btnLogin.setOnClickListener(v -> login());
        tvToRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void login() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Email dan password wajib diisi", Toast.LENGTH_SHORT).show();
            return;
        }

        User user = db.userDao().login(email, HashUtil.sha256(password));
        if (user == null) {
            Toast.makeText(this, "Email atau password salah", Toast.LENGTH_SHORT).show();
            return;
        }

        session.saveLogin(user.id, user.role);
        goToHome(user.role);
    }

    private void goToHome(String role) {
        Intent intent = "OWNER".equals(role)
                ? new Intent(this, OwnerHomeActivity.class)
                : new Intent(this, GuestHomeActivity.class);
        startActivity(intent);
        finish();
    }
}
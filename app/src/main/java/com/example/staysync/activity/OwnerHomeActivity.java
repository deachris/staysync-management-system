
package com.example.staysync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.staysync.R;
import com.example.staysync.adapter.PropertyAdapter;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiProperty;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.PropertyListResponse;
import com.example.staysync.utils.SessionManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OwnerHomeActivity extends BaseActivity {

    private SessionManager session;
    private PropertyAdapter adapter;
    private ApiService apiService;

    private TextView tvEmpty;
    private RecyclerView rv;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_home);

        // Inisialisasi session dan API
        session = new SessionManager(this);

        apiService = ApiClient.getClient()
                .create(ApiService.class);

        // Inisialisasi tampilan
        tvEmpty = findViewById(R.id.tvEmpty);
        rv = findViewById(R.id.rvProperties);

        FloatingActionButton fab =
                findViewById(R.id.fabAdd);

        View btnLogout = findViewById(R.id.btnLogout);
        View btnDashboard = findViewById(R.id.btnDashboard);
        View btnOwnerBookings = findViewById(R.id.btnOwnerBookings);

        // RecyclerView properti
        setupRecyclerView();

        // Tombol dashboard
        btnDashboard.setOnClickListener(v -> {
            Intent intent = new Intent(
                    OwnerHomeActivity.this,
                    OwnerDashboardActivity.class
            );

            startActivity(intent);
        });

        // Tombol booking
        btnOwnerBookings.setOnClickListener(v -> {
            Intent intent = new Intent(
                    OwnerHomeActivity.this,
                    OwnerBookingsActivity.class
            );

            startActivity(intent);
        });

        // Tombol tambah properti
        fab.setOnClickListener(v -> {
            Intent intent = new Intent(
                    OwnerHomeActivity.this,
                    AddEditPropertyActivity.class
            );

            startActivity(intent);
        });

        // Tombol logout
        btnLogout.setOnClickListener(v -> {
            session.logout();

            Intent intent = new Intent(
                    OwnerHomeActivity.this,
                    LoginActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();
        });
    }

    // ==========================================
    // SETUP RECYCLERVIEW
    // ==========================================

    private void setupRecyclerView() {

        adapter = new PropertyAdapter(property -> {

            // Klik properti membuka halaman edit
            Intent intent = new Intent(
                    OwnerHomeActivity.this,
                    AddEditPropertyActivity.class
            );

            // Kirim ID properti dari server
            intent.putExtra("property_id", property.id);
            intent.putExtra("property_name", property.name);

            startActivity(intent);
        });

        rv.setLayoutManager(
                new LinearLayoutManager(this)
        );

        rv.setAdapter(adapter);
    }

    // ==========================================
    // LIFECYCLE
    // ==========================================

    @Override
    protected void onResume() {
        super.onResume();

        // Muat ulang data ketika kembali ke halaman owner
        loadData();
    }

    // ==========================================
    // MENGAMBIL DATA PROPERTI DARI MYSQL
    // ==========================================

    private void loadData() {

        String token = session.getToken();

        if (token == null || token.isEmpty()) {

            Toast.makeText(
                    this,
                    "Sesi login tidak ditemukan. Silakan login kembali.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        tvEmpty.setVisibility(View.GONE);

        Call<PropertyListResponse> call =
                apiService.getMyProperties("Bearer " + token);

        call.enqueue(new Callback<PropertyListResponse>() {

            @Override
            public void onResponse(
                    Call<PropertyListResponse> call,
                    Response<PropertyListResponse> response
            ) {

                if (!response.isSuccessful()) {

                    Toast.makeText(
                            OwnerHomeActivity.this,
                            "Gagal mengambil properti. HTTP "
                                    + response.code(),
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                PropertyListResponse result = response.body();

                if (result == null || !result.success) {

                    Toast.makeText(
                            OwnerHomeActivity.this,
                            result != null
                                    ? result.message
                                    : "Respons server tidak valid.",
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                ArrayList<ApiProperty> properties =
                        result.properties != null
                                ? new ArrayList<>(result.properties)
                                : new ArrayList<>();

                adapter.setItems(properties);

                // Tampilkan pesan jika belum ada properti
                boolean empty = properties.isEmpty();

                tvEmpty.setVisibility(
                        empty ? View.VISIBLE : View.GONE
                );

                rv.setVisibility(
                        empty ? View.GONE : View.VISIBLE
                );
            }

            @Override
            public void onFailure(
                    Call<PropertyListResponse> call,
                    Throwable t
            ) {

                Toast.makeText(
                        OwnerHomeActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }
}

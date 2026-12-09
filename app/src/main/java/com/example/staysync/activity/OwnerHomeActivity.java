
package com.example.staysync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.staysync.R;
import com.example.staysync.adapter.PropertyAdapter;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Property;
import com.example.staysync.utils.SessionManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class OwnerHomeActivity extends BaseActivity {

    private AppDatabase db;
    private SessionManager session;
    private PropertyAdapter adapter;
    private TextView tvEmpty;
    private RecyclerView rv;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_home);

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        tvEmpty = findViewById(R.id.tvEmpty);
        rv = findViewById(R.id.rvProperties);
        FloatingActionButton fab = findViewById(R.id.fabAdd);
        View btnLogout = findViewById(R.id.btnLogout);

        // Tombol menuju Dashboard
        View btnDashboard = findViewById(R.id.btnDashboard);

        btnDashboard.setOnClickListener(v -> {
            Intent intent = new Intent(
                    OwnerHomeActivity.this,
                    OwnerDashboardActivity.class
            );
            startActivity(intent);
        });

        View btnOwnerBookings = findViewById(R.id.btnOwnerBookings);

        // Menandai Dashboard sebagai halaman aktif

        btnOwnerBookings.setOnClickListener(v -> {
            Intent intent = new Intent(
                    OwnerHomeActivity.this,
                    OwnerBookingsActivity.class
            );
            startActivity(intent);
        });

        adapter = new PropertyAdapter(property -> {
            Intent i = new Intent(this, AddEditPropertyActivity.class);
            i.putExtra("property_id", property.id);
            startActivity(i);
        });

        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        fab.setOnClickListener(v ->
                startActivity(new Intent(
                        this,
                        AddEditPropertyActivity.class
                ))
        );

        btnLogout.setOnClickListener(v -> {
            session.logout();

            Intent i = new Intent(this, LoginActivity.class);
            i.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(i);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        List<Property> list =
                db.propertyDao().getByOwner(session.getUserId());

        adapter.setItems(list);

        boolean empty = list.isEmpty();

        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rv.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
}

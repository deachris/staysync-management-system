package com.example.staysync.activity;

import android.Manifest;
import android.content.Intent;
import android.graphics.Color;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.staysync.R;
import com.example.staysync.adapter.GuestPropertyAdapter;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Property;
import com.example.staysync.model.User;
import com.example.staysync.model.Wishlist;
import com.example.staysync.utils.LocationHelper;
import com.example.staysync.utils.SessionManager;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GuestHomeActivity extends AppCompatActivity {

    private AppDatabase db;
    private SessionManager session;
    private GuestPropertyAdapter adapter;
    private TextView tvEmpty;
    private RecyclerView rv;
    private Chip chipNearby, chipFavorite;

    private List<Property> allProperties = new ArrayList<>();
    private Location myLocation;
    private String query = "";
    private String typeFilter = ""; // kosong = semua jenis
    private ActivityResultLauncher<String[]> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_guest_home);

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        tvEmpty = findViewById(R.id.tvEmpty);
        rv = findViewById(R.id.rvProperties);
        SearchView searchView = findViewById(R.id.searchView);
        View searchPlate = searchView.findViewById(androidx.appcompat.R.id.search_plate);
        if (searchPlate != null) searchPlate.setBackgroundColor(Color.TRANSPARENT);
        View submitArea = searchView.findViewById(androidx.appcompat.R.id.submit_area);
        if (submitArea != null) submitArea.setBackgroundColor(Color.TRANSPARENT);
        TextView searchText = searchView.findViewById(androidx.appcompat.R.id.search_src_text);
        if (searchText != null) {
            searchText.setTextColor(0xFF2B3A67);
            searchText.setHintTextColor(0xFF7B8AB8);
            searchText.setTextSize(15);
        }
        ImageView magIcon = searchView.findViewById(androidx.appcompat.R.id.search_mag_icon);
        if (magIcon != null) magIcon.setColorFilter(0xFF6C8FE8);
        ImageView closeBtn = searchView.findViewById(androidx.appcompat.R.id.search_close_btn);
        if (closeBtn != null) closeBtn.setColorFilter(0xFF6C8FE8);
        ChipGroup chipGroupType = findViewById(R.id.chipGroupType);
        chipNearby = findViewById(R.id.chipNearby);
        chipFavorite = findViewById(R.id.chipFavorite);

        User u = db.userDao().getById(session.getUserId());
        if (u != null) ((TextView) findViewById(R.id.tvGreeting)).setText("Halo, " + u.name);

        adapter = new GuestPropertyAdapter(new GuestPropertyAdapter.Listener() {
            @Override
            public void onClick(Property p) {
                Intent i = new Intent(GuestHomeActivity.this, PropertyDetailActivity.class);
                i.putExtra("property_id", p.id);
                startActivity(i);
            }

            @Override
            public void onFavoriteClick(Property p) {
                toggleFavorite(p);
            }
        });
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                    if (LocationHelper.hasPermission(this)) {
                        fetchLocation();
                    } else {
                        Toast.makeText(this, "Izin lokasi ditolak", Toast.LENGTH_SHORT).show();
                        chipNearby.setChecked(false);
                    }
                });

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String q) {
                query = q.trim();
                applyFilter();
                searchView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String text) {
                query = text.trim();
                applyFilter();
                return true;
            }
        });

        chipGroupType.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            Chip c = findViewById(ids.get(0));
            typeFilter = (c.getId() == R.id.chipAll) ? "" : c.getText().toString();
            applyFilter();
        });

        chipNearby.setOnCheckedChangeListener((btn, checked) -> {
            if (checked && myLocation == null) requestNearby();
            else applyFilter();
        });
        chipFavorite.setOnCheckedChangeListener((btn, checked) -> applyFilter());

        findViewById(R.id.btnMap).setOnClickListener(v ->
                startActivity(new Intent(this, GuestMapActivity.class)));
        findViewById(R.id.btnHistory).setOnClickListener(v ->
                startActivity(new Intent(this, BookingHistoryActivity.class)));

        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            session.logout();
            Intent i = new Intent(this, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        allProperties = db.propertyDao().getAll();
        applyFilter();
    }

    // ---------- Filter, pencarian, urutan jarak ----------

    private void applyFilter() {
        Set<Integer> favs = new HashSet<>(db.wishlistDao().getPropertyIds(session.getUserId()));
        String q = query.toLowerCase();

        List<Property> result = new ArrayList<>();
        for (Property p : allProperties) {
            if (!typeFilter.isEmpty() && !typeFilter.equals(p.type)) continue;
            if (chipFavorite.isChecked() && !favs.contains(p.id)) continue;
            if (!q.isEmpty()) {
                String name = p.name == null ? "" : p.name.toLowerCase();
                String addr = p.address == null ? "" : p.address.toLowerCase();
                if (!name.contains(q) && !addr.contains(q)) continue;
            }
            result.add(p);
        }

        Map<Integer, Float> distances = new HashMap<>();
        if (chipNearby.isChecked() && myLocation != null) {
            for (Property p : result) {
                if (p.latitude == 0 && p.longitude == 0) continue;
                float[] r = new float[1];
                Location.distanceBetween(myLocation.getLatitude(), myLocation.getLongitude(),
                        p.latitude, p.longitude, r);
                distances.put(p.id, r[0]);
            }
            Collections.sort(result, (a, b) -> {
                Float da = distances.get(a.id);
                Float dbb = distances.get(b.id);
                if (da == null && dbb == null) return 0;
                if (da == null) return 1;   // tanpa koordinat ditaruh di bawah
                if (dbb == null) return -1;
                return Float.compare(da, dbb);
            });
        }

        adapter.setData(result, favs, distances);
        boolean empty = result.isEmpty();
        if (empty) {
            TextView tvTitle = findViewById(R.id.tvEmptyTitle);
            if (allProperties.isEmpty()) {
                if (tvTitle != null) tvTitle.setText("Belum ada penginapan");
                tvEmpty.setText("Penginapan akan muncul di sini saat pemilik menambahkannya.");
            } else {
                if (tvTitle != null) tvTitle.setText("Tidak ditemukan");
                tvEmpty.setText("Coba kata kunci atau filter lain.");
            }
        }
        View layoutEmpty = findViewById(R.id.layoutEmpty);
        if (layoutEmpty != null) layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rv.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    // ---------- Lokasi pengunjung ----------

    private void requestNearby() {
        if (LocationHelper.hasPermission(this)) {
            fetchLocation();
        } else {
            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    private void fetchLocation() {
        Toast.makeText(this, "Mencari lokasi Anda...", Toast.LENGTH_SHORT).show();
        LocationHelper.getCurrent(this, loc -> {
            if (loc == null) {
                Toast.makeText(this, "Lokasi tidak ditemukan. Pastikan GPS aktif.",
                        Toast.LENGTH_LONG).show();
                chipNearby.setChecked(false);
                return;
            }
            myLocation = loc;
            applyFilter();
        });
    }

    // ---------- Wishlist ----------

    private void toggleFavorite(Property p) {
        int uid = session.getUserId();
        if (db.wishlistDao().count(uid, p.id) > 0) {
            db.wishlistDao().remove(uid, p.id);
        } else {
            Wishlist w = new Wishlist();
            w.guestId = uid;
            w.propertyId = p.id;
            db.wishlistDao().insert(w);
        }
        applyFilter();
    }
}
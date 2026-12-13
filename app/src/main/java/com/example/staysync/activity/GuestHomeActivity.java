
    package com.example.staysync.activity;

    import android.Manifest;
    import android.content.Intent;
    import android.graphics.Color;
    import android.location.Location;
    import android.os.Bundle;
    import android.view.View;
    import android.widget.Button;
    import android.widget.ImageView;
    import android.widget.TextView;
    import android.widget.Toast;

    import androidx.activity.result.ActivityResultLauncher;
    import androidx.activity.result.contract.ActivityResultContracts;
    import androidx.appcompat.widget.SearchView;
    import androidx.recyclerview.widget.LinearLayoutManager;
    import androidx.recyclerview.widget.RecyclerView;

    import com.example.staysync.R;
    import com.example.staysync.adapter.GuestPropertyAdapter;
    import com.example.staysync.database.AppDatabase;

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
    import java.util.Locale;
    import java.util.Map;
    import java.util.Set;

    import com.example.staysync.network.ApiClient;
    import com.example.staysync.network.ApiProperty;
    import com.example.staysync.network.ApiService;
    import com.example.staysync.network.PropertyListResponse;

    import retrofit2.Call;
    import retrofit2.Callback;
    import retrofit2.Response;

    public class GuestHomeActivity extends BaseActivity {

        private AppDatabase db;
        private SessionManager session;
        private GuestPropertyAdapter adapter;

        private TextView tvEmpty;
        private RecyclerView rv;

        private Chip chipNearby, chipFavorite;

        private List<ApiProperty> allProperties = new ArrayList<>();

        private Location myLocation;

        private String query = "";
        private String typeFilter = "";

        private ActivityResultLauncher<String[]> permissionLauncher;

        // Filter Bottom Sheet
        private float filterMinPrice = 0;
        private float filterMaxPrice = Float.MAX_VALUE;

        private ArrayList<String> filterTypes = new ArrayList<>();
        private int filterCapacity = 1;
        private String filterSort = "";

        private View filterActiveDot;

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_guest_home);

            db = AppDatabase.getInstance(this);
            session = new SessionManager(this);

            tvEmpty = findViewById(R.id.tvEmpty);
            rv = findViewById(R.id.rvProperties);

            SearchView searchView = findViewById(R.id.searchView);

            filterActiveDot = findViewById(R.id.filterActiveDot);

            // Tombol membuka filter
            findViewById(R.id.btnFilter).setOnClickListener(v -> {
                showFilterBottomSheet();
            });

            // Tombol reset filter pada empty state
            findViewById(R.id.btnResetEmptyFilter).setOnClickListener(v -> {
                resetFilters();
            });

            // Styling SearchView
            View searchPlate = searchView.findViewById(
                    androidx.appcompat.R.id.search_plate
            );

            if (searchPlate != null) {
                searchPlate.setBackgroundColor(Color.TRANSPARENT);
            }

            View submitArea = searchView.findViewById(
                    androidx.appcompat.R.id.submit_area
            );

            if (submitArea != null) {
                submitArea.setBackgroundColor(Color.TRANSPARENT);
            }

            TextView searchText = searchView.findViewById(
                    androidx.appcompat.R.id.search_src_text
            );

            if (searchText != null) {
                searchText.setTextColor(0xFF2B3A67);
                searchText.setHintTextColor(0xFF7B8AB8);
                searchText.setTextSize(15);
            }

            ImageView magIcon = searchView.findViewById(
                    androidx.appcompat.R.id.search_mag_icon
            );

            if (magIcon != null) {
                magIcon.setColorFilter(0xFF6C8FE8);
            }

            ImageView closeBtn = searchView.findViewById(
                    androidx.appcompat.R.id.search_close_btn
            );

            if (closeBtn != null) {
                closeBtn.setColorFilter(0xFF6C8FE8);
            }

            ChipGroup chipGroupType = findViewById(R.id.chipGroupType);

            chipNearby = findViewById(R.id.chipNearby);
            chipFavorite = findViewById(R.id.chipFavorite);

            String guestName = session.getName();

            if (guestName != null && !guestName.isEmpty()) {
                ((TextView) findViewById(R.id.tvGreeting))
                        .setText("Halo, " + guestName);
            }

            // Adapter properti
            adapter = new GuestPropertyAdapter(
                    new GuestPropertyAdapter.Listener() {

                        @Override
                        public void onClick(ApiProperty p) {

                            // Pastikan data properti tersedia
                            if (p == null) {
                                Toast.makeText(
                                        GuestHomeActivity.this,
                                        "Data properti tidak ditemukan",
                                        Toast.LENGTH_SHORT
                                ).show();
                                return;
                            }

                            // Membuka halaman detail properti
                            Intent intent = new Intent(
                                    GuestHomeActivity.this,
                                    PropertyDetailActivity.class
                            );

                            // Mengirim ID properti dari MySQL
                            intent.putExtra("property_id", p.id);

                            startActivity(intent);
                        }

                        @Override
                        public void onFavoriteClick(ApiProperty p) {
                            toggleFavorite(p);
                        }
                    }
            );

            rv.setLayoutManager(new LinearLayoutManager(this));
            rv.setAdapter(adapter);

            // Permission lokasi
            permissionLauncher = registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {

                        if (LocationHelper.hasPermission(this)) {
                            fetchLocation();

                        } else {
                            Toast.makeText(
                                    this,
                                    "Izin lokasi ditolak",
                                    Toast.LENGTH_SHORT
                            ).show();

                            chipNearby.setChecked(false);
                        }
                    }
            );

            // Search
            searchView.setOnQueryTextListener(
                    new SearchView.OnQueryTextListener() {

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
                    }
            );

            // Filter chip jenis penginapan
            chipGroupType.setOnCheckedStateChangeListener(
                    (group, ids) -> {

                        if (ids.isEmpty()) return;

                        Chip c = findViewById(ids.get(0));

                        typeFilter = (c.getId() == R.id.chipAll)
                                ? ""
                                : c.getText().toString();

                        applyFilter();
                    }
            );

            // Filter lokasi terdekat
            chipNearby.setOnCheckedChangeListener((btn, checked) -> {

                if (checked && myLocation == null) {
                    requestNearby();
                } else {
                    applyFilter();
                }
            });

            // Filter favorit
            chipFavorite.setOnCheckedChangeListener(
                    (btn, checked) -> applyFilter()
            );

            // Navigasi peta
            findViewById(R.id.btnMap).setOnClickListener(v ->
                    startActivity(
                            new Intent(this, GuestMapActivity.class)
                    )
            );

            // Navigasi riwayat
            findViewById(R.id.btnHistory).setOnClickListener(v ->
                    startActivity(
                            new Intent(this, BookingHistoryActivity.class)
                    )
            );

            // Logout
            findViewById(R.id.btnLogout).setOnClickListener(v -> {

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

            loadPropertiesFromServer();
        }
        // Mengambil seluruh properti dari MySQL melalui API
        private void loadPropertiesFromServer() {

            ApiService apiService =
                    ApiClient.getClient().create(ApiService.class);

            Call<PropertyListResponse> call =
                    apiService.getProperties();

            call.enqueue(new Callback<PropertyListResponse>() {

                @Override
                public void onResponse(
                        Call<PropertyListResponse> call,
                        Response<PropertyListResponse> response
                ) {

                    if (!response.isSuccessful()) {
                        Toast.makeText(
                                GuestHomeActivity.this,
                                "Gagal mengambil properti. HTTP "
                                        + response.code(),
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    PropertyListResponse result = response.body();

                    if (result == null || !result.success) {
                        Toast.makeText(
                                GuestHomeActivity.this,
                                "Gagal membaca data properti dari server.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    allProperties = result.properties != null
                            ? new ArrayList<>(result.properties)
                            : new ArrayList<>();

                    applyFilter();
                }

                @Override
                public void onFailure(
                        Call<PropertyListResponse> call,
                        Throwable t
                ) {

                    Toast.makeText(
                            GuestHomeActivity.this,
                            "Koneksi server gagal: " + t.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            });
        }

        // ==========================================
        // FILTER BOTTOM SHEET
        // ==========================================

        private void showFilterBottomSheet() {

            float minPrice = Float.MAX_VALUE;
            float maxPrice = 0;

            ArrayList<String> availableTypes = new ArrayList<>();

            for (ApiProperty p : allProperties) {

                minPrice = Math.min(
                        minPrice,
                        (float) p.pricePerNight
                );

                maxPrice = Math.max(
                        maxPrice,
                        (float) p.pricePerNight
                );

                if (p.type != null &&
                        !availableTypes.contains(p.type)) {

                    availableTypes.add(p.type);
                }
            }

            if (allProperties.isEmpty()) {
                minPrice = 0;
                maxPrice = 1000000;
            }

            if (minPrice == Float.MAX_VALUE) {
                minPrice = 0;
            }

            if (maxPrice <= minPrice) {
                maxPrice = minPrice + 1;
            }

            // Simpan batas rentang harga asli
            final float rangeMinPrice = minPrice;
            final float rangeMaxPrice = maxPrice;

            // Rentang harga yang sedang dipilih
            float selectedMin = filterMaxPrice == Float.MAX_VALUE
                    ? rangeMinPrice
                    : filterMinPrice;

            float selectedMax = filterMaxPrice == Float.MAX_VALUE
                    ? rangeMaxPrice
                    : filterMaxPrice;

            FilterBottomSheet sheet = new FilterBottomSheet(
                    rangeMinPrice,
                    rangeMaxPrice,
                    filterTypes,
                    filterCapacity,
                    filterSort,
                    availableTypes,

                    (min, max, types, capacity, sort) -> {

                        // Filter harga
                        filterMinPrice = min <= rangeMinPrice
                                ? 0
                                : min;

                        filterMaxPrice = max >= rangeMaxPrice
                                ? Float.MAX_VALUE
                                : max;

                        // Filter lainnya
                        filterTypes = types;
                        filterCapacity = capacity;
                        filterSort = sort;

                        updateFilterBadge();
                        applyFilter();
                    }
            );

            sheet.show(
                    getSupportFragmentManager(),
                    "filter_bottom_sheet"
            );
        }

        // ==========================================
        // RESET FILTER
        // ==========================================

        private void resetFilters() {

            filterMinPrice = 0;
            filterMaxPrice = Float.MAX_VALUE;

            filterTypes.clear();

            filterCapacity = 1;
            filterSort = "";

            updateFilterBadge();
            applyFilter();
        }

        // ==========================================
        // FILTER BADGE
        // ==========================================

        private void updateFilterBadge() {

            boolean active =
                    filterMinPrice > 0 ||
                            filterMaxPrice != Float.MAX_VALUE ||
                            !filterTypes.isEmpty() ||
                            filterCapacity > 1 ||
                            !filterSort.isEmpty();

            if (filterActiveDot != null) {

                filterActiveDot.setVisibility(
                        active ? View.VISIBLE : View.GONE
                );
            }
        }

        // ==========================================
        // FILTER DAN PENCARIAN PROPERTI
        // ==========================================

        private void applyFilter() {

            if (adapter == null || db == null) return;

            Set<Integer> favs = new HashSet<>(
                    db.wishlistDao().getPropertyIds(
                            session.getUserId()
                    )
            );

            String q = query.toLowerCase(Locale.ROOT);

            List<ApiProperty> result = new ArrayList<>();

            for (ApiProperty p : allProperties) {

                // Filter tipe dari chip utama
                if (!typeFilter.isEmpty() &&
                        !typeFilter.equals(p.type)) {

                    continue;
                }

                // Filter tipe dari bottom sheet
                if (!filterTypes.isEmpty() &&
                        !filterTypes.contains(p.type)) {

                    continue;
                }

                // Filter harga
                if (p.pricePerNight < filterMinPrice ||
                        (filterMaxPrice != Float.MAX_VALUE &&
                                p.pricePerNight > filterMaxPrice)) {

                    continue;
                }


                // Filter favorit
                if (chipFavorite.isChecked() &&
                        !favs.contains(p.id)) {

                    continue;
                }

                // Pencarian nama dan alamat
                if (!q.isEmpty()) {

                    String name = p.name == null
                            ? ""
                            : p.name.toLowerCase(Locale.ROOT);

                    String addr = p.address == null
                            ? ""
                            : p.address.toLowerCase(Locale.ROOT);

                    if (!name.contains(q) &&
                            !addr.contains(q)) {

                        continue;
                    }
                }

                result.add(p);
            }

            // ======================================
            // HITUNG JARAK PROPERTI
            // ======================================

            Map<Integer, Float> distances = new HashMap<>();

            boolean needDistance = myLocation != null &&
                    (chipNearby.isChecked() ||
                            filterSort.equals("nearby"));

            if (needDistance) {

                for (ApiProperty p  : result) {

                    if (p.latitude == 0 &&
                            p.longitude == 0) {

                        continue;
                    }

                    float[] r = new float[1];

                    Location.distanceBetween(
                            myLocation.getLatitude(),
                            myLocation.getLongitude(),
                            p.latitude,
                            p.longitude,
                            r
                    );

                    distances.put(p.id, r[0]);
                }
            }

            // ======================================
            // URUTKAN BERDASARKAN JARAK DARI CHIP
            // ======================================

            if (chipNearby.isChecked() &&
                    !filterSort.equals("cheapest") &&
                    !filterSort.equals("expensive")) {

                Collections.sort(result, (a, b) -> {

                    Float da = distances.get(a.id);
                    Float dbb = distances.get(b.id);

                    if (da == null && dbb == null) return 0;
                    if (da == null) return 1;
                    if (dbb == null) return -1;

                    return Float.compare(da, dbb);
                });
            }

            // ======================================
            // URUTKAN DARI FILTER BOTTOM SHEET
            // ======================================

            if (filterSort.equals("cheapest")) {

                // Termurah
                Collections.sort(result, (a, b) ->
                        Double.compare(
                                a.pricePerNight,
                                b.pricePerNight
                        )
                );

            } else if (filterSort.equals("expensive")) {

                // Termahal
                Collections.sort(result, (a, b) ->
                        Double.compare(
                                b.pricePerNight,
                                a.pricePerNight
                        )
                );

            } else if (filterSort.equals("nearby") &&
                    myLocation != null) {

                // Terdekat
                Collections.sort(result, (a, b) -> {

                    Float da = distances.get(a.id);
                    Float dbb = distances.get(b.id);

                    if (da == null && dbb == null) return 0;
                    if (da == null) return 1;
                    if (dbb == null) return -1;

                    return Float.compare(da, dbb);
                });
            }

            // ======================================
            // TAMPILKAN HASIL
            // ======================================

            adapter.setData(result, favs, distances);

            boolean empty = result.isEmpty();

            if (empty) {

                TextView tvTitle = findViewById(
                        R.id.tvEmptyTitle
                );

                if (allProperties.isEmpty()) {

                    if (tvTitle != null) {
                        tvTitle.setText("Belum ada penginapan");
                    }

                    tvEmpty.setText(
                            "Penginapan akan muncul di sini saat pemilik menambahkannya."
                    );

                } else {

                    if (tvTitle != null) {
                        tvTitle.setText("Tidak ditemukan");
                    }

                    tvEmpty.setText(
                            "Coba kata kunci atau filter lain."
                    );
                }
            }

            View layoutEmpty = findViewById(
                    R.id.layoutEmpty
            );

            if (layoutEmpty != null) {

                layoutEmpty.setVisibility(
                        empty ? View.VISIBLE : View.GONE
                );
            }

            rv.setVisibility(
                    empty ? View.GONE : View.VISIBLE
            );

            // ======================================
            // TOMBOL RESET SAAT HASIL KOSONG
            // ======================================

            Button btnReset = findViewById(
                    R.id.btnResetEmptyFilter
            );

            boolean hasActiveFilter =
                    filterMinPrice > 0 ||
                            filterMaxPrice != Float.MAX_VALUE ||
                            !filterTypes.isEmpty() ||
                            filterCapacity > 1 ||
                            !filterSort.isEmpty();

            if (btnReset != null) {

                btnReset.setVisibility(
                        empty && hasActiveFilter
                                ? View.VISIBLE
                                : View.GONE
                );
            }

            updateFilterBadge();
        }

        // ==========================================
        // LOKASI PENGUNJUNG
        // ==========================================

        private void requestNearby() {

            if (LocationHelper.hasPermission(this)) {

                fetchLocation();

            } else {

                permissionLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                });
            }
        }

        private void fetchLocation() {

            Toast.makeText(
                    this,
                    "Mencari lokasi Anda...",
                    Toast.LENGTH_SHORT
            ).show();

            LocationHelper.getCurrent(this, loc -> {

                if (loc == null) {

                    Toast.makeText(
                            this,
                            "Lokasi tidak ditemukan. Pastikan GPS aktif.",
                            Toast.LENGTH_LONG
                    ).show();

                    chipNearby.setChecked(false);

                    return;
                }

                myLocation = loc;

                applyFilter();
            });
        }

        // ==========================================
        // WISHLIST
        // ==========================================

        private void toggleFavorite(ApiProperty p) {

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

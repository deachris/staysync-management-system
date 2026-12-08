package com.example.staysync.activity;

import android.Manifest;
import android.content.Intent;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.staysync.R;
import com.example.staysync.utils.LocationHelper;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Pemilik memilih lokasi properti: cari alamat, ketuk peta, atau geser marker. */
public class LocationPickerActivity extends AppCompatActivity implements OnMapReadyCallback {

    public static final String EXTRA_LAT = "lat";
    public static final String EXTRA_LNG = "lng";
    public static final String EXTRA_ADDRESS = "address";

    private GoogleMap map;
    private Marker marker;
    private double lat = 0, lng = 0;
    private String address = "";
    private boolean hasPoint = false;
    private int geoToken = 0; // untuk mengabaikan hasil geocoding yang sudah usang

    private TextView tvAddress, tvCoords;
    private EditText etSearch;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private ActivityResultLauncher<String[]> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_location_picker);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        tvAddress = findViewById(R.id.tvAddress);
        tvCoords = findViewById(R.id.tvCoords);
        etSearch = findViewById(R.id.etSearch);

        lat = getIntent().getDoubleExtra(EXTRA_LAT, 0);
        lng = getIntent().getDoubleExtra(EXTRA_LNG, 0);
        String oldAddress = getIntent().getStringExtra(EXTRA_ADDRESS);
        if (oldAddress == null) oldAddress = "";

        // Belum ada titik tapi alamat sudah diketik: isi kolom pencarian dengan alamat itu
        if (lat == 0 && lng == 0 && !oldAddress.trim().isEmpty()) {
            etSearch.setText(oldAddress.trim());
        }
        address = oldAddress;

        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                    if (LocationHelper.hasPermission(this)) {
                        enableMyLocationLayer();
                        moveToMyLocation();
                    } else {
                        Toast.makeText(this, "Izin lokasi ditolak", Toast.LENGTH_SHORT).show();
                    }
                });

        // Cari lewat tombol "Cari" atau tombol Enter/Search di keyboard
        findViewById(R.id.btnSearch).setOnClickListener(v -> doSearch());
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            doSearch();
            return true;
        });

        findViewById(R.id.fabMyLocation).setOnClickListener(v -> {
            if (LocationHelper.hasPermission(this)) {
                moveToMyLocation();
            } else {
                permissionLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION});
            }
        });

        findViewById(R.id.btnConfirm).setOnClickListener(v -> {
            if (!hasPoint) {
                Toast.makeText(this, "Pilih lokasi dulu: ketuk peta atau cari alamat",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            Intent result = new Intent();
            result.putExtra(EXTRA_LAT, lat);
            result.putExtra(EXTRA_LNG, lng);
            result.putExtra(EXTRA_ADDRESS, address);
            setResult(RESULT_OK, result);
            finish();
        });

        Fragment f = getSupportFragmentManager().findFragmentById(R.id.map);
        if (f instanceof SupportMapFragment) {
            ((SupportMapFragment) f).getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        map = googleMap;
        map.getUiSettings().setMapToolbarEnabled(false);
        if (LocationHelper.hasPermission(this)) enableMyLocationLayer();

        map.setOnMapClickListener(latLng -> setPoint(latLng, true, false));

        map.setOnMarkerDragListener(new GoogleMap.OnMarkerDragListener() {
            @Override public void onMarkerDragStart(Marker m) { }
            @Override public void onMarkerDrag(Marker m) { }
            @Override
            public void onMarkerDragEnd(Marker m) {
                setPoint(m.getPosition(), true, false);
            }
        });

        if (lat != 0 || lng != 0) {
            // Edit properti: tampilkan titik lama, alamat lama tidak ditimpa
            setPoint(new LatLng(lat, lng), false, true);
            if (!address.trim().isEmpty()) tvAddress.setText(address);
        } else if (LocationHelper.hasPermission(this)) {
            moveToMyLocation();
        } else {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(-6.2088, 106.8456), 11));
        }
    }

    private void doSearch() {
        String q = etSearch.getText().toString().trim();
        if (q.isEmpty()) {
            Toast.makeText(this, "Ketik alamat dulu", Toast.LENGTH_SHORT).show();
            return;
        }
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(etSearch.getWindowToken(), 0);
        searchPlace(q);
    }

    @SuppressWarnings("MissingPermission")
    private void enableMyLocationLayer() {
        if (map != null && LocationHelper.hasPermission(this)) map.setMyLocationEnabled(true);
    }

    private void moveToMyLocation() {
        LocationHelper.getCurrent(this, loc -> {
            if (loc == null || map == null) {
                Toast.makeText(this, "Lokasi tidak ditemukan. Pastikan GPS aktif.",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(loc.getLatitude(), loc.getLongitude()), 16));
        });
    }

    /** Menandai titik di peta; reverse = cari alamat dari koordinat. */
    private void setPoint(LatLng pos, boolean reverse, boolean moveCamera) {
        lat = pos.latitude;
        lng = pos.longitude;
        hasPoint = true;
        final int token = ++geoToken;

        if (marker == null) {
            marker = map.addMarker(new MarkerOptions().position(pos).draggable(true));
        } else {
            marker.setPosition(pos);
        }
        if (moveCamera) {
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, 17));
        }
        tvCoords.setText(String.format(Locale.US, "Lat: %.6f, Lng: %.6f", lat, lng));
        if (reverse) reverseGeocode(pos, token);
    }

    // ---------- Geocoding (jalan di thread terpisah supaya UI tidak macet) ----------

    @SuppressWarnings("deprecation")
    private void reverseGeocode(LatLng pos, int token) {
        tvAddress.setText("Mencari alamat...");
        executor.execute(() -> {
            String result = null;
            try {
                if (Geocoder.isPresent()) {
                    List<Address> list = new Geocoder(this, new Locale("id", "ID"))
                            .getFromLocation(pos.latitude, pos.longitude, 1);
                    if (list != null && !list.isEmpty()) result = list.get(0).getAddressLine(0);
                }
            } catch (IOException ignored) {
            }
            final String res = result;
            main.post(() -> {
                if (isFinishing() || token != geoToken) return;
                address = res != null ? res : "";
                tvAddress.setText(res != null ? res
                        : "Alamat tidak ditemukan. Isi alamat manual di form.");
            });
        });
    }

    @SuppressWarnings("deprecation")
    private void searchPlace(String query) {
        Toast.makeText(this, "Mencari...", Toast.LENGTH_SHORT).show();
        executor.execute(() -> {
            Address found = null;
            try {
                if (Geocoder.isPresent()) {
                    List<Address> list = new Geocoder(this, new Locale("id", "ID"))
                            .getFromLocationName(query, 1);
                    if (list != null && !list.isEmpty()) found = list.get(0);
                }
            } catch (IOException ignored) {
            }
            final Address a = found;
            main.post(() -> {
                if (isFinishing() || map == null) return;
                if (a == null) {
                    Toast.makeText(this,
                            "Tempat tidak ditemukan. Coba kata kunci lain atau ketuk peta.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                setPoint(new LatLng(a.getLatitude(), a.getLongitude()), false, true);
                String line = a.getAddressLine(0);
                address = (line != null && !line.isEmpty()) ? line : query;
                tvAddress.setText(address);
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
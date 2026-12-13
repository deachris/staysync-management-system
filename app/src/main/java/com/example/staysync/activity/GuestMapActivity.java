
package com.example.staysync.activity;

import android.Manifest;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;

import com.example.staysync.R;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.ApiProperty;
import com.example.staysync.network.PropertyListResponse;
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.LocationHelper;
import com.example.staysync.utils.MarkerIconFactory;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GuestMapActivity extends BaseActivity
        implements OnMapReadyCallback {

    private GoogleMap map;

    private ApiService apiService;

    private List<ApiProperty> properties = new ArrayList<>();

    private Location myLocation;

    private double radiusKm = 0;

    private int focusId = -1;

    private boolean pendingMoveToMe = false;

    private Chip chipAll;

    private final Map<Integer, Marker> markers = new HashMap<>();

    private ActivityResultLauncher<String[]> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_guest_map);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        apiService = ApiClient.getClient().create(ApiService.class);

        focusId = getIntent().getIntExtra("focus_property_id", -1);

        chipAll = findViewById(R.id.chipAll);

        // Ambil daftar penginapan dari MySQL melalui API.
        loadProperties();

        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    if (LocationHelper.hasPermission(this)) {
                        enableMyLocationLayer();
                        fetchLocation();
                    } else {
                        Toast.makeText(
                                this,
                                "Izin lokasi ditolak",
                                Toast.LENGTH_SHORT
                        ).show();

                        pendingMoveToMe = false;
                        chipAll.setChecked(true);
                    }
                }
        );

        ChipGroup group = findViewById(R.id.chipGroupRadius);

        group.setOnCheckedStateChangeListener((g, ids) -> {
            if (ids.isEmpty()) return;

            int id = ids.get(0);

            if (id == R.id.chip1km) {
                radiusKm = 1;
            } else if (id == R.id.chip5km) {
                radiusKm = 5;
            } else if (id == R.id.chip10km) {
                radiusKm = 10;
            } else {
                radiusKm = 0;
            }

            pendingMoveToMe = false;

            if (radiusKm > 0 && myLocation == null) {
                ensureLocation();
            } else {
                render();
            }
        });

        findViewById(R.id.fabMyLocation).setOnClickListener(v -> {
            if (myLocation != null) {
                moveToMe();
            } else {
                pendingMoveToMe = true;
                ensureLocation();
            }
        });

        Fragment f = getSupportFragmentManager()
                .findFragmentById(R.id.map);

        if (f instanceof SupportMapFragment) {
            ((SupportMapFragment) f).getMapAsync(this);
        }
    }

    // Mengambil data penginapan dari server.
    private void loadProperties() {

        apiService.getProperties().enqueue(
                new Callback<PropertyListResponse>() {

                    @Override
                    public void onResponse(
                            Call<PropertyListResponse> call,
                            Response<PropertyListResponse> response
                    ) {

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            Toast.makeText(
                                    GuestMapActivity.this,
                                    "Gagal mengambil data penginapan dari server",
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        PropertyListResponse result = response.body();

                        if (!result.success) {
                            Toast.makeText(
                                    GuestMapActivity.this,
                                    result.message != null
                                            ? result.message
                                            : "Gagal mengambil data penginapan",
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        properties = result.properties != null
                                ? result.properties
                                : new ArrayList<>();

                        Toast.makeText(
                                GuestMapActivity.this,
                                properties.size() + " penginapan ditemukan",
                                Toast.LENGTH_SHORT
                        ).show();

                        render();
                    }

                    @Override
                    public void onFailure(
                            Call<PropertyListResponse> call,
                            Throwable t
                    ) {

                        Toast.makeText(
                                GuestMapActivity.this,
                                "Koneksi API gagal: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {

        map = googleMap;

        map.getUiSettings().setMapToolbarEnabled(false);

        if (LocationHelper.hasPermission(this)) {
            enableMyLocationLayer();
        }

        map.setOnInfoWindowClickListener(marker -> {

            Object tag = marker.getTag();

            if (tag instanceof Integer) {

                Intent i = new Intent(
                        this,
                        PropertyDetailActivity.class
                );

                i.putExtra("property_id", (Integer) tag);

                startActivity(i);
            }
        });

        render();
    }

    @SuppressWarnings("MissingPermission")
    private void enableMyLocationLayer() {

        if (map != null && LocationHelper.hasPermission(this)) {
            map.setMyLocationEnabled(true);
        }
    }

    private void ensureLocation() {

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

        LocationHelper.getCurrent(this, loc -> {

            if (loc == null) {

                Toast.makeText(
                        this,
                        "Lokasi tidak ditemukan. Pastikan GPS aktif.",
                        Toast.LENGTH_LONG
                ).show();

                pendingMoveToMe = false;
                chipAll.setChecked(true);

                return;
            }

            myLocation = loc;

            if (pendingMoveToMe) {
                pendingMoveToMe = false;
                moveToMe();
            } else {
                render();
            }
        });
    }

    private void moveToMe() {

        if (map == null || myLocation == null) return;

        map.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                        new LatLng(
                                myLocation.getLatitude(),
                                myLocation.getLongitude()
                        ),
                        14
                )
        );
    }

    // Gambar marker berdasarkan data dari API.
    private void render() {

        if (map == null) return;

        map.clear();
        markers.clear();

        LatLngBounds.Builder bounds = new LatLngBounds.Builder();

        LatLng lastPos = null;

        int count = 0;

        for (ApiProperty p : properties) {

            if (p.latitude == 0 && p.longitude == 0) {
                continue;
            }

            if (radiusKm > 0 && myLocation != null) {

                float[] distance = new float[1];

                Location.distanceBetween(
                        myLocation.getLatitude(),
                        myLocation.getLongitude(),
                        p.latitude,
                        p.longitude,
                        distance
                );

                if (distance[0] > radiusKm * 1000) {
                    continue;
                }
            }

            LatLng position = new LatLng(
                    p.latitude,
                    p.longitude
            );

            Marker marker = map.addMarker(
                    new MarkerOptions()
                            .position(position)
                            .title(p.name)
                            .snippet(
                                    p.type + " • "
                                            + DateUtil.rupiah(p.pricePerNight)
                                            + " / malam"
                            )
                            .icon(
                                    MarkerIconFactory.create(
                                            this,
                                            p.type,
                                            p.pricePerNight
                                    )
                            )
            );

            if (marker != null) {

                marker.setTag(p.id);

                markers.put(p.id, marker);

                bounds.include(position);

                lastPos = position;

                count++;
            }
        }

        if (count == 0) {

            Toast.makeText(
                    this,
                    radiusKm > 0
                            ? "Tidak ada penginapan dalam radius tersebut"
                            : "Belum ada penginapan dengan lokasi",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Fokus ke penginapan yang dipilih dari halaman detail.
        if (focusId != -1 && markers.containsKey(focusId)) {

            Marker focusMarker = markers.get(focusId);

            map.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(
                            focusMarker.getPosition(),
                            16
                    )
            );

            focusMarker.showInfoWindow();

            focusId = -1;

            return;
        }

        if (radiusKm > 0 && myLocation != null) {

            bounds.include(
                    new LatLng(
                            myLocation.getLatitude(),
                            myLocation.getLongitude()
                    )
            );
        }

        if (count == 1 && radiusKm == 0) {

            map.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(
                            lastPos,
                            15
                    )
            );

        } else {

            DisplayMetrics dm = getResources().getDisplayMetrics();

            map.moveCamera(
                    CameraUpdateFactory.newLatLngBounds(
                            bounds.build(),
                            dm.widthPixels,
                            dm.heightPixels,
                            160
                    )
            );
        }
    }
}

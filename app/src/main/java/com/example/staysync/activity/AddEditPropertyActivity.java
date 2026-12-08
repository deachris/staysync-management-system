package com.example.staysync.activity;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.staysync.R;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Property;
import com.example.staysync.utils.SessionManager;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import java.util.Locale;
import android.net.Uri;
import android.widget.ImageView;
import androidx.core.content.FileProvider;
import com.bumptech.glide.Glide;
import com.example.staysync.utils.ImageUtil;
import java.io.File;


public class AddEditPropertyActivity extends AppCompatActivity {

    private final String[] types = {"Kos", "Homestay", "Villa", "Guesthouse", "Hotel"};

    private EditText etName, etAddress, etPrice, etDescription;
    private Spinner spType;
    private Button btnSave, btnDelete, btnRooms, btnLocation;
    private TextView tvTitle, tvCoordinates;

    private AppDatabase db;
    private SessionManager session;
    private int propertyId = -1;
    private Property current;

    // GPS
    private FusedLocationProviderClient fusedClient;
    private ActivityResultLauncher<String[]> permissionLauncher;
    private double latitude = 0;
    private double longitude = 0;

    // Foto
    private ImageView imgPreview;
    private Button btnCamera, btnGallery;
    private String photoPath = "";
    private File pendingPhotoFile;
    private ActivityResultLauncher<Uri> cameraLauncher;
    private ActivityResultLauncher<String> galleryLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_property);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);
        fusedClient = LocationServices.getFusedLocationProviderClient(this);

        tvTitle = findViewById(R.id.tvTitle);
        etName = findViewById(R.id.etName);
        etAddress = findViewById(R.id.etAddress);
        etPrice = findViewById(R.id.etPrice);
        etDescription = findViewById(R.id.etDescription);
        spType = findViewById(R.id.spType);
        btnSave = findViewById(R.id.btnSave);
        btnDelete = findViewById(R.id.btnDelete);
        btnRooms = findViewById(R.id.btnRooms);
        btnLocation = findViewById(R.id.btnLocation);
        tvCoordinates = findViewById(R.id.tvCoordinates);

        imgPreview = findViewById(R.id.imgPreview);
        btnCamera = findViewById(R.id.btnCamera);
        btnGallery = findViewById(R.id.btnGallery);

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(), success -> {
                    if (success && pendingPhotoFile != null) {
                        photoPath = pendingPhotoFile.getAbsolutePath();
                        showPhoto();
                    }
                });

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(), uri -> {
                    if (uri != null) {
                        String path = ImageUtil.copyUriToInternal(this, uri);
                        if (path != null) {
                            photoPath = path;
                            showPhoto();
                        } else {
                            Toast.makeText(this, "Gagal membaca gambar", Toast.LENGTH_SHORT).show();
                        }
                    }
                });

        btnCamera.setOnClickListener(v -> {
            pendingPhotoFile = ImageUtil.createImageFile(this);
            Uri uri = FileProvider.getUriForFile(this,
                    getPackageName() + ".fileprovider", pendingPhotoFile);
            cameraLauncher.launch(uri);
        });
        btnGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));

        spType.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, types));

        // Peminta izin lokasi (hasilnya diterima di sini)
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                    boolean fine = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION));
                    boolean coarse = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                    if (fine || coarse) {
                        getLocation();
                    } else {
                        Toast.makeText(this, "Izin lokasi ditolak", Toast.LENGTH_SHORT).show();
                    }
                });

        propertyId = getIntent().getIntExtra("property_id", -1);
        if (propertyId != -1) {
            current = db.propertyDao().getById(propertyId);
            if (current != null) fillForm();
        }

        btnSave.setOnClickListener(v -> save());
        btnDelete.setOnClickListener(v -> confirmDelete());
        btnLocation.setOnClickListener(v -> checkPermissionAndGetLocation());
        // Pilih lokasi lewat peta / pencarian alamat
        ActivityResultLauncher<Intent> pickMapLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Intent d = result.getData();
                        latitude = d.getDoubleExtra(LocationPickerActivity.EXTRA_LAT, 0);
                        longitude = d.getDoubleExtra(LocationPickerActivity.EXTRA_LNG, 0);
                        String addr = d.getStringExtra(LocationPickerActivity.EXTRA_ADDRESS);
                        if (addr != null && !addr.isEmpty()) etAddress.setText(addr);
                        showCoordinates();
                    }
                });

        findViewById(R.id.btnPickMap).setOnClickListener(v -> {
            Intent i = new Intent(this, LocationPickerActivity.class);
            i.putExtra(LocationPickerActivity.EXTRA_LAT, latitude);
            i.putExtra(LocationPickerActivity.EXTRA_LNG, longitude);
            i.putExtra(LocationPickerActivity.EXTRA_ADDRESS, etAddress.getText().toString());
            pickMapLauncher.launch(i);
        });
    }

    private void fillForm() {
        tvTitle.setText("Edit Properti");
        btnDelete.setVisibility(View.VISIBLE);
        etName.setText(current.name);
        etAddress.setText(current.address);
        etPrice.setText(String.valueOf((long) current.pricePerNight));
        etDescription.setText(current.description);
        for (int i = 0; i < types.length; i++) {
            if (types[i].equals(current.type)) {
                spType.setSelection(i);
                break;
            }
        }

        // Tampilkan koordinat lama kalau sudah pernah diatur
        latitude = current.latitude;
        longitude = current.longitude;
        if (latitude != 0 || longitude != 0) showCoordinates();
        if (current.photoPath != null && !current.photoPath.isEmpty()) {
            photoPath = current.photoPath;
            showPhoto();
        }

        btnRooms.setVisibility(View.VISIBLE);
        View divider = findViewById(R.id.dividerRooms);
        if (divider != null) divider.setVisibility(View.VISIBLE);
        btnRooms.setOnClickListener(v -> {
            Intent i = new Intent(this, RoomListActivity.class);
            i.putExtra("property_id", current.id);
            startActivity(i);
        });
    }

    // ---------- GPS ----------

    private void checkPermissionAndGetLocation() {
        boolean fine = ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (fine || coarse) {
            getLocation();
        } else {
            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    @SuppressWarnings("MissingPermission")
    private void getLocation() {
        btnLocation.setEnabled(false);
        tvCoordinates.setText("Mencari lokasi...");

        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY,
                        new CancellationTokenSource().getToken())
                .addOnSuccessListener(location -> {
                    btnLocation.setEnabled(true);
                    if (location != null) {
                        latitude = location.getLatitude();
                        longitude = location.getLongitude();
                        showCoordinates();
                        Toast.makeText(this, "Lokasi berhasil diambil", Toast.LENGTH_SHORT).show();
                    } else {
                        tvCoordinates.setText("Lokasi belum diatur");
                        Toast.makeText(this,
                                "Lokasi tidak ditemukan. Pastikan GPS aktif.",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    btnLocation.setEnabled(true);
                    tvCoordinates.setText("Lokasi belum diatur");
                    Toast.makeText(this, "Gagal mengambil lokasi", Toast.LENGTH_SHORT).show();
                });
    }

    private void showCoordinates() {
        tvCoordinates.setText(String.format(Locale.US,
                "Lat: %.6f, Lng: %.6f", latitude, longitude));
    }

    private void showPhoto() {
        Glide.with(this).load(new File(photoPath)).into(imgPreview);
    }    // ---------- SIMPAN & HAPUS ----------

    private void save() {
        String name = etName.getText().toString().trim();
        String address = etAddress.getText().toString().trim();
        String priceStr = etPrice.getText().toString().trim();
        String desc = etDescription.getText().toString().trim();

        if (name.isEmpty()) { etName.setError("Nama wajib diisi"); return; }
        if (address.isEmpty()) { etAddress.setError("Alamat wajib diisi"); return; }
        if (priceStr.isEmpty()) { etPrice.setError("Harga wajib diisi"); return; }

        double price;
        try {
            price = Double.parseDouble(priceStr);
        } catch (NumberFormatException e) {
            etPrice.setError("Harga tidak valid");
            return;
        }

        boolean isNew = (current == null);
        Property p = isNew ? new Property() : current;
        p.name = name;
        p.address = address;
        p.type = spType.getSelectedItem().toString();
        p.pricePerNight = price;
        p.description = desc;
        p.latitude = latitude;
        p.longitude = longitude;
        p.photoPath = photoPath;

        if (isNew) {
            p.ownerId = session.getUserId();
            db.propertyDao().insert(p);
        } else {
            db.propertyDao().update(p);
        }

        Toast.makeText(this, "Properti disimpan", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Hapus properti?")
                .setMessage("Semua kamar di properti ini juga akan terhapus.")
                .setPositiveButton("Hapus", (d, w) -> {
                    db.roomUnitDao().deleteByProperty(current.id);
                    db.propertyDao().delete(current);
                    Toast.makeText(this, "Properti dihapus", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Batal", null)
                .show();
    }
}
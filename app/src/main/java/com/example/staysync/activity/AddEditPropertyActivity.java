
package com.example.staysync.activity;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiProperty;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.CreatePropertyResponse;
import com.example.staysync.network.PropertyDetailResponse;
import com.example.staysync.utils.ImageUtil;
import com.example.staysync.utils.SessionManager;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import java.io.File;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AddEditPropertyActivity extends BaseActivity {

    private final String[] types = {
            "Kos",
            "Homestay",
            "Villa",
            "Guesthouse",
            "Hotel"
    };

    private EditText etName;
    private EditText etAddress;
    private EditText etPrice;
    private EditText etDescription;

    private Spinner spType;

    private Button btnSave;
    private Button btnDelete;
    private Button btnRooms;
    private Button btnLocation;
    private Button btnCamera;
    private Button btnGallery;

    private TextView tvTitle;
    private TextView tvCoordinates;

    private ImageView imgPreview;

    private SessionManager session;
    private ApiService apiService;

    // ID properti dari MySQL
    private int propertyId = -1;

    // Data properti dari server
    private ApiProperty current;

    // GPS
    private FusedLocationProviderClient fusedClient;
    private ActivityResultLauncher<String[]> permissionLauncher;

    private double latitude = 0;
    private double longitude = 0;

    // Foto baru yang dipilih dari kamera/galeri.
    // Kosong berarti menggunakan foto lama.
    private String photoPath = "";

    private File pendingPhotoFile;

    private ActivityResultLauncher<Uri> cameraLauncher;
    private ActivityResultLauncher<String> galleryLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_property);

        session = new SessionManager(this);

        apiService = ApiClient.getClient()
                .create(ApiService.class);

        fusedClient =
                LocationServices.getFusedLocationProviderClient(this);

        initializeViews();
        setupSpinner();
        setupCameraAndGallery();
        setupLocationPermission();
        setupMapPicker();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        btnSave.setOnClickListener(v -> save());

        btnLocation.setOnClickListener(
                v -> checkPermissionAndGetLocation()
        );

        // Delete belum dihubungkan ke endpoint server.
        // Disembunyikan agar tidak hanya menghapus data lokal.
        btnDelete.setVisibility(View.GONE);

        // Ambil ID properti dari OwnerHomeActivity
        propertyId = getIntent().getIntExtra("property_id", -1);

        if (propertyId > 0) {
            loadPropertyDetail(propertyId);
        } else {
            tvTitle.setText("Tambah Properti");
            btnRooms.setVisibility(View.GONE);
        }
    }

    // ==========================================
    // INISIALISASI VIEW
    // ==========================================

    private void initializeViews() {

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
        btnCamera = findViewById(R.id.btnCamera);
        btnGallery = findViewById(R.id.btnGallery);

        tvCoordinates = findViewById(R.id.tvCoordinates);

        imgPreview = findViewById(R.id.imgPreview);
    }

    // ==========================================
    // SPINNER
    // ==========================================

    private void setupSpinner() {

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        R.layout.item_spinner,
                        types
                );

        adapter.setDropDownViewResource(
                R.layout.item_spinner_dropdown
        );

        spType.setAdapter(adapter);
    }

    // ==========================================
    // AMBIL DETAIL PROPERTI DARI MYSQL
    // ==========================================

    private void loadPropertyDetail(int id) {

        btnSave.setEnabled(false);
        btnSave.setText("Memuat data...");

        apiService.getPropertyDetail(id)
                .enqueue(new Callback<PropertyDetailResponse>() {

                    @Override
                    public void onResponse(
                            Call<PropertyDetailResponse> call,
                            Response<PropertyDetailResponse> response
                    ) {

                        btnSave.setEnabled(true);
                        btnSave.setText("Simpan Properti");

                        PropertyDetailResponse result = response.body();

                        if (!response.isSuccessful()
                                || result == null
                                || !result.success
                                || result.property == null) {

                            Toast.makeText(
                                    AddEditPropertyActivity.this,
                                    result != null && result.message != null
                                            ? result.message
                                            : "Gagal mengambil detail properti. HTTP "
                                              + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();

                            finish();
                            return;
                        }

                        current = result.property;

                        // Pastikan ID yang digunakan adalah ID server.
                        if (current.id != id) {
                            Toast.makeText(
                                    AddEditPropertyActivity.this,
                                    "ID properti dari server tidak sesuai.",
                                    Toast.LENGTH_LONG
                            ).show();

                            finish();
                            return;
                        }

                        fillForm();
                    }

                    @Override
                    public void onFailure(
                            Call<PropertyDetailResponse> call,
                            Throwable t
                    ) {

                        btnSave.setEnabled(true);
                        btnSave.setText("Simpan Properti");

                        Toast.makeText(
                                AddEditPropertyActivity.this,
                                "Koneksi gagal mengambil properti: "
                                        + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();

                        finish();
                    }
                });
    }

    // ==========================================
    // ISI FORM DARI DATA SERVER
    // ==========================================

    private void fillForm() {

        if (current == null) return;

        tvTitle.setText("Edit Properti");

        etName.setText(current.name);
        etAddress.setText(current.address);

        etPrice.setText(
                String.valueOf(current.pricePerNight)
        );

        etDescription.setText(
                current.description != null
                        ? current.description
                        : ""
        );

        for (int i = 0; i < types.length; i++) {

            if (types[i].equalsIgnoreCase(current.type)) {
                spType.setSelection(i);
                break;
            }
        }

        latitude = current.latitude;
        longitude = current.longitude;

        if (latitude != 0 || longitude != 0) {
            showCoordinates();
        } else {
            tvCoordinates.setText("Lokasi belum diatur");
        }

        // Tampilkan foto dari URL server.
        if (current.photoUrl != null
                && !current.photoUrl.isEmpty()) {

            Glide.with(this)
                    .load(current.photoUrl)
                    .placeholder(R.drawable.ic_logo)
                    .error(R.drawable.ic_logo)
                    .into(imgPreview);

        } else {
            imgPreview.setImageResource(R.drawable.ic_logo);
        }

        // Tampilkan tombol pengelolaan kamar.
        btnRooms.setVisibility(View.VISIBLE);

        View divider = findViewById(R.id.dividerRooms);

        if (divider != null) {
            divider.setVisibility(View.VISIBLE);
        }

        btnRooms.setOnClickListener(v -> {

            Intent intent = new Intent(
                    AddEditPropertyActivity.this,
                    RoomListActivity.class
            );

            intent.putExtra("property_id", propertyId);
            intent.putExtra("property_name", current.name);

            startActivity(intent);
        });
    }

    // ==========================================
    // KAMERA DAN GALERI
    // ==========================================

    private void setupCameraAndGallery() {

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {

                    if (success && pendingPhotoFile != null) {

                        photoPath = pendingPhotoFile.getAbsolutePath();

                        showSelectedPhoto();
                    }
                }
        );

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {

                    if (uri != null) {

                        String path =
                                ImageUtil.copyUriToInternal(this, uri);

                        if (path != null) {

                            photoPath = path;

                            showSelectedPhoto();

                        } else {

                            Toast.makeText(
                                    this,
                                    "Gagal membaca gambar",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
                }
        );

        btnCamera.setOnClickListener(v -> {

            pendingPhotoFile = ImageUtil.createImageFile(this);

            if (pendingPhotoFile == null) {
                Toast.makeText(
                        this,
                        "Gagal membuat file foto",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            Uri uri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    pendingPhotoFile
            );

            cameraLauncher.launch(uri);
        });

        btnGallery.setOnClickListener(
                v -> galleryLauncher.launch("image/*")
        );
    }

    private void showSelectedPhoto() {

        if (photoPath == null || photoPath.isEmpty()) return;

        File file = new File(photoPath);

        Glide.with(this)
                .load(file)
                .placeholder(R.drawable.ic_logo)
                .error(R.drawable.ic_logo)
                .into(imgPreview);
    }

    // ==========================================
    // IZIN LOKASI
    // ==========================================

    private void setupLocationPermission() {

        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {

                    boolean fine = Boolean.TRUE.equals(
                            result.get(Manifest.permission.ACCESS_FINE_LOCATION)
                    );

                    boolean coarse = Boolean.TRUE.equals(
                            result.get(Manifest.permission.ACCESS_COARSE_LOCATION)
                    );

                    if (fine || coarse) {
                        getLocation();
                    } else {
                        Toast.makeText(
                                this,
                                "Izin lokasi ditolak",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );
    }

    private void checkPermissionAndGetLocation() {

        boolean fine = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        boolean coarse = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        if (fine || coarse) {
            getLocation();
        } else {
            permissionLauncher.launch(
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    }
            );
        }
    }

    @SuppressWarnings("MissingPermission")
    private void getLocation() {

        btnLocation.setEnabled(false);
        tvCoordinates.setText("Mencari lokasi...");

        fusedClient.getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        new CancellationTokenSource().getToken()
                )
                .addOnSuccessListener(location -> {

                    btnLocation.setEnabled(true);

                    if (location != null) {

                        latitude = location.getLatitude();
                        longitude = location.getLongitude();

                        showCoordinates();

                        Toast.makeText(
                                this,
                                "Lokasi berhasil diambil",
                                Toast.LENGTH_SHORT
                        ).show();

                    } else {

                        tvCoordinates.setText("Lokasi belum diatur");

                        Toast.makeText(
                                this,
                                "Lokasi tidak ditemukan. Pastikan GPS aktif.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                })
                .addOnFailureListener(e -> {

                    btnLocation.setEnabled(true);

                    tvCoordinates.setText("Lokasi belum diatur");

                    Toast.makeText(
                            this,
                            "Gagal mengambil lokasi",
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }

    private void showCoordinates() {

        tvCoordinates.setText(
                String.format(
                        Locale.US,
                        "Lat: %.6f, Lng: %.6f",
                        latitude,
                        longitude
                )
        );
    }

    // ==========================================
    // PILIH LOKASI MELALUI PETA
    // ==========================================

    private void setupMapPicker() {

        ActivityResultLauncher<Intent> pickMapLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {

                            if (result.getResultCode() == RESULT_OK
                                    && result.getData() != null) {

                                Intent data = result.getData();

                                latitude = data.getDoubleExtra(
                                        LocationPickerActivity.EXTRA_LAT,
                                        0
                                );

                                longitude = data.getDoubleExtra(
                                        LocationPickerActivity.EXTRA_LNG,
                                        0
                                );

                                String address = data.getStringExtra(
                                        LocationPickerActivity.EXTRA_ADDRESS
                                );

                                if (address != null && !address.isEmpty()) {
                                    etAddress.setText(address);
                                }

                                showCoordinates();
                            }
                        }
                );

        findViewById(R.id.btnPickMap).setOnClickListener(v -> {

            Intent intent = new Intent(
                    this,
                    LocationPickerActivity.class
            );

            intent.putExtra(
                    LocationPickerActivity.EXTRA_LAT,
                    latitude
            );

            intent.putExtra(
                    LocationPickerActivity.EXTRA_LNG,
                    longitude
            );

            intent.putExtra(
                    LocationPickerActivity.EXTRA_ADDRESS,
                    etAddress.getText().toString()
            );

            pickMapLauncher.launch(intent);
        });
    }

    // ==========================================
    // REQUEST BODY
    // ==========================================

    private RequestBody createTextBody(String value) {

        return RequestBody.create(
                MediaType.parse("text/plain"),
                value
        );
    }

    // ==========================================
    // BAGIAN FOTO UNTUK UPLOAD
    // ==========================================

    private MultipartBody.Part createPhotoPart() {

        if (photoPath == null || photoPath.isEmpty()) {
            return null;
        }

        File photoFile = new File(photoPath);

        if (!photoFile.exists() || !photoFile.isFile()) {
            return null;
        }

        RequestBody photoBody = RequestBody.create(
                MediaType.parse("image/*"),
                photoFile
        );

        return MultipartBody.Part.createFormData(
                "photo",
                photoFile.getName(),
                photoBody
        );
    }

    // ==========================================
    // VALIDASI DAN SIMPAN
    // ==========================================

    private void save() {

        String name = etName.getText().toString().trim();
        String address = etAddress.getText().toString().trim();
        String priceStr = etPrice.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        String type = spType.getSelectedItem().toString();

        if (name.isEmpty()) {
            etName.setError("Nama wajib diisi");
            return;
        }

        if (address.isEmpty()) {
            etAddress.setError("Alamat wajib diisi");
            return;
        }

        if (priceStr.isEmpty()) {
            etPrice.setError("Harga wajib diisi");
            return;
        }

        double price;

        try {
            price = Double.parseDouble(priceStr);
        } catch (NumberFormatException e) {
            etPrice.setError("Harga tidak valid");
            return;
        }

        if (price <= 0) {
            etPrice.setError("Harga harus lebih dari 0");
            return;
        }

        if (propertyId > 0) {

            if (current == null) {
                Toast.makeText(
                        this,
                        "Data properti belum berhasil dimuat",
                        Toast.LENGTH_LONG
                ).show();
                return;
            }

            updatePropertyToServer(
                    name,
                    address,
                    type,
                    price,
                    description
            );

        } else {

            uploadPropertyToServer(
                    name,
                    address,
                    type,
                    price,
                    description
            );
        }
    }

    // ==========================================
    // TAMBAH PROPERTI
    // ==========================================

    private void uploadPropertyToServer(
            String name,
            String address,
            String type,
            double price,
            String description
    ) {

        String token = session.getToken();

        if (token == null || token.isEmpty()) {
            showMessage("Sesi login tidak ditemukan.");
            return;
        }

        MultipartBody.Part photoPart = createPhotoPart();

        if (!photoPath.isEmpty() && photoPart == null) {
            showMessage("File foto tidak ditemukan.");
            return;
        }

        setSaving(true, "Mengirim...");

        Call<CreatePropertyResponse> call =
                apiService.createProperty(
                        "Bearer " + token,
                        createTextBody(name),
                        createTextBody(address),
                        createTextBody(type),
                        createTextBody(String.valueOf(price)),
                        createTextBody(description),
                        createTextBody(String.valueOf(latitude)),
                        createTextBody(String.valueOf(longitude)),
                        photoPart
                );

        call.enqueue(new Callback<CreatePropertyResponse>() {

            @Override
            public void onResponse(
                    Call<CreatePropertyResponse> call,
                    Response<CreatePropertyResponse> response
            ) {

                setSaving(false, "Simpan Properti");

                CreatePropertyResponse result = response.body();

                if (response.isSuccessful()
                        && result != null
                        && result.success) {

                    showMessage("Properti berhasil ditambahkan!");

                    finish();

                } else {
                    showServerError(response, result);
                }
            }

            @Override
            public void onFailure(
                    Call<CreatePropertyResponse> call,
                    Throwable t
            ) {

                setSaving(false, "Simpan Properti");

                showMessage("Koneksi gagal: " + t.getMessage());
            }
        });
    }

    // ==========================================
    // UPDATE PROPERTI
    // ==========================================

    private void updatePropertyToServer(
            String name,
            String address,
            String type,
            double price,
            String description
    ) {

        String token = session.getToken();

        if (token == null || token.isEmpty()) {
            showMessage("Sesi login tidak ditemukan.");
            return;
        }

        if (propertyId <= 0) {
            showMessage("ID properti tidak valid.");
            return;
        }

        MultipartBody.Part photoPart = createPhotoPart();

        if (!photoPath.isEmpty() && photoPart == null) {
            showMessage("File foto baru tidak ditemukan.");
            return;
        }

        setSaving(true, "Memperbarui...");

        Call<CreatePropertyResponse> call =
                apiService.updateProperty(
                        "Bearer " + token,
                        createTextBody(String.valueOf(propertyId)),
                        createTextBody(name),
                        createTextBody(address),
                        createTextBody(type),
                        createTextBody(String.valueOf(price)),
                        createTextBody(description),
                        createTextBody(String.valueOf(latitude)),
                        createTextBody(String.valueOf(longitude)),
                        photoPart
                );

        call.enqueue(new Callback<CreatePropertyResponse>() {

            @Override
            public void onResponse(
                    Call<CreatePropertyResponse> call,
                    Response<CreatePropertyResponse> response
            ) {

                setSaving(false, "Simpan Properti");

                CreatePropertyResponse result = response.body();

                if (response.isSuccessful()
                        && result != null
                        && result.success) {

                    showMessage("Properti berhasil diperbarui!");

                    finish();

                } else {
                    showServerError(response, result);
                }
            }

            @Override
            public void onFailure(
                    Call<CreatePropertyResponse> call,
                    Throwable t
            ) {

                setSaving(false, "Simpan Properti");

                showMessage("Koneksi gagal: " + t.getMessage());
            }
        });
    }

    // ==========================================
    // STATUS TOMBOL SIMPAN
    // ==========================================

    private void setSaving(boolean saving, String text) {

        btnSave.setEnabled(!saving);
        btnSave.setText(text);
    }

    // ==========================================
    // ERROR SERVER
    // ==========================================

    private void showServerError(
            Response<CreatePropertyResponse> response,
            CreatePropertyResponse result
    ) {

        String message;

        if (result != null && result.message != null) {
            message = result.message;
        } else {
            message = "Gagal menyimpan properti. HTTP "
                    + response.code();
        }

        showMessage(message);
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}

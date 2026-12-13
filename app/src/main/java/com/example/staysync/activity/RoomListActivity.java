package com.example.staysync.activity;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.staysync.R;
import com.example.staysync.adapter.RoomAdapter;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.ApiMessageResponse;
import com.example.staysync.network.RoomResponse;
import com.example.staysync.utils.DialogUtil;
import com.example.staysync.utils.SessionManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RoomListActivity extends BaseActivity {

    private final String[] statuses = {
            "KOSONG", "TERISI", "PERBAIKAN"
    };

    private AppDatabase db;
    private RoomAdapter adapter;
    private SessionManager session;

    private TextView tvEmpty;
    private RecyclerView rv;

    private int propertyId;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_room_list);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        apiService = ApiClient.getClient()
                .create(ApiService.class);

        propertyId = getIntent().getIntExtra(
                "property_id", -1
        );

        if (propertyId == -1) {
            Toast.makeText(this,
                    "ID properti tidak valid",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        TextView tvPropertyName = findViewById(R.id.tvPropertyName);

        String propertyName = getIntent().getStringExtra("property_name");

        if (propertyName != null) {
            tvPropertyName.setText(propertyName);
        }

        tvEmpty = findViewById(R.id.tvEmptyRoom);
        rv = findViewById(R.id.rvRooms);

        FloatingActionButton fab =
                findViewById(R.id.fabAddRoom);

        adapter = new RoomAdapter(
                room -> showRoomDialog(room)
        );

        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        fab.setOnClickListener(v -> showRoomDialog(null));

        loadRooms();
    }

    // =====================================
    // MENGAMBIL KAMAR DARI MYSQL
    // =====================================

    private void loadRooms() {

        apiService.getRooms(propertyId)
                .enqueue(new Callback<RoomResponse>() {

                    @Override
                    public void onResponse(
                            Call<RoomResponse> call,
                            Response<RoomResponse> response
                    ) {

                        if (!response.isSuccessful() ||
                                response.body() == null ||
                                !response.body().success) {

                            Toast.makeText(
                                    RoomListActivity.this,
                                    "Gagal mengambil kamar dari server",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        List<RoomUnit> list = response.body().rooms;

                        if (list == null) {
                            list = new java.util.ArrayList<>();
                        }

                        adapter.setItems(list);

                        boolean empty = list.isEmpty();

                        tvEmpty.setVisibility(
                                empty ? View.VISIBLE : View.GONE
                        );

                        rv.setVisibility(
                                empty ? View.GONE : View.VISIBLE
                        );
                    }

                    @Override
                    public void onFailure(
                            Call<RoomResponse> call,
                            Throwable t
                    ) {

                        Toast.makeText(
                                RoomListActivity.this,
                                "Koneksi gagal: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // =====================================
    // FORM TAMBAH / EDIT KAMAR
    // =====================================

    private void showRoomDialog(RoomUnit room) {

        View view = getLayoutInflater()
                .inflate(R.layout.dialog_room, null);

        TextView tvDialogTitle =
                view.findViewById(R.id.tvDialogTitle);

        EditText etName =
                view.findViewById(R.id.etRoomName);

        EditText etPrice =
                view.findViewById(R.id.etRoomPrice);

        EditText etCapacity =
                view.findViewById(R.id.etRoomCapacity);

        Spinner spStatus =
                view.findViewById(R.id.spRoomStatus);

        View btnMedia =
                view.findViewById(R.id.btnRoomMedia);

        View btnSave =
                view.findViewById(R.id.btnDialogSave);

        View btnCancel =
                view.findViewById(R.id.btnDialogCancel);

        TextView btnDelete =
                view.findViewById(R.id.btnDialogDelete);

        tvDialogTitle.setText(
                room == null ? "Tambah Kamar" : "Edit Kamar"
        );

        ArrayAdapter<String> statusAdapter =
                new ArrayAdapter<>(
                        this,
                        R.layout.item_spinner,
                        statuses
                );

        statusAdapter.setDropDownViewResource(
                R.layout.item_spinner_dropdown
        );

        spStatus.setAdapter(statusAdapter);

        if (room != null) {

            etName.setText(room.name);

            etPrice.setText(
                    String.valueOf((long) room.price)
            );

            etCapacity.setText(
                    String.valueOf(room.capacity)
            );

            for (int i = 0; i < statuses.length; i++) {
                if (statuses[i].equals(room.status)) {
                    spStatus.setSelection(i);
                    break;
                }
            }

            btnMedia.setVisibility(View.VISIBLE);

            btnMedia.setOnClickListener(v -> {

                Log.e("ROOM_DEBUG",
                        "Owner memilih kamar: " + room.name);

                Log.e("ROOM_DEBUG",
                        "ID kamar yang dikirim: " + room.id);

                Intent i = new Intent(
                        this,
                        RoomMediaActivity.class
                );

                i.putExtra("room_id", room.id);
                i.putExtra("room_name", room.name);

                startActivity(i);
                //Intent i = new Intent(
                  //      this,
                    //    RoomMediaActivity.class
                //);

                //i.putExtra("room_id", room.id);
                //i.putExtra("room_name", room.name);

                //startActivity(i);
            });

            btnDelete.setVisibility(View.VISIBLE);

        } else {

            btnDelete.setVisibility(View.GONE);
        }

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setView(view)
                        .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT)
            );
        }

        dialog.show();

        if (dialog.getWindow() != null) {
            int width = (int) (
                    getResources().getDisplayMetrics().widthPixels
                            * 0.92
            );

            dialog.getWindow().setLayout(
                    width,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        // =====================================
        // HAPUS KAMAR
        // =====================================

        btnDelete.setOnClickListener(v -> {

            DialogUtil.showConfirm(
                    this,
                    "Hapus Kamar",
                    "Yakin ingin menghapus kamar ini?",
                    "Hapus",
                    () -> deleteRoom(room, dialog)
            );
        });

        // =====================================
        // SIMPAN KAMAR
        // =====================================

        btnSave.setOnClickListener(v -> {

            String name = etName.getText()
                    .toString().trim();

            String priceStr = etPrice.getText()
                    .toString().trim();

            String capacityStr = etCapacity.getText()
                    .toString().trim();

            if (name.isEmpty()) {
                etName.setError("Nama wajib diisi");
                return;
            }

            if (priceStr.isEmpty()) {
                etPrice.setError("Harga wajib diisi");
                return;
            }

            if (capacityStr.isEmpty()) {
                etCapacity.setError("Kapasitas wajib diisi");
                return;
            }

            double price;
            int capacity;

            try {
                price = Double.parseDouble(priceStr);
                capacity = Integer.parseInt(capacityStr);

                if (price < 0 || capacity <= 0) {
                    Toast.makeText(
                            this,
                            "Harga atau kapasitas tidak valid",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }

            } catch (NumberFormatException e) {

                Toast.makeText(
                        this,
                        "Angka tidak valid",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            String status =
                    spStatus.getSelectedItem().toString();

            if (room == null) {
                createRoom(
                        name,
                        price,
                        capacity,
                        status,
                        dialog
                );
            } else {
                updateRoom(
                        room.id,
                        name,
                        price,
                        capacity,
                        status,
                        dialog
                );
            }
        });
    }

    // =====================================
    // REQUEST BODY
    // =====================================

    private RequestBody body(String value) {
        return RequestBody.create(
                MediaType.parse("text/plain"),
                value
        );
    }

    private String getToken() {
        return "Bearer " + session.getToken();
    }

    // =====================================
    // TAMBAH KAMAR KE MYSQL
    // =====================================

    private void createRoom(
            String name,
            double price,
            int capacity,
            String status,
            AlertDialog dialog
    ) {

        apiService.createRoom(
                getToken(),
                body(String.valueOf(propertyId)),
                body(name),
                body(String.valueOf(price)),
                body(String.valueOf(capacity)),
                body(status)
        ).enqueue(new Callback<ApiMessageResponse>() {

            @Override
            public void onResponse(
                    Call<ApiMessageResponse> call,
                    Response<ApiMessageResponse> response
            ) {

                ApiMessageResponse result = response.body();

                if (response.isSuccessful()
                        && result != null
                        && result.success) {

                    Toast.makeText(
                            RoomListActivity.this,
                            "Kamar berhasil ditambahkan ke MySQL",
                            Toast.LENGTH_SHORT
                    ).show();

                    dialog.dismiss();
                    loadRooms();

                } else {

                    Toast.makeText(
                            RoomListActivity.this,
                            result != null
                                    ? result.message
                                    : "Gagal menambahkan kamar",
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<ApiMessageResponse> call,
                    Throwable t
            ) {

                Toast.makeText(
                        RoomListActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // =====================================
    // EDIT KAMAR DI MYSQL
    // =====================================

    private void updateRoom(
            int roomId,
            String name,
            double price,
            int capacity,
            String status,
            AlertDialog dialog
    ) {

        apiService.updateRoom(
                getToken(),
                body(String.valueOf(roomId)),
                body(String.valueOf(propertyId)),
                body(name),
                body(String.valueOf(price)),
                body(String.valueOf(capacity)),
                body(status)
        ).enqueue(new Callback<ApiMessageResponse>() {

            @Override
            public void onResponse(
                    Call<ApiMessageResponse> call,
                    Response<ApiMessageResponse> response
            ) {

                ApiMessageResponse result = response.body();

                if (response.isSuccessful()
                        && result != null
                        && result.success) {

                    Toast.makeText(
                            RoomListActivity.this,
                            "Kamar berhasil diperbarui",
                            Toast.LENGTH_SHORT
                    ).show();

                    dialog.dismiss();
                    loadRooms();

                } else {

                    Toast.makeText(
                            RoomListActivity.this,
                            result != null
                                    ? result.message
                                    : "Gagal memperbarui kamar",
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<ApiMessageResponse> call,
                    Throwable t
            ) {

                Toast.makeText(
                        RoomListActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    // =====================================
    // HAPUS KAMAR DARI MYSQL
    // =====================================

    private void deleteRoom(
            RoomUnit room,
            AlertDialog dialog
    ) {

        apiService.deleteRoom(
                getToken(),
                body(String.valueOf(room.id)),
                body(String.valueOf(propertyId))
        ).enqueue(new Callback<ApiMessageResponse>() {

            @Override
            public void onResponse(
                    Call<ApiMessageResponse> call,
                    Response<ApiMessageResponse> response
            ) {

                ApiMessageResponse result = response.body();

                if (response.isSuccessful()
                        && result != null
                        && result.success) {

                    Toast.makeText(
                            RoomListActivity.this,
                            "Kamar berhasil dihapus",
                            Toast.LENGTH_SHORT
                    ).show();

                    dialog.dismiss();
                    loadRooms();

                } else {

                    Toast.makeText(
                            RoomListActivity.this,
                            result != null
                                    ? result.message
                                    : "Gagal menghapus kamar",
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<ApiMessageResponse> call,
                    Throwable t
            ) {

                Toast.makeText(
                        RoomListActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (apiService != null && propertyId > 0) {
            loadRooms();
        }
    }
}

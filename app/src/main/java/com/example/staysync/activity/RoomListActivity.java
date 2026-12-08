package com.example.staysync.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.staysync.R;
import com.example.staysync.adapter.RoomAdapter;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class RoomListActivity extends AppCompatActivity {

    private final String[] statuses = {"KOSONG", "TERISI", "PERBAIKAN"};

    private AppDatabase db;
    private RoomAdapter adapter;
    private TextView tvEmpty;
    private RecyclerView rv;
    private int propertyId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_room_list);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        propertyId = getIntent().getIntExtra("property_id", -1);
        if (propertyId == -1) {
            finish();
            return;
        }

        TextView tvPropertyName = findViewById(R.id.tvPropertyName);
        Property p = db.propertyDao().getById(propertyId);
        if (p != null) tvPropertyName.setText(p.name);

        tvEmpty = findViewById(R.id.tvEmptyRoom);
        rv = findViewById(R.id.rvRooms);
        FloatingActionButton fab = findViewById(R.id.fabAddRoom);

        adapter = new RoomAdapter(room -> showRoomDialog(room));
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        fab.setOnClickListener(v -> showRoomDialog(null));
        loadRooms();
    }

    private void loadRooms() {
        List<RoomUnit> list = db.roomUnitDao().getByProperty(propertyId);
        adapter.setItems(list);
        boolean empty = list.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rv.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void showRoomDialog(RoomUnit room) {
        View view = getLayoutInflater().inflate(R.layout.dialog_room, null);
        EditText etName = view.findViewById(R.id.etRoomName);
        EditText etPrice = view.findViewById(R.id.etRoomPrice);
        EditText etCapacity = view.findViewById(R.id.etRoomCapacity);
        Spinner spStatus = view.findViewById(R.id.spRoomStatus);
        View btnMedia = view.findViewById(R.id.btnRoomMedia);

        spStatus.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, statuses));

        if (room != null) {
            etName.setText(room.name);
            etPrice.setText(String.valueOf((long) room.price));
            etCapacity.setText(String.valueOf(room.capacity));
            for (int i = 0; i < statuses.length; i++) {
                if (statuses[i].equals(room.status)) {
                    spStatus.setSelection(i);
                    break;
                }
            }
            btnMedia.setVisibility(View.VISIBLE);
            btnMedia.setOnClickListener(v -> {
                android.content.Intent i = new android.content.Intent(this, RoomMediaActivity.class);
                i.putExtra("room_id", room.id);
                i.putExtra("room_name", room.name);
                startActivity(i);
            });
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(room == null ? "Tambah Kamar" : "Edit Kamar")
                .setView(view)
                .setPositiveButton("Simpan", null)
                .setNegativeButton("Batal", null);

        if (room != null) {
            builder.setNeutralButton("Hapus", (d, w) -> {
                db.roomMediaDao().deleteByRoom(room.id);
                db.roomUnitDao().delete(room);
                Toast.makeText(this, "Kamar dihapus", Toast.LENGTH_SHORT).show();
                loadRooms();
            });
        }

        AlertDialog dialog = builder.create();
        dialog.show();

        // Listener dipasang manual supaya dialog tidak tertutup saat input salah
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String priceStr = etPrice.getText().toString().trim();
            String capStr = etCapacity.getText().toString().trim();

            if (name.isEmpty()) { etName.setError("Nama wajib diisi"); return; }
            if (priceStr.isEmpty()) { etPrice.setError("Harga wajib diisi"); return; }
            if (capStr.isEmpty()) { etCapacity.setError("Kapasitas wajib diisi"); return; }

            double price;
            int capacity;
            try {
                price = Double.parseDouble(priceStr);
                capacity = Integer.parseInt(capStr);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Angka tidak valid", Toast.LENGTH_SHORT).show();
                return;
            }

            RoomUnit r = (room == null) ? new RoomUnit() : room;
            r.propertyId = propertyId;
            r.name = name;
            r.price = price;
            r.capacity = capacity;
            r.status = spStatus.getSelectedItem().toString();

            if (room == null) db.roomUnitDao().insert(r);
            else db.roomUnitDao().update(r);

            dialog.dismiss();
            loadRooms();
        });
    }
}
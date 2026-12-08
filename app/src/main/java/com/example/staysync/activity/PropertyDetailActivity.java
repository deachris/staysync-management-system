package com.example.staysync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.staysync.R;
import com.example.staysync.adapter.GuestRoomAdapter;
import com.example.staysync.database.AppDatabase;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.model.Wishlist;
import com.example.staysync.utils.DateUtil;
import com.example.staysync.utils.LocationHelper;
import com.example.staysync.utils.SessionManager;

import java.io.File;
import java.util.List;

public class PropertyDetailActivity extends AppCompatActivity {

    private AppDatabase db;
    private SessionManager session;
    private Property property;
    private ImageView btnFavorite;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_property_detail);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        int propertyId = getIntent().getIntExtra("property_id", -1);
        property = db.propertyDao().getById(propertyId);
        if (property == null) {
            finish();
            return;
        }

        ((TextView) findViewById(R.id.tvName)).setText(property.name);
        ((TextView) findViewById(R.id.tvAddress)).setText(property.address);
        ((TextView) findViewById(R.id.tvType)).setText(property.type);
        ((TextView) findViewById(R.id.tvPrice)).setText(
                "Mulai " + DateUtil.rupiah(property.pricePerNight) + " / malam");
        ((TextView) findViewById(R.id.tvDescription)).setText(
                (property.description == null || property.description.isEmpty())
                        ? "Belum ada deskripsi." : property.description);

        ImageView img = findViewById(R.id.imgProperty);
        if (property.photoPath != null && !property.photoPath.isEmpty()) {
            Glide.with(this).load(new File(property.photoPath)).into(img);
        }

        btnFavorite = findViewById(R.id.btnFavorite);
        updateFavoriteIcon();
        btnFavorite.setOnClickListener(v -> {
            int uid = session.getUserId();
            if (db.wishlistDao().count(uid, property.id) > 0) {
                db.wishlistDao().remove(uid, property.id);
            } else {
                Wishlist w = new Wishlist();
                w.guestId = uid;
                w.propertyId = property.id;
                db.wishlistDao().insert(w);
            }
            updateFavoriteIcon();
        });

        findViewById(R.id.btnRoute).setOnClickListener(v ->
                LocationHelper.openRoute(this, property));

        findViewById(R.id.btnViewMap).setOnClickListener(v -> {
            Intent i = new Intent(this, GuestMapActivity.class);
            i.putExtra("focus_property_id", property.id);
            startActivity(i);
        });

        RecyclerView rv = findViewById(R.id.rvRooms);
        GuestRoomAdapter adapter = new GuestRoomAdapter(this, room -> {
            Intent i = new Intent(this, BookingActivity.class);
            i.putExtra("property_id", property.id);
            i.putExtra("room_id", room.id);
            startActivity(i);
        });
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        List<RoomUnit> rooms = db.roomUnitDao().getByProperty(property.id);
        adapter.setItems(rooms);
        findViewById(R.id.tvEmptyRoom).setVisibility(rooms.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void updateFavoriteIcon() {
        boolean fav = db.wishlistDao().count(session.getUserId(), property.id) > 0;
        btnFavorite.setImageResource(fav ? R.drawable.ic_heart_filled : R.drawable.ic_heart);
    }
}
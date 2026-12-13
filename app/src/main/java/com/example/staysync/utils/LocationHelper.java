package com.example.staysync.utils;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.example.staysync.model.Property;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import java.util.Locale;

public class LocationHelper {

    public interface Callback {
        void onResult(Location location); // null jika gagal
    }

    // Memeriksa izin lokasi
    public static boolean hasPermission(Context c) {
        return ContextCompat.checkSelfPermission(
                c,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

                || ContextCompat.checkSelfPermission(
                c,
                Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;
    }

    // Mengambil lokasi perangkat saat ini
    @SuppressWarnings("MissingPermission")
    public static void getCurrent(Context c, Callback cb) {

        LocationServices.getFusedLocationProviderClient(c)
                .getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        new CancellationTokenSource().getToken()
                )
                .addOnSuccessListener(cb::onResult)
                .addOnFailureListener(e -> cb.onResult(null));
    }

    // Mengubah jarak meter menjadi meter atau kilometer
    public static String formatDistance(float meters) {

        if (meters < 1000) {
            return ((int) meters) + " m";
        }

        return String.format(
                Locale.US,
                "%.1f km",
                meters / 1000f
        );
    }

    // Membuka rute menggunakan objek Property dari Room
    public static void openRoute(Context ctx, Property p) {

        if (p == null) {
            Toast.makeText(
                    ctx,
                    "Data properti tidak ditemukan",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        openRoute(ctx, p.latitude, p.longitude);
    }

    // Membuka rute menggunakan koordinat dari API / MySQL
    public static void openRoute(
            Context ctx,
            double latitude,
            double longitude
    ) {

        if (latitude == 0 && longitude == 0) {
            Toast.makeText(
                    ctx,
                    "Lokasi penginapan belum diatur pemilik",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String coords = String.format(
                Locale.US,
                "%f,%f",
                latitude,
                longitude
        );

        // Mencoba membuka Google Maps dalam mode navigasi
        Intent nav = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse("google.navigation:q=" + coords)
        );

        nav.setPackage("com.google.android.apps.maps");

        try {

            ctx.startActivity(nav);

        } catch (ActivityNotFoundException e) {

            // Jika Google Maps tidak tersedia, buka browser
            Intent web = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(
                            "https://www.google.com/maps/dir/?api=1&destination="
                                    + coords
                    )
            );

            try {

                ctx.startActivity(web);

            } catch (ActivityNotFoundException e2) {

                Toast.makeText(
                        ctx,
                        "Tidak ada aplikasi peta",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }
}

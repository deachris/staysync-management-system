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

    public static boolean hasPermission(Context c) {
        return ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressWarnings("MissingPermission")
    public static void getCurrent(Context c, Callback cb) {
        LocationServices.getFusedLocationProviderClient(c)
                .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY,
                        new CancellationTokenSource().getToken())
                .addOnSuccessListener(cb::onResult)
                .addOnFailureListener(e -> cb.onResult(null));
    }

    public static String formatDistance(float meters) {
        if (meters < 1000) return ((int) meters) + " m";
        return String.format(Locale.US, "%.1f km", meters / 1000f);
    }

    /** Implicit Intent ke Google Maps (mode navigasi), fallback ke browser. */
    public static void openRoute(Context ctx, Property p) {
        if (p.latitude == 0 && p.longitude == 0) {
            Toast.makeText(ctx, "Lokasi penginapan belum diatur pemilik", Toast.LENGTH_SHORT).show();
            return;
        }
        String coords = String.format(Locale.US, "%f,%f", p.latitude, p.longitude);
        Intent nav = new Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + coords));
        nav.setPackage("com.google.android.apps.maps");
        try {
            ctx.startActivity(nav);
        } catch (ActivityNotFoundException e) {
            Intent web = new Intent(Intent.ACTION_VIEW, Uri.parse(
                    "https://www.google.com/maps/dir/?api=1&destination=" + coords));
            try {
                ctx.startActivity(web);
            } catch (ActivityNotFoundException e2) {
                Toast.makeText(ctx, "Tidak ada aplikasi peta", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
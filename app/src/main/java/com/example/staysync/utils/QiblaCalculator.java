package com.example.staysync.utils;

import android.hardware.GeomagneticField;

/**
 * Perhitungan arah kiblat dan matematika kompas.
 * Rumus: tan(Q) = sin(Δλ) / (cos(φ_user) * tan(φ_kaaba) - sin(φ_user) * cos(Δλ))
 */
public class QiblaCalculator {

    public static final double KAABA_LATITUDE = 21.422487;
    public static final double KAABA_LONGITUDE = 39.826206;

    /** Arah kiblat (azimuth) dari titik pengguna relatif ke Utara sejati, 0..360 derajat. */
    public static double calculateQiblaBearing(double userLat, double userLng) {
        double phiUser = Math.toRadians(userLat);
        double phiKaaba = Math.toRadians(KAABA_LATITUDE);
        double deltaLambda = Math.toRadians(KAABA_LONGITUDE - userLng);

        double y = Math.sin(deltaLambda);
        double x = Math.cos(phiUser) * Math.tan(phiKaaba) - Math.sin(phiUser) * Math.cos(deltaLambda);

        double qiblaDeg = Math.toDegrees(Math.atan2(y, x));
        return (qiblaDeg + 360.0) % 360.0;
    }

    /** Deklinasi magnetik lokasi pengguna (selisih Utara magnetik vs Utara sejati). */
    public static float declination(double lat, double lng) {
        GeomagneticField field = new GeomagneticField(
                (float) lat, (float) lng, 0f, System.currentTimeMillis());
        return field.getDeclination();
    }

    /** Label arah mata angin Indonesia untuk sudut 0..360. */
    public static String cardinalDirection(double degree) {
        double n = ((degree % 360) + 360) % 360;
        if (n >= 337.5 || n < 22.5) return "Utara";
        if (n < 67.5) return "Timur Laut";
        if (n < 112.5) return "Timur";
        if (n < 157.5) return "Tenggara";
        if (n < 202.5) return "Selatan";
        if (n < 247.5) return "Barat Daya";
        if (n < 292.5) return "Barat";
        return "Barat Laut";
    }

    /** Haluskan transisi sudut supaya jarum tidak berputar penuh saat lewat 0°/360°. */
    public static float smoothAngle(float current, float newValue, float alpha) {
        float diff = (newValue - current) % 360f;
        if (diff < -180f) diff += 360f;
        if (diff > 180f) diff -= 360f;
        return (current + alpha * diff + 360f) % 360f;
    }
}

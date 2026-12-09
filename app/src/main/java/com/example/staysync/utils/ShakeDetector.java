package com.example.staysync.utils;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

/**
 * Deteksi guncangan lewat accelerometer (sensor #6).
 * Dipakai misalnya untuk "guncang untuk memuat ulang" daftar pesanan.
 */
public class ShakeDetector implements SensorEventListener {

    public interface Listener {
        void onShake();
    }

    /** Ambang batas g-force minimum (relatif ke gravitasi bumi 1.0g) untuk deteksi guncangan. */
    private static final float SHAKE_G_FORCE_THRESHOLD = 2.2f;
    /** Jeda minimum antar deteksi (ms) supaya satu guncangan tidak terpicu berkali-kali. */
    private static final long SHAKE_INTERVAL = 1200L;

    private final SensorManager sensorManager;
    private final Listener listener;

    private long lastShakeAt = 0L;

    public ShakeDetector(Context context, Listener listener) {
        this.sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.listener = listener;
    }

    public boolean start() {
        if (sensorManager == null) return false;
        Sensor accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (accel == null) return false;
        return sensorManager.registerListener(this, accel,
                SensorManager.SENSOR_DELAY_UI);
    }

    public void stop() {
        if (sensorManager != null) sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;

        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];

        float gX = x / SensorManager.GRAVITY_EARTH;
        float gY = y / SensorManager.GRAVITY_EARTH;
        float gZ = z / SensorManager.GRAVITY_EARTH;

        // gForce bernilai ~1.0 saat HP diam/stabil, dan memuncak > 2.0 saat HP diguncang
        double gForce = Math.sqrt(gX * gX + gY * gY + gZ * gZ);
        long now = System.currentTimeMillis();

        if (gForce > SHAKE_G_FORCE_THRESHOLD && now - lastShakeAt > SHAKE_INTERVAL) {
            lastShakeAt = now;
            listener.onShake();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // tidak dipakai
    }
}

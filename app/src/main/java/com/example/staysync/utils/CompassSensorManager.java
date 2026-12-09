package com.example.staysync.utils;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

/**
 * Pembacaan kompas: pakai sensor ROTATION_VECTOR bila tersedia,
 * fallback ke Accelerometer + Magnetometer.
 */
public class CompassSensorManager implements SensorEventListener {

    public interface Listener {
        void onAzimuthChanged(float trueAzimuth, int accuracy);
    }

    private final SensorManager sensorManager;
    private final Listener listener;

    private final float[] rotationMatrix = new float[9];
    private final float[] orientationValues = new float[3];
    private final float[] gravityValues = new float[3];
    private final float[] geomagneticValues = new float[3];
    private boolean hasGravity = false;
    private boolean hasGeomagnetic = false;

    private float declination = 0f;
    private float smoothed = 0f;
    private boolean isInitialized = false;

    public CompassSensorManager(Context context, Listener listener) {
        this.sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.listener = listener;
    }

    /** Deklinasi dihitung dari lokasi properti/pengguna supaya azimuth = Utara sejati. */
    public void updateDeclination(double lat, double lng) {
        declination = QiblaCalculator.declination(lat, lng);
    }

    public boolean start() {
        isInitialized = false;
        if (sensorManager == null) return false;
        Sensor rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if (rotationVector != null) {
            return sensorManager.registerListener(this, rotationVector,
                    SensorManager.SENSOR_DELAY_UI);
        }

        // Fallback: accelerometer + magnetometer
        Sensor accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        Sensor mag = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        boolean ok = false;
        if (accel != null) {
            ok |= sensorManager.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI);
        }
        if (mag != null) {
            ok |= sensorManager.registerListener(this, mag, SensorManager.SENSOR_DELAY_UI);
        }
        return ok;
    }

    public void stop() {
        if (sensorManager != null) sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null) return;
        switch (event.sensor.getType()) {
            case Sensor.TYPE_ROTATION_VECTOR: {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
                SensorManager.getOrientation(rotationMatrix, orientationValues);
                float raw = (float) Math.toDegrees(orientationValues[0]);
                process(raw, event.accuracy);
                break;
            }
            case Sensor.TYPE_ACCELEROMETER: {
                System.arraycopy(event.values, 0, gravityValues, 0, 3);
                hasGravity = true;
                if (hasGeomagnetic) computeFallback(event.accuracy);
                break;
            }
            case Sensor.TYPE_MAGNETIC_FIELD: {
                System.arraycopy(event.values, 0, geomagneticValues, 0, 3);
                hasGeomagnetic = true;
                if (hasGravity) computeFallback(event.accuracy);
                break;
            }
        }
    }

    private void computeFallback(int accuracy) {
        if (SensorManager.getRotationMatrix(rotationMatrix, null, gravityValues, geomagneticValues)) {
            SensorManager.getOrientation(rotationMatrix, orientationValues);
            float raw = (float) Math.toDegrees(orientationValues[0]);
            process(raw, accuracy);
        }
    }

    private void process(float rawAzimuth, int accuracy) {
        rawAzimuth = (rawAzimuth % 360f + 360f) % 360f;
        if (!isInitialized) {
            smoothed = rawAzimuth;
            isInitialized = true;
        } else {
            smoothed = QiblaCalculator.smoothAngle(smoothed, rawAzimuth, 0.25f);
        }
        float trueAzimuth = (smoothed + declination + 360f) % 360f;
        listener.onAzimuthChanged(trueAzimuth, accuracy);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // tidak dipakai
    }
}

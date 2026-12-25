package com.parrot.freeflight.sensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Handler;
import android.util.Log;
import java.util.List;

public class DeviceSensorManagerWrapper extends SensorManagerWrapper {
    private static final String TAG = DeviceSensorManagerWrapper.class.getSimpleName();
    private SensorManager sensorManager;

    public DeviceSensorManagerWrapper(Context theContext) {
        this.sensorManager = (SensorManager) theContext.getSystemService(Context.SENSOR_SERVICE);
        checkSensors(this.sensorManager);
    }

    private void checkSensors(SensorManager sensorManager) {
        List<Sensor> availableSensors = sensorManager.getSensorList(-1);
        Log.i(TAG, "Available sensors: " + getAvailableSensorsAsString(availableSensors));
        for (int i = 0; i < availableSensors.size(); i++) {
            Sensor sensor = availableSensors.get(i);
            if (sensor.getType() == 1) {
                setAcceleroAvailable(true);
            } else if (sensor.getType() == 2) {
                if (Build.BRAND.equalsIgnoreCase("nook")) {
                    setMagnetoAvailable(false);
                } else {
                    setMagnetoAvailable(true);
                }
            } else if (sensor.getType() == 4 && Build.VERSION.SDK_INT > 8) {
                setGyroAvailable(true);
            }
        }
    }

    @Override
    public boolean registerListener(SensorEventListener theListener, int theType, Handler handler) {
        Sensor sensor = this.sensorManager.getDefaultSensor(theType);
        if (sensor == null) {
            return false;
        }
        this.sensorManager.registerListener(theListener, sensor, 1, handler);
        return true;
    }

    @Override
    public void unregisterListener(SensorEventListener theListener) {
        this.sensorManager.unregisterListener(theListener);
    }

    private String getAvailableSensorsAsString(List<Sensor> availableSensors) {
        String sensors = "";
        for (int i = 0; i < availableSensors.size(); i++) {
            Sensor sensor = availableSensors.get(i);
            sensors = sensors + sensor.getName() + "(" + sensor.getVendor() + ", " + sensor.getVersion() + "), ";
        }
        return sensors;
    }

    @Override
    public void onCreate() {
    }

    @Override
    public void onDestroy() {
    }

    @Override
    public void onPause() {
    }

    @Override
    public void onResume() {
    }
}

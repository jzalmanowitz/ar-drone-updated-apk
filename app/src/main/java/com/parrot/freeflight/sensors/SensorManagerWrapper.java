package com.parrot.freeflight.sensors;

import android.hardware.SensorEventListener;
import android.os.Handler;

public abstract class SensorManagerWrapper {
    private boolean isAcceleroAvailable;
    private boolean isGyroAvailable;
    private boolean isMagnetoAvailable;

    public abstract void onCreate();

    public abstract void onDestroy();

    public abstract void onPause();

    public abstract void onResume();

    public abstract boolean registerListener(SensorEventListener sensorEventListener, int i, Handler handler);

    public abstract void unregisterListener(SensorEventListener sensorEventListener);

    public boolean isGyroAvailable() {
        return this.isGyroAvailable;
    }

    public void setGyroAvailable(boolean isGyroAvailable) {
        this.isGyroAvailable = isGyroAvailable;
    }

    public boolean isMagnetoAvailable() {
        return this.isMagnetoAvailable;
    }

    public void setMagnetoAvailable(boolean isMagnetoAvailable) {
        this.isMagnetoAvailable = isMagnetoAvailable;
    }

    public boolean isAcceleroAvailable() {
        return this.isAcceleroAvailable;
    }

    public void setAcceleroAvailable(boolean isAcceleroAvailable) {
        this.isAcceleroAvailable = isAcceleroAvailable;
    }
}

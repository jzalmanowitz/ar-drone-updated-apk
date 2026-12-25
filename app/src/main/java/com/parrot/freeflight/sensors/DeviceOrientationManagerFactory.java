package com.parrot.freeflight.sensors;

import android.app.Activity;

public class DeviceOrientationManagerFactory {
    public static DeviceOrientationManager createDeviceOrienationManager(Activity context, DeviceOrientationChangeDelegate delegate) {
        return new DeviceOrientationManager(new DeviceSensorManagerWrapper(context), delegate);
    }
}

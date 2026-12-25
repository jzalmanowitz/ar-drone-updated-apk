package com.parrot.freeflight.drone;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.util.Log;

/**
 * Sends this app's traffic over wifi. The drone's network has no internet access, and current Android versions
 * route everything over mobile data in that case, so the drone would be unreachable without this.
 */
public final class DroneNetwork {
    private static final String TAG = "DroneNetwork";
    private static boolean requested;
    private static WifiManager.WifiLock wifiLock;

    private DroneNetwork() {
    }

    public static synchronized void useWifi(Context context) {
        if (requested) {
            return;
        }
        final ConnectivityManager manager =
                (ConnectivityManager) context.getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkRequest request = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();
        manager.requestNetwork(request, new ConnectivityManager.NetworkCallback() {
            private Network current;

            @Override
            public void onAvailable(Network network) {
                Log.d(TAG, "Using wifi network " + network);
                current = network;
                manager.bindProcessToNetwork(network);
            }

            @Override
            public void onLost(Network network) {
                if (network.equals(current)) {
                    Log.d(TAG, "Wifi network lost " + network);
                    current = null;
                    manager.bindProcessToNetwork(null);
                }
            }
        });
        requested = true;
    }

    /** Wifi power saving delays packets by up to several hundred milliseconds, so it is off while flying. */
    public static synchronized void setLowLatency(Context context, boolean on) {
        if (wifiLock == null) {
            WifiManager wifi = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            int mode = Build.VERSION.SDK_INT >= 29 ? WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                    : WifiManager.WIFI_MODE_FULL_HIGH_PERF;
            wifiLock = wifi.createWifiLock(mode, "freeflight:drone");
            wifiLock.setReferenceCounted(false);
        }
        if (on) {
            wifiLock.acquire();
        } else if (wifiLock.isHeld()) {
            wifiLock.release();
        }
    }
}

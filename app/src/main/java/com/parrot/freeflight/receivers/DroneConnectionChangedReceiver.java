package com.parrot.freeflight.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import com.parrot.freeflight.service.DroneControlService;
import com.parrot.freeflight.utils.SystemUtils;

public class DroneConnectionChangedReceiver extends BroadcastReceiver {
    private DroneConnectionChangeReceiverDelegate delegate;

    public DroneConnectionChangedReceiver(DroneConnectionChangeReceiverDelegate delegate) {
        this.delegate = delegate;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (this.delegate != null) {
            String connectionState = intent.getStringExtra(DroneControlService.EXTRA_CONNECTION_STATE);
            if (connectionState != null && connectionState.equals("connected") && SystemUtils.getAvailableSpaceInMB(context) > 300) {
                this.delegate.onDroneConnected();
            } else {
                this.delegate.onDroneDisconnected();
            }
        }
    }

    public static IntentFilter createFilter() {
        return new IntentFilter(DroneControlService.DRONE_CONNECTION_CHANGED_ACTION);
    }
}

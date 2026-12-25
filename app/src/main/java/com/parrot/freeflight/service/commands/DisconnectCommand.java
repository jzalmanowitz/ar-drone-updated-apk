package com.parrot.freeflight.service.commands;

import android.content.IntentFilter;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import com.parrot.freeflight.drone.DroneProxy;
import com.parrot.freeflight.drone.DroneProxyConnectionFailedReceiver;
import com.parrot.freeflight.drone.DroneProxyConnectionFailedReceiverDelegate;
import com.parrot.freeflight.drone.DroneProxyDisconnectedReceiver;
import com.parrot.freeflight.drone.DroneProxyDisconnectedReceiverDelegate;
import com.parrot.freeflight.service.DroneControlService;

public class DisconnectCommand extends DroneServiceCommand implements DroneProxyDisconnectedReceiverDelegate, DroneProxyConnectionFailedReceiverDelegate {
    private LocalBroadcastManager bm;
    private DroneProxyConnectionFailedReceiver connFailedReceiver;
    private DroneProxyDisconnectedReceiver disconnectedReceiver;
    private DroneProxy droneProxy;

    public DisconnectCommand(DroneControlService context) {
        super(context);
        this.droneProxy = DroneProxy.getInstance(context.getApplicationContext());
        this.bm = LocalBroadcastManager.getInstance(context.getApplicationContext());
        this.disconnectedReceiver = new DroneProxyDisconnectedReceiver(this);
        this.connFailedReceiver = new DroneProxyConnectionFailedReceiver(this);
    }

    @Override
    public void execute() {
        registerListeners();
        this.droneProxy.doDisconnect();
    }

    @Override
    public void onToolConnectionFailed(int reason) {
        unregisterListeners();
    }

    @Override
    public void onToolDisconnected() {
        unregisterListeners();
        this.context.onCommandFinished(this);
    }

    private void registerListeners() {
        this.bm.registerReceiver(this.disconnectedReceiver, new IntentFilter(DroneProxy.DRONE_PROXY_DISCONNECTED_ACTION));
        this.bm.registerReceiver(this.connFailedReceiver, new IntentFilter(DroneProxy.DRONE_PROXY_CONNECTION_FAILED_ACTION));
    }

    private void unregisterListeners() {
        this.bm.unregisterReceiver(this.disconnectedReceiver);
        this.bm.unregisterReceiver(this.connFailedReceiver);
    }
}

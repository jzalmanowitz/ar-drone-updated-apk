package com.parrot.freeflight.service.commands;

import android.content.IntentFilter;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import com.parrot.freeflight.drone.DroneProxy;
import com.parrot.freeflight.drone.DroneProxyConnectedReceiver;
import com.parrot.freeflight.drone.DroneProxyConnectedReceiverDelegate;
import com.parrot.freeflight.drone.DroneProxyConnectionFailedReceiver;
import com.parrot.freeflight.drone.DroneProxyConnectionFailedReceiverDelegate;
import com.parrot.freeflight.drone.DroneProxyDisconnectedReceiver;
import com.parrot.freeflight.drone.DroneProxyDisconnectedReceiverDelegate;
import com.parrot.freeflight.service.DroneControlService;

public class ConnectCommand extends DroneServiceCommand implements DroneProxyConnectedReceiverDelegate, DroneProxyDisconnectedReceiverDelegate, DroneProxyConnectionFailedReceiverDelegate {
    public static final int CONNECTED = 0;
    public static final int CONNECTION_FAILED = 2;
    public static final int DISCONNECTED = 1;
    private LocalBroadcastManager bm;
    private DroneProxyConnectionFailedReceiver connFailedReceiver;
    private DroneProxyConnectedReceiver connectedReceiver;
    private DroneProxyDisconnectedReceiver disconnectedReceiver;
    private DroneProxy droneProxy;
    private int result;

    public ConnectCommand(DroneControlService context) {
        super(context);
        this.droneProxy = DroneProxy.getInstance(context.getApplicationContext());
        this.connectedReceiver = new DroneProxyConnectedReceiver(this);
        this.disconnectedReceiver = new DroneProxyDisconnectedReceiver(this);
        this.connFailedReceiver = new DroneProxyConnectionFailedReceiver(this);
        this.bm = LocalBroadcastManager.getInstance(context.getApplicationContext());
        this.result = 1;
    }

    @Override
    public void execute() {
        this.bm.registerReceiver(this.connectedReceiver, new IntentFilter(DroneProxy.DRONE_PROXY_CONNECTED_ACTION));
        this.bm.registerReceiver(this.disconnectedReceiver, new IntentFilter(DroneProxy.DRONE_PROXY_DISCONNECTED_ACTION));
        this.bm.registerReceiver(this.connFailedReceiver, new IntentFilter(DroneProxy.DRONE_PROXY_CONNECTION_FAILED_ACTION));
        this.droneProxy.doConnect(this.context);
    }

    @Override
    public void onToolConnected() {
        onCommandFinished(0);
    }

    @Override
    public void onToolConnectionFailed(int reason) {
        onCommandFinished(2);
    }

    @Override
    public void onToolDisconnected() {
        onCommandFinished(1);
    }

    protected void onCommandFinished(int result) {
        this.bm.unregisterReceiver(this.connectedReceiver);
        this.bm.unregisterReceiver(this.disconnectedReceiver);
        this.bm.unregisterReceiver(this.connFailedReceiver);
        this.result = result;
        this.context.onCommandFinished(this);
    }

    public int getResult() {
        return this.result;
    }
}

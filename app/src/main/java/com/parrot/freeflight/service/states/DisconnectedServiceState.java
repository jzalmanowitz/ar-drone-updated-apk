package com.parrot.freeflight.service.states;

import android.util.Log;
import com.parrot.freeflight.service.DroneControlService;
import com.parrot.freeflight.service.ServiceStateBase;
import com.parrot.freeflight.service.commands.ConnectCommand;
import com.parrot.freeflight.service.commands.DroneServiceCommand;

public class DisconnectedServiceState extends ServiceStateBase {
    public DisconnectedServiceState(DroneControlService context) {
        super(context);
    }

    @Override
    public void connect() {
        startCommand(new ConnectCommand(this.context));
    }

    @Override
    public void disconnect() {
        Log.w(getStateName(), "Disconnect. Already disconnected. Skipped...");
    }

    @Override
    public void onCommandFinished(DroneServiceCommand command) {
        if (command instanceof ConnectCommand) {
            if (((ConnectCommand) command).getResult() == 0) {
                setState(new ConnectedServiceState(this.context));
                onConnected();
            } else {
                onDisconnected();
            }
        }
    }
}

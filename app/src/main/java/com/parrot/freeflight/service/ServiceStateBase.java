package com.parrot.freeflight.service;

import com.parrot.freeflight.service.commands.DroneServiceCommand;

public abstract class ServiceStateBase {
    protected DroneControlService context;
    private EServiceStateResult result;

    public enum EServiceStateResult {
        SUCCESS,
        FAILED
    }

    public abstract void connect();

    public abstract void disconnect();

    public abstract void onCommandFinished(DroneServiceCommand droneServiceCommand);

    public abstract void pause();

    public abstract void resume();

    public ServiceStateBase(DroneControlService context) {
        this.context = context;
    }

    public void onPrepare() {
    }

    public void onFinalize() {
    }

    public String getStateName() {
        return getClass().getSimpleName();
    }

    public EServiceStateResult getResult() {
        return this.result;
    }

    protected void setResult(EServiceStateResult result) {
        this.result = result;
    }

    public void setState(ServiceStateBase state) {
        this.context.setState(state);
    }

    public void startCommand(DroneServiceCommand cmd) {
        this.context.startCommand(cmd);
    }

    public void onConnected() {
        this.context.onConnected();
    }

    public void onDisconnected() {
        this.context.onDisconnected();
    }

    public void onPaused() {
        this.context.onPaused();
    }

    public void onResumed() {
        this.context.onResumed();
    }
}

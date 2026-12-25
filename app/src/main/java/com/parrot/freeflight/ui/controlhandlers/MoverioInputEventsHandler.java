package com.parrot.freeflight.ui.controlhandlers;

import android.app.Activity;
import com.parrot.freeflight.settings.ApplicationSettings;
import com.parrot.freeflight.ui.HudViewController;
import com.parrot.freeflight.ui.controlhandlers.InputEventsHandlerDefault;
import com.parrot.freeflight.ui.hud.JoystickBase;

public class MoverioInputEventsHandler extends InputEventsHandlerDefault {
    public MoverioInputEventsHandler(Activity context, HudViewController view, ApplicationSettings settings) {
        super(context, view, settings);
    }

    @Override
    public int getInputSourceOrientation() {
        return 0;
    }

    @Override
    protected void onInitOnScreenJoysticks(ApplicationSettings.ControlMode controlMode, boolean isLeftHanded) {
        initVirtualJoysticks(HudViewController.JoystickType.ANALOGUE, HudViewController.JoystickType.NONE, isLeftHanded);
    }

    @Override
    public void onInitButtonsMappingRightHanded() {
        super.onInitButtonsMappingRightHanded();
        initButtonsMapping();
    }

    @Override
    public void onInitButtonsMappingLeftHanded() {
        super.onInitButtonsMappingRightHanded();
        initButtonsMapping();
    }

    private void initButtonsMapping() {
        this.buttonsMapping.put(21, InputEventsHandlerDefault.Action.TURN_LEFT);
        this.buttonsMapping.put(22, InputEventsHandlerDefault.Action.TURN_RIGHT);
        this.buttonsMapping.put(20, InputEventsHandlerDefault.Action.DOWN);
        this.buttonsMapping.put(19, InputEventsHandlerDefault.Action.UP);
        this.buttonsMapping.put(23, InputEventsHandlerDefault.Action.TAKE_OFF);
        this.buttonsMapping.put(82, InputEventsHandlerDefault.Action.SETTINGS);
    }

    @Override
    protected void onJoypadsReady(boolean isLeftHanded, JoystickBase joystickLeft, JoystickBase joystickRight) {
        this.view.setJoystick(joystickLeft);
    }
}

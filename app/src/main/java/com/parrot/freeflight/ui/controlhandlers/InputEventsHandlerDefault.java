package com.parrot.freeflight.ui.controlhandlers;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.util.SparseArray;
import android.view.GestureDetector;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import com.parrot.freeflight.settings.ApplicationSettings;
import com.parrot.freeflight.ui.HudViewController;
import com.parrot.freeflight.ui.hud.AcceleroJoystick;
import com.parrot.freeflight.ui.hud.AnalogueJoystick;
import com.parrot.freeflight.ui.hud.JoystickBase;
import com.parrot.freeflight.ui.hud.JoystickFactory;
import com.parrot.freeflight.ui.hud.JoystickListener;

public class InputEventsHandlerDefault implements InputEventsHandler {
    private static final String TAG = "InputEventsHandlerFactoryDefault";
    static final int TRESHOLD_DOUBLE_TAP = 500;
    protected SparseArray<Action> buttonsMapping;
    protected OnDroneFlipListener droneFlipListener;
    private JoystickListener gazYawJoypadListener;
    protected OnGazYawChangedListener gazYawListener;
    private int inputSourceOrientation;
    private long lastFlipClick;
    protected OnRollPitchChangedListener pitchRollListener;
    private JoystickListener rollPitchJoypadListener;
    protected ApplicationSettings settings;
    protected OnUiActionsListener uiActionsListener;
    protected HudViewController view;

    public enum Action {
        UP,
        DOWN,
        TURN_LEFT,
        TURN_RIGHT,
        ACCELERO,
        TAKE_OFF,
        EMERGENCY,
        CAMERA,
        SETTINGS,
        FLIP,
        VIDEO_RECORD,
        PHOTO
    }

    public InputEventsHandlerDefault(Activity context, HudViewController view, ApplicationSettings settings) {
        this.view = view;
        this.settings = settings;
        initListeners();
        onInitOnScreenJoysticks(settings.getControlMode(), settings.isLeftHanded());
        this.inputSourceOrientation = context.getWindow().getWindowManager().getDefaultDisplay().getRotation();
    }

    protected void initListeners() {
        this.gazYawJoypadListener = new JoystickListener() {
            @Override
            public void onReleased(JoystickBase joystick) {
                if (InputEventsHandlerDefault.this.gazYawListener != null) {
                    InputEventsHandlerDefault.this.gazYawListener.onGazYawDeactivated();
                }
            }

            @Override
            public void onPressed(JoystickBase joystick) {
                if (InputEventsHandlerDefault.this.gazYawListener != null) {
                    InputEventsHandlerDefault.this.gazYawListener.onGazYawActivated();
                }
            }

            @Override
            public void onChanged(JoystickBase joystick, float x, float y) {
                if (InputEventsHandlerDefault.this.gazYawListener != null) {
                    InputEventsHandlerDefault.this.gazYawListener.onGazYawChanged(y, x);
                }
            }
        };
        this.rollPitchJoypadListener = new JoystickListener() {
            @Override
            public void onReleased(JoystickBase joystick) {
                if (InputEventsHandlerDefault.this.pitchRollListener != null) {
                    InputEventsHandlerDefault.this.pitchRollListener.onRollPitchDeactivated();
                }
            }

            @Override
            public void onPressed(JoystickBase joystick) {
                if (InputEventsHandlerDefault.this.pitchRollListener != null) {
                    InputEventsHandlerDefault.this.pitchRollListener.onRollPitchActivated();
                }
            }

            @Override
            public void onChanged(JoystickBase joystick, float x, float y) {
                if (InputEventsHandlerDefault.this.pitchRollListener != null) {
                    InputEventsHandlerDefault.this.pitchRollListener.onRollPitchChanged(y, x);
                }
            }
        };
        this.view.setSettingsButtonClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (InputEventsHandlerDefault.this.uiActionsListener != null) {
                    InputEventsHandlerDefault.this.uiActionsListener.onSettingsClicked();
                }
            }
        });
        this.view.setBtnCameraSwitchClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (InputEventsHandlerDefault.this.uiActionsListener != null) {
                    InputEventsHandlerDefault.this.uiActionsListener.onCameraSwitchClicked();
                }
            }
        });
        this.view.setBtnTakeOffClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (InputEventsHandlerDefault.this.uiActionsListener != null) {
                    InputEventsHandlerDefault.this.uiActionsListener.onTakeOffLandClicked();
                }
            }
        });
        this.view.setBtnEmergencyClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (InputEventsHandlerDefault.this.uiActionsListener != null) {
                    InputEventsHandlerDefault.this.uiActionsListener.onEmergencyClicked();
                }
            }
        });
        this.view.setBtnPhotoClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (InputEventsHandlerDefault.this.uiActionsListener != null) {
                    InputEventsHandlerDefault.this.uiActionsListener.onPhotoTakeClicked();
                }
            }
        });
        this.view.setBtnRecordClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (InputEventsHandlerDefault.this.uiActionsListener != null) {
                    InputEventsHandlerDefault.this.uiActionsListener.onVideoRecordClicked();
                }
            }
        });
        this.view.setBtnBackClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (InputEventsHandlerDefault.this.uiActionsListener != null) {
                    InputEventsHandlerDefault.this.uiActionsListener.onBackClicked();
                }
            }
        });
        this.view.setDoubleTapClickListener(new GestureDetector.OnDoubleTapListener() {
            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                return false;
            }

            @Override
            public boolean onDoubleTapEvent(MotionEvent e) {
                return false;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (InputEventsHandlerDefault.this.droneFlipListener != null) {
                    return InputEventsHandlerDefault.this.droneFlipListener.onFlip();
                }
                return false;
            }
        });
    }

    protected void onInitOnScreenJoysticks(ApplicationSettings.ControlMode controlMode, boolean isLeftHanded) {
        switch (controlMode) {
            case NORMAL_MODE:
                initVirtualJoysticks(HudViewController.JoystickType.ANALOGUE, HudViewController.JoystickType.ANALOGUE, isLeftHanded);
                return;
            case ACCELERO_MODE:
                initVirtualJoysticks(HudViewController.JoystickType.ACCELERO, HudViewController.JoystickType.ANALOGUE, isLeftHanded);
                return;
            case ACE_MODE:
                initVirtualJoysticks(HudViewController.JoystickType.NONE, HudViewController.JoystickType.COMBINED, isLeftHanded);
                return;
            default:
                return;
        }
    }

    public void initVirtualJoysticks(HudViewController.JoystickType leftType, HudViewController.JoystickType rightType, boolean isLeftHanded) {
        Context context = this.view.getRootView().getContext();
        JoystickBase joystickLeft = !isLeftHanded ? this.view.getJoystickLeft() : this.view.getJoystickRight();
        JoystickBase joystickRight = !isLeftHanded ? this.view.getJoystickRight() : this.view.getJoystickLeft();
        if (leftType == HudViewController.JoystickType.ANALOGUE) {
            if (joystickLeft == null || !(joystickLeft instanceof AnalogueJoystick) || joystickLeft.isAbsoluteControl() != this.settings.isAbsoluteControlEnabled()) {
                joystickLeft = JoystickFactory.createAnalogueJoystick(context, this.settings.isAbsoluteControlEnabled(), this.rollPitchJoypadListener);
            } else {
                joystickLeft.setOnAnalogueChangedListener(this.rollPitchJoypadListener);
                joystickLeft.setAbsolute(this.settings.isAbsoluteControlEnabled());
            }
        } else if (leftType == HudViewController.JoystickType.ACCELERO) {
            if (joystickLeft == null || !(joystickLeft instanceof AcceleroJoystick) || joystickLeft.isAbsoluteControl() != this.settings.isAbsoluteControlEnabled()) {
                joystickLeft = JoystickFactory.createAcceleroJoystick(context, this.settings.isAbsoluteControlEnabled(), this.rollPitchJoypadListener);
            } else {
                joystickLeft.setOnAnalogueChangedListener(this.rollPitchJoypadListener);
                joystickLeft.setAbsolute(this.settings.isAbsoluteControlEnabled());
            }
        }
        if (rightType == HudViewController.JoystickType.ANALOGUE) {
            if (joystickRight == null || !(joystickRight instanceof AnalogueJoystick) || joystickRight.isAbsoluteControl() != this.settings.isAbsoluteControlEnabled()) {
                joystickRight = JoystickFactory.createAnalogueJoystick(context, false, this.gazYawJoypadListener);
            } else {
                joystickRight.setOnAnalogueChangedListener(this.gazYawJoypadListener);
                joystickRight.setAbsolute(false);
            }
        } else if (rightType == HudViewController.JoystickType.ACCELERO) {
            if (joystickRight == null || !(joystickRight instanceof AcceleroJoystick) || joystickRight.isAbsoluteControl() != this.settings.isAbsoluteControlEnabled()) {
                joystickRight = JoystickFactory.createAcceleroJoystick(this.view.getRootView().getContext(), false, this.gazYawJoypadListener);
            } else {
                joystickRight.setOnAnalogueChangedListener(this.gazYawJoypadListener);
                joystickRight.setAbsolute(false);
            }
        }
        onJoypadsReady(isLeftHanded, joystickLeft, joystickRight);
    }

    protected void onJoypadsReady(boolean isLeftHanded, JoystickBase joystickLeft, JoystickBase joystickRight) {
        if (!isLeftHanded) {
            this.view.setJoysticks(joystickLeft, joystickRight);
        } else {
            this.view.setJoysticks(joystickRight, joystickLeft);
        }
    }

    @Override
    public void setOnRollPitchChangedListener(OnRollPitchChangedListener listener) {
        this.pitchRollListener = listener;
    }

    @Override
    public void setOnGazYawChangedListener(OnGazYawChangedListener listener) {
        this.gazYawListener = listener;
    }

    @Override
    public void setOnFlipListener(OnDroneFlipListener listener) {
        this.droneFlipListener = listener;
    }

    @Override
    public void setOnUiActionsListener(OnUiActionsListener listener) {
        this.uiActionsListener = listener;
    }

    @Override
    public void setSettings(ApplicationSettings settings) {
        this.settings = settings;
        onSettingsChanged();
    }

    protected void onSettingsChanged() {
        onInitOnScreenJoysticks(this.settings.getControlMode(), this.settings.isLeftHanded());
        if (this.settings.isLeftHanded()) {
            onInitButtonsMappingLeftHanded();
        } else {
            onInitButtonsMappingRightHanded();
        }
        this.view.setInterfaceOpacity(this.settings.getInterfaceOpacity());
    }

    public void onInitButtonsMappingRightHanded() {
        if (this.buttonsMapping == null) {
            this.buttonsMapping = new SparseArray<>(6);
        } else {
            this.buttonsMapping.clear();
        }
    }

    public void onInitButtonsMappingLeftHanded() {
        if (this.buttonsMapping == null) {
            this.buttonsMapping = new SparseArray<>(6);
        } else {
            this.buttonsMapping.clear();
        }
    }

    @Override
    public boolean onKey(View v, int keyCode, KeyEvent event) {
        Action action;
        if (this.buttonsMapping == null || (action = this.buttonsMapping.get(keyCode)) == null) {
            return false;
        }
        if (event.getAction() == 0) {
            return processActionDown(action);
        }
        if (event.getAction() == 1) {
            return processActionUp(action);
        }
        return false;
    }

    protected boolean processActionUp(Action action) {
        switch (action) {
            case UP:
            case DOWN:
            case TURN_LEFT:
            case TURN_RIGHT:
                if (this.gazYawListener != null) {
                    this.gazYawListener.onGazYawChanged(0.0f, 0.0f);
                    this.gazYawListener.onGazYawDeactivated();
                }
                return true;
            case TAKE_OFF:
                if (this.uiActionsListener != null) {
                    this.uiActionsListener.onTakeOffLandClicked();
                }
                return true;
            case ACCELERO:
                if (this.pitchRollListener != null) {
                    this.pitchRollListener.onRollPitchDeactivated();
                }
                return true;
            case CAMERA:
                if (this.uiActionsListener != null) {
                    this.uiActionsListener.onCameraSwitchClicked();
                }
                return true;
            case EMERGENCY:
                if (this.uiActionsListener != null) {
                    this.uiActionsListener.onEmergencyClicked();
                }
                return true;
            case SETTINGS:
                if (this.uiActionsListener != null) {
                    this.uiActionsListener.onSettingsClicked();
                }
                return true;
            case VIDEO_RECORD:
                if (this.uiActionsListener != null) {
                    this.uiActionsListener.onVideoRecordClicked();
                }
                return true;
            case PHOTO:
                if (this.uiActionsListener != null) {
                    this.uiActionsListener.onPhotoTakeClicked();
                }
                return true;
            default:
                Log.w(TAG, "Unknow action " + action.name());
                return false;
        }
    }

    protected boolean processActionDown(Action action) {
        switch (action) {
            case UP:
                if (this.gazYawListener != null) {
                    this.gazYawListener.onGazYawActivated();
                    this.gazYawListener.onGazYawChanged(1.0f, 0.0f);
                }
                return true;
            case DOWN:
                if (this.gazYawListener != null) {
                    this.gazYawListener.onGazYawActivated();
                    this.gazYawListener.onGazYawChanged(-1.0f, 0.0f);
                }
                return true;
            case TURN_LEFT:
                if (this.gazYawListener != null) {
                    this.gazYawListener.onGazYawActivated();
                    this.gazYawListener.onGazYawChanged(0.0f, -1.0f);
                }
                return true;
            case TURN_RIGHT:
                if (this.gazYawListener != null) {
                    this.gazYawListener.onGazYawActivated();
                    this.gazYawListener.onGazYawChanged(0.0f, 1.0f);
                }
                return true;
            case TAKE_OFF:
            case CAMERA:
            case EMERGENCY:
            case SETTINGS:
            case VIDEO_RECORD:
            case PHOTO:
            default:
                Log.w(TAG, "Unknow action " + action.name());
                return false;
            case ACCELERO:
                if (this.pitchRollListener != null) {
                    this.pitchRollListener.onRollPitchActivated();
                }
                return true;
            case FLIP:
                if (System.currentTimeMillis() - this.lastFlipClick < 500 && this.droneFlipListener != null) {
                    this.droneFlipListener.onFlip();
                    this.lastFlipClick = 0L;
                }
                this.lastFlipClick = System.currentTimeMillis();
                return true;
        }
    }

    @Override
    public int getInputSourceOrientation() {
        return this.inputSourceOrientation;
    }
}

package com.parrot.freeflight.ui;

import android.content.Context;
import android.content.res.Resources;
import android.os.Build;
import androidx.viewpager.widget.ViewPager;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import com.parrot.freeflight.R;
import com.parrot.freeflight.drone.DroneConfig;
import com.parrot.freeflight.service.DroneControlService;
import com.parrot.freeflight.ui.adapters.SettingsViewAdapter;
import com.parrot.freeflight.ui.controls.ViewPagerIndicator;
import com.parrot.freeflight.ui.listeners.OnSeekChangedListener;
import com.parrot.freeflight.utils.FontUtils;
import com.parrot.freeflight.utils.SystemUtils;
import java.util.ArrayList;
import java.util.List;

public class SettingsViewController implements ViewPager.OnPageChangeListener, View.OnClickListener {
    private static final String TAG = "SettingsViewController";
    private String ALTITUDE_DIMENSION;
    private String TILT_DIMENTION;
    private String VERT_SPEED_MAX_DIMENTION;
    private String YAW_SPEED_MAX_DIMENTION;
    private boolean accelAvailable;
    private View[] acceleroOnlyGroup;
    private SeekBar.OnSeekBarChangeListener altitudeLimitSeekListener;
    private View btnCalibrateMagneto;
    private View btnDefaultSettings;
    private View btnFlatTrim;
    private View btnScrollLeft;
    private View btnScrollRight;
    private View[] clickButtons;
    private boolean connected;
    private View[] connectedOnlyGroup;
    private EditText editNetworkName;
    private TextView.OnEditorActionListener editNetworkNameActionListener;
    private boolean flying;
    private View[] flyingOnlyGroup;
    private CompoundButton.OnCheckedChangeListener globalOnCheckedChangeListener;
    private OnSeekChangedListener globalOnSeekChangedListener;
    private InputMethodManager inputManager;
    private SeekBar.OnSeekBarChangeListener interfaceOpacitySeekListener;
    private View[] landedOnlyGroup;
    private boolean magnetoAvailable;
    private View[] magnetoOnlyGroup;
    private boolean onWifi;
    private RadioButton rbFlipBackward;
    private RadioButton rbFlipForward;
    private RadioButton rbFlipLeft;
    private RadioButton rbFlipRight;
    private Resources res;
    private RadioGroup rgFlipOrientation;
    private SeekBar seekAltitudeLimit;
    private SeekBar seekDeviceTiltMax;
    private SeekBar seekInterfaceOpacity;
    private SeekBar seekTilt;
    private SeekBar seekVertSpeedMax;
    private SeekBar seekYawSpeedMax;
    private List<View> settingsViews;
    private SeekBar.OnSeekBarChangeListener tiltMaxSeekListener;
    private SeekBar.OnSeekBarChangeListener tiltSeekListener;
    private List<Integer> titles;
    private CheckBox toggleAbsoluteControl;
    private CheckBox[] toggleButtons;
    private CheckBox toggleFlipEnabled;
    private CheckBox toggleJoypadMode;
    private CheckBox toggleLeftHanded;
    private CheckBox toggleOutdoorFlight;
    private CheckBox toggleOutdoorHull;
    private CheckBox togglePairing;
    private CheckBox toggleVideoOnUsb;
    private TextView txtAltitudeLimit;
    private TextView txtDeviceTiltMaxValue;
    private TextView txtDroneHardVersion;
    private TextView txtDroneSoftVersion;
    private TextView txtInertialHardVersion;
    private TextView txtInertialSoftVersion;
    private TextView txtInterfaceOpacityValue;
    private TextView txtRotationSpeedMax;
    private TextView txtTilt;
    private TextView txtTitle;
    private TextView txtVerticalSpeedMax;
    private SeekBar.OnSeekBarChangeListener vertSpeedMaxSeekListener;
    private ViewPager viewPager;
    private View[] wifiOnlyGroup;
    private SeekBar.OnSeekBarChangeListener yawSpeedMaxSeekListener;
    private TextView[] motorType = {null, null, null, null};
    private TextView[] motorHardVersion = {null, null, null, null};
    private TextView[] motorSoftVersion = {null, null, null, null};
    private String INTERFACE_OPACITY_DIMENTION = " %";

    public SettingsViewController(Context context, LayoutInflater inflater, ViewGroup container, DroneConfig.EDroneVersion droneVersion, boolean magnetoAvailable) {
        int[] pageIds;
        int ardronePageIdx;
        int flightPageIdx;
        int devicePageIdx;
        int aboutPageIdx;
        this.TILT_DIMENTION = " °";
        this.YAW_SPEED_MAX_DIMENTION = " °/s";
        this.VERT_SPEED_MAX_DIMENTION = " mm/s";
        this.ALTITUDE_DIMENSION = " m";
        this.res = context.getResources();
        this.inputManager = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        this.TILT_DIMENTION = " " + context.getString(R.string.degree_sign);
        this.YAW_SPEED_MAX_DIMENTION = " " + context.getString(R.string.deg_per_sec);
        this.VERT_SPEED_MAX_DIMENTION = " " + context.getString(R.string.mm_per_sec);
        this.ALTITUDE_DIMENSION = " " + context.getString(R.string.meters);
        int flipPageIdx = -1;
        switch (droneVersion) {
            case DRONE_1:
                this.titles = new ArrayList();
                this.titles.add(Integer.valueOf(R.string.PERSONAL_SETTINGS));
                this.titles.add(Integer.valueOf(R.string.FLIGHT_SETTINGS));
                this.titles.add(Integer.valueOf(R.string.PILOTING_MODE));
                this.titles.add(Integer.valueOf(R.string.STATUS));
                pageIds = new int[]{R.layout.settings_page_ardrone, R.layout.settings_page_flight, R.layout.settings_page_device, R.layout.settings_page_about};
                ardronePageIdx = 0;
                flightPageIdx = 1;
                devicePageIdx = 2;
                aboutPageIdx = 3;
                break;
            case DRONE_2:
                this.titles = new ArrayList();
                this.titles.add(Integer.valueOf(R.string.PERSONAL_SETTINGS));
                this.titles.add(Integer.valueOf(R.string.PERSONAL_SETTINGS));
                this.titles.add(Integer.valueOf(R.string.FLIGHT_SETTINGS));
                this.titles.add(Integer.valueOf(R.string.PILOTING_MODE));
                this.titles.add(Integer.valueOf(R.string.STATUS));
                pageIds = new int[5];
                pageIds[0] = R.layout.ff2_settings_page_ardrone;
                pageIds[1] = R.layout.ff2_settings_page_flip;
                pageIds[2] = R.layout.settings_page_flight;
                pageIds[3] = magnetoAvailable ? R.layout.ff2_settings_page_device : R.layout.settings_page_device;
                pageIds[4] = R.layout.settings_page_about;
                ardronePageIdx = 0;
                flipPageIdx = 1;
                flightPageIdx = 2;
                devicePageIdx = 3;
                aboutPageIdx = 4;
                break;
            default:
                throw new IllegalStateException("Can't determine drone version");
        }
        this.settingsViews = initializePages(inflater, pageIds, droneVersion);
        boolean tabletLayout = this.settingsViews.get(ardronePageIdx).findViewById(R.id.toggleLoopingEnabled) != null;
        if (tabletLayout) {
            this.settingsViews.remove(flipPageIdx);
            this.titles.remove(flipPageIdx);
            ardronePageIdx = 0;
            flightPageIdx = 1;
            devicePageIdx = 2;
            aboutPageIdx = 3;
        }
        TextView lblTiltMax = (TextView) this.settingsViews.get(flightPageIdx).findViewById(R.id.labelTiltMax);
        String tiltMaxText = lblTiltMax.getText().toString();
        if (tiltMaxText.indexOf("{device}") != -1) {
            lblTiltMax.setText(tiltMaxText.replace("{device}", Build.MANUFACTURER.toUpperCase()));
        }
        this.toggleJoypadMode = (CheckBox) this.settingsViews.get(devicePageIdx).findViewById(R.id.toggleAcceleroDisabled);
        this.toggleAbsoluteControl = (CheckBox) this.settingsViews.get(devicePageIdx).findViewById(R.id.toggleAbsoluteControl);
        this.toggleLeftHanded = (CheckBox) this.settingsViews.get(devicePageIdx).findViewById(R.id.toggleLeftHanded);
        this.toggleVideoOnUsb = (CheckBox) this.settingsViews.get(ardronePageIdx).findViewById(R.id.toggleUsbRecord);
        if (this.toggleVideoOnUsb != null) { // recordings are made on the phone
            this.toggleVideoOnUsb.setVisibility(View.GONE);
            this.settingsViews.get(ardronePageIdx).findViewById(R.id.textView4).setVisibility(View.GONE);
        }
        if (droneVersion == DroneConfig.EDroneVersion.DRONE_2) {
            int flipConfigPageidx = tabletLayout ? ardronePageIdx : flipPageIdx;
            this.toggleFlipEnabled = (CheckBox) this.settingsViews.get(flipConfigPageidx).findViewById(R.id.toggleLoopingEnabled);
            this.rgFlipOrientation = (RadioGroup) this.settingsViews.get(flipConfigPageidx).findViewById(R.id.settings_radiogroup_flip_direction_ref);
            this.rbFlipLeft = (RadioButton) this.settingsViews.get(flipConfigPageidx).findViewById(R.id.settings_radioitem_flip_left);
            this.rbFlipRight = (RadioButton) this.settingsViews.get(flipConfigPageidx).findViewById(R.id.settings_radioitem_flip_right);
            this.rbFlipForward = (RadioButton) this.settingsViews.get(flipConfigPageidx).findViewById(R.id.settings_radioitem_flip_front);
            this.rbFlipBackward = (RadioButton) this.settingsViews.get(flipConfigPageidx).findViewById(R.id.settings_radioitem_flip_back);
        }
        this.toggleOutdoorFlight = (CheckBox) this.settingsViews.get(flightPageIdx).findViewById(R.id.toggleOutdoorFlight);
        this.toggleOutdoorHull = (CheckBox) this.settingsViews.get(flightPageIdx).findViewById(R.id.toggleOutdoorHull);
        this.togglePairing = (CheckBox) this.settingsViews.get(ardronePageIdx).findViewById(R.id.togglePairing);
        this.toggleButtons = new CheckBox[]{this.toggleJoypadMode, this.toggleAbsoluteControl, this.toggleLeftHanded, this.togglePairing, this.toggleVideoOnUsb, this.toggleFlipEnabled, this.toggleOutdoorFlight, this.toggleOutdoorHull};
        this.btnScrollLeft = container.findViewById(R.id.btnPrev);
        this.btnScrollLeft.setOnClickListener(this);
        this.btnScrollRight = container.findViewById(R.id.btnNext);
        this.btnScrollRight.setOnClickListener(this);
        View findViewById = container.findViewById(R.id.btnDefaultSettings);
        this.btnDefaultSettings = findViewById;
        View findViewById2 = container.findViewById(R.id.btnFlatTrim);
        this.btnFlatTrim = findViewById2;
        View findViewById3 = this.settingsViews.get(devicePageIdx).findViewById(R.id.btnCalibration);
        this.btnCalibrateMagneto = findViewById3;
        this.clickButtons = new View[]{findViewById, findViewById2, container.findViewById(R.id.btnBack), findViewById3};
        this.txtTitle = (TextView) container.findViewById(R.id.txtTitle);
        this.txtDeviceTiltMaxValue = (TextView) this.settingsViews.get(devicePageIdx).findViewById(R.id.txtDeviceTiltMax);
        this.txtInterfaceOpacityValue = (TextView) this.settingsViews.get(ardronePageIdx).findViewById(R.id.textInterfaceOpacityValue);
        this.txtRotationSpeedMax = (TextView) this.settingsViews.get(flightPageIdx).findViewById(R.id.txtYawSpeedMax);
        this.txtVerticalSpeedMax = (TextView) this.settingsViews.get(flightPageIdx).findViewById(R.id.txtVerticalSpeedMax);
        this.txtTilt = (TextView) this.settingsViews.get(flightPageIdx).findViewById(R.id.txtTiltMax);
        this.txtAltitudeLimit = (TextView) this.settingsViews.get(flightPageIdx).findViewById(R.id.txtAltitudeLimit);
        this.txtDroneSoftVersion = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textDroneSoftwareVersion);
        this.txtDroneHardVersion = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textDroneHardwareVersion);
        this.txtInertialHardVersion = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textInertialHardware);
        this.txtInertialSoftVersion = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textInertialSoftwareVersion);
        this.motorType[0] = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textMotor1Type);
        this.motorType[1] = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textMotor2Type);
        this.motorType[2] = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textMotor3Type);
        this.motorType[3] = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textMotor4Type);
        this.motorSoftVersion[0] = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textMotor1Software);
        this.motorSoftVersion[1] = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textMotor2Software);
        this.motorSoftVersion[2] = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textMotor3Software);
        this.motorSoftVersion[3] = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textMotor4Software);
        this.motorHardVersion[0] = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textMotor1Hardware);
        this.motorHardVersion[1] = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textMotor2Hardware);
        this.motorHardVersion[2] = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textMotor3Hardware);
        this.motorHardVersion[3] = (TextView) this.settingsViews.get(aboutPageIdx).findViewById(R.id.textMotor4Hardware);
        this.editNetworkName = (EditText) this.settingsViews.get(ardronePageIdx).findViewById(R.id.editNetworkName);
        if (Build.MODEL.equals("Kindle Fire")) {
            this.editNetworkName.setImeOptions(2);
        }
        this.seekDeviceTiltMax = (SeekBar) this.settingsViews.get(devicePageIdx).findViewById(R.id.seekDeviceTiltMax);
        this.seekInterfaceOpacity = (SeekBar) this.settingsViews.get(ardronePageIdx).findViewById(R.id.seekInterfaceOpacity);
        this.seekYawSpeedMax = (SeekBar) this.settingsViews.get(flightPageIdx).findViewById(R.id.seekYawSpeedMax);
        this.seekVertSpeedMax = (SeekBar) this.settingsViews.get(flightPageIdx).findViewById(R.id.seekVerticalSpeedMax);
        this.seekTilt = (SeekBar) this.settingsViews.get(flightPageIdx).findViewById(R.id.seekTiltMax);
        this.seekAltitudeLimit = (SeekBar) this.settingsViews.get(flightPageIdx).findViewById(R.id.seekAltitudeLimit);
        if (this.seekDeviceTiltMax != null) {
            this.seekDeviceTiltMax.setMax(45);
        }
        if (this.seekInterfaceOpacity != null) {
            this.seekInterfaceOpacity.setMax(100);
        }
        if (this.seekYawSpeedMax != null) {
            this.seekYawSpeedMax.setMax(310);
        }
        if (this.seekVertSpeedMax != null) {
            this.seekVertSpeedMax.setMax(1800);
        }
        if (this.seekTilt != null) {
            this.seekTilt.setMax(25);
        }
        if (this.seekAltitudeLimit != null) {
            this.seekAltitudeLimit.setMax(97);
        }
        this.acceleroOnlyGroup = new View[]{this.toggleJoypadMode, this.seekDeviceTiltMax};
        this.magnetoOnlyGroup = new View[]{this.toggleAbsoluteControl};
        this.flyingOnlyGroup = new View[]{this.btnCalibrateMagneto};
        this.landedOnlyGroup = new View[]{this.btnFlatTrim};
        this.wifiOnlyGroup = new View[]{this.togglePairing};
        this.connectedOnlyGroup = new View[]{this.btnDefaultSettings, this.btnFlatTrim, this.btnCalibrateMagneto, this.togglePairing, this.toggleVideoOnUsb, this.toggleOutdoorFlight, this.toggleOutdoorHull, this.seekAltitudeLimit, this.seekTilt, this.seekVertSpeedMax, this.seekYawSpeedMax};
        initListeners();
        hideTouchScreenOnlyOptions(context, ardronePageIdx, devicePageIdx);
        this.viewPager = (ViewPager) container.findViewById(R.id.viewPager);
        this.viewPager.setAdapter(new SettingsViewAdapter(this.settingsViews));
        ViewPagerIndicator viewPagerIndicator = (ViewPagerIndicator) container.findViewById(R.id.pageIndicator);
        viewPagerIndicator.setViewPager(this.viewPager);
        viewPagerIndicator.setOnPageChangeListener(this);
    }

    private void hideTouchScreenOnlyOptions(Context context, int ardronePageIdx, int devicePageIdx) {
        if (!SystemUtils.hasTouchScreen(context)) {
            if (!SystemUtils.isMoverioGlasses()) {
                View view = this.settingsViews.get(ardronePageIdx).findViewById(R.id.settings_page_ardrone_label_interfaceOpacity);
                view.setVisibility(View.GONE);
                View view2 = this.settingsViews.get(ardronePageIdx).findViewById(R.id.textInterfaceOpacityValue);
                view2.setVisibility(View.GONE);
                this.seekInterfaceOpacity.setVisibility(View.GONE);
            }
            View view3 = this.settingsViews.get(devicePageIdx).findViewById(R.id.settings_label_joypadMode);
            view3.setVisibility(View.GONE);
            this.toggleJoypadMode.setVisibility(View.GONE);
        }
    }

    private List<View> initializePages(LayoutInflater inflater, int[] pageIds, DroneConfig.EDroneVersion version) {
        ArrayList<View> result = new ArrayList<>(pageIds.length);
        for (int i : pageIds) {
            View view = inflater.inflate(i, (ViewGroup) null);
            FontUtils.applyFont(inflater.getContext(), (ViewGroup) view);
            result.add(view);
        }
        return result;
    }

    private void initListeners() {
        this.tiltMaxSeekListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (SettingsViewController.this.globalOnSeekChangedListener != null) {
                    SettingsViewController.this.globalOnSeekChangedListener.onChanged(seekBar, seekBar.getProgress());
                }
            }

            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                SettingsViewController.this.safeSetText(SettingsViewController.this.txtDeviceTiltMaxValue, "" + (progress + 5) + SettingsViewController.this.TILT_DIMENTION);
            }
        };
        this.interfaceOpacitySeekListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (SettingsViewController.this.globalOnSeekChangedListener != null) {
                    SettingsViewController.this.globalOnSeekChangedListener.onChanged(seekBar, seekBar.getProgress());
                }
            }

            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                SettingsViewController.this.safeSetText(SettingsViewController.this.txtInterfaceOpacityValue, "" + (progress + 0) + SettingsViewController.this.INTERFACE_OPACITY_DIMENTION);
            }
        };
        this.yawSpeedMaxSeekListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (SettingsViewController.this.globalOnSeekChangedListener != null) {
                    SettingsViewController.this.globalOnSeekChangedListener.onChanged(seekBar, seekBar.getProgress());
                }
            }

            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                SettingsViewController.this.safeSetText(SettingsViewController.this.txtRotationSpeedMax, "" + (progress + 40) + SettingsViewController.this.YAW_SPEED_MAX_DIMENTION);
            }
        };
        this.vertSpeedMaxSeekListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (SettingsViewController.this.globalOnSeekChangedListener != null) {
                    SettingsViewController.this.globalOnSeekChangedListener.onChanged(seekBar, seekBar.getProgress());
                }
            }

            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                SettingsViewController.this.safeSetText(SettingsViewController.this.txtVerticalSpeedMax, "" + (progress + DroneConfig.VERT_SPEED_MIN) + SettingsViewController.this.VERT_SPEED_MAX_DIMENTION);
            }
        };
        this.tiltSeekListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (SettingsViewController.this.globalOnSeekChangedListener != null) {
                    SettingsViewController.this.globalOnSeekChangedListener.onChanged(seekBar, seekBar.getProgress());
                }
            }

            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                SettingsViewController.this.safeSetText(SettingsViewController.this.txtTilt, "" + (progress + 5) + SettingsViewController.this.TILT_DIMENTION);
            }
        };
        this.altitudeLimitSeekListener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (SettingsViewController.this.globalOnSeekChangedListener != null) {
                    SettingsViewController.this.globalOnSeekChangedListener.onChanged(seekBar, seekBar.getProgress());
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                SettingsViewController.this.safeSetText(SettingsViewController.this.txtAltitudeLimit, "" + (progress + 3) + SettingsViewController.this.ALTITUDE_DIMENSION);
            }
        };
    }

    public void setNetworkNameOnEditorActionListener(TextView.OnEditorActionListener listener) {
        this.editNetworkNameActionListener = listener;
        this.editNetworkName.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                SettingsViewController.this.inputManager.hideSoftInputFromWindow(v.getWindowToken(), 0);
                SettingsViewController.this.setNetworkNameFocusable(false);
                if (SettingsViewController.this.editNetworkNameActionListener != null) {
                    return SettingsViewController.this.editNetworkNameActionListener.onEditorAction(v, actionId, event);
                }
                return false;
            }
        });
        this.editNetworkName.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == 0) {
                    v.setFocusableInTouchMode(true);
                    return false;
                }
                return false;
            }
        });
    }

    public void setToggleButtonsCheckedListener(CompoundButton.OnCheckedChangeListener listener) {
        this.globalOnCheckedChangeListener = listener;
        for (int i = 0; i < this.toggleButtons.length; i++) {
            CheckBox button = this.toggleButtons[i];
            if (button != null) {
                button.setOnCheckedChangeListener(this.globalOnCheckedChangeListener);
            }
        }
    }

    public void setRadioButtonsCheckedListener(RadioGroup.OnCheckedChangeListener listener) {
        if (this.rgFlipOrientation != null) {
            this.rgFlipOrientation.setOnCheckedChangeListener(listener);
        }
    }

    public void setSeekBarsOnChangeListener(OnSeekChangedListener listener) {
        this.globalOnSeekChangedListener = listener;
    }

    public void setAcceleroDisabledChecked(boolean checked) {
        if (this.toggleJoypadMode != null) {
            this.toggleJoypadMode.setChecked(checked);
        }
    }

    public void setAcceleroDisabledEnabled(boolean enabled) {
        if (this.toggleJoypadMode != null) {
            this.toggleJoypadMode.setEnabled(enabled);
        }
    }

    public boolean isAcceleroDisabledChecked() {
        if (this.toggleJoypadMode != null) {
            return this.toggleJoypadMode.isChecked();
        }
        Log.w(TAG, "Toggle button toggleAccelero is null");
        return false;
    }

    public void setAbsoluteControlChecked(boolean checked) {
        if (this.toggleAbsoluteControl != null) {
            this.toggleAbsoluteControl.setChecked(checked);
        }
    }

    public boolean isAbsoluteControlChecked() {
        return this.toggleAbsoluteControl.isChecked();
    }

    public void setLeftHandedChecked(boolean checked) {
        if (this.toggleLeftHanded != null) {
            this.toggleLeftHanded.setChecked(checked);
        }
    }

    public boolean isLeftHandedChecked() {
        if (this.toggleLeftHanded != null) {
            return this.toggleLeftHanded.isChecked();
        }
        Log.w(TAG, "Toggle button toggleLeftHanded is null");
        return false;
    }

    public void setTiltMax(int tiltMax) {
        if (tiltMax < 5 || tiltMax > 50) {
        }
        if (this.txtDeviceTiltMaxValue != null) {
            this.txtDeviceTiltMaxValue.setText("" + tiltMax + this.TILT_DIMENTION);
        }
        if (this.seekDeviceTiltMax != null) {
            this.seekDeviceTiltMax.setOnSeekBarChangeListener(null);
            this.seekDeviceTiltMax.setProgress(tiltMax - 5);
            this.seekDeviceTiltMax.setOnSeekBarChangeListener(this.tiltMaxSeekListener);
        }
    }

    public int getTiltMax() {
        return this.seekDeviceTiltMax.getProgress() + 5;
    }

    public void setAltitudeLimit(int altitude) {
        if (altitude < 3 || altitude > 100) {
            throw new IllegalArgumentException("Wrong altitude");
        }
        if (this.txtAltitudeLimit != null) {
            this.txtAltitudeLimit.setText("" + altitude + this.ALTITUDE_DIMENSION);
        }
        if (this.seekAltitudeLimit != null) {
            this.seekAltitudeLimit.setOnSeekBarChangeListener(null);
            this.seekAltitudeLimit.setProgress(altitude - 3);
            this.seekAltitudeLimit.setOnSeekBarChangeListener(this.altitudeLimitSeekListener);
        }
    }

    public int getAltitudeLimit() {
        return this.seekAltitudeLimit.getProgress() + 3;
    }

    public void setInterfaceOpacity(int opacity) {
        if (opacity < 0 || opacity > 100) {
            throw new IllegalArgumentException();
        }
        if (this.txtInterfaceOpacityValue != null) {
            this.txtInterfaceOpacityValue.setText("" + opacity + this.INTERFACE_OPACITY_DIMENTION);
        }
        if (this.seekInterfaceOpacity != null) {
            this.seekInterfaceOpacity.setOnSeekBarChangeListener(null);
            this.seekInterfaceOpacity.setProgress(opacity + 0);
            this.seekInterfaceOpacity.setOnSeekBarChangeListener(this.interfaceOpacitySeekListener);
        }
    }

    public int getInterfaceOpacity() {
        return this.seekInterfaceOpacity.getProgress() + 0;
    }

    public void setYawSpeedMax(int speed) {
        if (speed < 40 || speed > 350) {
            Log.e(TAG, "Yaw exceeds bounds. Yaw: " + speed);
            if (speed > 350) {
                speed = DroneConfig.YAW_MAX;
            } else {
                speed = 40;
            }
        }
        safeSetText(this.txtRotationSpeedMax, "" + speed + this.YAW_SPEED_MAX_DIMENTION);
        if (this.seekYawSpeedMax != null) {
            this.seekYawSpeedMax.setOnSeekBarChangeListener(null);
            this.seekYawSpeedMax.setProgress(speed - 40);
            this.seekYawSpeedMax.setOnSeekBarChangeListener(this.yawSpeedMaxSeekListener);
        }
    }

    public int getYawSpeedMax() {
        if (this.seekYawSpeedMax != null) {
            return this.seekYawSpeedMax.getProgress() + 40;
        }
        return 40;
    }

    public void setVerticalSpeedMax(int speed) {
        if (speed < 200 || speed > 2000) {
            throw new IllegalArgumentException();
        }
        safeSetText(this.txtVerticalSpeedMax, "" + speed + this.VERT_SPEED_MAX_DIMENTION);
        if (this.seekVertSpeedMax != null) {
            this.seekVertSpeedMax.setOnSeekBarChangeListener(null);
            this.seekVertSpeedMax.setProgress(speed - 200);
            this.seekVertSpeedMax.setOnSeekBarChangeListener(this.vertSpeedMaxSeekListener);
        }
    }

    public int getVerticalSpeedMax() {
        return this.seekVertSpeedMax != null ? this.seekVertSpeedMax.getProgress() + DroneConfig.VERT_SPEED_MIN : DroneConfig.VERT_SPEED_MIN;
    }

    public void setTilt(int tilt) {
        if (tilt < 5 || tilt > 30) {
            if (tilt < 5) {
                tilt = 5;
            } else {
                tilt = 30;
            }
        }
        safeSetText(this.txtTilt, "" + tilt + this.TILT_DIMENTION);
        if (this.seekTilt != null) {
            this.seekTilt.setOnSeekBarChangeListener(null);
            this.seekTilt.setProgress(tilt - 5);
            this.seekTilt.setOnSeekBarChangeListener(this.tiltSeekListener);
        }
    }

    public int getTilt() {
        if (this.seekTilt != null) {
            return this.seekTilt.getProgress() + 5;
        }
        return 5;
    }

    public void setDroneVersion(String hardwareVersion, String softwareVersion) {
        safeSetText(this.txtDroneHardVersion, hardwareVersion);
        safeSetText(this.txtDroneSoftVersion, softwareVersion);
    }

    public void setInertialVersion(String inertialHardwareVersion, String inertialSoftwareVersion) {
        if (inertialHardwareVersion != null) {
            TextView textView = this.txtInertialHardVersion;
            if (inertialHardwareVersion.length() <= 0) {
                inertialHardwareVersion = "0.0";
            }
            safeSetText(textView, inertialHardwareVersion);
        } else {
            this.txtInertialHardVersion.setText("0.0");
        }
        if (inertialSoftwareVersion != null) {
            TextView textView2 = this.txtInertialSoftVersion;
            if (inertialSoftwareVersion.length() <= 0) {
                inertialSoftwareVersion = "0.0";
            }
            safeSetText(textView2, inertialSoftwareVersion);
            return;
        }
        this.txtInertialHardVersion.setText("0.0");
    }

    public void setMotorVersion(int motorIdx, String type, String hardVersion, String softVersion) {
        safeSetText(this.motorType[motorIdx], type);
        safeSetText(this.motorHardVersion[motorIdx], hardVersion);
        safeSetText(this.motorSoftVersion[motorIdx], softVersion);
    }

    public void setNetworkName(String networkName) {
        this.editNetworkName.setText(networkName);
    }

    public void setNetworkNameFocusable(boolean b) {
        this.editNetworkName.setFocusableInTouchMode(b);
        if (!b) {
            this.editNetworkName.clearFocus();
        }
    }

    public String getNetworkName() {
        return this.editNetworkName.getText().toString();
    }

    public void setPairing(boolean checked) {
        this.togglePairing.setChecked(checked);
    }

    public boolean isPairingChecked() {
        return this.togglePairing.isChecked();
    }

    public void setAceMode(boolean checked) {
    }

    public void setAceModeEnabled(boolean enabled) {
    }

    public boolean isAceModeChecked() {
        return false;
    }

    public void setAdaptiveVideo(boolean checked) {
    }

    public boolean isAdapriveVideoChecked() {
        return false;
    }

    public void setOutdoorHull(boolean checked) {
        this.toggleOutdoorHull.setChecked(checked);
    }

    public boolean isOutdoorHullChecked() {
        return this.toggleOutdoorHull.isChecked();
    }

    public void setOutdoorFlight(boolean checked) {
        this.toggleOutdoorFlight.setChecked(checked);
    }

    public boolean isOutdoorFlightChecked() {
        return this.toggleOutdoorFlight.isChecked();
    }

    public void setOutdoorFlightControlsEnabled(boolean enabled) {
        if (this.connected) {
            this.toggleOutdoorFlight.setEnabled(enabled);
            this.seekYawSpeedMax.setEnabled(enabled);
            this.seekVertSpeedMax.setEnabled(enabled);
            this.seekTilt.setEnabled(enabled);
        }
    }

    public void setButtonsEnabled(boolean enabled) {
        this.editNetworkName.setEnabled(enabled);
        View[] arr$ = this.clickButtons;
        for (View btn : arr$) {
            if (btn != null && btn.getId() != R.id.btnCalibration) {
                btn.setEnabled(enabled);
            }
        }
    }

    public void safeSetText(TextView view, String text) {
        if (view != null) {
            view.setText(text);
        }
    }

    public void setButtonsOnClickListener(View.OnClickListener listener) {
        View[] arr$ = this.clickButtons;
        for (View button : arr$) {
            if (button != null) {
                button.setOnClickListener(listener);
            }
        }
    }

    @Override
    public void onPageScrollStateChanged(int state) {
    }

    @Override
    public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
    }

    @Override
    public void onPageSelected(int position) {
        if (position == 0 && this.btnScrollLeft.getVisibility() != View.INVISIBLE) {
            this.btnScrollLeft.setVisibility(View.INVISIBLE);
        } else if (this.btnScrollLeft.getVisibility() != View.VISIBLE) {
            this.btnScrollLeft.setVisibility(View.VISIBLE);
        }
        if (this.btnScrollRight.getVisibility() != View.INVISIBLE && position == this.viewPager.getAdapter().getCount() - 1) {
            this.btnScrollRight.setVisibility(View.INVISIBLE);
        } else if (this.btnScrollRight.getVisibility() != View.VISIBLE) {
            this.btnScrollRight.setVisibility(View.VISIBLE);
        }
        this.txtTitle.setText(this.res.getString(this.titles.get(position).intValue()));
        if (this.editNetworkName != null) {
            InputMethodManager imm = (InputMethodManager) this.editNetworkName.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(this.editNetworkName.getWindowToken(), 0);
        }
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.btnPrev:
                this.viewPager.setCurrentItem(this.viewPager.getCurrentItem() - 1, true);
                return;
            case R.id.btnNext:
                this.viewPager.setCurrentItem(this.viewPager.getCurrentItem() + 1, true);
                return;
            default:
                return;
        }
    }

    public void setFlipEnabled(boolean loopingEnabled) {
        if (this.toggleFlipEnabled != null) {
            this.toggleFlipEnabled.setChecked(loopingEnabled);
        }
    }

    public void setFlipOrientation(DroneControlService.DroneFlipDirection orientation) {
        switch (orientation) {
            case LEFT:
                if (this.rbFlipLeft != null) {
                    this.rbFlipLeft.setChecked(true);
                    return;
                }
                return;
            case RIGHT:
                if (this.rbFlipRight != null) {
                    this.rbFlipRight.setChecked(true);
                    return;
                }
                return;
            case FRONT:
                if (this.rbFlipForward != null) {
                    this.rbFlipForward.setChecked(true);
                    return;
                }
                return;
            case BACK:
                if (this.rbFlipBackward != null) {
                    this.rbFlipBackward.setChecked(true);
                    return;
                }
                return;
            default:
                return;
        }
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    public void setIsOnWifi(boolean onWifi) {
        this.onWifi = onWifi;
    }

    public void setAcceleroAvailable(boolean available) {
        this.accelAvailable = available;
    }

    public void setMagnetoAvailable(boolean available) {
        this.magnetoAvailable = available;
    }

    public void setFlying(boolean flying) {
        this.flying = flying;
    }

    public void enableAvailableSettings() {
        setGroupEnabled(this.connectedOnlyGroup, this.connected, false);
        setGroupEnabled(this.wifiOnlyGroup, this.onWifi, true);
        setGroupEnabled(this.landedOnlyGroup, this.flying ? false : true, true);
        setGroupEnabled(this.flyingOnlyGroup, this.flying, true);
        setGroupEnabled(this.acceleroOnlyGroup, this.accelAvailable, true);
        setGroupEnabled(this.magnetoOnlyGroup, this.magnetoAvailable, true);
        setGroupVisible(this.magnetoOnlyGroup, this.magnetoAvailable);
    }

    public void disableControlsThatRequireDroneConnection() {
        setGroupEnabled(this.connectedOnlyGroup, false, false);
    }

    private void setGroupEnabled(View[] group, boolean enabled, boolean disableOnly) {
        for (View v : group) {
            if (v != null) {
                if (disableOnly && !enabled && v.isEnabled()) {
                    v.setEnabled(enabled);
                } else if (!disableOnly) {
                    v.setEnabled(enabled);
                }
            }
        }
    }

    private void setGroupVisible(View[] group, boolean visible) {
        for (View v : group) {
            if (v != null) {
                v.setVisibility(visible ? View.VISIBLE : View.GONE);
            }
        }
    }
}

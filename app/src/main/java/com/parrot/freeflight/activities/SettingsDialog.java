package com.parrot.freeflight.activities;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.IntentFilter;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import androidx.fragment.app.DialogFragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import com.parrot.freeflight.FreeFlightApplication;
import com.parrot.freeflight.R;
import com.parrot.freeflight.drone.DroneConfig;
import com.parrot.freeflight.receivers.DroneConfigChangedReceiver;
import com.parrot.freeflight.receivers.DroneConfigChangedReceiverDelegate;
import com.parrot.freeflight.service.DroneControlService;
import com.parrot.freeflight.settings.ApplicationSettings;
import com.parrot.freeflight.ui.ScreenEdges;
import com.parrot.freeflight.ui.SettingsDialogDelegate;
import com.parrot.freeflight.ui.SettingsViewController;
import com.parrot.freeflight.ui.listeners.OnSeekChangedListener;
import com.parrot.freeflight.utils.FontUtils;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SettingsDialog extends DialogFragment implements CompoundButton.OnCheckedChangeListener, OnSeekChangedListener, TextView.OnEditorActionListener, RadioGroup.OnCheckedChangeListener, View.OnClickListener, DroneConfigChangedReceiverDelegate {
    public static final int RESULT_CLOSE_APP = 1;
    public static final int RESULT_OK = 0;
    private static final String TAG = SettingsDialog.class.getSimpleName();
    private boolean acceleroAvailable;
    private ApplicationSettings appSettings;
    private DroneConfigChangedReceiver configChangedReceiver;
    private Context context;
    private SettingsDialogDelegate delegate;
    private DroneConfig droneSettings;
    private AsyncTask<ApplicationSettings, Integer, Boolean> loadSettingsTask;
    private DroneControlService mService;
    private boolean magnetoAvailable;
    private SettingsViewController view;

    /** Only for the framework; the flight screen never restores an old dialog. */
    public SettingsDialog() {
    }

    public SettingsDialog(Context context, SettingsDialogDelegate delegate, DroneControlService service, boolean magnetoAvailable) {
        this.delegate = delegate;
        this.magnetoAvailable = magnetoAvailable;
        this.mService = service;
        this.context = context;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.configChangedReceiver = new DroneConfigChangedReceiver(this);
        setStyle(DialogFragment.STYLE_NO_TITLE, R.style.FreeFlightTheme_SettingsScreen);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        ViewGroup v = (ViewGroup) inflater.inflate(R.layout.ff2_settings_screen, container, false);
        FontUtils.applyFont((Context) getActivity(), v);
        this.view = new SettingsViewController(getActivity(), inflater, v, this.mService.getDroneVersion(), this.magnetoAvailable);
        if (this.delegate != null) {
            this.delegate.prepareDialog(this);
        }
        getDialog().getWindow().setSoftInputMode(32);
        ScreenEdges.fillDisplay(getDialog().getWindow());
        ScreenEdges.hideSystemBars(getDialog().getWindow());
        ScreenEdges.watch(v, (left, right) -> {
            // the rows, not the page, so that the coloured bars reach the sides of the display
            for (int i = 0; i < v.getChildCount(); i++) {
                v.getChildAt(i).setPadding(left, 0, right, 0);
            }
        });
        return v;
    }

    @Override
    public void onStart() {
        super.onStart();
        this.droneSettings = this.mService.getDroneConfig();
        LocalBroadcastManager.getInstance(this.mService.getApplicationContext()).registerReceiver(this.configChangedReceiver, new IntentFilter(DroneControlService.DRONE_CONFIG_STATE_CHANGED_ACTION));
        loadSettings();
    }

    @Override
    public void onStop() {
        LocalBroadcastManager.getInstance(this.mService.getApplicationContext()).unregisterReceiver(this.configChangedReceiver);
        if (this.loadSettingsTask != null) {
            this.loadSettingsTask.cancel(true);
        }
        super.onStop();
    }

    public void onOkClicked(View v) {
        dismiss();
    }

    @Override
    public void onDismiss(DialogInterface dialog) {
        super.onDismiss(dialog);
        if (this.delegate != null) {
            this.delegate.onDismissed(this);
        }
    }

    private void initListeners() {
        this.view.setToggleButtonsCheckedListener(this);
        this.view.setSeekBarsOnChangeListener(this);
        this.view.setNetworkNameOnEditorActionListener(this);
        this.view.setRadioButtonsCheckedListener(this);
        this.view.setButtonsOnClickListener(this);
    }

    private void loadSettings() {
        this.appSettings = ((FreeFlightApplication) this.mService.getApplicationContext()).getAppSettings();
        fillUiControls();
        this.view.enableAvailableSettings();
        initListeners();
    }

    protected void fillUiControls() {
        this.view.setLeftHandedChecked(this.appSettings.isLeftHanded());
        if (this.appSettings.isCombinedControlForced()) {
            this.view.setAceMode(true);
            this.view.setAceModeEnabled(false);
        }
        ApplicationSettings.ControlMode mode = this.appSettings.getControlMode();
        this.view.setAceMode(mode == ApplicationSettings.ControlMode.ACE_MODE);
        this.view.setAcceleroDisabledChecked((mode == ApplicationSettings.ControlMode.ACCELERO_MODE || mode == ApplicationSettings.ControlMode.ACE_MODE) ? false : true);
        this.view.setAcceleroDisabledEnabled(mode != ApplicationSettings.ControlMode.ACE_MODE);
        this.view.setAbsoluteControlChecked(this.appSettings.isAbsoluteControlEnabled());
        this.view.setFlipEnabled(this.appSettings.isFlipEnabled());
        this.view.setFlipOrientation(this.appSettings.getFlipDirection());
        this.view.setInterfaceOpacity(this.appSettings.getInterfaceOpacity());
        this.view.setYawSpeedMax(40);
        this.view.setVerticalSpeedMax(DroneConfig.VERT_SPEED_MIN);
        this.view.setTilt(5);
        if (this.mService != null) {
            this.droneSettings = this.mService.getDroneConfig();
            if (this.droneSettings != null) {
                this.view.setDroneVersion(this.droneSettings.getHardwareVersion(), this.droneSettings.getSoftwareVersion());
                this.view.setInertialVersion(this.droneSettings.getInertialHardwareVersion(), this.droneSettings.getInertialSoftwareVersion());
                this.view.setMotorVersion(0, this.droneSettings.getMotorVendor(1), this.droneSettings.getMotorHardVersion(1), this.droneSettings.getMotorSoftVersion(1));
                this.view.setMotorVersion(1, this.droneSettings.getMotorVendor(2), this.droneSettings.getMotorHardVersion(2), this.droneSettings.getMotorSoftVersion(2));
                this.view.setMotorVersion(2, this.droneSettings.getMotorVendor(3), this.droneSettings.getMotorHardVersion(3), this.droneSettings.getMotorSoftVersion(3));
                this.view.setMotorVersion(3, this.droneSettings.getMotorVendor(4), this.droneSettings.getMotorHardVersion(4), this.droneSettings.getMotorSoftVersion(4));
                this.view.setPairing(this.droneSettings.isPaired());
                this.view.setNetworkName(this.droneSettings.getNetworkName());
                this.view.setAltitudeLimit(this.droneSettings.getAltitudeLimit());
                this.view.setAdaptiveVideo(this.droneSettings.isAdaptiveVideo());
                this.view.setOutdoorHull(this.droneSettings.isOutdoorHull());
                this.view.setOutdoorFlight(this.droneSettings.isOutdoorFlight());
                this.view.setYawSpeedMax(this.droneSettings.getYawSpeedMax());
                this.view.setVerticalSpeedMax(this.droneSettings.getVertSpeedMax());
                this.view.setTilt(this.droneSettings.getTilt());
                this.view.setTiltMax(this.droneSettings.getDeviceTiltMax());
                return;
            }
            Log.w(TAG, "Can't get drone's configuration.");
        }
    }

    public void onDefaultSettingsClicked(View v) {
        this.view.disableControlsThatRequireDroneConnection();
        AsyncTask<Integer, Integer, Boolean> resetSettingsTask = new AsyncTask<Integer, Integer, Boolean>() {
            @Override
            public Boolean doInBackground(Integer... params) {
                SettingsDialog.this.appSettings.setInterfaceOpacity(50);
                if (SettingsDialog.this.appSettings.isCombinedControlForced()) {
                    SettingsDialog.this.appSettings.setControlMode(ApplicationSettings.ControlMode.ACE_MODE);
                } else if (SettingsDialog.this.acceleroAvailable) {
                    SettingsDialog.this.appSettings.setControlMode(ApplicationSettings.ControlMode.ACCELERO_MODE);
                } else {
                    SettingsDialog.this.appSettings.setControlMode(ApplicationSettings.ControlMode.NORMAL_MODE);
                }
                SettingsDialog.this.appSettings.setFlipEnabled(false);
                SettingsDialog.this.appSettings.setDroneFlipDirection(DroneControlService.DroneFlipDirection.LEFT);
                SettingsDialog.this.appSettings.setAbsoluteControlEnabled(false);
                SettingsDialog.this.appSettings.setLeftHanded(false);
                SettingsDialog.this.mService.resetConfigToDefaults();
                return Boolean.TRUE;
            }

            @Override
            public void onPostExecute(Boolean result) {
                SettingsDialog.this.fillUiControls();
                SettingsDialog.this.mService.requestConfigUpdate();
            }
        };
        resetSettingsTask.execute(new Integer[0]);
    }

    public void onFlatTrimClicked(View v) {
        this.mService.flatTrim();
    }

    @Override
    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
        switch (buttonView.getId()) {
            case R.id.togglePairing:
                if (isChecked) {
                    buttonView.setChecked(false);
                    new AlertDialog.Builder(getActivity()).setMessage(R.string.pairing_not_possible)
                            .setPositiveButton(android.R.string.ok, null).show();
                } else {
                    this.droneSettings.unpair();
                }
                return;
            case R.id.toggleLoopingEnabled:
                this.appSettings.setFlipEnabled(isChecked);
                return;
            case R.id.toggleAcceleroDisabled:
                ApplicationSettings.ControlMode controlMode = isChecked ? ApplicationSettings.ControlMode.NORMAL_MODE : ApplicationSettings.ControlMode.ACCELERO_MODE;
                this.appSettings.setControlMode(controlMode);
                this.delegate.onOptionChangedApp(this, ApplicationSettings.EAppSettingProperty.CONTROL_MODE_PROP, controlMode);
                return;
            case R.id.toggleLeftHanded:
                this.appSettings.setLeftHanded(isChecked);
                this.delegate.onOptionChangedApp(this, ApplicationSettings.EAppSettingProperty.LEFT_HANDED_PROP, Boolean.valueOf(isChecked));
                return;
            case R.id.toggleAbsoluteControl:
                this.appSettings.setAbsoluteControlEnabled(isChecked);
                this.delegate.onOptionChangedApp(this, ApplicationSettings.EAppSettingProperty.MAGNETO_ENABLED_PROP, Boolean.valueOf(isChecked));
                return;
            case R.id.toggleOutdoorHull:
                this.droneSettings.setOutdoorHull(isChecked);
                return;
            case R.id.toggleOutdoorFlight:
                this.view.setOutdoorFlightControlsEnabled(false);
                this.droneSettings.setOutdoorFlight(isChecked);
                this.mService.triggerConfigUpdate();
                return;
            case R.id.toggleAdaptiveVideo:
                this.droneSettings.setAdaptiveVideo(isChecked);
                return;
            default:
                Log.d(TAG, "Unknown button");
                return;
        }
    }

    @Override
    public void onChanged(SeekBar seek, int value) {
        switch (seek.getId()) {
            case R.id.seekInterfaceOpacity:
                this.appSettings.setInterfaceOpacity(this.view.getInterfaceOpacity());
                this.delegate.onOptionChangedApp(this, ApplicationSettings.EAppSettingProperty.INTERFACE_OPACITY_PROP, Integer.valueOf(value));
                return;
            case R.id.seekDeviceTiltMax:
                this.droneSettings.setDeviceTiltMax(this.view.getTiltMax());
                return;
            case R.id.seekAltitudeLimit:
                this.droneSettings.setAltitudeLimit(this.view.getAltitudeLimit());
                return;
            case R.id.seekVerticalSpeedMax:
                this.droneSettings.setVertSpeedMax(this.view.getVerticalSpeedMax());
                return;
            case R.id.seekYawSpeedMax:
                this.droneSettings.setYawSpeedMax(this.view.getYawSpeedMax());
                return;
            case R.id.seekTiltMax:
                this.droneSettings.setTilt(this.view.getTilt());
                return;
            default:
                return;
        }
    }

    @Override
    public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
        if (v.getId() == R.id.editNetworkName) {
            if (actionId == 3 || actionId == 6 || actionId == 2 || actionId == 0 || (event != null && event.getAction() == 0 && event.getKeyCode() == 66)) {
                String newSsid = v.getText().toString();
                if (newSsid.equals(this.droneSettings.getNetworkName())) {
                    return false;
                }
                Pattern lettersAndDigits = Pattern.compile("[a-zA-Z0-9_]*");
                Matcher matcher = lettersAndDigits.matcher(newSsid);
                if (newSsid.trim().length() == 0 || newSsid.trim().length() > 32 || !matcher.matches()) {
                    v.setText(this.droneSettings.getNetworkName());
                    AlertDialog.Builder builder = new AlertDialog.Builder(this.context);
                    builder.setMessage(R.string.the_network_name_can_only_contain_alphanumeric_characters_and_underscores_and_must_not_be_longer_than_32_characters_).setTitle(R.string.Bad_network_name).setCancelable(true).setIcon(android.R.drawable.ic_dialog_info).setNegativeButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            dialog.dismiss();
                        }
                    });
                    AlertDialog dialog = builder.create();
                    dialog.show();
                } else {
                    this.droneSettings.setNetworkName(v.getText().toString());
                    String message = this.context.getString(R.string.quit_app_reboot_drone_connect_to_network);
                    String message2 = message.replace("{device}", Build.MANUFACTURER.toUpperCase()).replace("{network}", v.getText());
                    AlertDialog.Builder builder2 = new AlertDialog.Builder(this.context);
                    builder2.setMessage(message2).setTitle(this.context.getString(R.string.your_changes_will_be_applied_after_rebooting_drone)).setCancelable(false).setIcon(android.R.drawable.ic_dialog_info).setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog2, int which) {
                            dialog2.dismiss();
                        }
                    });
                    AlertDialog dialog2 = builder2.create();
                    dialog2.show();
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public void onCheckedChanged(RadioGroup group, int checkedId) {
        switch (checkedId) {
            case R.id.settings_radioitem_flip_front:
                this.appSettings.setDroneFlipDirection(DroneControlService.DroneFlipDirection.FRONT);
                return;
            case R.id.settings_radioitem_flip_back:
                this.appSettings.setDroneFlipDirection(DroneControlService.DroneFlipDirection.BACK);
                return;
            case R.id.settings_radioitem_flip_left:
                this.appSettings.setDroneFlipDirection(DroneControlService.DroneFlipDirection.LEFT);
                return;
            case R.id.settings_radioitem_flip_right:
                this.appSettings.setDroneFlipDirection(DroneControlService.DroneFlipDirection.RIGHT);
                return;
        }
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.btnCalibration:
                onCalibrate();
                return;
            case R.id.btnBack:
                dismiss();
                return;
            case R.id.btnDefaultSettings:
                onDefaultSettingsClicked(v);
                return;
            case R.id.btnFlatTrim:
                onFlatTrimClicked(v);
                return;
            default:
                return;
        }
    }

    private void onCalibrate() {
        this.mService.calibrateMagneto();
    }

    public void setConnected(boolean connected, boolean onWifi) {
        this.view.setConnected(connected);
        this.view.setIsOnWifi(onWifi);
    }

    public void setMagnetoAvailable(boolean available) {
        this.view.setMagnetoAvailable(available);
    }

    public void setAcceleroAvailable(boolean available) {
        this.acceleroAvailable = available;
        this.view.setAcceleroAvailable(available);
    }

    public void setFlying(boolean flying) {
        this.view.setFlying(flying);
    }

    public void enableAvailableSettings() {
        this.view.enableAvailableSettings();
    }

    @Override
    public void onDroneConfigChanged() {
        fillUiControls();
        this.view.enableAvailableSettings();
    }
}

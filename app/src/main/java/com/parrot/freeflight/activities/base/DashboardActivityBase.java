package com.parrot.freeflight.activities.base;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckedTextView;
import android.widget.TextView;
import com.parrot.freeflight.R;
import com.parrot.freeflight.drone.DroneConfig;
import com.parrot.freeflight.receivers.MediaStorageReceiver;
import com.parrot.freeflight.receivers.MediaStorageReceiverDelegate;
import com.parrot.freeflight.ui.StatusBar;

@SuppressLint({"Registered"})
public class DashboardActivityBase extends ParrotActivity implements View.OnClickListener, MediaStorageReceiverDelegate {
    protected static final String TAG = "DashboardActivity";
    private AlertDialog alertDialog;
    private CheckedTextView btnAcademy;
    private CheckedTextView btnFirmwareUpdate;
    private CheckedTextView btnFreeFlight;
    private CheckedTextView btnGetYourDrone;
    private CheckedTextView btnParrotGames;
    private CheckedTextView btnPhotosVideos;
    private MediaStorageReceiver externalStorageStateReceiver;
    private StatusBar header = null;

    public enum EPhotoVideoState {
        UNKNOWN,
        READY,
        NO_MEDIA,
        NO_SDCARD
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.dashboard_screen);
        View headerView = findViewById(R.id.header_preferences);
        this.header = new StatusBar(this, headerView);
        initUI();
        initListeners();
        initBroadcastReceivers();
    }

    private void initBroadcastReceivers() {
        this.externalStorageStateReceiver = new MediaStorageReceiver(this);
    }

    private void initUI() {
        this.btnFreeFlight = (CheckedTextView) findViewById(R.id.btnFreeFlight);
        this.btnAcademy = (CheckedTextView) findViewById(R.id.btnAcademy);
        this.btnPhotosVideos = (CheckedTextView) findViewById(R.id.btnPhotosVideos);
        this.btnFirmwareUpdate = (CheckedTextView) findViewById(R.id.btnFirmwareUpdate);
        this.btnParrotGames = (CheckedTextView) findViewById(R.id.btnGames);
        this.btnGetYourDrone = (CheckedTextView) findViewById(R.id.btnGetYourDrone);
        // Parrot's servers for these are gone
        this.btnAcademy.setVisibility(View.GONE);
        this.btnFirmwareUpdate.setVisibility(View.GONE);
        this.btnParrotGames.setVisibility(View.GONE);
        this.btnGetYourDrone.setVisibility(View.GONE);
    }

    private void initListeners() {
        this.btnFreeFlight.setOnClickListener(this);
        this.btnAcademy.setOnClickListener(this);
        this.btnPhotosVideos.setOnClickListener(this);
        this.btnFirmwareUpdate.setOnClickListener(this);
        this.btnParrotGames.setOnClickListener(this);
        this.btnGetYourDrone.setOnClickListener(this);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
    }

    @Override
    public void onPause() {
        super.onPause();
        this.header.stopUpdating();
        if (this.alertDialog != null && this.alertDialog.isShowing()) {
            this.alertDialog.dismiss();
        }
        this.externalStorageStateReceiver.unregisterFromEvents(this);
    }

    @Override
    public void onResume() {
        super.onResume();
        this.header.startUpdating();
        requestUpdateButtonsState();
        this.externalStorageStateReceiver.registerForEvents(this);
    }

    public void requestUpdateButtonsState() {
        if (Looper.myLooper() == null) {
            throw new IllegalStateException("Should be called from UI thread");
        }
        this.btnFreeFlight.setChecked(isFreeFlightEnabled());
        this.btnAcademy.setChecked(isAcademyEnabled());
        this.btnPhotosVideos.setChecked(getPhotoVideoState().equals(EPhotoVideoState.READY));
        this.btnFirmwareUpdate.setChecked(isFirmwareUpdateEnabled());
        this.btnParrotGames.setChecked(isParrotGamesEnabled());
        this.btnGetYourDrone.setChecked(isGuestSpaceEnabled());
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.btnFreeFlight:
                if (!isFreeFlightEnabled() || !onStartFreeflight()) {
                    showErrorMessageForTime(v, getString(R.string.wifi_not_available_please_connect_device_to_drone), DroneConfig.VERT_SPEED_MAX);
                    return;
                }
                return;
            case R.id.btnAcademy:
                if (!isAcademyEnabled() || !onStartAcademy()) {
                    showErrorMessageForTime(v, getString(R.string.internet_connection_not_available), DroneConfig.VERT_SPEED_MAX);
                    return;
                }
                return;
            case R.id.btnPhotosVideos:
                EPhotoVideoState state = getPhotoVideoState();
                switch (state) {
                    case READY:
                        onStartPhotosVideos();
                        return;
                    case NO_MEDIA:
                        showErrorMessageForTime(v, getString(R.string.there_is_no_flight_photos_or_videos_saved_in_your_phone), DroneConfig.VERT_SPEED_MAX);
                        return;
                    case NO_SDCARD:
                        showErrorMessageForTime(v, getString(R.string.NO_SD_CARD_INSERTED), DroneConfig.VERT_SPEED_MAX);
                        return;
                    default:
                        Log.w(TAG, "Unknown media state " + state.name());
                        return;
                }
            case R.id.btnFirmwareUpdate:
                if (!isFirmwareUpdateEnabled() || !onStartFirmwareUpdate()) {
                    showErrorMessageForTime(v, getString(R.string.your_ar_drone_is_up_to_date), DroneConfig.VERT_SPEED_MAX);
                    return;
                }
                return;
            case R.id.btnGames:
                if (!isParrotGamesEnabled() || !onStartGames()) {
                    showErrorMessageForTime(v, getString(R.string.we_have_no_games_yet), DroneConfig.VERT_SPEED_MAX);
                    return;
                }
                return;
            case R.id.btnGetYourDrone:
                if (!isGuestSpaceEnabled() || !onStartGuestSpace()) {
                    showErrorMessageForTime(v, getString(R.string.not_implemented_yet), DroneConfig.VERT_SPEED_MAX);
                    return;
                }
                return;
            default:
                return;
        }
    }

    protected boolean isAcademyEnabled() {
        return false;
    }

    protected boolean isFreeFlightEnabled() {
        return false;
    }

    protected EPhotoVideoState getPhotoVideoState() {
        return EPhotoVideoState.NO_SDCARD;
    }

    @Deprecated
    protected boolean isPhotoVideosEnabled() {
        return false;
    }

    protected boolean isARDroneUpdateEnabled() {
        return false;
    }

    protected boolean isParrotGamesEnabled() {
        return false;
    }

    protected boolean isGuestSpaceEnabled() {
        return false;
    }

    protected boolean isFirmwareUpdateEnabled() {
        return false;
    }

    protected boolean onStartFreeflight() {
        return false;
    }

    protected boolean onStartAcademy() {
        return false;
    }

    protected boolean onStartPhotosVideos() {
        return false;
    }

    protected boolean onStartFirmwareUpdate() {
        return false;
    }

    protected boolean onStartGames() {
        return false;
    }

    protected boolean onStartGuestSpace() {
        return false;
    }

    private void showErrorMessageForTime(final View v, String string, int i) {
        final ViewGroup parent = (ViewGroup) v.getParent();
        final int index = parent.indexOfChild(v);
        TextView buttonNok = (TextView) v.getTag();
        if (buttonNok == null) {
            buttonNok = (TextView) inflateView(R.layout.dashboard_button_nok, parent, false);
            buttonNok.setLayoutParams(v.getLayoutParams());
            v.setTag(buttonNok);
        }
        buttonNok.setText(string);
        parent.removeView(v);
        parent.addView(buttonNok, index);
        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                parent.removeViewAt(index);
                parent.addView(v, index);
            }
        };
        parent.postDelayed(runnable, i);
    }

    public void showAlertDialog(String title, String message, final Runnable actionOnDismiss) {
        AlertDialog.Builder alertDialogBuilder = new AlertDialog.Builder(this);
        this.alertDialog = alertDialogBuilder.setTitle(title).setMessage(message).setCancelable(false).setNegativeButton(getString(android.R.string.ok), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int id) {
                dialog.dismiss();
                if (actionOnDismiss != null) {
                    actionOnDismiss.run();
                }
            }
        }).create();
        this.alertDialog.show();
    }

    public void onMediaStorageMounted() {
    }

    public void onMediaStorageUnmounted() {
    }

    @Override
    public void onMediaEject() {
    }
}

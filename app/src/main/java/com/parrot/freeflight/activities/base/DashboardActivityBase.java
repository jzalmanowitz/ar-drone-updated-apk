package com.parrot.freeflight.activities.base;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckedTextView;
import android.widget.TextView;
import com.parrot.freeflight.R;
import com.parrot.freeflight.receivers.MediaStorageReceiver;
import com.parrot.freeflight.receivers.MediaStorageReceiverDelegate;
import com.parrot.freeflight.ui.StatusBar;
import com.parrot.freeflight.utils.FontUtils;

@SuppressLint({"Registered"})
public class DashboardActivityBase extends ParrotActivity implements View.OnClickListener, MediaStorageReceiverDelegate {
    private static final int ERROR_MESSAGE_MS = 2000;
    protected static final String TAG = "DashboardActivity";
    private AlertDialog alertDialog;
    private CheckedTextView btnFreeFlight;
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

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState); // gives every text the app's own font
        TextView unofficial = findViewById(R.id.txtUnofficial);
        unofficial.setTypeface(FontUtils.TYPEFACE.pixels(this), Typeface.BOLD);
    }

    private void initBroadcastReceivers() {
        this.externalStorageStateReceiver = new MediaStorageReceiver(this);
    }

    private void initUI() {
        this.btnFreeFlight = (CheckedTextView) findViewById(R.id.btnFreeFlight);
        this.btnPhotosVideos = (CheckedTextView) findViewById(R.id.btnPhotosVideos);
    }

    private void initListeners() {
        this.btnFreeFlight.setOnClickListener(this);
        this.btnPhotosVideos.setOnClickListener(this);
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
        this.btnPhotosVideos.setChecked(getPhotoVideoState().equals(EPhotoVideoState.READY));
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.btnFreeFlight:
                if (!isFreeFlightEnabled() || !onStartFreeflight()) {
                    showErrorMessageForTime(v, getString(R.string.wifi_not_available_please_connect_device_to_drone), ERROR_MESSAGE_MS);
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
                        showErrorMessageForTime(v, getString(R.string.there_is_no_flight_photos_or_videos_saved_in_your_phone), ERROR_MESSAGE_MS);
                        return;
                    case NO_SDCARD:
                        showErrorMessageForTime(v, getString(R.string.NO_SD_CARD_INSERTED), ERROR_MESSAGE_MS);
                        return;
                    default:
                        Log.w(TAG, "Unknown media state " + state.name());
                        return;
                }
            default:
                return;
        }
    }

    protected boolean isFreeFlightEnabled() {
        return false;
    }

    protected EPhotoVideoState getPhotoVideoState() {
        return EPhotoVideoState.NO_SDCARD;
    }

    protected boolean onStartFreeflight() {
        return false;
    }

    protected boolean onStartPhotosVideos() {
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

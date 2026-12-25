package com.parrot.freeflight.ui;

import android.app.Activity;
import android.content.res.Resources;
import android.opengl.GLSurfaceView;
import android.util.Log;
import android.util.SparseIntArray;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.parrot.freeflight.R;
import com.parrot.freeflight.gestures.EnhancedGestureDetector;
import com.parrot.freeflight.ui.hud.Button;
import com.parrot.freeflight.ui.hud.Image;
import com.parrot.freeflight.ui.hud.Indicator;
import com.parrot.freeflight.ui.hud.JoystickBase;
import com.parrot.freeflight.ui.hud.Sprite;
import com.parrot.freeflight.ui.hud.Text;
import com.parrot.freeflight.ui.hud.ToggleButton;
import com.parrot.freeflight.utils.FontUtils;
import com.parrot.freeflight.video.VideoStageRenderer;
import com.parrot.freeflight.video.VideoFrames;

public class HudViewController implements View.OnTouchListener, GestureDetector.OnGestureListener {
    private static final int ALERT_ID = 3;
    private static final int BACK_BTN_ID = 18;
    private static final int BATTERY_INDICATOR_ID = 11;
    private static final int BATTERY_STATUS_LABEL_ID = 14;
    private static final int BOTTOM_BAR_ID = 6;
    private static final int CAMERA_ID = 7;
    private static final int EMERGENCY_LABEL_ID = 13;
    private static final int JOY_ID_LEFT = 1;
    private static final int JOY_ID_RIGHT = 2;
    private static final int LAND_ID = 19;
    private static final int PHOTO_ID = 9;
    private static final int RECORD_ID = 8;
    private static final int RECORD_LABEL_ID = 15;
    private static final int SETTINGS_ID = 10;
    private static final String TAG = "HudViewController";
    private static final int TAKE_OFF_ID = 4;
    private static final int TOP_BAR_ID = 5;
    private static final int USB_INDICATOR_ID = 16;
    private static final int USB_INDICATOR_TEXT_ID = 17;
    private static final int WIFI_INDICATOR_ID = 12;
    private Indicator batteryIndicator;
    private Image bottomBarBg;
    private Button btnBack;
    private Button btnCameraSwitch;
    private Button btnEmergency;
    private Button btnLand;
    private Button btnPhoto;
    private ToggleButton btnRecord;
    private Button btnSettings;
    private Button btnTakeOff;
    private Button[] buttons;
    private Activity context;
    private SparseIntArray emergencyStringMap;
    private GestureDetector gestureDetector;
    private GLSurfaceView glView;
    private float joypadOpacity = 1.0f;
    private JoystickBase[] joysticks = new JoystickBase[2];
    private int prevRemainingTime;
    private int safeLeft;
    private int safeRight;
    private VideoStageRenderer renderer;
    private Text txtAlert;
    private Text txtBatteryStatus;
    private Text txtRecord;
    private Text txtUsbRemaining;
    private Image usbIndicator;
    private Indicator wifiIndicator;

    public enum JoystickType {
        NONE,
        ANALOGUE,
        ACCELERO,
        COMBINED,
        MAGNETO
    }

    public HudViewController(Activity context, VideoFrames frames) {
        this.context = context;
        this.gestureDetector = new EnhancedGestureDetector(context, this);
        this.glView = new GLSurfaceView(context);
        this.glView.setEGLContextClientVersion(2);
        context.setContentView(this.glView);
        this.renderer = new VideoStageRenderer(context, frames);
        initNavdataStrings();
        initGLSurfaceView();
        Resources res = context.getResources();
        this.btnSettings = new Button(res, R.drawable.btn_settings, R.drawable.btn_settings_pressed, Sprite.Align.TOP_LEFT);
        this.btnSettings.setMargin(0, 0, 0, (int) res.getDimension(R.dimen.hud_btn_settings_margin_left));
        this.btnBack = new Button(res, R.drawable.btn_back, R.drawable.btn_back_pressed, Sprite.Align.TOP_LEFT);
        this.btnBack.setMargin(0, 0, 0, res.getDimensionPixelOffset(R.dimen.hud_btn_back_margin_left));
        this.btnEmergency = new Button(res, R.drawable.btn_emergency_normal, R.drawable.btn_emergency_pressed, Sprite.Align.TOP_CENTER);
        this.btnTakeOff = new Button(res, R.drawable.btn_take_off_normal, R.drawable.btn_take_off_pressed, Sprite.Align.BOTTOM_CENTER);
        this.btnLand = new Button(res, R.drawable.btn_landing, R.drawable.btn_landing_pressed, Sprite.Align.BOTTOM_CENTER);
        this.btnLand.setVisible(false);
        Image topBarBg = new Image(res, R.drawable.barre_haut, Sprite.Align.TOP_CENTER);
        topBarBg.setSizeParams(Image.SizeParams.FILL_SCREEN, Image.SizeParams.NONE);
        topBarBg.setAlphaEnabled(false);
        this.bottomBarBg = new Image(res, R.drawable.barre_bas, Sprite.Align.BOTTOM_CENTER);
        this.bottomBarBg.setSizeParams(Image.SizeParams.FILL_SCREEN, Image.SizeParams.NONE);
        this.bottomBarBg.setAlphaEnabled(false);
        this.btnPhoto = new Button(res, R.drawable.btn_photo, R.drawable.btn_photo_pressed, Sprite.Align.TOP_RIGHT);
        this.btnRecord = new ToggleButton(res, R.drawable.btn_record, R.drawable.btn_record_pressed, R.drawable.btn_record1, R.drawable.btn_record1_pressed, R.drawable.btn_record2, Sprite.Align.TOP_RIGHT);
        this.btnRecord.setMargin(0, res.getDimensionPixelOffset(R.dimen.hud_btn_rec_margin_right), 0, 0);
        this.txtRecord = new Text(context, "REC", Sprite.Align.TOP_RIGHT);
        this.txtRecord.setMargin((int) res.getDimension(R.dimen.hud_rec_text_margin_top), (int) res.getDimension(R.dimen.hud_rec_text_margin_right), 0, 0);
        this.txtRecord.setTextColor(-1);
        this.txtRecord.setTypeface(FontUtils.TYPEFACE.Helvetica(context));
        this.txtRecord.setTextSize(res.getDimensionPixelSize(R.dimen.hud_rec_text_size));
        this.usbIndicator = new Image(res, R.drawable.picto_usb_actif, Sprite.Align.TOP_RIGHT);
        this.usbIndicator.setMargin(0, res.getDimensionPixelOffset(R.dimen.hud_usb_indicator_margin_right), 0, 0);
        this.prevRemainingTime = -1;
        this.txtUsbRemaining = new Text(context, "KO", Sprite.Align.TOP_RIGHT);
        this.txtUsbRemaining.setMargin(res.getDimensionPixelOffset(R.dimen.hud_usb_indicator_text_margin_top), res.getDimensionPixelOffset(R.dimen.hud_usb_indicator_text_margin_right), 0, 0);
        this.txtUsbRemaining.setTypeface(FontUtils.TYPEFACE.Helvetica(context));
        this.txtUsbRemaining.setTextSize(res.getDimensionPixelSize(R.dimen.hud_usb_indicator_text_size));
        this.btnCameraSwitch = new Button(res, R.drawable.btn_camera, R.drawable.btn_camera_pressed, Sprite.Align.TOP_RIGHT);
        this.btnCameraSwitch.setMargin(0, res.getDimensionPixelOffset(R.dimen.hud_btn_camera_switch_margin_right), 0, 0);
        int[] batteryIndicatorRes = {R.drawable.btn_battery_0, R.drawable.btn_battery_1, R.drawable.btn_battery_2, R.drawable.btn_battery_3};
        this.batteryIndicator = new Indicator(res, batteryIndicatorRes, Sprite.Align.TOP_LEFT);
        this.batteryIndicator.setMargin(0, 0, 0, (int) res.getDimension(R.dimen.hud_battery_indicator_margin_left));
        this.txtBatteryStatus = new Text(context, "0%", Sprite.Align.TOP_LEFT);
        this.txtBatteryStatus.setMargin((int) res.getDimension(R.dimen.hud_battery_text_margin_top), 0, 0, ((int) res.getDimension(R.dimen.hud_battery_indicator_margin_left)) + this.batteryIndicator.getWidth());
        this.txtBatteryStatus.setTextColor(-1);
        this.txtBatteryStatus.setTypeface(FontUtils.TYPEFACE.Helvetica(context));
        this.txtBatteryStatus.setTextSize((int) res.getDimension(R.dimen.hud_battery_text_size));
        int[] wifiIndicatorRes = {R.drawable.btn_wifi_0, R.drawable.btn_wifi_1, R.drawable.btn_wifi_2, R.drawable.btn_wifi_3};
        this.wifiIndicator = new Indicator(res, wifiIndicatorRes, Sprite.Align.TOP_LEFT);
        this.wifiIndicator.setMargin(0, 0, 0, (int) res.getDimension(R.dimen.hud_wifi_indicator_margin_left));
        this.buttons = new Button[8];
        this.buttons[0] = this.btnSettings;
        this.buttons[1] = this.btnEmergency;
        this.buttons[2] = this.btnTakeOff;
        this.buttons[3] = this.btnLand;
        this.buttons[4] = this.btnPhoto;
        this.buttons[5] = this.btnRecord;
        this.buttons[6] = this.btnCameraSwitch;
        this.buttons[7] = this.btnBack;
        this.txtAlert = new Text(context, "", Sprite.Align.TOP_CENTER);
        this.txtAlert.setMargin((int) res.getDimension(R.dimen.hud_alert_text_margin_top), 0, 0, 0);
        this.txtAlert.setTextColor(-65536);
        this.txtAlert.setTextSize((int) res.getDimension(R.dimen.hud_alert_text_size));
        this.txtAlert.setBold(true);
        this.txtAlert.blink(true);
        this.renderer.addSprite(5, topBarBg);
        this.renderer.addSprite(6, this.bottomBarBg);
        this.renderer.addSprite(10, this.btnSettings);
        this.renderer.addSprite(Integer.valueOf(BACK_BTN_ID), this.btnBack);
        this.renderer.addSprite(9, this.btnPhoto);
        this.renderer.addSprite(8, this.btnRecord);
        this.renderer.addSprite(7, this.btnCameraSwitch);
        this.renderer.addSprite(3, this.btnEmergency);
        this.renderer.addSprite(4, this.btnTakeOff);
        this.renderer.addSprite(19, this.btnLand);
        this.renderer.addSprite(11, this.batteryIndicator);
        this.renderer.addSprite(12, this.wifiIndicator);
        this.renderer.addSprite(13, this.txtAlert);
        this.renderer.addSprite(14, this.txtBatteryStatus);
        this.renderer.addSprite(15, this.txtRecord);
        this.renderer.addSprite(16, this.usbIndicator);
        this.renderer.addSprite(Integer.valueOf(USB_INDICATOR_TEXT_ID), this.txtUsbRemaining);
    }

    private void initNavdataStrings() {
        this.emergencyStringMap = new SparseIntArray(USB_INDICATOR_TEXT_ID);
        this.emergencyStringMap.put(3, R.string.CUT_OUT_EMERGENCY);
        this.emergencyStringMap.put(4, R.string.MOTORS_EMERGENCY);
        this.emergencyStringMap.put(5, R.string.CAMERA_EMERGENCY);
        this.emergencyStringMap.put(6, R.string.PIC_WATCHDOG_EMERGENCY);
        this.emergencyStringMap.put(7, R.string.PIC_VERSION_EMERGENCY);
        this.emergencyStringMap.put(8, R.string.TOO_MUCH_ANGLE_EMERGENCY);
        this.emergencyStringMap.put(9, R.string.BATTERY_LOW_EMERGENCY);
        this.emergencyStringMap.put(10, R.string.USER_EMERGENCY);
        this.emergencyStringMap.put(11, R.string.ULTRASOUND_EMERGENCY);
        this.emergencyStringMap.put(12, R.string.UNKNOWN_EMERGENCY);
        this.emergencyStringMap.put(1, R.string.CONTROL_LINK_NOT_AVAILABLE);
        this.emergencyStringMap.put(2, R.string.START_NOT_RECEIVED);
        this.emergencyStringMap.put(13, R.string.VIDEO_CONNECTION_ALERT);
        this.emergencyStringMap.put(14, R.string.BATTERY_LOW_ALERT);
        this.emergencyStringMap.put(15, R.string.ULTRASOUND_ALERT);
        this.emergencyStringMap.put(16, R.string.VISION_ALERT);
        this.emergencyStringMap.put(12, R.string.UNKNOWN_EMERGENCY);
    }

    private void initGLSurfaceView() {
        if (this.glView != null) {
            this.glView.setRenderer(this.renderer);
            this.glView.setOnTouchListener(this);
            ScreenEdges.watch(this.glView, (left, right) -> {
                if (left != this.safeLeft || right != this.safeRight) {
                    this.safeLeft = left;
                    this.safeRight = right;
                    Sprite.setSafeSides(left, right);
                    this.glView.queueEvent(this.renderer::layoutAgain);
                }
            });
        }
    }

    public void setJoystick(JoystickBase joy) {
        this.joysticks[0] = joy;
        if (joy != null) {
            this.joysticks[0].setAlign(Sprite.Align.BOTTOM_CENTER);
            this.joysticks[0].setAlpha(this.joypadOpacity);
            joy.setInverseYWhenDraw(true);
            int margin = this.context.getResources().getDimensionPixelSize(R.dimen.hud_joy_margin);
            joy.setMargin(0, 0, this.bottomBarBg.getHeight() + margin, 0);
            this.renderer.removeSprite(1);
            this.renderer.removeSprite(2);
            this.renderer.addSprite(1, joy);
        }
    }

    public void setJoysticks(JoystickBase left, JoystickBase right) {
        this.joysticks[0] = left;
        if (left != null) {
            this.joysticks[0].setAlign(Sprite.Align.BOTTOM_LEFT);
            this.joysticks[0].setAlpha(this.joypadOpacity);
        }
        this.joysticks[1] = right;
        if (right != null) {
            this.joysticks[1].setAlign(Sprite.Align.BOTTOM_RIGHT);
            this.joysticks[1].setAlpha(this.joypadOpacity);
        }
        for (int i = 0; i < this.joysticks.length; i++) {
            JoystickBase joystick = this.joysticks[i];
            if (joystick != null) {
                joystick.setInverseYWhenDraw(true);
                int margin = this.context.getResources().getDimensionPixelSize(R.dimen.hud_joy_margin);
                joystick.setMargin(0, margin, this.bottomBarBg.getHeight() + margin, margin);
            }
        }
        this.renderer.removeSprite(1);
        this.renderer.removeSprite(2);
        if (left != null) {
            this.renderer.addSprite(1, left);
        }
        if (right != null) {
            this.renderer.addSprite(2, right);
        }
    }

    public JoystickBase getJoystickLeft() {
        return this.joysticks[0];
    }

    public JoystickBase getJoystickRight() {
        return this.joysticks[1];
    }

    public void setInterfaceOpacity(float opacity) {
        if (opacity < 0.0f || opacity > 100.0f) {
            Log.w(TAG, "Can't set interface opacity. Invalid value: " + opacity);
            return;
        }
        this.joypadOpacity = opacity / 100.0f;
        Sprite joystick = this.renderer.getSprite(1);
        if (joystick != null) {
            joystick.setAlpha(this.joypadOpacity);
        }
        Sprite joystick2 = this.renderer.getSprite(2);
        if (joystick2 != null) {
            joystick2.setAlpha(this.joypadOpacity);
        }
    }

    public void setIsFlying(boolean isFlying) {
        if (isFlying) {
            this.btnTakeOff.setVisible(false);
            this.btnLand.setVisible(true);
        } else {
            this.btnTakeOff.setVisible(true);
            this.btnLand.setVisible(false);
        }
    }

    public void setBatteryValue(int percent) {
        if (percent > 100 || percent < 0) {
            Log.w(TAG, "Can't set battery value. Invalid value " + percent);
            return;
        }
        int imgNum = Math.round((percent / 100.0f) * 3.0f);
        this.txtBatteryStatus.setText(percent + "%");
        if (imgNum < 0) {
            imgNum = 0;
        }
        if (imgNum > 3) {
            imgNum = 3;
        }
        if (this.batteryIndicator != null) {
            this.batteryIndicator.setValue(imgNum);
        }
    }

    public void setWifiValue(int theNum) {
        if (this.wifiIndicator != null) {
            this.wifiIndicator.setValue(theNum);
        }
    }

    public void setUsbRemainingTime(int seconds) {
        String remainingTime;
        boolean needColor = false;
        if (seconds != this.prevRemainingTime) {
            if (3600 < seconds) {
                remainingTime = "> 1h";
            } else if (2700 < seconds) {
                remainingTime = "45m";
            } else if (1800 < seconds) {
                remainingTime = "30m";
            } else if (900 < seconds) {
                remainingTime = "15m";
            } else if (600 < seconds) {
                remainingTime = "10m";
            } else if (300 < seconds) {
                remainingTime = "5m";
            } else {
                if (30 > seconds) {
                    needColor = true;
                }
                int remMin = seconds / 60;
                int remSec = seconds % 60;
                if (remSec == 0 && remMin == 0) {
                    remainingTime = "FULL";
                } else {
                    remainingTime = "" + remMin + ":" + (remSec >= 10 ? Integer.valueOf(remSec) : "0" + remSec);
                }
            }
            this.prevRemainingTime = seconds;
            this.txtUsbRemaining.setText(remainingTime);
            if (needColor) {
                this.txtUsbRemaining.setTextColor(-5636096);
            } else {
                this.txtUsbRemaining.setTextColor(-1);
            }
        }
    }

    public void setUsbIndicatorEnabled(boolean enabled) {
        if (enabled) {
            this.usbIndicator.setAlpha(1.0f);
            this.txtUsbRemaining.setAlpha(1.0f);
        } else {
            this.usbIndicator.setAlpha(0.0f);
            this.txtUsbRemaining.setAlpha(0.0f);
        }
    }

    public void setBackButtonVisible(boolean visible) {
        if (visible) {
            this.btnBack.setEnabled(true);
            this.btnBack.setAlpha(1.0f);
        } else {
            this.btnBack.setEnabled(false);
            this.btnBack.setAlpha(0.0f);
        }
    }

    public void setSettingsButtonEnabled(boolean enabled) {
        this.btnSettings.setEnabled(enabled);
    }

    public void setSwitchCameraButtonEnabled(boolean enabled) {
        this.btnCameraSwitch.setEnabled(enabled);
    }

    public void setRecordButtonEnabled(boolean enabled) {
        this.btnRecord.setEnabled(enabled);
        this.txtRecord.setEnabled(enabled);
    }

    public void setCameraButtonEnabled(boolean enabled) {
        this.btnPhoto.setEnabled(enabled);
    }

    public void setEmergency(int code) {
        int res = this.emergencyStringMap.get(code);
        if (res != 0) {
            this.txtAlert.setText(this.context.getString(res));
            this.txtAlert.setVisibility(1);
            this.txtAlert.blink(true);
        } else {
            this.txtAlert.setVisibility(View.VISIBLE);
            this.txtAlert.blink(false);
        }
    }

    public void setRecording(boolean inProgress) {
        this.btnRecord.setChecked(inProgress);
        if (this.txtRecord != null) {
            if (inProgress) {
                this.txtRecord.setTextColor(-65536);
            } else {
                this.txtRecord.setTextColor(-1);
            }
        }
    }

    public void setBtnTakeOffClickListener(View.OnClickListener listener) {
        this.btnTakeOff.setOnClickListener(listener);
        this.btnLand.setOnClickListener(listener);
    }

    public void setBtnEmergencyClickListener(View.OnClickListener listener) {
        this.btnEmergency.setOnClickListener(listener);
    }

    public void setBtnPhotoClickListener(View.OnClickListener listener) {
        this.btnPhoto.setOnClickListener(listener);
    }

    public void setBtnRecordClickListener(View.OnClickListener listener) {
        this.btnRecord.setOnClickListener(listener);
    }

    public void setSettingsButtonClickListener(View.OnClickListener listener) {
        this.btnSettings.setOnClickListener(listener);
    }

    public void setBtnCameraSwitchClickListener(View.OnClickListener listener) {
        this.btnCameraSwitch.setOnClickListener(listener);
    }

    public void setDoubleTapClickListener(GestureDetector.OnDoubleTapListener listener) {
        this.gestureDetector.setOnDoubleTapListener(listener);
    }

    public void onPause() {
        JoystickBase[] arr$ = this.joysticks;
        for (JoystickBase joypad : arr$) {
            if (joypad != null) {
                joypad.clearPressedState();
            }
        }
        if (this.glView != null) {
            this.glView.onPause();
        }
    }

    public void onResume() {
        if (this.glView != null) {
            this.glView.onResume();
        }
    }

    @Override
    public boolean onTouch(View v, MotionEvent event) {
        boolean result = false;
        int i = 0;
        while (true) {
            if (i >= this.buttons.length) {
                break;
            }
            if (!this.buttons[i].processTouch(v, event)) {
                i++;
            } else {
                result = true;
                break;
            }
        }
        if (!result) {
            this.gestureDetector.onTouchEvent(event);
            for (int i2 = 0; i2 < this.joysticks.length; i2++) {
                JoystickBase joy = this.joysticks[i2];
                if (joy != null) {
                    joy.processTouch(v, event);
                }
            }
        }
        return true; // refusing a first touch would hide the rest of a double tap (flip)
    }

    public void onDestroy() {
        this.renderer.clearSprites();
    }

    @Override
    public boolean onDown(MotionEvent e) {
        return false;
    }

    @Override
    public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
        return false;
    }

    @Override
    public void onLongPress(MotionEvent e) {
    }

    @Override
    public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
        return false;
    }

    @Override
    public void onShowPress(MotionEvent e) {
    }

    @Override
    public boolean onSingleTapUp(MotionEvent e) {
        return false;
    }

    public void setBtnBackClickListener(View.OnClickListener listener) {
        this.btnBack.setOnClickListener(listener);
    }

    public View getRootView() {
        if (this.glView != null) {
            return this.glView;
        }
        Log.w(TAG, "Can't find root view");
        return null;
    }

    public void setEmergencyButtonEnabled(boolean enabled) {
        this.btnEmergency.setEnabled(enabled);
    }
}

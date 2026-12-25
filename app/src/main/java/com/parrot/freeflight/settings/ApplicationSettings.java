package com.parrot.freeflight.settings;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;
import com.parrot.freeflight.service.DroneControlService;
import java.util.Hashtable;
import java.util.Map;

public class ApplicationSettings {
    public static final int DEFAULT_INTERFACE_OPACITY = 50;
    public static final boolean DEFAULT_LOOPING_ENABLED = false;
    private static final boolean DEFAULT_MAGNETO_ENABLED = false;
    public static final int INTERFACE_OPACITY_MAX = 100;
    public static final int INTERFACE_OPACITY_MIN = 0;
    public static final long MEMORY_USAGE = 0;
    private static final String NAME = "Preferences";
    private static final String TAG = "ApplicationSettings";
    private Map<Integer, String[]> blacklist = new Hashtable();
    private SharedPreferences prefs;
    private boolean useOpenGL;
    private static final int DEFAULT_CONTROL_MODE = ControlMode.ACCELERO_MODE.ordinal();
    private static final String[] GPU_BLACK_LIST_GPU_FROYO = {"Adreno"};

    public enum ControlMode {
        NORMAL_MODE,
        ACCELERO_MODE,
        ACE_MODE
    }

    public enum EAppSettingProperty {
        FIRST_LAUNCH_PROP("first_launch"),
        LEFT_HANDED_PROP("left_handed"),
        FORCE_COMBINED_CTRL_PROP("force_combined_control"),
        CONTROL_MODE_PROP("control_mode"),
        INTERFACE_OPACITY_PROP("interface_opacity"),
        MAGNETO_ENABLED_PROP("magneto_enabled"),
        LOOPING_ENABLED_PROP("looping_enabled"),
        ASK_FOR_GPS("ask_for_gps"),
        FLIP_ORIENTATION_PROP("flip_orientation");

        private final String propname;

        EAppSettingProperty(String propname) {
            this.propname = propname;
        }

        @Override
        public String toString() {
            return this.propname;
        }
    }

    public ApplicationSettings(Context context) {
        this.prefs = context.getSharedPreferences(NAME, 0);
        this.blacklist.put(8, GPU_BLACK_LIST_GPU_FROYO);
    }

    @SuppressLint({"NewApi"})
    protected void applyChanges(SharedPreferences.Editor editor) {
        if (Build.VERSION.SDK_INT >= 9) {
            editor.apply();
        } else if (!editor.commit()) {
            Log.w(TAG, "Can't save properties. Can't commit.");
        }
    }

    @Deprecated
    public boolean isUseOpenGL() {
        return this.useOpenGL;
    }

    @Deprecated
    public void setUseOpenGL(boolean useOpenGL) {
        this.useOpenGL = useOpenGL;
    }

    public DroneControlService.DroneFlipDirection getFlipDirection() {
        return DroneControlService.DroneFlipDirection.valueOf(getProperty(EAppSettingProperty.FLIP_ORIENTATION_PROP, DroneControlService.DroneFlipDirection.LEFT.name()));
    }

    public void setDroneFlipDirection(DroneControlService.DroneFlipDirection direction) {
        saveProperty(EAppSettingProperty.FLIP_ORIENTATION_PROP, direction.name());
    }

    public boolean isLeftHanded() {
        return getProperty(EAppSettingProperty.LEFT_HANDED_PROP, false);
    }

    public void setLeftHanded(boolean leftHanded) {
        saveProperty(EAppSettingProperty.LEFT_HANDED_PROP, leftHanded);
    }

    public ControlMode getControlMode() {
        return ControlMode.values()[getProperty(EAppSettingProperty.CONTROL_MODE_PROP, DEFAULT_CONTROL_MODE)];
    }

    public void setControlMode(ControlMode controlMode) {
        saveProperty(EAppSettingProperty.CONTROL_MODE_PROP, controlMode.ordinal());
    }

    public String[] getGpuBlackList(int androidVersion) {
        if (this.blacklist.containsKey(Integer.valueOf(androidVersion))) {
            return this.blacklist.get(Integer.valueOf(androidVersion));
        }
        return null;
    }

    public void setAbsoluteControlEnabled(boolean enabled) {
        saveProperty(EAppSettingProperty.MAGNETO_ENABLED_PROP, enabled);
    }

    public boolean isAbsoluteControlEnabled() {
        return getProperty(EAppSettingProperty.MAGNETO_ENABLED_PROP, false);
    }

    public int getInterfaceOpacity() {
        return getProperty(EAppSettingProperty.INTERFACE_OPACITY_PROP, 50);
    }

    public void setInterfaceOpacity(int opacity) {
        if (opacity < 0 || opacity > 100) {
            throw new IllegalArgumentException();
        }
        saveProperty(EAppSettingProperty.INTERFACE_OPACITY_PROP, opacity);
    }

    public boolean isFirstLaunch() {
        return getProperty(EAppSettingProperty.FIRST_LAUNCH_PROP, true);
    }

    public boolean isFlipEnabled() {
        return getProperty(EAppSettingProperty.LOOPING_ENABLED_PROP, false);
    }

    public void setFlipEnabled(boolean enabled) {
        saveProperty(EAppSettingProperty.LOOPING_ENABLED_PROP, enabled);
    }

    public void setFirstLaunch(boolean firstLaunch) {
        saveProperty(EAppSettingProperty.FIRST_LAUNCH_PROP, firstLaunch);
    }

    @Deprecated
    public void setForceCombinedControl(boolean forceCombinedControl) {
        saveProperty(EAppSettingProperty.FORCE_COMBINED_CTRL_PROP, forceCombinedControl);
    }

    @Deprecated
    public boolean isCombinedControlForced() {
        return getProperty(EAppSettingProperty.FORCE_COMBINED_CTRL_PROP, false);
    }

    public void setAskForGPS(boolean show) {
        saveProperty(EAppSettingProperty.ASK_FOR_GPS, show);
    }

    public boolean isAskForGPS() {
        return getProperty(EAppSettingProperty.ASK_FOR_GPS, true);
    }

    protected void saveProperty(EAppSettingProperty property, boolean value) {
        SharedPreferences.Editor editor = this.prefs.edit();
        editor.putBoolean(property.toString(), value);
        applyChanges(editor);
    }

    protected void saveProperty(EAppSettingProperty property, int value) {
        SharedPreferences.Editor editor = this.prefs.edit();
        editor.putInt(property.toString(), value);
        applyChanges(editor);
    }

    protected void saveProperty(EAppSettingProperty property, String value) {
        SharedPreferences.Editor editor = this.prefs.edit();
        editor.putString(property.toString(), value);
        applyChanges(editor);
    }

    protected boolean getProperty(EAppSettingProperty property, boolean defValue) {
        return this.prefs.getBoolean(property.toString(), defValue);
    }

    protected int getProperty(EAppSettingProperty property, int defValue) {
        return this.prefs.getInt(property.toString(), defValue);
    }

    protected String getProperty(EAppSettingProperty property, String defValue) {
        return this.prefs.getString(property.toString(), defValue);
    }
}

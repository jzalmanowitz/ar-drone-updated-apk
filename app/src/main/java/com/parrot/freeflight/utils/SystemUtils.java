package com.parrot.freeflight.utils;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;

public final class SystemUtils {
    public static final int MIN_STORAGE_SPACE = 300;

    private SystemUtils() {
    }

    public static long getFreeMemory(Context context) {
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        ActivityManager activityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        activityManager.getMemoryInfo(mi);
        return mi.availMem;
    }

    public static long getAvailableSpaceInMB(Context context) {
        StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
        return stat.getAvailableBytes() / 1048576;
    }

    public static boolean hasTouchScreen(Context context) {
        return context.getPackageManager().hasSystemFeature("android.hardware.touchscreen");
    }

    public static boolean isGoogleTV(Context theContext) {
        return theContext.getPackageManager().hasSystemFeature("com.google.android.tv");
    }

    public static boolean isNook() {
        return Build.BRAND.equalsIgnoreCase("nook");
    }

    public static boolean isMoverioGlasses() {
        return Build.PRODUCT.equalsIgnoreCase("EPSON_embt1");
    }
}

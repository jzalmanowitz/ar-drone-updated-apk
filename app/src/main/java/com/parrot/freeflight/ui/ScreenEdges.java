package com.parrot.freeflight.ui;

import android.os.Build;
import android.view.RoundedCorner;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;

/** Lets the picture fill the whole display and tells how far controls must stay away from its sides. */
public final class ScreenEdges {
    public interface Listener {
        void onSafeSides(int left, int right);
    }

    private ScreenEdges() {
    }

    /** Without this, Android leaves a black strip beside the camera hole. */
    public static void fillDisplay(Window window) {
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams params = window.getAttributes();
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(params);
        }
    }

    public static void hideSystemBars(Window window) {
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    public static void watch(View view, Listener listener) {
        if (Build.VERSION.SDK_INT >= 28) {
            view.setOnApplyWindowInsetsListener((v, insets) -> {
                int left = 0;
                int right = 0;
                if (insets.getDisplayCutout() != null) {
                    left = insets.getDisplayCutout().getSafeInsetLeft();
                    right = insets.getDisplayCutout().getSafeInsetRight();
                }
                if (Build.VERSION.SDK_INT >= 31) {
                    left = Math.max(left, Math.max(corner(insets, RoundedCorner.POSITION_TOP_LEFT),
                            corner(insets, RoundedCorner.POSITION_BOTTOM_LEFT)));
                    right = Math.max(right, Math.max(corner(insets, RoundedCorner.POSITION_TOP_RIGHT),
                            corner(insets, RoundedCorner.POSITION_BOTTOM_RIGHT)));
                }
                listener.onSafeSides(left, right);
                return insets;
            });
        }
    }

    /** A rounded corner with radius r takes 0.3 r away from both sides of a rectangle that fits into it. */
    @androidx.annotation.RequiresApi(31)
    private static int corner(WindowInsets insets, int position) {
        RoundedCorner c = insets.getRoundedCorner(position);
        return c == null ? 0 : Math.round(c.getRadius() * 0.3f);
    }
}

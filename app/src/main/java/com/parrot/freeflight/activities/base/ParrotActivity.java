package com.parrot.freeflight.activities.base;

import android.R;
import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Bundle;
import androidx.fragment.app.FragmentActivity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import com.parrot.freeflight.utils.FontUtils;

@SuppressLint({"Registered"})
public class ParrotActivity extends FragmentActivity {
    private static final boolean DEBUG_VIEW_HIERARCHY = false;
    private static final String TAG = ParrotActivity.class.getSimpleName();
    private LayoutInflater inflater;
    private boolean mViewServerStarted;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.inflater = (LayoutInflater) getSystemService("layout_inflater");
    }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        View rootView = findViewById(android.R.id.content);
        FontUtils.applyFont((Context) this, (ViewGroup) rootView);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
    }

    public View inflateView(int resource, ViewGroup root, boolean attachToRoot) {
        View result = this.inflater.inflate(resource, root, attachToRoot);
        if (result != null) {
            FontUtils.applyFont(this, result);
        }
        return result;
    }

    @Override
    public void onStart() {
        super.onStart();
    }

    @Override
    public void onStop() {
        super.onStop();
    }
}

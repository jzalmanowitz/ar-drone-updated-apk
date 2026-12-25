package com.parrot.freeflight.activities;

import android.os.Bundle;
import androidx.fragment.app.DialogFragment;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import com.parrot.freeflight.utils.FontUtils;

public class WarningDialog extends DialogFragment implements View.OnClickListener {
    private static final String TAG = WarningDialog.class.getSimpleName();
    private Runnable dismissCommand;
    private String message;
    private int time;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NO_TITLE, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View v = inflater.inflate(com.parrot.freeflight.R.layout.hud_popup, container, false);
        FontUtils.applyFont(getActivity(), v);
        View tv = v.findViewById(com.parrot.freeflight.R.id.txtMessage);
        ((TextView) tv).setText(this.message);
        ImageButton button = (ImageButton) v.findViewById(com.parrot.freeflight.R.id.btnClose);
        button.setOnClickListener(this);
        return v;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (this.time != 0) {
            this.dismissCommand = new Runnable() {
                @Override
                public void run() {
                    if (WarningDialog.this.isVisible()) {
                        WarningDialog.this.dismiss();
                    }
                }
            };
            getView().postDelayed(this.dismissCommand, this.time);
        }
        Log.d(TAG, "Warning Dialog on Start");
    }

    @Override
    public void onSaveInstanceState(Bundle arg0) {
        if (getView() != null) {
            getView().removeCallbacks(this.dismissCommand);
        }
        super.onSaveInstanceState(arg0);
    }

    public void setMessage(String message) {
        this.message = message;
    }

    @Override
    public void onClick(View v) {
        if (v.getId() == com.parrot.freeflight.R.id.btnClose) {
            dismiss();
        }
    }

    public void setDismissAfter(int forTime) {
        this.time = forTime;
    }
}

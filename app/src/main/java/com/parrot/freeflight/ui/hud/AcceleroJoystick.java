package com.parrot.freeflight.ui.hud;

import android.content.Context;
import com.parrot.freeflight.R;
import com.parrot.freeflight.ui.hud.Sprite;

public class AcceleroJoystick extends JoystickBase {
    public AcceleroJoystick(Context context, Sprite.Align align, boolean absolute) {
        super(context, align, absolute);
    }

    @Override
    protected int getBackgroundDrawableId() {
        return R.drawable.accelero_background;
    }

    @Override
    protected int getTumbDrawableId() {
        return R.drawable.joystick_gyro;
    }

    @Override
    protected void onActionMove(float x, float y) {
    }
}

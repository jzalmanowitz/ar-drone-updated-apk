package com.parrot.freeflight.ui.hud;

import android.content.res.Resources;
import android.graphics.Canvas;
import com.parrot.freeflight.ui.gl.GLSprite;
import com.parrot.freeflight.ui.hud.Sprite;
import javax.microedition.khronos.opengles.GL10;

public class ToggleButton extends Button {
    private int alphaCoef;
    private boolean checked;
    private float lightAlpha;
    private long prevNano;
    private GLSprite spriteCheckedNormal;
    private GLSprite spriteCheckedPressed;
    private GLSprite spriteGlow;

    public ToggleButton(Resources resources, int normalBitmapId, int pressedBitmapId, int checkedNormalBitmapId, int checkedPressedBitmapId, int glowBitmapId, Sprite.Align align) {
        super(resources, normalBitmapId, pressedBitmapId, align);
        this.spriteGlow = new GLSprite(resources, glowBitmapId);
        this.spriteCheckedNormal = new GLSprite(resources, checkedNormalBitmapId);
        this.spriteCheckedPressed = new GLSprite(resources, checkedPressedBitmapId);
        this.lightAlpha = 1.0f;
        this.alphaCoef = -1;
        this.checked = false;
    }

    @Override
    public void init(GL10 gl, int program) {
        super.init(gl, program);
        this.spriteGlow.init(gl, program);
        this.spriteCheckedNormal.init(gl, program);
        this.spriteCheckedPressed.init(gl, program);
    }

    @Override
    public void surfaceChanged(GL10 gl, int width, int height) {
        super.surfaceChanged(gl, width, height);
        this.spriteGlow.onSurfaceChanged(gl, width, height);
        this.spriteCheckedNormal.onSurfaceChanged(gl, width, height);
        this.spriteCheckedPressed.onSurfaceChanged(gl, width, height);
    }

    @Override
    public void draw(GL10 gl) {
        if (this.bounds != null) {
            if (this.checked) {
                long nano = System.nanoTime();
                if (nano - this.prevNano > 100) {
                    this.prevNano = nano;
                    this.lightAlpha = (float) (this.lightAlpha + (0.05d * this.alphaCoef));
                    if (this.lightAlpha < 0.0f) {
                        this.alphaCoef = 1;
                    } else if (this.lightAlpha > 1.0f) {
                        this.alphaCoef = -1;
                    }
                    this.spriteGlow.setAlpha(this.lightAlpha);
                }
                if (this.isPressed) {
                    this.spriteCheckedPressed.onDraw(gl, this.bounds.left, (this.surfaceHeight - this.bounds.top) - this.spritePressed.height);
                } else {
                    this.spriteCheckedNormal.onDraw(gl, this.bounds.left, (this.surfaceHeight - this.bounds.top) - this.spritePressed.height);
                }
                this.spriteGlow.onDraw(gl, this.bounds.left, (this.surfaceHeight - this.bounds.top) - this.spriteGlow.height);
                return;
            }
            if (this.isPressed) {
                this.spritePressed.onDraw(gl, this.bounds.left, (this.surfaceHeight - this.bounds.top) - this.spriteNormal.height);
            } else {
                this.spriteNormal.onDraw(gl, this.bounds.left, (this.surfaceHeight - this.bounds.top) - this.spriteNormal.height);
            }
        }
    }

    public void setChecked(boolean checked) {
        this.checked = checked;
    }

    @Override
    public void setViewAndProjectionMatrices(float[] vMatrix, float[] projMatrix) {
        super.setViewAndProjectionMatrices(vMatrix, projMatrix);
        this.spriteGlow.setViewAndProjectionMatrices(vMatrix, projMatrix);
        this.spriteCheckedNormal.setViewAndProjectionMatrices(vMatrix, projMatrix);
        this.spriteCheckedPressed.setViewAndProjectionMatrices(vMatrix, projMatrix);
    }
}

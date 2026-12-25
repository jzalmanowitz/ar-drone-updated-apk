package com.parrot.freeflight.ui.hud;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import com.parrot.freeflight.ui.gl.GLSprite;
import com.parrot.freeflight.ui.hud.Sprite;
import javax.microedition.khronos.opengles.GL10;

public class Button extends Sprite {
    private View.OnClickListener clickListener;
    private boolean isInitialized;
    protected boolean isPressed;
    private int pointerId;
    protected GLSprite spriteNormal;
    protected GLSprite spritePressed;

    public Button(Resources resources, int normalBitmapId, int pressedBitmapId, Sprite.Align align) {
        super(align);
        this.spriteNormal = new GLSprite(resources, normalBitmapId);
        this.spritePressed = new GLSprite(resources, pressedBitmapId);
        this.pointerId = -1;
        this.isInitialized = false;
    }

    @Override
    public void init(GL10 gl, int program) {
        this.spriteNormal.init(gl, program);
        this.spritePressed.init(gl, program);
    }

    @Override
    public void surfaceChanged(GL10 gl, int width, int height) {
        this.spriteNormal.onSurfaceChanged(gl, width, height);
        this.spritePressed.onSurfaceChanged(gl, width, height);
        super.surfaceChanged(gl, width, height);
        this.isInitialized = true;
    }

    @Override
    public void draw(GL10 gl) {
        if (this.bounds != null && this.visible) {
            if (this.isPressed) {
                this.spritePressed.onDraw(gl, this.bounds.left, (this.surfaceHeight - this.bounds.top) - this.spritePressed.height);
            } else {
                this.spriteNormal.onDraw(gl, this.bounds.left, (this.surfaceHeight - this.bounds.top) - this.spriteNormal.height);
            }
        }
    }

    @Override
    protected void onAlphaChanged(float newAlpha) {
        this.spriteNormal.alpha = newAlpha;
        this.spritePressed.alpha = newAlpha;
    }

    public void setOnClickListener(View.OnClickListener listener) {
        this.clickListener = listener;
    }

    public void setImages(Resources resources, int normal, int pressed) {
        this.spriteNormal = new GLSprite(resources, normal);
        this.spritePressed = new GLSprite(resources, pressed);
        this.isInitialized = false;
    }

    @Override
    public boolean onTouchEvent(View v, MotionEvent event) {
        int action = event.getAction();
        int actionCode = action & MotionEvent.ACTION_MASK;
        int pointerIndex = action >> 8;
        switch (actionCode) {
            case 0:
            case 5:
                if (this.pointerId != -1) {
                    return false;
                }
                int x = (int) event.getX(pointerIndex);
                int y = (int) event.getY(pointerIndex);
                if (this.bounds == null || !this.bounds.contains(x, y)) {
                    return false;
                }
                if (!this.enabled || !this.visible) {
                    return !this.enabled && this.visible;
                }
                this.pointerId = event.getPointerId(pointerIndex);
                this.isPressed = true;
                return true;
            case 1:
            case 6:
                if (this.pointerId == -1 || this.pointerId != event.getPointerId(pointerIndex)) {
                    return false;
                }
                if (this.bounds != null && this.bounds.contains((int) event.getX(pointerIndex), (int) event.getY(pointerIndex)) && this.clickListener != null && this.enabled && this.visible) {
                    this.clickListener.onClick(null);
                }
                this.isPressed = false;
                this.pointerId = -1;
                return false;
            case 2:
                if (this.pointerId == -1) {
                    return false;
                }
                int count = event.getPointerCount();
                for (int i = 0; i < count; i++) {
                    if (this.pointerId == event.getPointerId(i)) {
                        int x2 = (int) event.getX(i);
                        int y2 = (int) event.getY(i);
                        if (!this.bounds.contains(x2, y2)) {
                            this.isPressed = false;
                            this.pointerId = -1;
                        }
                    }
                }
                return false;
            case MotionEvent.ACTION_CANCEL:
                this.isPressed = false;
                this.pointerId = -1;
                return false;
            default:
                return false;
        }
    }

    @Override
    public boolean isInitialized() {
        return this.isInitialized;
    }

    @Override
    public void setViewAndProjectionMatrices(float[] vMatrix, float[] projMatrix) {
        this.spriteNormal.setViewAndProjectionMatrices(vMatrix, projMatrix);
        this.spritePressed.setViewAndProjectionMatrices(vMatrix, projMatrix);
    }

    @Override
    public int getWidth() {
        return this.spriteNormal.width;
    }

    @Override
    public int getHeight() {
        return this.spriteNormal.height;
    }

    @Override
    public void freeResources() {
        this.spriteNormal.freeResources();
        this.spritePressed.freeResources();
    }
}

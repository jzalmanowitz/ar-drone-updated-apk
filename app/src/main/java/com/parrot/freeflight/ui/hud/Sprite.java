package com.parrot.freeflight.ui.hud;

import android.graphics.Canvas;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;
import javax.microedition.khronos.opengles.GL10;

public abstract class Sprite {
    protected Align alignment;
    private float prevAlpha;
    protected int surfaceHeight;
    protected int surfaceWidth;
    protected boolean alphaEnabled = true;
    protected boolean visible = true;
    private float alpha = 1.0f;
    protected boolean enabled = true;
    protected Rect bounds = new Rect();
    protected Rect margin = new Rect();

    public enum Align {
        NO_ALIGN,
        CENTER,
        TOP_CENTER,
        BOTTOM_CENTER,
        TOP_RIGHT,
        TOP_LEFT,
        BOTTOM_RIGHT,
        BOTTOM_LEFT
    }

    public abstract void draw(GL10 gl10);

    public abstract void freeResources();

    public abstract int getHeight();

    public abstract int getWidth();

    public abstract void init(GL10 gl10, int i);

    public abstract boolean isInitialized();

    public abstract boolean onTouchEvent(View view, MotionEvent motionEvent);

    public abstract void setViewAndProjectionMatrices(float[] fArr, float[] fArr2);

    public Sprite(Align alignment) {
        this.alignment = alignment;
    }

    public void surfaceChanged(GL10 gl, int width, int height) {
        this.surfaceWidth = width;
        this.surfaceHeight = height;
        layout(width, height);
    }

    public boolean processTouch(View v, MotionEvent event) {
        return onTouchEvent(v, event);
    }

    public void layout(int width, int height) {
        switch (this.alignment) {
            case TOP_CENTER:
                this.bounds.set((width - getWidth()) / 2, this.margin.top, ((width - getWidth()) / 2) + getWidth(), getHeight() + this.margin.top);
                return;
            case BOTTOM_CENTER:
                this.bounds.set((width - getWidth()) / 2, height - getHeight(), ((width - getWidth()) / 2) + getWidth(), height);
                return;
            case TOP_RIGHT:
                this.bounds.set((width - getWidth()) - this.margin.right, this.margin.top, width - this.margin.right, this.margin.top + getHeight());
                return;
            case TOP_LEFT:
                this.bounds.set(this.margin.left, this.margin.top, this.margin.left + getWidth(), this.margin.top + getHeight());
                return;
            case BOTTOM_LEFT:
                this.bounds.set(this.margin.left, (height - getHeight()) - this.margin.bottom, getWidth() + this.margin.left, height - this.margin.bottom);
                return;
            case BOTTOM_RIGHT:
                this.bounds.set((width - getWidth()) - this.margin.right, (height - getHeight()) - this.margin.bottom, width - this.margin.right, height - this.margin.bottom);
                return;
            default:
                return;
        }
    }

    public void setMargin(int top, int right, int bottom, int left) {
        this.margin.set(left, top, right, bottom);
    }

    public void setAlphaEnabled(boolean enabled) {
        this.alphaEnabled = enabled;
    }

    public final void setAlpha(float alpha) {
        if (this.alphaEnabled) {
            boolean alphaChanged = alpha != this.alpha;
            this.alpha = alpha;
            if (alphaChanged && this.alphaEnabled) {
                onAlphaChanged(this.alpha);
            }
        }
    }

    public final float getAlpha() {
        return this.alpha;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public boolean isVisible() {
        return this.visible;
    }

    protected void onAlphaChanged(float newAlpha) {
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled != enabled) {
            this.enabled = enabled;
            if (!enabled) {
                this.prevAlpha = getAlpha();
                setAlpha(0.5f);
            } else if (this.prevAlpha != 0.0f) {
                setAlpha(this.prevAlpha);
            } else {
                setAlpha(1.0f);
            }
        }
    }

    public boolean isEnabled() {
        return this.enabled;
    }
}

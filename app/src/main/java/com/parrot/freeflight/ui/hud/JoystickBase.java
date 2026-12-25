package com.parrot.freeflight.ui.hud;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import com.parrot.freeflight.R;
import com.parrot.freeflight.ui.gl.GLSprite;
import com.parrot.freeflight.ui.hud.Sprite;
import javax.microedition.khronos.opengles.GL10;

public abstract class JoystickBase extends Sprite {
    private static final double CONTROL_RATIO = 0.0d;
    protected boolean absolute;
    protected RectF activationRect;
    protected JoystickListener analogueListener;
    private float baseX;
    private float baseY;
    protected GLSprite bg;
    protected float centerX;
    protected float centerY;
    private float controlRatio;
    protected int fingerId;
    protected boolean inverseY;
    private boolean isInitialized;
    protected boolean isPressed;
    private float opacity;
    protected GLSprite thumbAbsolute;
    private float thumbCenterX;
    private float thumbCenterY;
    protected GLSprite thumbNormal;

    public JoystickBase(Context context, Sprite.Align align, boolean absolute) {
        super(align);
        this.opacity = 1.0f;
        this.isPressed = false;
        this.isInitialized = false;
        this.absolute = absolute;
        this.centerX = 0.0f;
        this.centerY = 0.0f;
        int bgResId = getBackgroundDrawableId();
        int thumbResId = getTumbDrawableId();
        int thumbAbsoluteId = getThumbAbsoluteDrawableId();
        if (bgResId != 0) {
            this.bg = new GLSprite(context.getResources(), bgResId);
        }
        if (thumbResId != 0) {
            this.thumbNormal = new GLSprite(context.getResources(), thumbResId);
        }
        if (thumbAbsoluteId != 0) {
            this.thumbAbsolute = new GLSprite(context.getResources(), thumbAbsoluteId);
        }
        this.alignment = align;
        this.fingerId = -1;
        this.controlRatio = 0.5f;
    }

    @Override
    public void surfaceChanged(GL10 gl, int width, int height) {
        if (this.bg != null) {
            this.bg.onSurfaceChanged(gl, width, height);
        }
        if (this.thumbNormal != null) {
            this.thumbNormal.onSurfaceChanged(gl, width, height);
        }
        if (this.thumbAbsolute != null) {
            this.thumbAbsolute.onSurfaceChanged(gl, width, height);
        }
        super.surfaceChanged(gl, width, height);
        updateActivatonRegion(width, height);
        this.isInitialized = true;
    }

    private void updateActivatonRegion(int width, int height) {
        switch (this.alignment) {
            case BOTTOM_LEFT:
                setActivationRect(new Rect(0, 0, width / 2, height));
                return;
            case BOTTOM_RIGHT:
                setActivationRect(new Rect(width / 2, 0, width, height));
                return;
            case BOTTOM_CENTER:
                setActivationRect(new Rect(0, 0, width, height));
                return;
            default:
                return;
        }
    }

    @Override
    public void draw(GL10 gl) {
        updateControlOpacity();
        if (this.bg != null) {
            this.bg.onDraw(gl, this.centerX - (this.bg.width >> 1), this.centerY - (this.bg.height >> 1));
        }
        if (this.absolute) {
            if (this.thumbAbsolute != null) {
                this.thumbAbsolute.onDraw(gl, this.thumbCenterX - (this.thumbNormal.width >> 1), this.thumbCenterY - (this.thumbNormal.height >> 1));
            }
        } else if (this.thumbNormal != null) {
            this.thumbNormal.onDraw(gl, this.thumbCenterX - (this.thumbNormal.width >> 1), this.thumbCenterY - (this.thumbNormal.height >> 1));
        }
    }

    public void setActivationRect(Rect rect) {
        this.activationRect = new RectF(rect);
        switch (this.alignment) {
            case BOTTOM_LEFT:
                this.baseX = this.activationRect.left + (this.bg.width / 2.0f) + this.margin.left;
                this.baseY = (this.activationRect.bottom - (this.bg.height / 2.0f)) - this.margin.bottom;
                break;
            case BOTTOM_RIGHT:
                this.baseX = (this.activationRect.right - (this.bg.width / 2.0f)) - this.margin.right;
                this.baseY = (this.activationRect.bottom - (this.bg.height / 2.0f)) - this.margin.bottom;
                break;
            case BOTTOM_CENTER:
                this.baseX = (this.activationRect.right - this.activationRect.left) / 2.0f;
                this.baseY = (this.activationRect.bottom - (this.bg.height / 2.0f)) - this.margin.bottom;
                break;
        }
        moveToBase(this.activationRect);
    }

    protected void moveToBase(RectF rect) {
        moveTo(this.baseX, this.baseY);
    }

    public void moveTo(float x, float y) {
        this.centerX = x;
        this.centerY = inverseY(y);
        moveThumbTo(x, inverseY(y));
    }

    public void moveThumbTo(float x, float y) {
        double dx = x - this.centerX;
        double dy = y - this.centerY;
        double distance = Math.sqrt((dx * dx) + (dy * dy));
        double angle = Math.atan2(dy, dx);
        float joy_radius = (this.bg.width / 2.0f) - ((this.thumbNormal.width * 0.33f) / 2.0f);
        if (distance > joy_radius) {
            double dx2 = Math.cos(angle) * joy_radius;
            double dy2 = Math.sin(angle) * joy_radius;
            this.thumbCenterX = this.centerX + ((float) dx2);
            this.thumbCenterY = this.centerY + ((float) dy2);
            return;
        }
        this.thumbCenterX = x;
        this.thumbCenterY = y;
    }

    @Override
    public void init(GL10 gl, int program) {
        this.bg.init(gl, program);
        this.thumbNormal.init(gl, program);
        this.thumbAbsolute.init(gl, program);
    }

    @Override
    public boolean onTouchEvent(View v, MotionEvent event) {
        if (this.activationRect == null) {
            return false;
        }
        int action = event.getAction();
        int actionCode = action & MotionEvent.ACTION_MASK;
        int pointerIdx = action >> 8;
        switch (actionCode) {
            case 0:
            case 5:
                if (this.fingerId != -1 || !this.activationRect.contains(event.getX(pointerIdx), event.getY(pointerIdx))) {
                    return false;
                }
                this.fingerId = event.getPointerId(pointerIdx);
                this.isPressed = true;
                onActionDown(event.getX(pointerIdx), event.getY(pointerIdx));
                return true;
            case 1:
            case 6:
                if (this.fingerId == -1 || event.getPointerId(pointerIdx) != this.fingerId) {
                    return false;
                }
                this.fingerId = -1;
                onActionUp();
                this.isPressed = false;
                return true;
            case 2:
                if (this.fingerId == -1) {
                    return false;
                }
                for (int i = 0; i < event.getPointerCount(); i++) {
                    if (event.getPointerId(i) == this.fingerId) {
                        onActionMove(event.getX(i), event.getY(i));
                        return false;
                    }
                }
                return false;
            case MotionEvent.ACTION_CANCEL:
                if (this.fingerId != -1) {
                    clearPressedState();
                }
                return false;
            default:
                return false;
        }
    }

    public void setOnAnalogueChangedListener(JoystickListener listener) {
        this.analogueListener = listener;
    }

    public void setInverseYWhenDraw(boolean inverse) {
        this.inverseY = inverse;
    }

    @Override
    protected void onAlphaChanged(float newAlpha) {
        this.opacity = newAlpha;
    }

    protected int getBackgroundDrawableId() {
        return R.drawable.joystick_halo;
    }

    protected int getTumbDrawableId() {
        return R.drawable.joystick_manuel;
    }

    private int getThumbAbsoluteDrawableId() {
        return R.drawable.joystick_absolut_control;
    }

    protected void onActionDown(float x, float y) {
        this.isPressed = true;
        moveTo(x, y);
        if (this.analogueListener != null) {
            this.analogueListener.onChanged(this, 0.0f, 0.0f);
            this.analogueListener.onPressed(this);
        }
    }

    protected void onActionMove(float x, float y) {
        float radius = (this.bg.width / 2.0f) - ((this.thumbNormal.width * 0.33f) / 2.0f);
        moveThumbTo(x, inverseY(y));
        if (this.analogueListener != null) {
            float xvalue = 0.0f;
            float yvalue = 0.0f;
            if (this.centerX - x > radius - ((this.controlRatio * this.bg.width) / 2.0f)) {
                xvalue = getXValue(this.centerX, x, radius);
            } else if (x - this.centerX > radius - ((this.controlRatio * this.bg.width) / 2.0f)) {
                xvalue = getXValue(this.centerX, x, radius);
            }
            if (this.centerY - inverseY(y) > radius - ((this.controlRatio * this.bg.width) / 2.0f)) {
                yvalue = getYValue(this.centerY, y, radius);
            } else if (inverseY(y) - this.centerY > radius - ((this.controlRatio * this.bg.width) / 2.0f)) {
                yvalue = getYValue(this.centerY, y, radius);
            }
            this.analogueListener.onChanged(this, xvalue, yvalue);
        }
    }

    protected void onActionUp() {
        moveToBase(this.activationRect);
        if (this.analogueListener != null) {
            this.analogueListener.onChanged(this, 0.0f, 0.0f);
            this.analogueListener.onReleased(this);
        }
    }

    protected float inverseY(float y) {
        if (this.inverseY) {
            return this.surfaceHeight - y;
        }
        return y;
    }

    private void updateControlOpacity() {
        if (this.isPressed) {
            if (this.bg != null) {
                this.bg.alpha = 1.0f;
            }
            if (this.bg != null) {
                this.thumbNormal.alpha = 1.0f;
            }
            if (this.thumbAbsolute != null) {
                this.thumbAbsolute.alpha = 1.0f;
                return;
            }
            return;
        }
        if (this.bg != null) {
            this.bg.alpha = this.opacity;
        }
        if (this.thumbNormal != null) {
            this.thumbNormal.alpha = this.opacity;
        }
        if (this.thumbAbsolute != null) {
            this.thumbAbsolute.alpha = this.opacity;
        }
    }

    public void setAlign(Sprite.Align alignment) {
        this.alignment = alignment;
    }

    @Override
    public boolean isInitialized() {
        return this.isInitialized;
    }

    @Override
    public void setViewAndProjectionMatrices(float[] vMatrix, float[] projMatrix) {
        this.bg.setViewAndProjectionMatrices(vMatrix, projMatrix);
        this.thumbNormal.setViewAndProjectionMatrices(vMatrix, projMatrix);
        this.thumbAbsolute.setViewAndProjectionMatrices(vMatrix, projMatrix);
    }

    @Override
    public int getWidth() {
        return this.bg.width;
    }

    @Override
    public int getHeight() {
        return this.bg.height;
    }

    public boolean isAbsoluteControl() {
        return this.absolute;
    }

    @Override
    public void freeResources() {
        this.bg.freeResources();
        this.thumbNormal.freeResources();
        this.thumbAbsolute.freeResources();
    }

    private float getXValue(float centerX, float x, float radius) {
        return ((-1.0f) * ((centerX - x) - (radius - (this.controlRatio * (radius * 2.0f))))) / (this.controlRatio * (radius * 2.0f));
    }

    private float getYValue(float centerY, float y, float radius) {
        return ((-1.0f) * ((centerY - inverseY(y)) - (radius - (this.controlRatio * (radius * 2.0f))))) / (this.controlRatio * (radius * 2.0f));
    }

    public void setAbsolute(boolean b) {
        this.absolute = b;
    }

    public void clearPressedState() {
        onActionUp();
        this.isPressed = false;
        this.fingerId = -1;
    }
}

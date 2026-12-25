package com.parrot.freeflight.ui.hud;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;
import com.parrot.freeflight.ui.gl.GLSprite;
import com.parrot.freeflight.ui.hud.Sprite;
import javax.microedition.khronos.opengles.GL10;

public class Image extends Sprite {
    private SizeParams heightParam;
    private boolean isInitialized;
    private GLSprite sprite;
    private SizeParams widthParam;

    public enum SizeParams {
        NONE,
        FILL_SCREEN
    }

    public Image(Resources resources, int resId, Sprite.Align align) {
        super(align);
        this.widthParam = SizeParams.NONE;
        this.heightParam = SizeParams.NONE;
        this.isInitialized = false;
        this.sprite = new GLSprite(resources, resId);
    }

    @Override
    public void init(GL10 gl, int program) {
        this.sprite.init(gl, program);
        this.isInitialized = true;
    }

    @Override
    public void surfaceChanged(GL10 gl, int width, int height) {
        this.sprite.onSurfaceChanged(gl, width, height);
        if (this.widthParam == SizeParams.FILL_SCREEN) {
            this.sprite.setSize(width, this.sprite.height);
        }
        super.surfaceChanged(gl, width, height);
    }

    @Override
    public void draw(GL10 gl) {
        this.sprite.onDraw(gl, this.bounds.left, (this.surfaceHeight - this.bounds.top) - this.sprite.height);
    }

    @Override
    public boolean onTouchEvent(View v, MotionEvent event) {
        return false;
    }

    @Override
    protected void onAlphaChanged(float newAlpha) {
        this.sprite.setAlpha(newAlpha);
    }

    @Override
    public boolean isInitialized() {
        return this.isInitialized;
    }

    @Override
    public void setViewAndProjectionMatrices(float[] vMatrix, float[] projMatrix) {
        this.sprite.setViewAndProjectionMatrices(vMatrix, projMatrix);
    }

    public void setBounds(Rect rect) {
        this.bounds = rect;
    }

    public void setPosition(int x, int y) {
        this.bounds.offsetTo(x, y);
    }

    @Override
    public int getWidth() {
        return this.sprite.width;
    }

    @Override
    public int getHeight() {
        return this.sprite.height;
    }

    public void setSizeParams(SizeParams width, SizeParams height) {
        this.widthParam = width;
        this.heightParam = height;
    }

    @Override
    public void freeResources() {
        this.sprite.freeResources();
    }
}

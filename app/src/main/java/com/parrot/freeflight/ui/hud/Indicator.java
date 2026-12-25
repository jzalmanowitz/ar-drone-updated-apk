package com.parrot.freeflight.ui.hud;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import com.parrot.freeflight.ui.gl.GLSprite;
import com.parrot.freeflight.ui.hud.Sprite;
import javax.microedition.khronos.opengles.GL10;

public class Indicator extends Sprite {
    private GLSprite[] indicatorStates;
    private boolean initialized;
    private int value;

    public Indicator(Resources resources, int[] drawableIds, Sprite.Align alignment) {
        super(alignment);
        this.indicatorStates = new GLSprite[drawableIds.length];
        for (int i = 0; i < drawableIds.length; i++) {
            GLSprite sprite = new GLSprite(resources, drawableIds[i]);
            this.indicatorStates[i] = sprite;
        }
    }

    @Override
    public void init(GL10 gl, int program) {
        for (int i = 0; i < this.indicatorStates.length; i++) {
            GLSprite sprite = this.indicatorStates[i];
            sprite.init(gl, program);
        }
        this.initialized = true;
    }

    @Override
    public void draw(GL10 gl) {
        GLSprite sprite = this.indicatorStates[this.value];
        sprite.onDraw(gl, this.bounds.left, (this.surfaceHeight - this.bounds.top) - sprite.height);
    }

    @Override
    public boolean onTouchEvent(View v, MotionEvent event) {
        return false;
    }

    @Override
    public boolean isInitialized() {
        return this.initialized;
    }

    @Override
    public void setViewAndProjectionMatrices(float[] vMatrix, float[] projMatrix) {
        for (int i = 0; i < this.indicatorStates.length; i++) {
            this.indicatorStates[i].setViewAndProjectionMatrices(vMatrix, projMatrix);
        }
    }

    @Override
    public int getWidth() {
        return this.indicatorStates[this.value].width;
    }

    @Override
    public int getHeight() {
        return this.indicatorStates[this.value].height;
    }

    public void setValue(int value) {
        if (value < 0 || value >= this.indicatorStates.length) {
            throw new IllegalArgumentException("Value " + value + " is out of bounds");
        }
        this.value = value;
    }

    @Override
    public void freeResources() {
        for (int i = 0; i < this.indicatorStates.length; i++) {
            this.indicatorStates[i].freeResources();
        }
    }
}

package com.parrot.freeflight.ui.hud;

import android.graphics.Color;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import com.parrot.freeflight.ui.gl.GLSprite;
import com.parrot.freeflight.ui.hud.Sprite;
import javax.microedition.khronos.opengles.GL10;

public class Text extends Sprite {
    public static final int INVISIBLE = 0;
    public static final int VISIBLE = 1;
    private volatile boolean blink;
    private Paint paint;
    private long prevNano;
    private Resources res;
    private GLSprite sprite;
    private volatile String text;
    private volatile boolean updateTexture;
    private volatile int visibility;

    public Text(Context context, String text, Sprite.Align alignment) {
        super(alignment);
        this.res = context.getResources();
        this.paint = new Paint();
        Resources res = context.getResources();
        this.paint.setColor(Color.WHITE);
        this.paint.setTextSize(24.0f);
        this.paint.setAntiAlias(true);
        this.paint.setSubpixelText(true);
        this.text = text;
        initSprite();
        this.updateTexture = false;
        this.visibility = 1;
    }

    private void initSprite() {
        Bitmap bitmap = createBitmapToRender();
        this.sprite = new GLSprite(this.res, bitmap);
        bitmap.recycle();
    }

    private Bitmap createBitmapToRender() {
        float width = 1.0f;
        float height = 1.0f;
        if (this.text.length() > 0) {
            width = this.paint.measureText(this.text);
            height = this.paint.getTextSize();
        }
        Bitmap bitmap = Bitmap.createBitmap(Math.round(width), Math.round(height), Bitmap.Config.ARGB_4444);
        bitmap.eraseColor(0);
        bitmap.setDensity(this.res.getDisplayMetrics().densityDpi);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawText(this.text, 0.0f, height - this.paint.getFontMetrics().bottom, this.paint);
        return bitmap;
    }

    @Override
    public void init(GL10 gl, int program) {
        this.sprite.init(gl, program);
    }

    @Override
    public void draw(GL10 gl) {
        if (this.updateTexture) {
            this.updateTexture = false; // first, so that a text set while drawing is not lost
            Bitmap bitmap = createBitmapToRender();
            this.sprite.updateTexture(this.res, bitmap);
            layout(this.surfaceWidth, this.surfaceHeight);
        }
        if (this.blink) {
            long nano = System.currentTimeMillis();
            if (nano - this.prevNano > 500) {
                this.prevNano = nano;
                if (this.sprite.alpha >= 1.0f) {
                    this.sprite.setAlpha(0.0f);
                } else {
                    this.sprite.setAlpha(1.0f);
                }
            }
        }
        if (this.visibility == 1) {
            this.sprite.onDraw(gl, this.bounds.left, (this.surfaceHeight - this.bounds.top) - this.sprite.height);
        }
    }

    @Override
    public boolean onTouchEvent(View v, MotionEvent event) {
        return false;
    }

    @Override
    public void onAlphaChanged(float newAlpha) {
        this.sprite.setAlpha(newAlpha);
    }

    @Override
    public boolean isInitialized() {
        return this.sprite.isReadyToDraw();
    }

    @Override
    public void setViewAndProjectionMatrices(float[] vMatrix, float[] projMatrix) {
        this.sprite.setViewAndProjectionMatrices(vMatrix, projMatrix);
    }

    @Override
    public int getWidth() {
        return this.sprite.width;
    }

    @Override
    public int getHeight() {
        return this.sprite.height;
    }

    public void setTextSize(int size) {
        if (this.paint.getTextSize() != size) {
            this.paint.setTextSize(size);
            invalidate();
        }
    }

    public void setTextColor(int color) {
        if (color != this.paint.getColor()) {
            this.paint.setColor(color);
            invalidate();
        }
    }

    public void setText(String string) {
        if (!this.text.equals(string)) {
            this.text = string;
            invalidate();
        }
    }

    public void setBold(boolean bold) {
        if (bold) {
            this.paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        } else {
            this.paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        }
    }

    public void setVisibility(int visibility) {
        this.visibility = visibility;
    }

    private void invalidate() {
        this.updateTexture = true;
    }

    public void blink(boolean b) {
        this.blink = b;
    }

    public void setTypeface(Typeface tf) {
        this.paint.setTypeface(tf);
        invalidate();
    }

    @Override
    public void freeResources() {
        this.sprite.freeResources();
    }
}

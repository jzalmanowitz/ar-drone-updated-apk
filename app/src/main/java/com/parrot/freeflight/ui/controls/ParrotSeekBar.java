package com.parrot.freeflight.ui.controls;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.widget.SeekBar;
import android.widget.TableLayout;
import android.widget.TextView;
import com.parrot.freeflight.R;

public class ParrotSeekBar extends SeekBar {
    private TextView lowerBoundView;
    private int textColor;
    private TextView upperBoundView;

    public ParrotSeekBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.textColor = -1;
        setThumbOffset(2);
        this.lowerBoundView = new TextView(context, attrs);
        this.lowerBoundView.setLayoutParams(new TableLayout.LayoutParams(-2, -1));
        this.lowerBoundView.setGravity(3);
        this.upperBoundView = new TextView(context, attrs);
        this.upperBoundView.setLayoutParams(new TableLayout.LayoutParams(-2, -1));
        this.upperBoundView.setGravity(5);
        initControl(context, attrs);
        updateTextColor();
    }

    public ParrotSeekBar(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        this.textColor = -1;
        setThumbOffset(2);
        this.lowerBoundView = new TextView(context, attrs, defStyle);
        this.lowerBoundView.setLayoutParams(new TableLayout.LayoutParams(-2, -1));
        this.lowerBoundView.setGravity(3);
        this.upperBoundView = new TextView(context, attrs, defStyle);
        this.upperBoundView.setLayoutParams(new TableLayout.LayoutParams(-2, -1));
        this.upperBoundView.setGravity(5);
        initControl(context, attrs);
        updateTextColor();
    }

    private void initControl(Context context, AttributeSet attrs) {
        Resources res = context.getResources();
        float topPadding = res.getDimension(R.dimen.settings_seek_text_padding_top);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.ParrotSeekBar);
        float lowerBoundLeft = a.getDimension(R.styleable.ParrotSeekBar_lowerValuePaddingLeft, 0.0f);
        float upperBoundRight = a.getDimension(R.styleable.ParrotSeekBar_upperValuePaddingRight, 0.0f);
        float topPadding2 = a.getDimension(R.styleable.ParrotSeekBar_textPaddingTop, topPadding);
        String upperBoundText = a.getString(R.styleable.ParrotSeekBar_upperBoundText);
        String lowerBoundText = a.getString(R.styleable.ParrotSeekBar_lowerBoundText);
        this.lowerBoundView.setText(lowerBoundText);
        this.upperBoundView.setText(upperBoundText);
        this.lowerBoundView.setPadding((int) lowerBoundLeft, (int) topPadding2, 0, 0);
        this.upperBoundView.setPadding(0, (int) topPadding2, (int) upperBoundRight, 0);
        a.recycle();
    }

    @Override
    protected synchronized void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        this.lowerBoundView.draw(canvas);
        this.upperBoundView.draw(canvas);
    }

    @Override
    public void invalidate() {
        updateTextColor();
        super.invalidate();
    }

    private void updateTextColor() {
        float progr = (float) getProgress() / getMax();
        if (this.lowerBoundView != null) {
            if (progr < 0.05d) {
                this.lowerBoundView.setTextColor(-16777216);
            } else {
                this.lowerBoundView.setTextColor(this.textColor);
            }
        }
        if (this.upperBoundView != null) {
            if (progr > 0.93d) {
                this.upperBoundView.setTextColor(-16777216);
            } else {
                this.upperBoundView.setTextColor(this.textColor);
            }
        }
    }

    @Override
    protected synchronized void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        this.lowerBoundView.measure(widthMeasureSpec, heightMeasureSpec);
        this.upperBoundView.measure(widthMeasureSpec, heightMeasureSpec);
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        this.lowerBoundView.layout(left, top, right, bottom);
        this.upperBoundView.layout(left, top, right, bottom);
    }

    public void setTypeface(Typeface tf) {
        this.lowerBoundView.setTypeface(tf);
        this.upperBoundView.setTypeface(tf);
    }
}

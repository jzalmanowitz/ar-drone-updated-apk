package com.parrot.freeflight.ui.controls;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import androidx.viewpager.widget.ViewPager;
import android.util.AttributeSet;
import android.view.View;
import com.parrot.freeflight.R;

public class ViewPagerIndicator extends View implements ViewPager.OnPageChangeListener {
    private int currentPage;
    private int dy;
    private float gap;
    private int pageCount;
    private Paint pageIndicatorCurrentPaint;
    private Paint pageIndicatorPaint;
    private float radius;
    private int startX;
    private ViewPager.OnPageChangeListener viewPagerListener;

    public ViewPagerIndicator(Context context, AttributeSet attrs) {
        this(context, attrs, R.attr.viewPagerIndicatorStyle);
    }

    public ViewPagerIndicator(Context context) {
        this(context, null);
    }

    public ViewPagerIndicator(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        this.currentPage = 1;
        this.pageCount = 5;
        Resources res = context.getResources();
        this.radius = res.getDimension(R.dimen.default_circle_indicator_radius);
        this.gap = res.getDimension(R.dimen.default_circle_indicator_gap);
        int currentPageColor = res.getColor(R.color.default_circle_indicator_active_color);
        int pageColor = res.getColor(R.color.default_circle_indicator_color);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.ViewPagerIndicator, defStyle, R.style.ViewPagerIndicatorStyle);
        this.radius = a.getDimension(R.styleable.ViewPagerIndicator_radius, this.radius);
        this.gap = a.getDimension(R.styleable.ViewPagerIndicator_gap, this.gap);
        int pageColor2 = a.getColor(R.styleable.ViewPagerIndicator_color, pageColor);
        int currentPageColor2 = a.getColor(R.styleable.ViewPagerIndicator_activeColor, currentPageColor);
        a.recycle();
        this.pageIndicatorPaint = new Paint();
        this.pageIndicatorPaint.setAntiAlias(true);
        this.pageIndicatorPaint.setColor(pageColor2);
        this.pageIndicatorPaint.setStyle(Paint.Style.FILL);
        this.pageIndicatorCurrentPaint = new Paint(this.pageIndicatorPaint);
        this.pageIndicatorCurrentPaint.setColor(currentPageColor2);
    }

    public void setViewPager(ViewPager viewPager) {
        if (viewPager.getAdapter() == null) {
            throw new IllegalStateException("View pager should be bind to adapter first.");
        }
        this.pageCount = viewPager.getAdapter().getCount();
        this.currentPage = viewPager.getCurrentItem();
        viewPager.setOnPageChangeListener(this);
        invalidate();
    }

    public void setOnPageChangeListener(ViewPager.OnPageChangeListener listener) {
        this.viewPagerListener = listener;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        for (int i = 0; i < this.pageCount; i++) {
            int dx = this.startX + ((int) (this.radius + getPaddingLeft() + (i * this.radius * 3.0f) + (i * this.gap)));
            if (this.currentPage == i) {
                canvas.drawCircle(dx, this.dy, this.radius, this.pageIndicatorCurrentPaint);
            } else {
                canvas.drawCircle(dx, this.dy, this.radius, this.pageIndicatorPaint);
            }
        }
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        this.dy = (getHeight() / 2) + 1;
        this.startX = (getWidth() - ((int) ((((this.radius + getPaddingLeft()) + getPaddingRight()) + ((this.pageCount * this.radius) * 3.0f)) + (this.gap * (this.pageCount - 1))))) / 2;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(measureWidth(widthMeasureSpec), measureHeight(heightMeasureSpec));
    }

    private int measureWidth(int measureSpec) {
        int mode = View.MeasureSpec.getMode(measureSpec);
        int size = View.MeasureSpec.getSize(measureSpec);
        if (mode != 1073741824) {
            int width = getPaddingLeft() + getPaddingRight() + ((int) ((this.pageCount * this.radius * 3.0f) + (this.gap * this.pageCount)));
            return mode == Integer.MIN_VALUE ? Math.min(size, width) : width;
        }
        return size;
    }

    private int measureHeight(int measureSpec) {
        int mode = View.MeasureSpec.getMode(measureSpec);
        int size = View.MeasureSpec.getSize(measureSpec);
        if (mode != 1073741824) {
            int height = getPaddingTop() + getPaddingBottom() + ((int) (this.radius * 3.0f));
            return mode == Integer.MIN_VALUE ? Math.min(size, height) : height;
        }
        return size;
    }

    @Override
    public void onPageScrollStateChanged(int arg0) {
        if (this.viewPagerListener != null) {
            this.viewPagerListener.onPageScrollStateChanged(arg0);
        }
    }

    @Override
    public void onPageScrolled(int arg0, float arg1, int arg2) {
        if (this.viewPagerListener != null) {
            this.viewPagerListener.onPageScrolled(arg0, arg1, arg2);
        }
    }

    @Override
    public void onPageSelected(int arg0) {
        this.currentPage = arg0;
        invalidate();
        if (this.viewPagerListener != null) {
            this.viewPagerListener.onPageSelected(arg0);
        }
    }
}

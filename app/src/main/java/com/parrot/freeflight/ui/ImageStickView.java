package com.parrot.freeflight.ui;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Matrix;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import com.parrot.freeflight.R;

public class ImageStickView extends ViewGroup {
    private static final int DEF_VALUE = Integer.MIN_VALUE;
    private int baseViewId;

    public ImageStickView(Context context) {
        super(context);
        initView(context, null);
    }

    public ImageStickView(Context context, AttributeSet attrs) {
        super(context, attrs);
        initView(context, attrs);
    }

    public ImageStickView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        initView(context, attrs);
    }

    private void initView(Context theContext, AttributeSet attrs) {
        if (attrs != null) {
            TypedArray a = theContext.obtainStyledAttributes(attrs, R.styleable.ImageStickView);
            this.baseViewId = a.getResourceId(R.styleable.ImageStickView_baseViewId, DEF_VALUE);
            a.recycle();
        }
    }

    public int getBaseViewId() {
        return this.baseViewId;
    }

    public void setBaseViewId(int baseViewId) {
        this.baseViewId = baseViewId;
    }

    private void checkBaseView() {
        View baseView = findViewById(this.baseViewId);
        if (baseView == null) {
            throw new IllegalStateException("Base Image View musn't be null");
        }
    }

    @Override
    protected void onAttachedToWindow() {
        checkBaseView();
        super.onAttachedToWindow();
    }

    @Override
    public LayoutParams generateLayoutParams(AttributeSet attrs) {
        return new LayoutParams(getContext(), attrs);
    }

    @Override
    protected ViewGroup.LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(-2, -2);
    }

    @Override
    protected boolean checkLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams;
    }

    @Override
    protected ViewGroup.LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        return new LayoutParams(p);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        checkBaseView();
        ImageView base = (ImageView) findViewById(this.baseViewId);
        base.measure(widthMeasureSpec, heightMeasureSpec);
        int width = base.getMeasuredWidth();
        int height = base.getMeasuredHeight();
        setMeasuredDimension(width, height);
        Matrix imageMatrix = base.getImageMatrix();
        int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getId() != this.baseViewId && child.getVisibility() != View.GONE) {
                LayoutParams params = (LayoutParams) child.getLayoutParams();
                child.measure(getWidthMeasureSpecForChild(imageMatrix, width, params), getHeightMeasureSpecForChild(imageMatrix, height, params));
            }
        }
    }

    private int getWidthMeasureSpecForChild(Matrix imageScaleMatrix, int theParentWigth, LayoutParams theChildLP) {
        int leftMarginPx = theChildLP.anchorLeft == DEF_VALUE ? 0 : getMappedHorAnchor(imageScaleMatrix, theChildLP.anchorLeft);
        int rightMarginPx = theChildLP.anchorRight == DEF_VALUE ? theParentWigth : getMappedHorAnchor(imageScaleMatrix, theChildLP.anchorRight);
        int maxWidth = rightMarginPx - leftMarginPx;
        if (theChildLP.width == -2) {
            return View.MeasureSpec.makeMeasureSpec(maxWidth, View.MeasureSpec.AT_MOST);
        }
        return View.MeasureSpec.makeMeasureSpec(maxWidth, View.MeasureSpec.EXACTLY);
    }

    private int getHeightMeasureSpecForChild(Matrix imageScaleMatrix, int theParentHeight, LayoutParams theChildLP) {
        int topMarginPx = theChildLP.anchorTop == DEF_VALUE ? 0 : getMappedVertAnchor(imageScaleMatrix, theChildLP.anchorTop);
        int bottomtMarginPx = theChildLP.anchorBottom == DEF_VALUE ? theParentHeight : getMappedVertAnchor(imageScaleMatrix, theChildLP.anchorBottom);
        int maxHeight = bottomtMarginPx - topMarginPx;
        if (theChildLP.width == -2) {
            return View.MeasureSpec.makeMeasureSpec(maxHeight, View.MeasureSpec.AT_MOST);
        }
        return View.MeasureSpec.makeMeasureSpec(maxHeight, View.MeasureSpec.EXACTLY);
    }

    private int getMappedHorAnchor(Matrix imageScaleMatrix, int theMargin) {
        float[] point = {theMargin, 0.0f};
        imageScaleMatrix.mapPoints(point);
        return (int) point[0];
    }

    private int getMappedVertAnchor(Matrix imageScaleMatrix, int theMargin) {
        float[] point = {0.0f, theMargin};
        imageScaleMatrix.mapPoints(point);
        return (int) point[1];
    }

    public static class LayoutParams extends ViewGroup.LayoutParams {
        private int anchorBottom;
        private int anchorLeft;
        private int anchorRight;
        private int anchorTop;

        public LayoutParams(int arg0, int arg1) {
            super(arg0, arg1);
            this.anchorTop = ImageStickView.DEF_VALUE;
            this.anchorLeft = ImageStickView.DEF_VALUE;
            this.anchorRight = ImageStickView.DEF_VALUE;
            this.anchorBottom = ImageStickView.DEF_VALUE;
        }

        public LayoutParams(ViewGroup.LayoutParams arg0) {
            super(arg0);
            this.anchorTop = ImageStickView.DEF_VALUE;
            this.anchorLeft = ImageStickView.DEF_VALUE;
            this.anchorRight = ImageStickView.DEF_VALUE;
            this.anchorBottom = ImageStickView.DEF_VALUE;
            if (arg0 instanceof LayoutParams) {
                LayoutParams params = (LayoutParams) arg0;
                this.anchorTop = params.anchorTop;
                this.anchorBottom = params.anchorBottom;
                this.anchorLeft = params.anchorLeft;
                this.anchorRight = params.anchorRight;
            }
        }

        public LayoutParams(Context arg0, AttributeSet arg1) {
            super(arg0, arg1);
            this.anchorTop = ImageStickView.DEF_VALUE;
            this.anchorLeft = ImageStickView.DEF_VALUE;
            this.anchorRight = ImageStickView.DEF_VALUE;
            this.anchorBottom = ImageStickView.DEF_VALUE;
            TypedArray a = arg0.obtainStyledAttributes(arg1, R.styleable.ImageStickView_Layout);
            this.anchorLeft = a.getInteger(R.styleable.ImageStickView_Layout_layout_anchorLeft, ImageStickView.DEF_VALUE);
            this.anchorTop = a.getInteger(R.styleable.ImageStickView_Layout_layout_anchorTop, ImageStickView.DEF_VALUE);
            this.anchorRight = a.getInteger(R.styleable.ImageStickView_Layout_layout_anchorRight, ImageStickView.DEF_VALUE);
            this.anchorBottom = a.getInteger(R.styleable.ImageStickView_Layout_layout_anchorBottom, ImageStickView.DEF_VALUE);
            a.recycle();
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        ImageView base = (ImageView) findViewById(this.baseViewId);
        int width = r - l;
        int height = b - t;
        base.layout(0, 0, width, height);
        Matrix imageMatrix = base.getImageMatrix();
        int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getId() != this.baseViewId && child.getVisibility() != View.GONE) {
                LayoutParams params = (LayoutParams) child.getLayoutParams();
                layoutChild(imageMatrix, child, params);
            }
        }
    }

    private void layoutChild(Matrix theMatrix, View theChild, LayoutParams theParams) {
        int left;
        int right;
        int top;
        int bottom;
        if (theParams.anchorLeft != DEF_VALUE) {
            left = getMappedHorAnchor(theMatrix, theParams.anchorLeft);
            right = left + theChild.getMeasuredWidth();
        } else if (theParams.anchorRight != DEF_VALUE) {
            right = getMappedHorAnchor(theMatrix, theParams.anchorRight);
            left = right - theChild.getMeasuredWidth();
        } else {
            left = getMappedHorAnchor(theMatrix, 0);
            right = left + theChild.getMeasuredWidth();
        }
        if (theParams.anchorTop != DEF_VALUE) {
            top = getMappedVertAnchor(theMatrix, theParams.anchorTop);
            bottom = top + theChild.getMeasuredHeight();
        } else if (theParams.anchorBottom != DEF_VALUE) {
            bottom = getMappedVertAnchor(theMatrix, theParams.anchorBottom);
            top = bottom - theChild.getMeasuredHeight();
        } else {
            top = getMappedVertAnchor(theMatrix, 0);
            bottom = top + theChild.getMeasuredHeight();
        }
        theChild.layout(left, top, right, bottom);
    }
}

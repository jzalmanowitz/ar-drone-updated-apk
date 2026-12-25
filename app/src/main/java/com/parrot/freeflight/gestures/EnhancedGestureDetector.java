package com.parrot.freeflight.gestures;

import android.content.Context;
import android.view.GestureDetector;
import android.view.MotionEvent;

public class EnhancedGestureDetector extends GestureDetector {
    private static final int COORDINATE_DELTA = 50;
    private static final int DOUBLE_TAP_TIMESTAMP_DELTA = 200;
    private GestureDetector.OnDoubleTapListener listener;
    private long timestampLast;
    private float xLast;
    private float yLast;

    public EnhancedGestureDetector(Context context, GestureDetector.OnGestureListener listener) {
        super(context, listener);
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == 6) {
            long currTimestamp = ev.getEventTime();
            if (ev.getPointerCount() > 1) {
                if (currTimestamp - this.timestampLast < 200 && Math.abs(ev.getX(1) - this.xLast) < 50.0f && Math.abs(ev.getY(1) - this.yLast) < 50.0f && this.listener != null) {
                    return this.listener.onDoubleTap(ev);
                }
                this.xLast = ev.getX(1);
                this.yLast = ev.getY(1);
                this.timestampLast = ev.getEventTime();
            }
        }
        return super.onTouchEvent(ev);
    }

    @Override
    public void setOnDoubleTapListener(GestureDetector.OnDoubleTapListener onDoubleTapListener) {
        super.setOnDoubleTapListener(onDoubleTapListener);
        this.listener = onDoubleTapListener;
    }
}

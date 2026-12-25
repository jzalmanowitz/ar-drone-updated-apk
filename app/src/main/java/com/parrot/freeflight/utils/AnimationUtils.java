package com.parrot.freeflight.utils;

import android.annotation.SuppressLint;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;

@SuppressLint({"NewApi"})
public final class AnimationUtils {
    private AnimationUtils() {
    }

    public static Animation makeInvisibleAnimated(View view) {
        Animation a = new AlphaAnimation(1.0f, 0.0f);
        a.setDuration(500L);
        a.setAnimationListener(getFadeOutListener(view));
        view.startAnimation(a);
        return a;
    }

    @SuppressLint({"NewApi"})
    public static Animation makeVisibleAnimated(View view) {
        Animation a = new AlphaAnimation(0.0f, 1.0f);
        a.setDuration(500L);
        a.setAnimationListener(getFadeInListener(view));
        view.startAnimation(a);
        return a;
    }

    private static Animation.AnimationListener getFadeOutListener(final View view) {
        Animation.AnimationListener fadeOutListener = new Animation.AnimationListener() {
            @Override
            public void onAnimationEnd(Animation animation) {
                view.setVisibility(View.INVISIBLE);
            }

            @Override
            public void onAnimationRepeat(Animation animation) {
            }

            @Override
            public void onAnimationStart(Animation animation) {
            }
        };
        return fadeOutListener;
    }

    private static Animation.AnimationListener getFadeInListener(final View view) {
        Animation.AnimationListener fadeInListener = new Animation.AnimationListener() {
            @Override
            public void onAnimationEnd(Animation animation) {
            }

            @Override
            public void onAnimationRepeat(Animation animation) {
            }

            @Override
            public void onAnimationStart(Animation animation) {
                view.setVisibility(View.VISIBLE);
            }
        };
        return fadeInListener;
    }
}

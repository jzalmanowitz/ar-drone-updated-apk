package com.parrot.freeflight.ui;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.view.View;
import android.view.animation.Animation;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.RelativeLayout;
import android.widget.TextView;
import com.parrot.freeflight.R;
import com.parrot.freeflight.activities.DashboardActivity;
import com.parrot.freeflight.utils.AnimationUtils;

public class ActionBar implements View.OnClickListener {
    private final Activity activity;
    private Animation animationCurrent;
    private final View view;
    private WebView webView;
    private final View.OnClickListener homeBtnCLickListener = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            ActionBar.this.startDashboardActivity();
        }
    };
    private final View.OnClickListener backBtnCLickListener = new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            ActionBar.this.activity.finish();
        }
    };

    public enum Background {
        ACCENT,
        ACCENT_HALF_TRANSP
    }

    public ActionBar(Activity activity, View view) {
        this.view = view;
        this.activity = activity;
    }

    public void initBackButton() {
        ImageButton btnBack = (ImageButton) this.view.findViewById(R.id.btn_back_home);
        btnBack.setOnClickListener(this.backBtnCLickListener);
        btnBack.setVisibility(View.VISIBLE);
        btnBack.setImageDrawable(this.activity.getResources().getDrawable(R.drawable.btn_back_arrow));
    }

    public void initHomeButton() {
        ImageButton btnHome = (ImageButton) this.view.findViewById(R.id.btn_back_home);
        btnHome.setOnClickListener(this.homeBtnCLickListener);
        btnHome.setVisibility(View.VISIBLE);
        btnHome.setImageDrawable(this.activity.getResources().getDrawable(R.drawable.btn_home));
    }

    public void initShareButton(View.OnClickListener listener) {
        Button btnShare = (Button) this.view.findViewById(R.id.btnShare);
        btnShare.setOnClickListener(listener);
        btnShare.setVisibility(View.VISIBLE);
    }

    public void changeBackground(Background bg) {
        RelativeLayout layout = (RelativeLayout) this.view;
        switch (bg) {
            case ACCENT:
                layout.setBackgroundResource(R.color.accent);
                return;
            case ACCENT_HALF_TRANSP:
                layout.setBackgroundResource(R.color.accent_half_transp);
                return;
            default:
                return;
        }
    }

    public void setWebView(WebView webView) {
        this.webView = webView;
        View webButtons = this.view.findViewById(R.id.webButtons);
        webButtons.setVisibility(webView != null ? View.VISIBLE : View.GONE);
        View btnForward = this.view.findViewById(R.id.btnGoForward);
        View btnBack = this.view.findViewById(R.id.btnGoBack);
        btnForward.setOnClickListener(this);
        btnBack.setOnClickListener(this);
        if (webView != null) {
            btnBack.setEnabled(webView.canGoBack());
            btnForward.setEnabled(webView.canGoForward());
        }
    }

    public void refreshWebButtonState() {
        if (this.webView != null) {
            View btnForward = this.view.findViewById(R.id.btnGoForward);
            View btnBack = this.view.findViewById(R.id.btnGoBack);
            btnBack.setEnabled(this.webView.canGoBack());
            btnForward.setEnabled(this.webView.canGoForward());
        }
    }

    public void setTitle(String title) {
        TextView txtTitle = (TextView) this.view.findViewById(R.id.txt_title);
        txtTitle.setText(title);
        txtTitle.setVisibility(View.VISIBLE);
    }

    public void startDashboardActivity() {
        Intent intent = new Intent(this.activity, (Class<?>) DashboardActivity.class);
        this.activity.startActivity(intent);
        this.activity.finish();
    }

    @Override
    public void onClick(View v) {
        if (this.webView != null) {
            switch (v.getId()) {
                case R.id.btnGoBack:
                    this.webView.goBack();
                    v.setEnabled(this.webView.canGoBack());
                    return;
                case R.id.btnGoForward:
                    this.webView.goForward();
                    v.setEnabled(this.webView.canGoForward());
                    return;
                default:
                    return;
            }
        }
    }

    @SuppressLint({"NewApi"})
    public boolean isVisible() {
        return Build.VERSION.SDK_INT >= 11 ? this.view.getVisibility() == View.VISIBLE && this.view.getAlpha() >= 0.0f : this.view.getVisibility() == View.VISIBLE;
    }

    public void hide(boolean animated) {
        if (animated && this.view.getVisibility() == View.VISIBLE) {
            if (this.animationCurrent == null || this.animationCurrent.hasEnded()) {
                this.animationCurrent = AnimationUtils.makeInvisibleAnimated(this.view);
                return;
            }
            return;
        }
        this.view.setVisibility(View.INVISIBLE);
    }

    public void hideDelayed(int delay, final boolean animated) {
        if (delay < 0) {
            throw new IllegalArgumentException("Delay should be positive");
        }
        this.view.postDelayed(new Runnable() {
            @Override
            public void run() {
                ActionBar.this.hide(animated);
            }
        }, 3000L);
    }

    public void show(boolean animated) {
        if (!isVisible()) {
            if (animated) {
                if (this.animationCurrent == null || this.animationCurrent.hasEnded()) {
                    this.animationCurrent = AnimationUtils.makeVisibleAnimated(this.view);
                    return;
                }
                return;
            }
            this.view.setVisibility(View.VISIBLE);
        }
    }

    public View getView() {
        return this.view;
    }

    public String getTitle() {
        return ((TextView) this.view.findViewById(R.id.txt_title)).getText().toString();
    }
}

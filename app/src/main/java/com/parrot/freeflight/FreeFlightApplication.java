package com.parrot.freeflight;

import android.app.Application;
import com.parrot.freeflight.settings.ApplicationSettings;

public class FreeFlightApplication extends Application {
    private ApplicationSettings settings;

    @Override
    public void onCreate() {
        super.onCreate();
        this.settings = new ApplicationSettings(this);
    }

    public ApplicationSettings getAppSettings() {
        return this.settings;
    }
}

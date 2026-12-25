package com.parrot.freeflight.tasks;

import android.content.Context;
import android.os.AsyncTask;
import com.parrot.freeflight.utils.ARDroneMediaGallery;

public class CheckMediaAvailabilityTask extends AsyncTask<Void, Void, Boolean> {
    private Context context;

    public CheckMediaAvailabilityTask(Context context) {
        this.context = context;
    }

    @Override
    public Boolean doInBackground(Void... params) {
        ARDroneMediaGallery gallery = new ARDroneMediaGallery(this.context);
        return Boolean.valueOf(gallery.countOfMedia() > 0);
    }
}

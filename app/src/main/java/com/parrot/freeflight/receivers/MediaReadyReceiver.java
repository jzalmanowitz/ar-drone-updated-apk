package com.parrot.freeflight.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import com.parrot.freeflight.service.DroneControlService;
import java.io.File;

public class MediaReadyReceiver extends BroadcastReceiver {
    private MediaReadyDelegate delegate;

    public MediaReadyReceiver(MediaReadyDelegate delegate) {
        this.delegate = delegate;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (action.equals(DroneControlService.NEW_MEDIA_IS_AVAILABLE_ACTION)) {
            String path = intent.getStringExtra(DroneControlService.EXTRA_MEDIA_PATH);
            if (this.delegate != null && path != null) {
                this.delegate.onMediaReady(new File(path));
            }
        }
    }

    public static IntentFilter createFilter() {
        IntentFilter mediaReadyFilter = new IntentFilter();
        mediaReadyFilter.addAction(DroneControlService.NEW_MEDIA_IS_AVAILABLE_ACTION);
        return mediaReadyFilter;
    }
}

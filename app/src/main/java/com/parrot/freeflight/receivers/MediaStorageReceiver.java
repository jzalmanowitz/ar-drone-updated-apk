package com.parrot.freeflight.receivers;

import androidx.core.content.ContextCompat;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

public class MediaStorageReceiver extends BroadcastReceiver {
    private MediaStorageReceiverDelegate delegate;

    public MediaStorageReceiver(MediaStorageReceiverDelegate delegate) {
        this.delegate = delegate;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (this.delegate != null) {
            String action = intent.getAction();
            if (action.equals("android.intent.action.MEDIA_SCANNER_FINISHED") || action.equals("android.intent.action.MEDIA_MOUNTED")) {
                this.delegate.onMediaStorageMounted();
            } else if (action.equals("android.intent.action.MEDIA_UNMOUNTED")) {
                this.delegate.onMediaStorageUnmounted();
            } else if (action.equals("android.intent.action.MEDIA_EJECT")) {
                this.delegate.onMediaEject();
            }
        }
    }

    public void registerForEvents(Context context) {
        ContextCompat.registerReceiver(context, this, createIntentFilter(), ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    public void unregisterFromEvents(Context context) {
        context.unregisterReceiver(this);
    }

    protected IntentFilter createIntentFilter() {
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.MEDIA_SCANNER_FINISHED");
        intentFilter.addAction("android.intent.action.MEDIA_MOUNTED");
        intentFilter.addAction("android.intent.action.MEDIA_UNMOUNTED");
        intentFilter.addAction("android.intent.action.MEDIA_EJECT");
        intentFilter.addDataScheme("file");
        return intentFilter;
    }
}

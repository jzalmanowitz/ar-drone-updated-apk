package com.parrot.freeflight.utils;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import com.parrot.freeflight.R;

public final class ShareUtils {
    private ShareUtils() {
    }

    public static void share(Context context, Uri uri, String mimeType) {
        Intent message = new Intent(Intent.ACTION_SEND);
        message.setType(mimeType);
        message.putExtra(Intent.EXTRA_STREAM, uri);
        message.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(Intent.createChooser(message, context.getString(R.string.share)));
    }
}

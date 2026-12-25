package com.parrot.freeflight.utils;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import com.parrot.freeflight.vo.MediaVO;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;

/** The folder DCIM/AR.Drone in the phone's gallery. */
public class ARDroneMediaGallery {
    private static final String TAG = "ARDroneMediaGallery";
    private static final String FOLDER = FileUtils.MEDIA_PUBLIC_FOLDER_NAME;
    private static final Uri IMAGES = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
    private static final Uri VIDEOS = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;

    private final ContentResolver resolver;

    public ARDroneMediaGallery(Context context) {
        this.resolver = context.getContentResolver();
    }

    /** Copies a finished file into the gallery. */
    public void insertMedia(File file, String name, boolean video) throws IOException {
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        values.put(MediaStore.MediaColumns.MIME_TYPE, video ? "video/mp4" : "image/jpeg");
        values.put(MediaStore.MediaColumns.DATE_ADDED, System.currentTimeMillis() / 1000);
        if (Build.VERSION.SDK_INT >= 29) {
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DCIM + "/" + FOLDER);
            values.put(MediaStore.MediaColumns.DATE_TAKEN, System.currentTimeMillis());
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
        } else {
            File folder = new File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), FOLDER);
            if (!folder.isDirectory() && !folder.mkdirs()) {
                throw new IOException("Cannot create " + folder);
            }
            values.put(MediaStore.MediaColumns.DATA, new File(folder, name).getPath());
        }
        Uri uri = this.resolver.insert(video ? VIDEOS : IMAGES, values);
        if (uri == null) {
            throw new IOException("The gallery did not accept " + name);
        }
        try (InputStream in = new FileInputStream(file); OutputStream out = this.resolver.openOutputStream(uri)) {
            if (out == null) {
                throw new IOException("Cannot write " + uri);
            }
            byte[] buffer = new byte[65536];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
        } catch (IOException e) {
            this.resolver.delete(uri, null, null);
            throw e;
        }
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues done = new ContentValues();
            done.put(MediaStore.MediaColumns.IS_PENDING, 0);
            this.resolver.update(uri, done, null, null);
        }
    }

    public void deleteVideos(int[] ids) {
        delete(VIDEOS, ids);
    }

    public void deleteImages(int[] ids) {
        delete(IMAGES, ids);
    }

    private void delete(Uri collection, int[] ids) {
        for (int id : ids) {
            try {
                this.resolver.delete(ContentUris.withAppendedId(collection, id), null, null);
            } catch (SecurityException e) {
                Log.w(TAG, "Not allowed to delete item " + id, e);
            }
        }
    }

    public ArrayList<MediaVO> getMediaImageList() {
        return list(IMAGES, false);
    }

    public ArrayList<MediaVO> getMediaVideoList() {
        return list(VIDEOS, true);
    }

    private ArrayList<MediaVO> list(Uri collection, boolean video) {
        ArrayList<MediaVO> result = new ArrayList<>();
        String[] columns = {MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATA,
            MediaStore.MediaColumns.DATE_ADDED};
        try (Cursor cursor = this.resolver.query(collection, columns, "bucket_display_name=?",
                new String[] {FOLDER}, "date_added ASC")) {
            while (cursor != null && cursor.moveToNext()) {
                MediaVO media = new MediaVO();
                media.setId(cursor.getInt(0));
                media.setPath(cursor.getString(1));
                media.setDateAdded(cursor.getLong(2));
                media.setUri(ContentUris.withAppendedId(collection, cursor.getInt(0)));
                media.setVideo(video);
                result.add(media);
            }
        } catch (SecurityException e) {
            Log.w(TAG, "No permission to read the gallery");
        }
        return result;
    }

    public int countOfMedia() {
        return list(IMAGES, false).size() + list(VIDEOS, true).size();
    }
}

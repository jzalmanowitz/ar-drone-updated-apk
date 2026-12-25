package com.parrot.freeflight.ui.adapters;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.LruCache;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import com.parrot.freeflight.R;
import com.parrot.freeflight.tasks.MediaThumbnailExecutorManager;
import com.parrot.freeflight.tasks.ThumbnailWorkerTaskDelegate;
import com.parrot.freeflight.vo.MediaVO;
import java.util.HashSet;
import java.util.List;

public class MediaAdapter extends BaseAdapter implements ThumbnailWorkerTaskDelegate {
    private static final String TAG = MediaAdapter.class.getSimpleName();
    private int cacheSize;
    private List<MediaVO> fileList;
    private MediaThumbnailExecutorManager getThumbnailWorkerTask;
    private final LayoutInflater inflater;
    private LruCache<String, Drawable> memoryCache;
    private HashSet<String> thumbnailRequested = new HashSet<>(40);

    private static final class ViewHolder {
        ImageView imageView;
        LinearLayout selectedHolder;
        ImageView videoIndicatorView;

        private ViewHolder() {
        }
    }

    public MediaAdapter(Context context, List<MediaVO> fileList) {
        this.fileList = fileList;
        this.inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        int memClass = ((ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryClass();
        this.cacheSize = 1048576 * memClass / 4;
        this.memoryCache = new LruCache<String, Drawable>(this.cacheSize) {
            @Override
            public int sizeOf(String key, Drawable value) {
                Bitmap bitmap = ((BitmapDrawable) value).getBitmap();
                return bitmap.getRowBytes() * bitmap.getHeight();
            }
        };
        this.getThumbnailWorkerTask = new MediaThumbnailExecutorManager(context, this);
    }

    @Override
    public int getCount() {
        return this.fileList.size();
    }

    @Override
    public MediaVO getItem(int thePosition) {
        return this.fileList.get(thePosition);
    }

    @Override
    public long getItemId(int thePosition) {
        return thePosition;
    }

    @Override
    public View getView(int thePosition, View theConvertView, ViewGroup theParent) {
        ViewHolder holder;
        MediaVO media = this.fileList.get(thePosition);
        View resultView = theConvertView;
        if (resultView == null) {
            holder = new ViewHolder();
            resultView = this.inflater.inflate(R.layout.item_image, (ViewGroup) null);
            holder.selectedHolder = (LinearLayout) resultView.findViewById(R.id.selected_holder);
            holder.imageView = (ImageView) resultView.findViewById(R.id.image);
            holder.videoIndicatorView = (ImageView) resultView.findViewById(R.id.image_indicator);
            resultView.setTag(holder);
        } else {
            holder = (ViewHolder) resultView.getTag();
        }
        if (media.isVideo()) {
            if (holder.videoIndicatorView.getVisibility() == View.INVISIBLE) {
                holder.videoIndicatorView.setVisibility(View.VISIBLE);
            }
        } else if (holder.videoIndicatorView.getVisibility() == View.VISIBLE) {
            holder.videoIndicatorView.setVisibility(View.INVISIBLE);
        }
        if (media.isSelected()) {
            holder.selectedHolder.setVisibility(View.VISIBLE);
        } else {
            holder.selectedHolder.setVisibility(View.INVISIBLE);
        }
        String mediaKey = media.getKey();
        Drawable bitmap = this.memoryCache.get(mediaKey);
        if (bitmap != null) {
            if (holder.imageView.getVisibility() != View.VISIBLE) {
                holder.imageView.setVisibility(View.VISIBLE);
            }
            holder.imageView.setImageDrawable(bitmap);
        } else {
            holder.imageView.setVisibility(View.INVISIBLE);
            if (!this.thumbnailRequested.contains(mediaKey)) {
                this.thumbnailRequested.add(mediaKey);
                holder.imageView.setTag(mediaKey);
                this.getThumbnailWorkerTask.execute(media, holder.imageView);
            }
        }
        return resultView;
    }

    public void stopThumbnailLoading() {
        this.getThumbnailWorkerTask.stop();
        this.memoryCache.evictAll();
    }

    public void setFileList(List<MediaVO> fileList) {
        this.fileList = fileList;
        notifyDataSetChanged();
    }

    @Override
    public void onThumbnailReady(ImageView view, String key, BitmapDrawable thumbnail) {
        if (this.thumbnailRequested.contains(key)) {
            this.thumbnailRequested.remove(key);
            if (view.getTag().equals(key)) {
                view.setImageDrawable(thumbnail);
                if (view.getVisibility() != View.VISIBLE) {
                    view.setVisibility(View.VISIBLE);
                }
            }
        }
        if (this.memoryCache.get(key) == null) {
            this.memoryCache.put(key, thumbnail);
        }
    }

    public void onLowMemory() {
        Log.w(TAG, "Low memory warning received");
        this.memoryCache.evictAll();
    }
}

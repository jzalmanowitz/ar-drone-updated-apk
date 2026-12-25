package com.parrot.freeflight.activities;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.RadioGroup;
import com.parrot.freeflight.R;
import com.parrot.freeflight.activities.base.ParrotActivity;
import com.parrot.freeflight.receivers.MediaReadyDelegate;
import com.parrot.freeflight.receivers.MediaReadyReceiver;
import com.parrot.freeflight.receivers.MediaStorageReceiver;
import com.parrot.freeflight.receivers.MediaStorageReceiverDelegate;
import com.parrot.freeflight.tasks.GetMediaObjectsListTask;
import com.parrot.freeflight.ui.ActionBar;
import com.parrot.freeflight.ui.StatusBar;
import com.parrot.freeflight.ui.adapters.MediaAdapter;
import com.parrot.freeflight.utils.ARDroneMediaGallery;
import com.parrot.freeflight.vo.MediaVO;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class MediaActivity extends ParrotActivity implements View.OnClickListener, RadioGroup.OnCheckedChangeListener, AdapterView.OnItemClickListener, MediaReadyDelegate, MediaStorageReceiverDelegate {
    private static final String TAG = MediaActivity.class.getSimpleName();
    private Button btnSelectClear;
    private GridView gridView;
    private StatusBar header;
    private ARDroneMediaGallery mediaGallery;
    private MediaReadyReceiver mediaReadyReceiver;
    private MediaStorageReceiver mediaStorageReceiver;
    private final ArrayList<MediaVO> mediaList = new ArrayList<>();
    private final ArrayList<MediaVO> selectedItems = new ArrayList<>();
    private GetMediaObjectsListTask.MediaFilter currentFilter = GetMediaObjectsListTask.MediaFilter.ALL;
    private ActionBarState currentABState = ActionBarState.BROWSE;

    public enum ActionBarState {
        BROWSE,
        EDIT
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.mediaGallery = new ARDroneMediaGallery(this);
        setContentView(R.layout.media_screen);
        this.mediaReadyReceiver = new MediaReadyReceiver(this);
        this.mediaStorageReceiver = new MediaStorageReceiver(this);
        initListeners();
        initHeader();
        initNavigationBar();
        initActionBar(this.currentABState);
        initGallery();
        onApplyMediaFilter(this.currentFilter);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        MediaAdapter adapter = (MediaAdapter) this.gridView.getAdapter();
        if (adapter != null) {
            adapter.stopThumbnailLoading();
        }
    }

    private void initListeners() {
        RadioGroup filter = (RadioGroup) findViewById(R.id.filter);
        filter.setOnCheckedChangeListener(this);
        Button btnEdit = (Button) findViewById(R.id.btnEdit);
        btnEdit.setOnClickListener(this);
        Button btnCancel = (Button) findViewById(R.id.btnCancel);
        btnCancel.setOnClickListener(this);
        Button btnDelete = (Button) findViewById(R.id.btnDelete);
        btnDelete.setOnClickListener(this);
        this.btnSelectClear = (Button) findViewById(R.id.btnSelectClear);
        this.btnSelectClear.setOnClickListener(this);
    }

    private void initHeader() {
        View viewHeader = findViewById(R.id.header_preferences);
        this.header = new StatusBar(this, viewHeader);
    }

    private void initNavigationBar() {
        View viewOrangeBar = findViewById(R.id.navigation_bar);
        ActionBar orangeHeader = new ActionBar(this, viewOrangeBar);
        orangeHeader.setTitle(getString(R.string.photos_videos));
        orangeHeader.initHomeButton();
    }

    private void initGallery() {
        int columnCount = getResources().getInteger(R.integer.media_gallery_columns_count);
        this.gridView = (GridView) findViewById(R.id.grid);
        this.gridView.setNumColumns(columnCount);
        this.gridView.setOnItemClickListener(this);
    }

    @Override
    public void onStart() {
        super.onStart();
        LocalBroadcastManager broadcastManager = LocalBroadcastManager.getInstance(getApplicationContext());
        broadcastManager.registerReceiver(this.mediaReadyReceiver, MediaReadyReceiver.createFilter());
    }

    @Override
    public void onStop() {
        super.onStop();
        LocalBroadcastManager broadcastManager = LocalBroadcastManager.getInstance(getApplicationContext());
        broadcastManager.unregisterReceiver(this.mediaReadyReceiver);
    }

    @Override
    public void onPause() {
        super.onPause();
        this.header.stopUpdating();
        this.mediaStorageReceiver.unregisterFromEvents(this);
    }

    @Override
    public void onResume() {
        super.onResume();
        this.header.startUpdating();
        this.mediaStorageReceiver.registerForEvents(this);
    }

    @SuppressLint({"NewApi"})
    protected synchronized void onApplyMediaFilter(GetMediaObjectsListTask.MediaFilter filter) {
        GetMediaObjectsListTask mediaWorkerTask = new GetMediaObjectsListTask(this, filter) {
            @Override
            public void onPostExecute(List<MediaVO> result) {
                MediaActivity.this.mediaList.clear();
                MediaActivity.this.mediaList.addAll(result);
                MediaAdapter adapter = (MediaAdapter) MediaActivity.this.gridView.getAdapter();
                if (adapter != null) {
                    adapter.setFileList(MediaActivity.this.mediaList);
                } else {
                    MediaActivity.this.gridView.setAdapter((ListAdapter) new MediaAdapter(MediaActivity.this, MediaActivity.this.mediaList));
                }
            }
        };
        try {
            if (Build.VERSION.SDK_INT < 11) {
                mediaWorkerTask.execute(new Void[0]).get();
            } else {
                mediaWorkerTask.executeOnExecutor(GetMediaObjectsListTask.THREAD_POOL_EXECUTOR, new Void[0]).get();
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        } catch (ExecutionException e2) {
            e2.printStackTrace();
        }
    }

    protected void onEditClicked() {
        this.currentABState = ActionBarState.EDIT;
    }

    protected void onCancelEditClicked() {
        switchEditBarToInitialState();
        this.currentABState = ActionBarState.BROWSE;
    }

    protected void onSelectAllClicked() {
        if (this.selectedItems.size() > 0) {
            this.btnSelectClear.setText(getString(R.string.select_all));
            switchAllItemState(false);
        } else {
            this.btnSelectClear.setText(getString(R.string.clear_all));
            switchAllItemState(true);
        }
        MediaAdapter adapter = (MediaAdapter) this.gridView.getAdapter();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    protected void onDeleteMediaClicked() {
        if (this.selectedItems.size() > 0) {
            AlertDialog.Builder alert = new AlertDialog.Builder(this);
            alert.setTitle("");
            alert.setMessage(R.string.delete_popup);
            alert.setPositiveButton(getString(R.string.delete_media), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int whichButton) {
                    MediaActivity.this.onDeleteSelectedMediaItems();
                }
            });
            alert.setNegativeButton(getString(android.R.string.cancel), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int whichButton) {
                    dialog.cancel();
                }
            });
            alert.show();
        }
    }

    public void onDeleteSelectedMediaItems() {
        int size = this.selectedItems.size();
        List<MediaVO> photosToDelete = new ArrayList<>();
        List<MediaVO> videosToDelete = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            MediaVO media = this.selectedItems.get(i);
            if (media != null && media.isSelected()) {
                if (media.isVideo()) {
                    videosToDelete.add(media);
                } else {
                    photosToDelete.add(media);
                }
            } else if (media == null) {
                Log.w(TAG, "Unable to delete media item as it is null");
            }
        }
        int countOfPhotos = photosToDelete.size();
        if (countOfPhotos > 0) {
            int[] idsToDelete = new int[countOfPhotos];
            for (int i2 = 0; i2 < countOfPhotos; i2++) {
                idsToDelete[i2] = photosToDelete.get(i2).getId();
            }
            this.mediaGallery.deleteImages(idsToDelete);
            this.mediaList.removeAll(photosToDelete);
        }
        int countOfVideos = videosToDelete.size();
        if (countOfVideos > 0) {
            int[] idsToDelete2 = new int[countOfVideos];
            for (int i3 = 0; i3 < countOfVideos; i3++) {
                idsToDelete2[i3] = videosToDelete.get(i3).getId();
            }
            this.mediaGallery.deleteVideos(idsToDelete2);
            this.mediaList.removeAll(videosToDelete);
        }
        this.selectedItems.clear();
        if (countOfPhotos > 0 || countOfVideos > 0) {
            switchEditBarToInitialState();
        }
    }

    protected void onPlayMediaItem(int position) {
        Intent intent = new Intent(this, (Class<?>) GalleryActivity.class);
        intent.putExtra(GalleryActivity.SELECTED_ELEMENT, position);
        intent.putExtra(GalleryActivity.MEDIA_FILTER, this.currentFilter.ordinal());
        startActivity(intent);
    }

    private void switchEditBarToInitialState() {
        this.btnSelectClear.setText(getString(R.string.select_all));
        switchAllItemState(false);
        MediaAdapter adapter = (MediaAdapter) this.gridView.getAdapter();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void initActionBar(ActionBarState state) {
        LinearLayout browseBar = (LinearLayout) findViewById(R.id.llayBrowseBar);
        LinearLayout editBar = (LinearLayout) findViewById(R.id.llayEditBar);
        switch (state) {
            case BROWSE:
                browseBar.setVisibility(View.VISIBLE);
                editBar.setVisibility(View.GONE);
                return;
            case EDIT:
                browseBar.setVisibility(View.GONE);
                editBar.setVisibility(View.VISIBLE);
                return;
            default:
                return;
        }
    }

    private void switchAllItemState(boolean isSelected) {
        if (isSelected) {
            this.selectedItems.addAll(this.mediaList);
        } else {
            this.selectedItems.clear();
        }
        int size = this.mediaList.size();
        for (int i = 0; i < size; i++) {
            MediaVO imageDetailVO = this.mediaList.get(i);
            imageDetailVO.setSelected(isSelected);
        }
    }

    @Override
    public void onCheckedChanged(RadioGroup group, int checkedId) {
        switch (checkedId) {
            case R.id.rbtn_images:
                this.currentFilter = GetMediaObjectsListTask.MediaFilter.IMAGES;
                break;
            case R.id.rbtn_videos:
                this.currentFilter = GetMediaObjectsListTask.MediaFilter.VIDEOS;
                break;
            default:
                this.currentFilter = GetMediaObjectsListTask.MediaFilter.ALL;
                break;
        }
        onApplyMediaFilter(this.currentFilter);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        switch (id) {
            case R.id.btnEdit:
                onEditClicked();
                break;
            case R.id.btnSelectClear:
                onSelectAllClicked();
                break;
            case R.id.btnDelete:
                onDeleteMediaClicked();
                break;
            case R.id.btnCancel:
                onCancelEditClicked();
                break;
        }
        initActionBar(this.currentABState);
    }

    @Override
    public void onItemClick(AdapterView<?> adapterView, View view, int position, long id) {
        switch (this.currentABState) {
            case BROWSE:
                onPlayMediaItem(position);
                return;
            case EDIT:
                LinearLayout selectedHolder = (LinearLayout) view.findViewById(R.id.selected_holder);
                if (selectedHolder.isShown()) {
                    selectedHolder.setVisibility(View.GONE);
                    MediaVO media = this.mediaList.get(position);
                    media.setSelected(false);
                    this.selectedItems.remove(media);
                } else {
                    selectedHolder.setVisibility(View.VISIBLE);
                    MediaVO media2 = this.mediaList.get(position);
                    media2.setSelected(true);
                    this.selectedItems.add(media2);
                    this.btnSelectClear.setText(getString(R.string.clear_all));
                }
                if (this.selectedItems.isEmpty()) {
                    this.btnSelectClear.setText(getString(R.string.select_all));
                    return;
                }
                return;
            default:
                return;
        }
    }

    @Override
    public void onMediaReady(File mediaFile) {
        onApplyMediaFilter(this.currentFilter);
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        Log.w(TAG, "Low memory warning received. Trying to cleanum cacne");
        MediaAdapter adapter = (MediaAdapter) this.gridView.getAdapter();
        if (adapter != null) {
            adapter.onLowMemory();
        }
    }

    @Override
    public void onMediaStorageMounted() {
    }

    @Override
    public void onMediaStorageUnmounted() {
    }

    @Override
    public void onMediaEject() {
        finish();
    }
}

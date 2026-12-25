package com.parrot.freeflight.ui.gl;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.opengl.GLES20;
import android.opengl.GLUtils;
import com.parrot.freeflight.video.VideoFrames;
import javax.microedition.khronos.opengles.GL10;

/** The live video, scaled to fill the screen. */
public class GLBGVideoSprite extends GLSprite {
    private final VideoFrames frames;
    private boolean uploaded;
    private int generation;
    private int screenWidth;
    private int screenHeight;
    private int x;
    private int y;

    public GLBGVideoSprite(Resources resources, VideoFrames frames) {
        super(resources, (Bitmap) null);
        this.frames = frames;
    }

    @Override
    public void init(GL10 gl, int program) {
        super.init(gl, program); // creates a new, empty texture
        this.uploaded = false;
        this.generation = 0;
    }

    @Override
    protected void onUpdateTexture() {
        this.generation = this.frames.readNewer(this.generation, this::upload);
    }

    private void upload(Bitmap picture) {
        boolean resized = picture.getWidth() != this.imageWidth || picture.getHeight() != this.imageHeight;
        if (this.uploaded && !resized) {
            GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, picture);
            return;
        }
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, picture, 0);
        this.uploaded = true;
        this.imageWidth = picture.getWidth();
        this.imageHeight = picture.getHeight();
        this.textureWidth = this.imageWidth;
        this.textureHeight = this.imageHeight;
        fitToScreen();
    }

    private void fitToScreen() {
        if (this.imageWidth == 0 || this.screenWidth == 0) {
            return;
        }
        float scale = Math.max((float) this.screenWidth / this.imageWidth, (float) this.screenHeight / this.imageHeight);
        setSize(Math.round(this.imageWidth * scale), Math.round(this.imageHeight * scale));
        this.x = (this.screenWidth - this.width) / 2;
        this.y = (this.screenHeight - this.height) / 2;
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        this.screenWidth = width;
        this.screenHeight = height;
        fitToScreen();
        super.onSurfaceChanged(gl, width, height);
    }

    @Override
    public void onDraw(GL10 gl, float ignoredX, float ignoredY) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
        super.onDraw(gl, this.x, this.y);
    }
}

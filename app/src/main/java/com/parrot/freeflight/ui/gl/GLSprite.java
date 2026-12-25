package com.parrot.freeflight.ui.gl;

import android.annotation.SuppressLint;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.opengl.GLES20;
import android.opengl.GLUtils;
import android.opengl.Matrix;
import android.os.Build;
import android.util.Log;
import com.parrot.freeflight.utils.TextureUtils;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import javax.microedition.khronos.opengles.GL10;

public class GLSprite {
    private static final int FLOAT_SIZE_BYTES = 4;
    private static final int INDEX_BUFFER = 1;
    private static final String TAG = GLSprite.class.getSimpleName();
    private static final int TEXTURE_COORDS_SIZE = 2;
    private static final int VERTEX_BUFFER = 0;
    private static final int VERTEX_COORDS_SIZE = 3;
    private static final int _COUNT = 4;
    public float alpha;
    protected int[] buffers;
    private Paint currPaint;
    private Rect dstRect;
    private int fAlphaHandle;
    public int height;
    public int imageHeight;
    public int imageWidth;
    private Buffer indexes;
    private float[] mMMatrix;
    private float[] mMVPMatrix;
    private float[] mProjMatrix;
    private float[] mVMatrix;
    private int mvpMatrixHandle;
    private int positionHandle;
    private float prevX;
    private float prevY;
    protected int program;
    protected boolean readyToDraw;
    private boolean recalculateMatrix;
    private Rect srcRect;
    public Bitmap texture;
    private int textureHandle;
    public int textureHeight;
    public int textureWidth;
    protected int[] textures;
    private boolean updateTexture;
    private boolean updateVertexBuffer;
    private Buffer vertices;
    public int width;

    public GLSprite(Resources resources, int bitmapId) {
        this(resources, BitmapFactory.decodeResource(resources, bitmapId));
    }

    public GLSprite(Resources res, Bitmap bmp) {
        this.textures = new int[]{-1};
        this.buffers = new int[]{-1, -1};
        this.mMVPMatrix = new float[16];
        this.mMMatrix = new float[16];
        this.mVMatrix = new float[16];
        this.mProjMatrix = new float[16];
        this.updateVertexBuffer = false;
        this.recalculateMatrix = true;
        this.alpha = 1.0f;
        this.readyToDraw = false;
        this.srcRect = new Rect();
        this.dstRect = new Rect();
        if (bmp != null) {
            this.texture = TextureUtils.makeTexture(res, bmp);
            this.width = bmp.getWidth();
            this.height = bmp.getHeight();
            this.srcRect.set(0, 0, this.width, this.height);
        } else {
            this.texture = Bitmap.createBitmap(32, 32, Bitmap.Config.RGB_565);
            this.width = 0;
            this.height = 0;
        }
        this.imageWidth = this.width;
        this.imageHeight = this.height;
        this.textureWidth = this.texture.getWidth();
        this.textureHeight = this.texture.getHeight();
        this.currPaint = new Paint();
    }

    public void init(GL10 gl, int program) {
        this.program = program;
        GLES20.glUseProgram(program);
        checkGlError("glUseProgram program");
        this.positionHandle = GLES20.glGetAttribLocation(program, "vPosition");
        this.textureHandle = GLES20.glGetAttribLocation(program, "aTextureCoord");
        this.mvpMatrixHandle = GLES20.glGetUniformLocation(program, "uMVPMatrix");
        this.fAlphaHandle = GLES20.glGetUniformLocation(program, "fAlpha");
        checkGlError("glGetAttribLocation");
        recalculateTexturePosition();
    }

    @SuppressLint({"NewApi"})
    public void recalculateTexturePosition() {
        if (this.textures[0] != -1) {
            GLES20.glDeleteTextures(1, this.textures, 0);
        }
        if (this.buffers[0] != -1) {
            GLES20.glDeleteBuffers(this.buffers.length, this.buffers, 0);
        }
        GLES20.glGenTextures(1, this.textures, 0);
        GLES20.glBindTexture(3553, this.textures[0]);
        checkGlError("glBindTexture");
        GLES20.glTexParameterf(3553, 10241, 9729.0f);
        GLES20.glTexParameterf(3553, 10240, 9729.0f);
        GLES20.glTexParameteri(3553, 10242, 33071);
        GLES20.glTexParameteri(3553, 10243, 33071);
        GLUtils.texImage2D(3553, 0, this.texture, 0);
        checkGlError("texImage2D");
        GLES20.glGenBuffers(this.buffers.length, this.buffers, 0);
        this.vertices = createVertex(this.width, this.height);
        GLES20.glBindBuffer(34962, this.buffers[0]);
        checkGlError("glBindBuffer buffers[0]");
        GLES20.glBufferData(34962, 80, this.vertices, 35044);
        checkGlError("glBufferData vertices");
        GLES20.glVertexAttribPointer(this.positionHandle, 3, 5126, false, 20, 0);
        GLES20.glEnableVertexAttribArray(this.positionHandle);
        GLES20.glVertexAttribPointer(this.textureHandle, 2, 5126, false, 20, 12);
        GLES20.glEnableVertexAttribArray(this.textureHandle);
        this.indexes = createIndex();
        GLES20.glBindBuffer(34963, this.buffers[1]);
        GLES20.glBufferData(34963, 8, this.indexes, 35044);
    }

    private FloatBuffer createVertex(float width, float height) {
        float texXcoef = (float) this.imageWidth / this.textureWidth;
        float texYcoef = (float) this.imageHeight / this.textureHeight;
        float[] rectVerticesData = {width, 0.0f, 0.0f, texXcoef, texYcoef, width, height, 0.0f, texXcoef, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, texYcoef, 0.0f, height, 0.0f, 0.0f, 0.0f};
        ByteBuffer vbb = ByteBuffer.allocateDirect(rectVerticesData.length * 4);
        vbb.order(ByteOrder.nativeOrder());
        FloatBuffer vertices = vbb.asFloatBuffer();
        vertices.put(rectVerticesData);
        vertices.position(0);
        return vertices;
    }

    private ShortBuffer createIndex() {
        short[] indexesData = {0, 1, 2, 3};
        ByteBuffer vbb = ByteBuffer.allocateDirect(indexesData.length * 2);
        vbb.order(ByteOrder.nativeOrder());
        ShortBuffer indexes = vbb.asShortBuffer();
        indexes.put(indexesData);
        indexes.position(0);
        return indexes;
    }

    public void setSize(int width, int height) {
        this.width = width;
        this.height = height;
        this.vertices = createVertex(width, height);
        this.updateVertexBuffer = true;
    }

    protected void onUpdateTexture() {
        if (this.updateTexture) {
            GLUtils.texImage2D(3553, 0, this.texture, 0);
            this.updateTexture = false;
            this.vertices = createVertex(this.width, this.height);
            this.updateVertexBuffer = true;
        }
    }

    public void setViewAndProjectionMatrices(float[] vMatrix, float[] projMatrix) {
        this.mVMatrix = vMatrix;
        this.mProjMatrix = projMatrix;
        this.recalculateMatrix = true;
        this.readyToDraw = true;
    }

    public void onSurfaceChanged(GL10 gl, int width, int height) {
        this.recalculateMatrix = true;
    }

    @SuppressLint({"NewApi"})
    public void onDraw(GL10 gl, float x, float y) {
        if (this.readyToDraw) {
            if (this.prevX != x || this.prevY != y) {
                this.recalculateMatrix = true;
                this.prevX = x;
                this.prevY = y;
            }
            GLES20.glUseProgram(this.program);
            GLES20.glActiveTexture(33984);
            GLES20.glBindTexture(3553, this.textures[0]);
            onUpdateTexture();
            GLES20.glBindBuffer(34962, this.buffers[0]);
            if (this.updateVertexBuffer) {
                GLES20.glBufferSubData(34962, 0, 80, this.vertices);
                this.updateVertexBuffer = false;
            }
            GLES20.glVertexAttribPointer(this.positionHandle, 3, 5126, false, 20, 0);
            GLES20.glVertexAttribPointer(this.textureHandle, 2, 5126, false, 20, 12);
            if (this.recalculateMatrix) {
                Matrix.setIdentityM(this.mMMatrix, 0);
                Matrix.translateM(this.mMMatrix, 0, x, y, 0.0f);
                Matrix.multiplyMM(this.mMVPMatrix, 0, this.mVMatrix, 0, this.mMMatrix, 0);
                Matrix.multiplyMM(this.mMVPMatrix, 0, this.mProjMatrix, 0, this.mMVPMatrix, 0);
                this.recalculateMatrix = false;
            }
            GLES20.glUniformMatrix4fv(this.mvpMatrixHandle, 1, false, this.mMVPMatrix, 0);
            if (this.alpha < 1.0f) {
                GLES20.glUniform1f(this.fAlphaHandle, this.alpha);
            } else {
                GLES20.glUniform1f(this.fAlphaHandle, 1.0f);
            }
            GLES20.glBindBuffer(34963, this.buffers[1]);
            GLES20.glDrawElements(5, 4, 5123, 0);
            checkGlError("glDrawElements");
        }
    }

    public void setAlpha(float alpha) {
        if (alpha > 1.0f) {
            this.alpha = 1.0f;
        }
        if (alpha < 0.0f) {
            this.alpha = 0.0f;
        }
        this.alpha = alpha;
    }

    public void updateTexture(Resources res, Bitmap bitmap) {
        if (this.texture != null) {
            this.texture.recycle();
        }
        this.texture = TextureUtils.makeTexture(res, bitmap);
        this.width = bitmap.getWidth();
        this.height = bitmap.getHeight();
        this.srcRect.set(0, 0, this.width, this.height);
        this.imageWidth = this.width;
        this.imageHeight = this.height;
        this.textureWidth = this.texture.getWidth();
        this.textureHeight = this.texture.getHeight();
        this.updateTexture = true;
    }

    private void checkGlError(String op) {
        int error;
        while ((error = GLES20.glGetError()) != GLES20.GL_NO_ERROR) {
            Log.w(TAG, op + ": glError " + error);
        }
    }

    public void freeResources() {
        if (this.texture != null) {
            this.texture.recycle();
        }
    }

    public boolean isReadyToDraw() {
        return this.readyToDraw;
    }
}

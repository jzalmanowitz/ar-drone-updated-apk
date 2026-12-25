package com.parrot.freeflight.video;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.util.Log;
import com.parrot.freeflight.ui.gl.GLBGVideoSprite;
import com.parrot.freeflight.ui.hud.Sprite;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.Map;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class VideoStageRenderer implements GLSurfaceView.Renderer {
    private GLBGVideoSprite bgSprite;
    private long endTime;
    private float fps;
    private Map<Integer, Sprite> idSpriteMap;
    private int program;
    private int screenHeight;
    private int screenWidth;
    private ArrayList<Sprite> sprites;
    private long startTime;
    private float[] mVMatrix = new float[16];
    private float[] mProjMatrix = new float[16];
    private final String vertexShaderCode = "uniform mat4 uMVPMatrix;   \nattribute vec4 vPosition; \nattribute vec2 aTextureCoord;\nvarying vec2 vTextureCoord;\nvoid main(){              \n  gl_Position = uMVPMatrix * vPosition; \n  vTextureCoord = aTextureCoord;\n}                         \n";
    private final String fragmentShaderCode = "precision mediump float;  \nvarying vec2 vTextureCoord;\nuniform sampler2D sTexture;\nuniform float fAlpha ;\nvoid main(){              \n vec4 color = texture2D(sTexture, vTextureCoord); \n gl_FragColor = vec4(color.xyz, color.w * fAlpha );\n //gl_FragColor = vec4(0.6, 0.7, 0.2, 1.0); \n}                         \n";

    public VideoStageRenderer(Context context, VideoFrames frames) {
        this.bgSprite = new GLBGVideoSprite(context.getResources(), frames);
        this.bgSprite.setAlpha(1.0f);
        this.idSpriteMap = new Hashtable();
        this.sprites = new ArrayList<>(4);
    }

    public void addSprite(Integer id, Sprite sprite) {
        if (!this.idSpriteMap.containsKey(id)) {
            this.idSpriteMap.put(id, sprite);
            synchronized (this.sprites) {
                this.sprites.add(sprite);
            }
        }
    }

    public Sprite getSprite(Integer id) {
        return this.idSpriteMap.get(id);
    }

    public void removeSprite(Integer id) {
        if (this.idSpriteMap.containsKey(id)) {
            Sprite sprite = this.idSpriteMap.get(id);
            synchronized (this.sprites) {
                this.sprites.remove(sprite);
                this.idSpriteMap.remove(id);
            }
        }
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        this.endTime = System.currentTimeMillis();
        long dt = this.endTime - this.startTime;
        if (dt < 33) {
            try {
                Thread.sleep(33 - dt);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        this.startTime = System.currentTimeMillis();
        this.bgSprite.onDraw(gl, 0.0f, 0.0f);
        synchronized (this.sprites) {
            int spritesSize = this.sprites.size();
            for (int i = 0; i < spritesSize; i++) {
                Sprite sprite = this.sprites.get(i);
                if (sprite != null) {
                    if (!sprite.isInitialized() && this.screenWidth != 0 && this.screenHeight != 0) {
                        sprite.init(gl, this.program);
                        sprite.surfaceChanged(null, this.screenWidth, this.screenHeight);
                        sprite.setViewAndProjectionMatrices(this.mVMatrix, this.mProjMatrix);
                    }
                    sprite.draw(gl);
                }
            }
        }
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        this.screenWidth = width;
        this.screenHeight = height;
        GLES20.glViewport(0, 0, width, height);
        Matrix.orthoM(this.mProjMatrix, 0, 0.0f, width, 0.0f, height, 0.0f, 2.0f);
        this.bgSprite.setViewAndProjectionMatrices(this.mVMatrix, this.mProjMatrix);
        this.bgSprite.onSurfaceChanged(gl, width, height);
        synchronized (this.sprites) {
            int size = this.sprites.size();
            for (int i = 0; i < size; i++) {
                Sprite sprite = this.sprites.get(i);
                if (sprite != null) {
                    sprite.setViewAndProjectionMatrices(this.mVMatrix, this.mProjMatrix);
                    sprite.surfaceChanged(null, width, height);
                }
            }
        }
    }

    /** Places everything again after the margins have changed. Runs on the drawing thread. */
    public void layoutAgain() {
        if (this.screenWidth == 0) {
            return; // not laid out for the first time yet
        }
        synchronized (this.sprites) {
            for (Sprite sprite : this.sprites) {
                sprite.surfaceChanged(null, this.screenWidth, this.screenHeight);
            }
        }
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        this.startTime = System.currentTimeMillis();
        GLES20.glEnable(3042);
        GLES20.glDisable(2929);
        GLES20.glBlendFunc(770, 771);
        int vertexShader = loadShader(35633, "uniform mat4 uMVPMatrix;   \nattribute vec4 vPosition; \nattribute vec2 aTextureCoord;\nvarying vec2 vTextureCoord;\nvoid main(){              \n  gl_Position = uMVPMatrix * vPosition; \n  vTextureCoord = aTextureCoord;\n}                         \n");
        int fragmentShader = loadShader(35632, "precision mediump float;  \nvarying vec2 vTextureCoord;\nuniform sampler2D sTexture;\nuniform float fAlpha ;\nvoid main(){              \n vec4 color = texture2D(sTexture, vTextureCoord); \n gl_FragColor = vec4(color.xyz, color.w * fAlpha );\n //gl_FragColor = vec4(0.6, 0.7, 0.2, 1.0); \n}                         \n");
        this.program = GLES20.glCreateProgram();
        GLES20.glAttachShader(this.program, vertexShader);
        GLES20.glAttachShader(this.program, fragmentShader);
        GLES20.glLinkProgram(this.program);
        this.bgSprite.init(gl, this.program);
        synchronized (this.sprites) {
            for (int i = 0; i < this.sprites.size(); i++) {
                this.sprites.get(i).init(gl, this.program);
            }
        }
        Matrix.setLookAtM(this.mVMatrix, 0, 0.0f, 0.0f, 1.5f, 0.0f, 0.0f, -5.0f, 0.0f, 1.0f, 0.0f);
    }

    public float getFPS() {
        return this.fps;
    }

    private int loadShader(int type, String code) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, code);
        GLES20.glCompileShader(shader);
        int[] compiled = new int[1];
        GLES20.glGetShaderiv(shader, 35713, compiled, 0);
        if (compiled[0] == 0) {
            Log.e("opengl", "Could not compile shader");
            Log.e("opengl", GLES20.glGetShaderInfoLog(shader));
            Log.e("opengl", code);
        }
        return shader;
    }

    public void clearSprites() {
        synchronized (this.sprites) {
            for (int i = 0; i < this.sprites.size(); i++) {
                Sprite sprite = this.sprites.get(i);
                sprite.freeResources();
            }
            this.sprites.clear();
        }
    }
}

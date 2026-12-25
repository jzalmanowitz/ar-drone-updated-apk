package com.parrot.freeflight.sensors;

import android.annotation.TargetApi;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import com.parrot.freeflight.drone.NavData;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class DeviceOrientationManager implements Runnable {
    private static final float EPSILON = 1.0E-9f;
    private static final float HPF_COEFFICIENT = 0.8f;
    private static final float NS2S = 1.0E-9f;
    private static float[] tempGyroMatrix;
    private float[] accMagOrientation;
    private boolean acceleroAvailable;
    private SensorEventListener acceleroEventListener;
    private float[] acceleroValues;
    private DeviceOrientationChangeDelegate delegate;
    private Timer fuseTimer;
    private float[] fusedOrientation;
    private boolean gyroAvailable;
    private SensorEventListener gyroEventListener;
    private float[] gyroRotationMatrix;
    private float[] gyroValues;
    private float magneticHeading;
    private int magnetoAccuracy;
    private boolean magnetoAvailable;
    private SensorEventListener magnetoEventListener;
    private float[] magnetoValues;
    private volatile Handler sensorHandler;
    private volatile Looper sensorLooper;
    private SensorManagerWrapper sensorManager;
    private long timestamp;
    private Thread workerThread;
    private CountDownLatch looperReady;
    private static final String TAG = DeviceOrientationManager.class.getSimpleName();
    private static boolean warningShown = false;
    private static float[] deltaVector = new float[4];
    private static float[] deltaMatrix = new float[9];
    static float[] xM = new float[9];
    static float[] yM = new float[9];
    static float[] zM = new float[9];
    static float[] resultMatrix = new float[9];
    static float[] resultMatrix2 = new float[9];
    private static float[] normValues = new float[3];
    private boolean initState = true;
    private float[] accMagRotationMatrix = new float[16];
    private float[] gyroOrientation = new float[3];

    public DeviceOrientationManager(SensorManagerWrapper theSensorManager, DeviceOrientationChangeDelegate delegate) {
        this.delegate = delegate;
        this.gyroOrientation[0] = 0.0f;
        this.gyroOrientation[1] = 0.0f;
        this.gyroOrientation[2] = 0.0f;
        this.gyroRotationMatrix = new float[9];
        this.gyroRotationMatrix[0] = 1.0f;
        this.gyroRotationMatrix[1] = 0.0f;
        this.gyroRotationMatrix[2] = 0.0f;
        this.gyroRotationMatrix[3] = 0.0f;
        this.gyroRotationMatrix[4] = 1.0f;
        this.gyroRotationMatrix[5] = 0.0f;
        this.gyroRotationMatrix[6] = 0.0f;
        this.gyroRotationMatrix[7] = 0.0f;
        this.gyroRotationMatrix[8] = 1.0f;
        this.sensorManager = theSensorManager;
        checkSensors(this.sensorManager);
    }

    public void resume() {
        resume(true, true);
    }

    public void onCreate() {
        this.sensorManager.onCreate();
    }

    public void resume(boolean useMagneto, boolean useGyro) {
        this.sensorManager.onResume();
        if (this.magnetoAvailable) {
            this.magnetoAvailable = useMagneto;
        }
        if (this.gyroAvailable) {
            this.gyroAvailable = useGyro;
        }
        if (this.workerThread != null) {
            throw new RuntimeException("Sensor thread already started");
        }
        this.looperReady = new CountDownLatch(1);
        this.timestamp = 0;
        this.workerThread = new Thread(this, "Sensor Data Processing Thread");
        this.workerThread.start();
        Log.d(TAG, "Device Orientation Manager has been resumed");
    }

    public void pause() {
        this.sensorManager.onPause();
        Thread worker = this.workerThread;
        this.workerThread = null;
        if (worker != null) {
            try {
                this.looperReady.await(1, TimeUnit.SECONDS);
                if (this.sensorLooper != null) {
                    this.sensorLooper.quit();
                }
                worker.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        Log.d(TAG, "Device Orientation Manager has been paused");
    }

    public void destroy() {
        this.sensorManager.onDestroy();
    }

    public boolean isMagnetoAvailable() {
        return this.magnetoAvailable;
    }

    public boolean isGyroAvailable() {
        return this.gyroAvailable;
    }

    public boolean isAcceleroAvailable() {
        return this.acceleroAvailable;
    }

    private void checkSensors(SensorManagerWrapper sensorManager) {
        this.acceleroAvailable = sensorManager.isAcceleroAvailable();
        this.gyroAvailable = sensorManager.isGyroAvailable();
        this.magnetoAvailable = sensorManager.isMagnetoAvailable();
    }

    private void initSensorListeners() {
        this.acceleroEventListener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent event) {
                if (event.sensor.getType() == 1) {
                    DeviceOrientationManager.this.onAcceleroChanged(event);
                }
            }

            @Override
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        this.magnetoEventListener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent event) {
                if (event.sensor.getType() == 2) {
                    DeviceOrientationManager.this.onMagnetoChanged(event);
                }
            }

            @Override
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        this.gyroEventListener = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent event) {
                if (event.sensor.getType() == 4) {
                    DeviceOrientationManager.this.onGyroChanged(event);
                }
            }

            @Override
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
    }

    private void registerSensorListeners() {
        initSensorListeners();
        if (this.sensorManager.isAcceleroAvailable() && this.sensorManager.registerListener(this.acceleroEventListener, 1, this.sensorHandler)) {
            Log.d(TAG, "Accelerometer [OK]");
        }
        if (this.sensorManager.isMagnetoAvailable() && this.sensorManager.registerListener(this.magnetoEventListener, 2, this.sensorHandler)) {
            Log.d(TAG, "Magnetometer [OK]");
        }
        if (this.sensorManager.isGyroAvailable() && this.sensorManager.registerListener(this.gyroEventListener, 4, this.sensorHandler)) {
            this.initState = true;
            this.fuseTimer = new Timer();
            this.fuseTimer.scheduleAtFixedRate(new CalculateFusedOrientationTask(), 1000L, 30L);
            Log.d(TAG, "Gyroscope [OK]");
        }
    }

    private void unregisterSensorListeners() {
        this.sensorManager.unregisterListener(this.acceleroEventListener);
        this.sensorManager.unregisterListener(this.magnetoEventListener);
        this.sensorManager.unregisterListener(this.gyroEventListener);
        if (this.fuseTimer != null) {
            this.fuseTimer.cancel();
        }
    }

    protected void onAcceleroChanged(SensorEvent event) {
        if (this.acceleroValues == null) {
            this.acceleroValues = new float[3];
        }
        System.arraycopy(event.values, 0, this.acceleroValues, 0, 3);
        computeAccMagOrientation();
        if (!this.gyroAvailable && this.delegate != null && this.accMagOrientation != null) {
            this.delegate.onDeviceOrientationChanged(this.accMagOrientation, this.magneticHeading, this.magnetoAccuracy);
        }
    }

    protected void onMagnetoChanged(SensorEvent event) {
        if (this.magnetoValues == null) {
            this.magnetoValues = new float[3];
        }
        System.arraycopy(event.values, 0, this.magnetoValues, 0, 3);
        this.magnetoAccuracy = event.accuracy;
        if (!warningShown && this.magnetoAccuracy == 0) {
            warningShown = true;
            Log.w(TAG, "Magnetometer sensor data is unreliable. Calibration is required!");
        }
    }

    protected void onGyroChanged(SensorEvent event) {
        if (this.acceleroValues != null && this.magnetoValues != null) {
            if (this.initState) {
                float[] initMatrix = getRotationMatrixFromOrientation(this.magnetoValues);
                float[] tempGyroMatrix2 = new float[9];
                this.gyroRotationMatrix = matrixMultiplication(tempGyroMatrix2, this.gyroRotationMatrix, initMatrix);
                this.initState = false;
            }
            if (this.timestamp != 0) {
                if (this.gyroValues == null) {
                    this.gyroValues = new float[3];
                }
                float dT = (event.timestamp - this.timestamp) * 1.0E-9f;
                System.arraycopy(event.values, 0, this.gyroValues, 0, 3);
                getRotationVectorFromGyro(this.gyroValues, deltaVector, dT / 2.0f);
            }
            this.timestamp = event.timestamp;
            SensorManager.getRotationMatrixFromVector(deltaMatrix, deltaVector);
            if (tempGyroMatrix == null) {
                tempGyroMatrix = new float[9];
            }
            this.gyroRotationMatrix = matrixMultiplication(tempGyroMatrix, this.gyroRotationMatrix, deltaMatrix);
            SensorManager.getOrientation(this.gyroRotationMatrix, this.gyroOrientation);
        }
    }

    public float[] getRotationMatrixFromOrientation(float[] o) {
        float sinX = (float) Math.sin(o[1]);
        float cosX = (float) Math.cos(o[1]);
        float sinY = (float) Math.sin(o[2]);
        float cosY = (float) Math.cos(o[2]);
        float sinZ = (float) Math.sin(o[0]);
        float cosZ = (float) Math.cos(o[0]);
        xM[0] = 1.0f;
        xM[1] = 0.0f;
        xM[2] = 0.0f;
        xM[3] = 0.0f;
        xM[4] = cosX;
        xM[5] = sinX;
        xM[6] = 0.0f;
        xM[7] = -sinX;
        xM[8] = cosX;
        yM[0] = cosY;
        yM[1] = 0.0f;
        yM[2] = sinY;
        yM[3] = 0.0f;
        yM[4] = 1.0f;
        yM[5] = 0.0f;
        yM[6] = -sinY;
        yM[7] = 0.0f;
        yM[8] = cosY;
        zM[0] = cosZ;
        zM[1] = sinZ;
        zM[2] = 0.0f;
        zM[3] = -sinZ;
        zM[4] = cosZ;
        zM[5] = 0.0f;
        zM[6] = 0.0f;
        zM[7] = 0.0f;
        zM[8] = 1.0f;
        matrixMultiplication(resultMatrix2, xM, yM);
        matrixMultiplication(resultMatrix, zM, resultMatrix2);
        return resultMatrix;
    }

    private float[] matrixMultiplication(float[] result, float[] A, float[] B) {
        result[0] = (A[0] * B[0]) + (A[1] * B[3]) + (A[2] * B[6]);
        result[1] = (A[0] * B[1]) + (A[1] * B[4]) + (A[2] * B[7]);
        result[2] = (A[0] * B[2]) + (A[1] * B[5]) + (A[2] * B[8]);
        result[3] = (A[3] * B[0]) + (A[4] * B[3]) + (A[5] * B[6]);
        result[4] = (A[3] * B[1]) + (A[4] * B[4]) + (A[5] * B[7]);
        result[5] = (A[3] * B[2]) + (A[4] * B[5]) + (A[5] * B[8]);
        result[6] = (A[6] * B[0]) + (A[7] * B[3]) + (A[8] * B[6]);
        result[7] = (A[6] * B[1]) + (A[7] * B[4]) + (A[8] * B[7]);
        result[8] = (A[6] * B[2]) + (A[7] * B[5]) + (A[8] * B[8]);
        return result;
    }

    private void getRotationVectorFromGyro(float[] gyroValues, float[] deltaRotationVector, float timeFactor) {
        float omegaMagnitude = (float) Math.sqrt((gyroValues[0] * gyroValues[0]) + (gyroValues[1] * gyroValues[1]) + (gyroValues[2] * gyroValues[2]));
        if (omegaMagnitude > 1.0E-9f) {
            normValues[0] = gyroValues[0] / omegaMagnitude;
            normValues[1] = gyroValues[1] / omegaMagnitude;
            normValues[2] = gyroValues[2] / omegaMagnitude;
        }
        float thetaOverTwo = omegaMagnitude * timeFactor;
        float sinThetaOverTwo = (float) Math.sin(thetaOverTwo);
        float cosThetaOverTwo = (float) Math.cos(thetaOverTwo);
        deltaRotationVector[0] = normValues[0] * sinThetaOverTwo;
        deltaRotationVector[1] = normValues[1] * sinThetaOverTwo;
        deltaRotationVector[2] = normValues[2] * sinThetaOverTwo;
        deltaRotationVector[3] = cosThetaOverTwo;
    }

    public void computeAccMagOrientation() {
        if (this.acceleroValues != null && this.magnetoValues != null && SensorManager.getRotationMatrix(this.accMagRotationMatrix, null, this.acceleroValues, this.magnetoValues)) {
            if (this.accMagOrientation == null) {
                this.accMagOrientation = new float[3];
            }
            SensorManager.getOrientation(this.accMagRotationMatrix, this.accMagOrientation);
            this.magneticHeading = this.accMagOrientation[0];
            if (this.accMagOrientation[0] < 0.0f) {
                this.magneticHeading = (float) (this.magneticHeading + 6.283185307179586d);
                return;
            }
            return;
        }
        if (this.acceleroValues != null) {
            if (this.accMagOrientation == null) {
                this.accMagOrientation = new float[3];
            }
            this.accMagOrientation[2] = ((float) Math.atan2(this.acceleroValues[0], (float) Math.sqrt((this.acceleroValues[1] * this.acceleroValues[1]) + (this.acceleroValues[2] * this.acceleroValues[2])))) * (-1.0f);
            this.accMagOrientation[1] = ((float) Math.atan2(this.acceleroValues[1], (float) Math.sqrt((this.acceleroValues[0] * this.acceleroValues[0]) + (this.acceleroValues[2] * this.acceleroValues[2])))) * (-1.0f);
        }
    }

    @Override
    public void run() {
        Looper.prepare();
        this.sensorLooper = Looper.myLooper();
        this.sensorHandler = new Handler(this.sensorLooper);
        this.looperReady.countDown();
        registerSensorListeners();
        Looper.loop();
        unregisterSensorListeners();
        this.sensorHandler = null;
    }

    public class CalculateFusedOrientationTask extends TimerTask {
        CalculateFusedOrientationTask() {
        }

        @Override
        public void run() {
            if (DeviceOrientationManager.this.fusedOrientation == null) {
                DeviceOrientationManager.this.fusedOrientation = new float[3];
            }
            if (DeviceOrientationManager.this.gyroOrientation != null && DeviceOrientationManager.this.accMagOrientation != null) {
                DeviceOrientationManager.this.fusedOrientation[0] = (DeviceOrientationManager.this.gyroOrientation[0] * DeviceOrientationManager.HPF_COEFFICIENT) + (DeviceOrientationManager.this.accMagOrientation[0] * 0.19999999f);
                DeviceOrientationManager.this.fusedOrientation[1] = (DeviceOrientationManager.this.gyroOrientation[1] * DeviceOrientationManager.HPF_COEFFICIENT) + (DeviceOrientationManager.this.accMagOrientation[1] * 0.19999999f);
                DeviceOrientationManager.this.fusedOrientation[2] = (DeviceOrientationManager.this.gyroOrientation[2] * DeviceOrientationManager.HPF_COEFFICIENT) + (DeviceOrientationManager.this.accMagOrientation[2] * 0.19999999f);
                DeviceOrientationManager.this.gyroRotationMatrix = DeviceOrientationManager.this.getRotationMatrixFromOrientation(DeviceOrientationManager.this.fusedOrientation);
                System.arraycopy(DeviceOrientationManager.this.fusedOrientation, 0, DeviceOrientationManager.this.gyroOrientation, 0, 3);
                if (DeviceOrientationManager.this.delegate != null) {
                    DeviceOrientationManager.this.delegate.onDeviceOrientationChanged(DeviceOrientationManager.this.fusedOrientation, DeviceOrientationManager.this.magneticHeading, DeviceOrientationManager.this.magnetoAccuracy);
                }
            }
        }
    }

    public boolean isRunning() {
        return this.workerThread != null && this.workerThread.isAlive();
    }
}

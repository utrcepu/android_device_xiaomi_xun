/*
 * SPDX-FileCopyrightText: 2026 utrcepu
 * SPDX-License-Identifier: Apache-2.0
 */

package org.utrcepu.xuntouch;

import android.app.Application;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Display;
import android.view.Surface;

import java.io.FileWriter;
import java.io.IOException;

/**
 * Event-driven helper that keeps nt36532 edge-rejection orientation
 * (/proc/tp_grip_area) synchronized with the primary display rotation.
 */
public class XunTouchApp extends Application {
    private static final String TAG = "XunTouch";
    private static final String TP_GRIP_AREA_NODE = "/proc/tp_grip_area";

    private DisplayManager mDisplayManager;
    private int mLastAngle = -1;

    private final DisplayManager.DisplayListener mDisplayListener =
            new DisplayManager.DisplayListener() {
                @Override
                public void onDisplayAdded(int displayId) {
                }

                @Override
                public void onDisplayRemoved(int displayId) {
                }

                @Override
                public void onDisplayChanged(int displayId) {
                    if (displayId == Display.DEFAULT_DISPLAY) {
                        syncGripAngle();
                    }
                }
            };

    @Override
    public void onCreate() {
        super.onCreate();
        mDisplayManager = getSystemService(DisplayManager.class);
        if (mDisplayManager == null) {
            Log.w(TAG, "DisplayManager unavailable");
            return;
        }
        syncGripAngle();
        mDisplayManager.registerDisplayListener(
                mDisplayListener, new Handler(Looper.getMainLooper()));
    }

    @Override
    public void onTerminate() {
        if (mDisplayManager != null) {
            mDisplayManager.unregisterDisplayListener(mDisplayListener);
        }
        super.onTerminate();
    }

    private void syncGripAngle() {
        final Display display = mDisplayManager.getDisplay(Display.DEFAULT_DISPLAY);
        if (display == null) {
            return;
        }
        final int angle;
        switch (display.getRotation()) {
            case Surface.ROTATION_90:
                angle = 90;
                break;
            case Surface.ROTATION_180:
                angle = 180;
                break;
            case Surface.ROTATION_270:
                angle = 270;
                break;
            case Surface.ROTATION_0:
            default:
                angle = 0;
                break;
        }
        if (angle == mLastAngle) {
            return;
        }
        try (FileWriter writer = new FileWriter(TP_GRIP_AREA_NODE)) {
            writer.write(Integer.toString(angle));
            mLastAngle = angle;
            Log.i(TAG, "Updated tp_grip_area=" + angle);
        } catch (IOException e) {
            Log.w(TAG, "Failed to write " + TP_GRIP_AREA_NODE + "=" + angle, e);
        }
    }
}

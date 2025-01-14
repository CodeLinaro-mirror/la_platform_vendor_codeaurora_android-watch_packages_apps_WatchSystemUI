/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.screenshot;

import android.content.Context;

import android.view.View;
import android.view.WindowManager;
import android.view.IWindowManager;
import android.view.Display;

import android.util.DisplayMetrics;
import java.util.ArrayList;
import java.util.List;

import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.Environment;

import android.window.ScreenCapture;
import android.window.ScreenCapture.SynchronousScreenCaptureListener;

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.ByteArrayOutputStream;

import android.graphics.Bitmap;

import java.text.SimpleDateFormat;
import java.util.Date;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.R;

public class ScreenshotWrapper {
    private static final String TAG = ScreenshotWrapper.class.getSimpleName();

    private Context mContext;
    private static final String SCREENSHOTS_IMAGE_FORMAT = "Screenshot";
    private static final String SCREENSHOTS_DIR_PATH =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).getPath()
            + File.separator + Environment.DIRECTORY_SCREENSHOTS;

    private WindowManager mSysWindowManager;
    private IWindowManager mIWindowManager;

    public ScreenshotWrapper(Context context) {
        mContext = context;
        mSysWindowManager = mContext.getSystemService(WindowManager.class);
        mIWindowManager = IWindowManager.Stub.asInterface(
                ServiceManager.getService(Context.WINDOW_SERVICE));
    }

    public String takeScreenshot() {
        LogUtils.i(TAG, "takeScreenshot");
        String imagePath = null;
        DisplayMetrics displayMetrics = new DisplayMetrics();
        mSysWindowManager.getDefaultDisplay().getMetrics(displayMetrics);
        SynchronousScreenCaptureListener syncScreenCaptureListenner =
                ScreenCapture.createSyncCaptureListener();
        ScreenCapture.CaptureArgs captureArgs = new ScreenCapture.CaptureArgs.Builder().build();

        try {
            int displayId = mSysWindowManager.getDefaultDisplay().getDisplayId();
            mIWindowManager.captureDisplay(displayId, captureArgs, syncScreenCaptureListenner);
        } catch (RemoteException e) {
            LogUtils.e(TAG, "Failed to capture display screen." + e);
        }

        ScreenCapture.ScreenshotHardwareBuffer screenBuffer = syncScreenCaptureListenner.getBuffer();
        if (screenBuffer != null) {
            Bitmap screenBitmap = screenBuffer.asBitmap().copy(Bitmap.Config.ARGB_8888, true);
            imagePath = saveImage(screenBitmap);
        }
        mSysWindowManager.notifyScreenshotListeners(Display.DEFAULT_DISPLAY);

        return imagePath;
    }

    private String saveImage(Bitmap screenBitmap) {
        File dir = new File(SCREENSHOTS_DIR_PATH);
        if (!dir.exists()) {
            LogUtils.i(TAG, "Screenshot dir not exists, create");
            boolean isCreated = dir.mkdirs();
            if (!isCreated) {
                LogUtils.e(TAG, "Failed to Create Screenshot dir");
                return null;
            }
        }

        Date date = new Date();
        SimpleDateFormat dateFormat = new SimpleDateFormat("_yyyyMMdd-HHmmss");
        String imagePath = SCREENSHOTS_DIR_PATH + "/" +
                SCREENSHOTS_IMAGE_FORMAT + dateFormat.format(date) + ".png";
        LogUtils.i(TAG, "saveImage : " + imagePath);
        File file = new File(imagePath);
        try (FileOutputStream out = new FileOutputStream(file)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            screenBitmap.compress(Bitmap.CompressFormat.PNG, 0, bos);
            out.write(bos.toByteArray());
        } catch (IOException e) {
            e.printStackTrace();
            LogUtils.e(TAG, "Failed to save image.");
        }
        //   /storage/emulated/0/Pictures/Screenshots/Screenshot_20241218-034039.png
        return imagePath;
    }
}
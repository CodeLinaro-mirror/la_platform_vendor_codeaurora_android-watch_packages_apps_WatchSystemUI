/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.screenshot;

import android.app.Service;
import android.content.Context;
import android.content.Intent;

import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.Handler;
import android.os.RemoteException;

import java.io.FileDescriptor;
import java.io.PrintWriter;
import android.net.Uri;
import androidx.annotation.Nullable;

import android.view.WindowManager;

import com.android.internal.util.ScreenshotHelper;
import com.android.internal.util.ScreenshotRequest;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.WatchSystemUIModule;


public class ScreenshotService extends Service {
    private static final String TAG = ScreenshotService.class.getSimpleName();

    private Messenger mMessenger;
    private ScreenshotWrapper mScreenshotWrapper;
    private Handler mMainServiceHandler;

    @Override
    public void onCreate() {
        super.onCreate();
        LogUtils.i(TAG, "onCreate");
        mScreenshotWrapper = new ScreenshotWrapper(this);
        mMainServiceHandler = new Handler(Looper.getMainLooper(), this::handleScreenshotMessage);
        mMessenger = new Messenger(mMainServiceHandler);
    }

    @Override
    public void onDestroy() {
        LogUtils.i(TAG, "onDestroy");
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        LogUtils.i(TAG, "onBind");
        return mMessenger.getBinder();
    }

    private boolean handleScreenshotMessage(Message msg) {
        LogUtils.i(TAG, "handlerMessage: " + msg);
        ScreenshotRequest screenshotRequest = (ScreenshotRequest) msg.obj;
        if (screenshotRequest.getType() == WindowManager.TAKE_SCREENSHOT_FULLSCREEN) {
            String path = mScreenshotWrapper.takeScreenshot();
            if (path != null) {
                try {
                    LogUtils.i(TAG, "sendComplete: " + msg);
                    Uri uri = Uri.parse(path);
                    msg.replyTo.send(Message.obtain(null, ScreenshotHelper.SCREENSHOT_MSG_URI, uri));
                    msg.replyTo.send(Message.obtain(null, ScreenshotHelper.SCREENSHOT_MSG_PROCESS_COMPLETE));
                } catch (RemoteException e) {
                    LogUtils.e(TAG, "ignored remote exception", e);
                }
            }
        }
        return true;
    }
}
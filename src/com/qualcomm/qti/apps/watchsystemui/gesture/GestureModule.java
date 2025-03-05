/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.gesture;

import android.app.Instrumentation;
import android.content.Context;
import android.view.KeyEvent;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.WatchSystemUIModule;
import com.qualcomm.qti.apps.watchsystemui.gesture.GestureDetectionController;

public class GestureModule extends WatchSystemUIModule implements GestureDetectionController.Callback {

    private static final String TAG = GestureModule.class.getSimpleName();
    private GestureDetectionController mGestureDetectionController = null;

    public GestureModule(Context context) {
        super(context);
        mGestureDetectionController = new GestureDetectionController(context);
        mGestureDetectionController.registerGestureEventListener(this);
    }

    @Override
    protected void start() {
        LogUtils.i(TAG, "start...");
        mGestureDetectionController.init();
    }

    @Override
    protected void onBootCompleted() {
        LogUtils.i(TAG, "onBootCompleted...");
        mGestureDetectionController.startMonitorGesture();
    }

    @Override
    protected void stop() {
        LogUtils.i(TAG, "stop...");
        mGestureDetectionController = null;
    }

    @Override
    public void onBackEvent(float x, float y, float velocityX, float velocityY) {
        //TODO back animation
        dispatchBackKey();
    }

    private void dispatchBackKey() {
        new Thread() {
            public void run() {
                try {
                    Instrumentation instrumentation = new Instrumentation();
                    instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
                    LogUtils.i(TAG, "Inject keyCode back success!");
                } catch(Exception e) {
                    LogUtils.e(TAG, "failed to inject back key!");
                }
            }
        }.start();
    }
}

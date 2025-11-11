/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */

package com.qualcomm.qti.apps.watchsystemui.accessibility;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.ServiceManager;
import android.hardware.display.DisplayManager;
import android.view.SurfaceControl;
import android.view.SurfaceControlViewHost;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityManager;

import com.qualcomm.qti.apps.watchsystemui.WatchSystemUIModule;
import com.qualcomm.qti.apps.watchsystemui.accessibility.magnification.WearMagnificationImpl;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import android.view.IWindowManager;
import android.window.InputTransferToken;

import java.util.function.Supplier;

public class WatchAccessibilityModule extends WatchSystemUIModule {
    private static final String TAG = WatchAccessibilityModule.class.getSimpleName();
    Context mContext;
    AccessibilityManager mAccessibilityManager;
    DisplayManager mDisplayManager;
    private IWindowManager mIWindowManager;
    private WindowManager mWindowManager;
    static WearMagnificationImpl magnification;
    public WatchAccessibilityModule(Context context) {
        super(context);
        this.mContext = context;
    }

    @Override
    protected void start() {
        LogUtils.i(TAG, "start...");
        init();
    }

    @Override
    protected void onBootCompleted() {
        LogUtils.i(TAG, "onBootCompleted...");
    }

    @Override
    protected void stop() {

    }

    private void init() {
        LogUtils.i(TAG, "init accessibility !!");
        initManager();
        magnification =  new WearMagnificationImpl(mAccessibilityManager);
        magnification.setMagnificationConnection();
    }

    public void initManager() {
        if (mAccessibilityManager == null ) {
            mAccessibilityManager = mContext.getSystemService(AccessibilityManager.class);
        }
    }

    public static WearMagnificationImpl getMagnification() {
        return magnification;
    }
}

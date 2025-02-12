/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.gesture;

import android.content.Context;
import android.graphics.Region;
import android.os.Handler;
import android.os.IBinder;
import android.view.Display;
import android.view.IDecorViewGestureListener;
import android.view.ISystemGestureExclusionListener;
import android.view.IWindowManager;
import android.view.WindowManagerGlobal;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.WatchSystemUIModule;

public class ExclusionChecker {
    private static final String TAG = ExclusionChecker.class.getSimpleName();
    private IWindowManager mWindowManagerService;
    private final Region mSystemGestureExclusionRegion = new Region();
    private final Region mSystemGestureUnrestrictedExclusionRegion = new Region();
    private volatile boolean mIsDecorViewSwiping = false;

    public void init() {
        LogUtils.i(TAG, "ExclusionChecker...init()");
        mWindowManagerService = WindowManagerGlobal.getWindowManagerService();
        try {
            mWindowManagerService.registerSystemGestureExclusionListener(mGestureExclusionListener, Display.DEFAULT_DISPLAY);
            mWindowManagerService.registerDecorViewGestureListener(mDecorViewGestureListener, Display.DEFAULT_DISPLAY);
        } catch (Exception e) {
            LogUtils.e(TAG, "setEnable: failed" + e);
        }
    }

    private final ISystemGestureExclusionListener mGestureExclusionListener = new ISystemGestureExclusionListener.Stub() {
        @Override
        public void onSystemGestureExclusionChanged(
            int displayId, Region systemGestureExclusion, Region unrestrictedOrNull) {
                mSystemGestureExclusionRegion.set(systemGestureExclusion);
                mSystemGestureUnrestrictedExclusionRegion.set(
                        unrestrictedOrNull != null
                                ? unrestrictedOrNull
                                : systemGestureExclusion);
            }
    };

    private final IDecorViewGestureListener mDecorViewGestureListener = new IDecorViewGestureListener.Stub() {
        @Override
        public void onInterceptionChanged(IBinder winToken, boolean intercepted) {
            LogUtils.i(TAG, "mIsDecorViewSwiping:" + intercepted);
            mIsDecorViewSwiping = intercepted;
        }
    };

    public boolean isInExclusionArea(int x, int y) {
        return mSystemGestureExclusionRegion.contains(x, y);
    }

    public boolean isDecorViewSwiping() {
        return mIsDecorViewSwiping;
    }

    public void resetDecorViewSwipingStates() {
        mIsDecorViewSwiping = false;
    }
}
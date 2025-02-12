/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.statusbar;

import android.content.Context;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.statusbar.StatusBarWrapper;
import java.util.ArrayList;

public class StatusBarCallbackManager {
    private static final String TAG = StatusBarCallbackManager.class.getSimpleName();
    ArrayList<StatusBarWrapper.Callback> mCallbacks = new ArrayList<>();
    private static volatile StatusBarCallbackManager mStatusBarCallbackManager;

    public void registerCallback(StatusBarWrapper.Callback callback) {
        mCallbacks.add(callback);
        LogUtils.i(TAG, "StatusBarCallbackManager::registerCallback");
    }

    public void unregisterCallback(StatusBarWrapper.Callback callback) {
        mCallbacks.remove(callback);
        LogUtils.i(TAG, "StatusBarCallbackManager::unregisterCallback");
    }

    public ArrayList<StatusBarWrapper.Callback> getCallbacks() {
        return mCallbacks;
    }

    public static StatusBarCallbackManager getInstance() {
        if (mStatusBarCallbackManager == null) {
            synchronized(StatusBarCallbackManager.class) {
                if (mStatusBarCallbackManager == null) {
                    mStatusBarCallbackManager = new StatusBarCallbackManager();
                }
            }
        }
        return mStatusBarCallbackManager;
    }
}

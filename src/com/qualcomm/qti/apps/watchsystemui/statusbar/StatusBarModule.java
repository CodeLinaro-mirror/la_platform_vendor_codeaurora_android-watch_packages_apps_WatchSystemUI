/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.statusbar;

import android.content.Context;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.WatchSystemUIModule;

public class StatusBarModule extends WatchSystemUIModule {

    private static final String TAG = StatusBarModule.class.getSimpleName();

    public StatusBarModule(Context context) {
        super(context);
    }

    @Override
    protected void start() {
        LogUtils.i(TAG, "start...");
    
    }

    @Override
    protected void onBootCompleted() {
        LogUtils.i(TAG, "onBootCompleted...");
    
    }

    @Override
    protected void stop() {
        LogUtils.i(TAG, "stop...");
    }

}

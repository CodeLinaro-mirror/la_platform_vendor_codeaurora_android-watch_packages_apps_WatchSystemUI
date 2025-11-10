/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */

package com.qualcomm.qti.apps.watchsystemui.wmshell;

import android.content.Context;

import com.qualcomm.qti.apps.watchsystemui.wmshell.WatchGlobalRootComponent;
import com.qualcomm.qti.apps.watchsystemui.wmshell.DaggerWatchGlobalRootComponent;
import com.qualcomm.qti.apps.watchsystemui.wmshell.WatchWMComponent;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.WatchSystemUIModule;

public class WMShellModule extends WatchSystemUIModule {
    private static final String TAG = WMShellModule.class.getSimpleName();

    public WMShellModule(Context context) {
        super(context);
    }

    @Override
    protected void start() {
        LogUtils.i(TAG, "start");
    }

    @Override
    protected void onBootCompleted() {
        LogUtils.i(TAG, "onBootCompleted");
        initWMShell();
    }

    @Override
    protected void stop() {
        LogUtils.i(TAG, "stop");
    }

    private void initWMShell() {
        LogUtils.i(TAG, "initWMShell");
        WatchGlobalRootComponent watchGlobalRootComponent = DaggerWatchGlobalRootComponent.builder()
                                        .applicationContext(mContext)
                                        .build();
        WatchWMComponent watchWMComponent = watchGlobalRootComponent.getWMComponentBuilder().build();
        watchWMComponent.getPip();
        watchWMComponent.getSplitScreen();
        watchWMComponent.getOneHanded();
        watchWMComponent.getBubbles();
        watchWMComponent.getTaskViewFactory();
        watchWMComponent.getShellTransitions();
        watchWMComponent.getKeyguardTransitions();
        watchWMComponent.getStartingSurface();
        watchWMComponent.getDisplayAreaHelper();
        watchWMComponent.getRecentTasks();
        watchWMComponent.getBackAnimation();
        watchWMComponent.getDesktopMode();
        watchWMComponent.getAppZoomOut();
        watchWMComponent.getShell().onInit();
    }
}

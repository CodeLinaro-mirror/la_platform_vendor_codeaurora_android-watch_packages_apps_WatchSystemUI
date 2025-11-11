/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui;

import android.app.Application;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.BroadcastReceiver;
import android.content.Context;

import com.qualcomm.qti.apps.watchsystemui.accessibility.WatchAccessibilityModule;
import com.qualcomm.qti.apps.watchsystemui.gesture.GestureModule;
import com.qualcomm.qti.apps.watchsystemui.statusbar.StatusBarModule;
import com.qualcomm.qti.apps.watchsystemui.statusbar.GlobalActionController;
import com.qualcomm.qti.apps.watchsystemui.statusbar.ShutdownUI;
import com.qualcomm.qti.apps.watchsystemui.statusbar.ToastUI;
import com.qualcomm.qti.apps.watchsystemui.theatermode.TheaterModeModule;
import com.qualcomm.qti.apps.watchsystemui.volume.VolumeModule;
import com.qualcomm.qti.apps.watchsystemui.wmshell.WMShellModule;
import com.qualcomm.qti.apps.watchsystemui.media.RingtoneModule;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;

import java.util.ArrayList;
import java.util.List;
import java.lang.reflect.Constructor;

public class WatchSystemUIApplication extends Application {

    private static final String TAG = WatchSystemUIApplication.class.getSimpleName();

    private static final Class[] SYSTEMUI_MODULE_CLASSES = {
            WatchAccessibilityModule.class,
            GestureModule.class,
            StatusBarModule.class,
            VolumeModule.class,
            GlobalActionController.class,
            ShutdownUI.class,
            ToastUI.class,
            RingtoneModule.class,
            TheaterModeModule.class,
            WMShellModule.class,
    };

    private List<WatchSystemUIModule> mSystemUIModules = new ArrayList<>();

    @Override
    public void onCreate() {
        super.onCreate();

        // start systemui module once application is started.
        startSystemUIModules();
        // register boot completed listener
        IntentFilter bootCompletedFilter = new IntentFilter(Intent.ACTION_BOOT_COMPLETED);
        registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                for (WatchSystemUIModule module : mSystemUIModules) {
                    module.onBootCompleted();
                }
            }
        }, bootCompletedFilter);

    }

    @Override
    public void onTerminate() {
        super.onTerminate();
        for (WatchSystemUIModule module : mSystemUIModules) {
            module.stop();
        }
    }

    private void startSystemUIModules() {
        WatchSystemUIModule module = null;
        for (Class clazz : SYSTEMUI_MODULE_CLASSES) {
            try {
                module = (WatchSystemUIModule) clazz.getConstructor(Context.class)
                    .newInstance(getApplicationContext());
            } catch (Exception e) {
                module = null;
                LogUtils.e(TAG, "failed to instance class: " + clazz);
            }
            if (module != null) {
                mSystemUIModules.add(module);
                module.start();
            }
        }
    }
}

/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;

public class WatchSystemUIService extends Service {

    private static final String TAG = WatchSystemUIService.class.getSimpleName();

    @Override
    public void onCreate() {
        super.onCreate();
        LogUtils.d(TAG, "WatchSystemUIService onCreate ...");
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null; // no one binds us.
    }
}

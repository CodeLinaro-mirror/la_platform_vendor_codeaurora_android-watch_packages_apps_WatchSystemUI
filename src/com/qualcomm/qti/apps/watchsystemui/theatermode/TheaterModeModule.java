/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */

package com.qualcomm.qti.apps.watchsystemui.theatermode;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.provider.Settings;

import com.qualcomm.qti.apps.watchsystemui.WatchSystemUIModule;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;

public class TheaterModeModule extends WatchSystemUIModule {
    private static final String TAG = "TheaterModeModule";
    private static final int DISABLE_THEATER_MODE = 0;
    private BroadcastReceiver mScreenOnReceiver;
    private Context mContext;

    public TheaterModeModule(Context context) {
        super(context);
        mContext = context;
        mScreenOnReceiver = new ScreenOnReceiver();
    }


    @Override
    protected void start() {
        IntentFilter screenOnFilter = new IntentFilter(Intent.ACTION_SCREEN_ON);
        mContext.registerReceiver(mScreenOnReceiver, screenOnFilter);
    }

    @Override
    protected void onBootCompleted() {

    }

    @Override
    protected void stop() {
        if (mScreenOnReceiver != null && mContext != null) {
            mContext.unregisterReceiver(mScreenOnReceiver);
        }
    }

    class ScreenOnReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            int theaterMode = Settings.Global.getInt(
                    context.getContentResolver(),
                    Settings.Global.THEATER_MODE_ON,
                    DISABLE_THEATER_MODE
            );

            if (theaterMode == DISABLE_THEATER_MODE) {
                return;
            }

            Settings.Global.putInt(context.getContentResolver(),
                    Settings.Global.THEATER_MODE_ON, DISABLE_THEATER_MODE);
            LogUtils.d(TAG, "DISABLE_THEATER_MODE");
        }
    }
}

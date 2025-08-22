/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.volume;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.os.Binder;
import android.media.AudioManager;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.WatchSystemUIModule;

public class VolumeModule extends WatchSystemUIModule {
    private static final String TAG = VolumeModule.class.getSimpleName();

    private VolumeController mVolumeController;
    private VolumeChangedListener mVolumeChangedListener;
    private static final int STREAM_TYPE_UNKNOWN = -1;

    public VolumeModule(Context context) {
        super(context);
    }

    @Override
    protected void start() {
        LogUtils.i(TAG, "start");
        mVolumeController = new VolumeController(mContext);
        mVolumeChangedListener = new VolumeChangedListener();
        mVolumeController.registerVolumeChangedListener(mVolumeChangedListener);
    }

    @Override
    protected void onBootCompleted() {
        LogUtils.i(TAG, "onBootCompleted");
        mVolumeController.start();
    }

    @Override
    protected void stop() {
        LogUtils.i(TAG, "stop");
        mVolumeController.stop();
    }

    private void showVolumeUI(int streamType, boolean isPlaySound) {
        LogUtils.i(TAG, "showVolumeUI");
        Intent intent = new Intent(mContext, VolumeUI.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra(VolumeUI.STREAM_TYPE, streamType);
        intent.putExtra(VolumeUI.IS_PLAY_SOUND, isPlaySound);
        mContext.startActivity(intent);
    }

    private class VolumeChangedListener implements VolumeController.IVolumeChangedListener {
        @Override
        public void onVolumeChanged(int streamType, int flags) {
            if (streamType == STREAM_TYPE_UNKNOWN) {
                LogUtils.e(TAG, "no streamType");
                return;
            }

            if ((flags & AudioManager.FLAG_BLUETOOTH_ABS_VOLUME) != 0) {
                LogUtils.d(TAG, "bluetooth absolute volume control, not showUI");
                return;
            }

            if (((flags & AudioManager.FLAG_SHOW_UI) == 0)) {
                LogUtils.i(TAG, "not showUI");
                return;
            }

            boolean isPlaySound = (flags & AudioManager.FLAG_PLAY_SOUND) != 0;
            showVolumeUI(streamType, isPlaySound);
        }
    }
}

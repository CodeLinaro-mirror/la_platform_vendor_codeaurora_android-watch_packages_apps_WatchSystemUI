/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.volume;

import android.media.AudioManager;
import android.content.Context;
import android.media.IVolumeController;
import android.os.RemoteException;
import android.os.Binder;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;

public class VolumeController extends IVolumeController.Stub {
    private static final String TAG = VolumeController.class.getSimpleName();

    private final AudioManager mAudioManager;
    private IVolumeChangedListener mVolumeChangedListener;

    public VolumeController(Context context) {
        mAudioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
    }

    public interface IVolumeChangedListener {
        public void onVolumeChanged(int streamType, int flags);
    }

    public void registerVolumeChangedListener(IVolumeChangedListener VolumeChangedListener) {
        LogUtils.i(TAG, "registerVolumeChangedListener");
        mVolumeChangedListener = VolumeChangedListener;
    }

    public void start() {
        LogUtils.i(TAG, "start");
        mAudioManager.setVolumeController(this);
    }

    public void stop() {
        LogUtils.i(TAG, "start");
        mAudioManager.setVolumeController(null);
    }

    @Override
    public void displaySafeVolumeWarning(int flags) throws RemoteException {
    }

    @Override
    public void volumeChanged(int streamType, int flags) throws RemoteException {
        LogUtils.i(TAG, "onVolumeChanged streamType : " + streamType + ", flags : " + flags);

        if (mVolumeChangedListener != null) {
            mVolumeChangedListener.onVolumeChanged(streamType, flags);
        }
        Binder.withCleanCallingIdentity(() -> {
            mAudioManager.notifyVolumeControllerVisible(this, true);
        });
    }

    @Override
    public void masterMuteChanged(int flags) throws RemoteException {
        //not use
    }

    @Override
    public void setLayoutDirection(int layoutDirection) throws RemoteException {
        //not use
    }

    @Override
    public void dismiss() throws RemoteException {
        //not use
    }

    @Override
    public void setA11yMode(int mode) throws RemoteException {
        //not use
    }

    @Override
    public void displayCsdWarning(int warning, int displayDurationMs) {
        //not use
    }
}
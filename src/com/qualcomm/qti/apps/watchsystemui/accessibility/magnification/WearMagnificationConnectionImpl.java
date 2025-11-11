/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */

package com.qualcomm.qti.apps.watchsystemui.accessibility.magnification;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;

import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.RemoteException;
import android.util.Log;
import android.view.accessibility.IMagnificationConnection;
import android.view.accessibility.IMagnificationConnectionCallback;
import android.view.accessibility.IRemoteMagnificationAnimationCallback;

public class WearMagnificationConnectionImpl extends IMagnificationConnection.Stub {

    private static final String TAG = WearMagnificationConnectionImpl.class.getSimpleName();
    private IMagnificationConnectionCallback mConnectionCallback;
    private Handler mHandler;
    WearMagnification mMagnification;

    public WearMagnificationConnectionImpl(WearMagnification magnification) {
        mMagnification = magnification;
        mHandler = new Handler(Looper.getMainLooper());
    }

    @Override
    public void onFullscreenMagnificationActivationChanged(int displayId, boolean activated) {
        LogUtils.i(TAG, " onFullscreenMagnificationActivationChanged !!");
        mHandler.post(() -> mMagnification
                .onFullscreenMagnificationActivationChanged(displayId, activated));
    }

    @Override
    public void enableWindowMagnification(int displayId, float scale, float centerX, float centerY,
                                          float magnificationFrameOffsetRatioX, float magnificationFrameOffsetRatioY,
                                          IRemoteMagnificationAnimationCallback callback) {
        LogUtils.i(TAG, " enableWindowMagnification !!");
    }

    @Override
    public void setScaleForWindowMagnification(int displayId, float scale) {
        LogUtils.i(TAG, " setScaleForWindowMagnification !!");
        mHandler.post(() -> mMagnification.setScaleForWindowMagnification(displayId, scale));
    }

    @Override
    public void disableWindowMagnification(int displayId,
                                           IRemoteMagnificationAnimationCallback callback) {
        LogUtils.i(TAG, " disableWindowMagnification !!");
        mHandler.post(() -> mMagnification.disableWindowMagnification(displayId, callback));
    }

    @Override
    public void moveWindowMagnifier(int displayId, float offsetX, float offsetY) {
        LogUtils.i(TAG, " moveWindowMagnifier !!");
        mHandler.post(() -> mMagnification.moveWindowMagnifier(displayId, offsetX, offsetY));
    }

    @Override
    public void moveWindowMagnifierToPosition(int displayId, float positionX, float positionY,
                                              IRemoteMagnificationAnimationCallback callback) {
        LogUtils.i(TAG, " moveWindowMagnifierToPosition !!");
        mHandler.post(() -> mMagnification.moveWindowMagnifierToPosition
                (displayId, positionX, positionY, callback));
    }

    @Override
    public void showMagnificationButton(int displayId, int magnificationMode) {
        LogUtils.i(TAG, " showMagnificationButton !!");
        mHandler.post(() -> mMagnification.showMagnificationButton(displayId, magnificationMode));
    }

    @Override
    public void removeMagnificationButton(int displayId) {
        LogUtils.i(TAG, " removeMagnificationButton !!");
        mHandler.post(() -> mMagnification.removeMagnificationButton(displayId));
    }

    @Override
    public void removeMagnificationSettingsPanel(int display) {
        LogUtils.i(TAG, " removeMagnificationSettingsPanel !!");
        mHandler.post(() -> mMagnification.hideMagnificationSettingsPanel(display));
    }

    @Override
    public void onUserMagnificationScaleChanged(int userId, int displayId, float scale) {
        LogUtils.i(TAG, " onUserMagnificationScaleChanged !!");
        mHandler.post(() -> mMagnification.setUserMagnificationScale(
                userId, displayId, scale));
    }

    @Override
    public void setConnectionCallback(IMagnificationConnectionCallback callback) {
        LogUtils.i(TAG, " setConnectionCallback !!");
        mConnectionCallback = callback;
    }


}

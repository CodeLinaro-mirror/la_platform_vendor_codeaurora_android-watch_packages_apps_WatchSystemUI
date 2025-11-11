/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */

package com.qualcomm.qti.apps.watchsystemui.accessibility.magnification;

import android.util.Log;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.IRemoteMagnificationAnimationCallback;
import androidx.annotation.Nullable;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;

public class WearMagnificationImpl implements WearMagnification {
    private static final String TAG = WearMagnificationImpl.class.getSimpleName();
    private AccessibilityManager mAccessibilityManager = null;
    //private final Handler mHandler;
    private WearMagnificationConnectionImpl mMagnificationConnectionImpl;

    public WearMagnificationImpl(AccessibilityManager accessibilityManager) {
        this.mAccessibilityManager = accessibilityManager;
    }

    public void setMagnificationConnection() {
         LogUtils.i(TAG, " setMagnificationConnection");
        if (mMagnificationConnectionImpl == null) {
            mMagnificationConnectionImpl = new WearMagnificationConnectionImpl(this);
        }
        mAccessibilityManager.setMagnificationConnection(
                mMagnificationConnectionImpl);
    }

     public void clearMagnificationConnection() {
         mAccessibilityManager.setMagnificationConnection(null);
     }

    @Override
    public void enableWindowMagnification(int displayId, float scale,
                                          float centerX,
                                          float centerY,
                                          float magnificationFrameOffsetRatioX,
                                          float magnificationFrameOffsetRatioY,
                                          @Nullable IRemoteMagnificationAnimationCallback callback){
        LogUtils.i(TAG, " enableWindowMagnification !!");
    }

    @Override
    public void setScaleForWindowMagnification(int displayId, float scale) {

    }

    @Override
    public void moveWindowMagnifier(int displayId, float offsetX, float offsetY) {

    }

    @Override
    public void disableWindowMagnification(int displayId, @Nullable IRemoteMagnificationAnimationCallback callback) {

    }

    @Override
    public void onFullscreenMagnificationActivationChanged(int displayId, boolean activated) {
        
    }

    @Override
    public void showMagnificationButton(int displayId, int magnificationMode) {

    }

    @Override
    public void removeMagnificationButton(int displayId) {

    }

    @Override
    public void setUserMagnificationScale(int userId, int displayId, float scale) {

    }

    @Override
    public void hideMagnificationSettingsPanel(int displayId) {

    }

    @Override
    public void moveWindowMagnifierToPosition(int displayId, float positionX, float positionY, IRemoteMagnificationAnimationCallback callback) {

    }
}

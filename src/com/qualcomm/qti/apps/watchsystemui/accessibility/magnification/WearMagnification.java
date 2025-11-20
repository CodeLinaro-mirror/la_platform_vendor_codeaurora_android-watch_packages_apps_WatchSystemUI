/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */

package com.qualcomm.qti.apps.watchsystemui.accessibility.magnification;

import android.annotation.Nullable;
import android.view.accessibility.IRemoteMagnificationAnimationCallback;


/** Interface for managing magnification connection calls from system process. */
public interface WearMagnification {


    void enableWindowMagnification(
            int displayId,
            float scale,
            float centerX,
            float centerY,
            float magnificationFrameOffsetRatioX,
            float magnificationFrameOffsetRatioY,
            @Nullable IRemoteMagnificationAnimationCallback callback);


    void setScaleForWindowMagnification(int displayId, float scale);


    void moveWindowMagnifier(int displayId, float offsetX, float offsetY);


    void disableWindowMagnification(
            int displayId, @Nullable IRemoteMagnificationAnimationCallback callback);


    void onFullscreenMagnificationActivationChanged(int displayId, boolean activated);


    void showMagnificationButton(int displayId, int magnificationMode);


    void removeMagnificationButton(int displayId);


    void setUserMagnificationScale(int userId, int displayId, float scale);


    void hideMagnificationSettingsPanel(int displayId);


    void moveWindowMagnifierToPosition(
            int displayId,
            float positionX,
            float positionY,
            IRemoteMagnificationAnimationCallback callback);
}

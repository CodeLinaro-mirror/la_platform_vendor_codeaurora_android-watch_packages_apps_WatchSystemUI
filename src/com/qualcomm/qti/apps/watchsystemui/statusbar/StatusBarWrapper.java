/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.statusbar;

import android.annotation.Nullable;
import android.app.ITransientNotificationCallback;
import android.content.Context;
import android.content.ComponentName;
import android.os.ServiceManager;
import android.os.UserHandle;
import android.os.IBinder;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.graphics.drawable.Icon;
import android.hardware.biometrics.IBiometricContextListener;
import android.hardware.biometrics.IBiometricSysuiReceiver;
import android.hardware.biometrics.PromptInfo;
import android.hardware.fingerprint.IUdfpsRefreshRateRequestCallback;
import android.media.INearbyMediaDevicesProvider;
import android.media.MediaRoute2Info;
import android.view.KeyEvent;
import com.android.internal.statusbar.DisableStates;
import com.android.internal.statusbar.IStatusBar;
import com.android.internal.statusbar.IStatusBarService;
import com.android.internal.statusbar.IUndoMediaTransferCallback;
import com.android.internal.statusbar.IAddTileResultCallback;
import com.android.internal.statusbar.LetterboxDetails;
import com.android.internal.view.AppearanceRegion;
import com.android.internal.statusbar.StatusBarIcon;
import com.qualcomm.qti.apps.watchsystemui.accessibility.magnification.WearMagnificationImpl;
import com.qualcomm.qti.apps.watchsystemui.accessibility.WatchAccessibilityModule;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.statusbar.StatusBarCallbackManager;

import java.util.ArrayList;

public class StatusBarWrapper {
    private static final String TAG = StatusBarWrapper.class.getSimpleName();
    private StatusBarCallbackManager mStatusBarCallbackManager;
    private StatusBarImpl mStatusbarImpl;
    private IStatusBarService mStatusBarService;
    private WearMagnificationImpl mWearMagnificationImpl;

    public StatusBarWrapper() {
        mStatusbarImpl = new StatusBarImpl();
        mStatusBarCallbackManager = StatusBarCallbackManager.getInstance();
    }

    public void init() {
        LogUtils.i(TAG, "StatusBarWrapper...init()");
        mStatusBarService = IStatusBarService.Stub.asInterface(ServiceManager.getService(Context.STATUS_BAR_SERVICE));
        mWearMagnificationImpl = WatchAccessibilityModule.getMagnification();
        try {
            mStatusBarService.registerStatusBar(mStatusbarImpl);
        } catch (Exception e) {
            LogUtils.e(TAG, "registerStatusBar failed:" + e);
        }
    }

    public void onShowGlobalActionsMenu() {
        ArrayList<Callback> callbacks = mStatusBarCallbackManager.getCallbacks();
        for (Callback callback : callbacks) {
            callback.handleShowGlobalActionsMenu();
        }
        //dismiss the default GlobalActionMenu
        try {
            mStatusBarService.onGlobalActionsShown();
        } catch (Exception e) {
            LogUtils.e(TAG, "failed to dismiss the default GlobalActionMenu" + e);
        }
    }

    public void onShowShutdownUi(boolean isReboot, String reason) {
        ArrayList<Callback> callbacks = mStatusBarCallbackManager.getCallbacks();
        for (Callback callback : callbacks) {
            callback.handleShowShutdownUI(isReboot, reason);
        }
    }

    public void onShowToastUi(int uid, String packageName, IBinder token, CharSequence text, IBinder windowToken, int duration,
            @Nullable ITransientNotificationCallback callback, int displayId) {
        ArrayList<Callback> callbacks = mStatusBarCallbackManager.getCallbacks();
        for (Callback cb : callbacks) {
            cb.handleShowToastUI(uid, packageName, token, text, windowToken, duration, callback, displayId);
        }
    }

    public void onHideToast(String packageName, IBinder token) {
        ArrayList<Callback> callbacks = mStatusBarCallbackManager.getCallbacks();
        for (Callback cb : callbacks) {
            cb.handleHideToast(packageName, token);
        }
    }

    public interface Callback {
        default void handleShowGlobalActionsMenu() {}
        default void handleShowShutdownUI(boolean isReboot, String reason) {}
        default void handleShowToastUI(int uid, String packageName, IBinder token, CharSequence text, IBinder windowToken, int duration,
            @Nullable ITransientNotificationCallback callback, int displayId) {}
        default void handleHideToast(String packageName, IBinder token) {}
    }

    private class StatusBarImpl extends IStatusBar.Stub {

        @Override
        public void showGlobalActionsMenu() {
            onShowGlobalActionsMenu();
        }

        @Override
        public void showShutdownUi(boolean isReboot, String reason) {
            onShowShutdownUi(isReboot, reason);
        }

        @Override
        public void showToast(int uid, String packageName, IBinder token, CharSequence text, IBinder windowToken, int duration,
                                ITransientNotificationCallback callback,int displayId) {
            onShowToastUi(uid, packageName, token, text, windowToken, duration,callback, displayId);
        }

        @Override
        public void hideToast(String packageName, IBinder token) {
            onHideToast(packageName, token);
        }

        @Override
        public void setIcon(String slot, StatusBarIcon icon) {}

        @Override
        public void removeIcon(String slot) {}

        @Override
        public void disable(int displayId, int state1, int state2) {}

        @Override
        public void animateExpandNotificationsPanel() {}

        @Override
        public void animateExpandSettingsPanel(String subPanel) {}

        @Override
        public void animateCollapsePanels() {}

        @Override
        public void toggleNotificationsPanel() {}

        @Override
        public void showWirelessChargingAnimation(int batteryLevel) {}

        @Override
        public void setImeWindowStatus(int displayId, int vis, int backDisposition, boolean showImeSwitcher) {}

        @Override
        public void setWindowState(int display, int window, int state) {}

        @Override
        public void showRecentApps(boolean triggeredFromAltTab) {}

        @Override
        public void hideRecentApps(boolean triggeredFromAltTab, boolean triggeredFromHomeKey) {}

        @Override
        public void toggleRecentApps() {}

        @Override
        public void toggleTaskbar() {}

        @Override
        public void toggleSplitScreen() {}

        @Override
        public void preloadRecentApps() {}

        @Override
        public void cancelPreloadRecentApps() {}

        @Override
        public void showScreenPinningRequest(int taskId) {}

        @Override
        public void confirmImmersivePrompt() {}

        @Override
        public void immersiveModeChanged(int rootDisplayAreaId, boolean isImmersiveMode,
                                         int windowType) {}

        @Override
        public void dismissKeyboardShortcutsMenu() {}

        @Override
        public void toggleKeyboardShortcutsMenu(int deviceId) {}

        @Override
        public void appTransitionPending(int displayId) {}

        @Override
        public void appTransitionCancelled(int displayId) {}

        @Override
        public void appTransitionStarting(int displayId, long statusBarAnimationsStartTime, long statusBarAnimationsDuration) {}

        @Override
        public void appTransitionFinished(int displayId) {}

        @Override
        public void showAssistDisclosure() {}

        @Override
        public void startAssist(Bundle args) {}

        @Override
        public void onCameraLaunchGestureDetected(int source) {
            LogUtils.i(TAG, "onCameraLaunchGestureDetected with source: " + source);
            CameraLaunchHelper.getInstance().launchCamera(source);
        }

        @Override
        public void onEmergencyActionLaunchGestureDetected() {}

        @Override
        public void showPictureInPictureMenu() {}

        @Override
        public void onProposedRotationChanged(int rotation, boolean isValid) {}

        @Override
        public void setTopAppHidesStatusBar(boolean hidesStatusBar) {}

        @Override
        public void addQsTile(ComponentName tile) {}

        @Override
        public void addQsTileToFrontOrEnd(ComponentName tile, boolean end) {}

        @Override
        public void remQsTile(ComponentName tile) {}

        @Override
        public void setQsTiles(String[] tiles) {}

        @Override
        public void clickQsTile(ComponentName tile) {}

        @Override
        public void handleSystemKey(KeyEvent key) {}

        @Override
        public void showPinningEscapeToast() {}

        @Override
        public void showPinningEnterExitToast(boolean entering) {}

        @Override
        public void showAuthenticationDialog(PromptInfo promptInfo, IBiometricSysuiReceiver sysuiReceiver, int[] sensorIds,
                boolean credentialAllowed, boolean requireConfirmation, int userId, long operationId, String opPackageName, long requestId) {}

        @Override
        public void onBiometricAuthenticated(int modality) {}

        @Override
        public void onBiometricHelp(int modality, String message) {}

        @Override
        public void onBiometricError(int modality, int error, int vendorCode) {}

        @Override
        public void hideAuthenticationDialog(long requestId) {}

        @Override
        public void setBiometicContextListener(IBiometricContextListener listener) {}

        @Override
        public void setUdfpsRefreshRateCallback(IUdfpsRefreshRateRequestCallback callback) {}

        @Override
        public void moveFocusedTaskToFullscreen(int displayId) {}

        @Override
        public void moveFocusedTaskToDesktop(int displayId) {}

        @Override
        public void showMediaOutputSwitcher(String targetPackageName, UserHandle targetUserHandle) {}

        @Override
        public void setSplitscreenFocus(boolean leftOrTop) {}

        @Override
        public void moveFocusedTaskToStageSplit(int displayId, boolean leftOrTop) {}

        @Override
        public void showRearDisplayDialog(int currentBaseState) {}

        @Override
        public void dumpProto(String[] args, ParcelFileDescriptor pfd) {}

        @Override
        public void unregisterNearbyMediaDevicesProvider(INearbyMediaDevicesProvider provider) {}

        @Override
        public void registerNearbyMediaDevicesProvider(INearbyMediaDevicesProvider provider) {}

        @Override
        public void updateMediaTapToTransferReceiverDisplay(int displayState, MediaRoute2Info routeInfo, Icon appIcon, CharSequence appName) {}

        @Override
        public void updateMediaTapToTransferSenderDisplay(int displayState, MediaRoute2Info routeInfo, IUndoMediaTransferCallback undoCallback) {}

        @Override
        public void cancelRequestAddTile(String packageName) {}

        @Override
        public void requestAddTile(int callingUid, ComponentName componentName, CharSequence appName, CharSequence label, Icon icon, IAddTileResultCallback callback) {}

        @Override
        public void requestTileServiceListeningState(ComponentName componentName) {}

        @Override
        public void runGcForTest() {}

        @Override
        public void setNavigationBarLumaSamplingEnabled(int displayId, boolean enable) {}

        @Override
        public void passThroughShellCommand(String[] args, ParcelFileDescriptor pfd) {}

        @Override
        public void requestMagnificationConnection(boolean connect) {
            LogUtils.d(TAG, " requestMagnificationConnection");
            if (connect) {
                mWearMagnificationImpl.setMagnificationConnection();
            } else {
                mWearMagnificationImpl.clearMagnificationConnection();
            }
        }

        @Override
        public void suppressAmbientDisplay(boolean suppress) {}

        @Override
        public void stopTracing() {}

        @Override
        public void startTracing() {}

        @Override
        public void dismissInattentiveSleepWarning(boolean animated) {}

        @Override
        public void showInattentiveSleepWarning() {}

        @Override
        public void abortTransient(int displayId, int types) {}

        @Override
        public void showTransient(int displayId, int types, boolean isGestureOnSystemBar) {}

        @Override
        public void onSystemBarAttributesChanged(int displayId, int appearance, AppearanceRegion[] appearanceRegions, boolean navbarColorManagedByIme,
                                                   int behavior, int requestedVisibleTypes, String packageName, LetterboxDetails[] letterboxDetails) {}

        @Override
        public void onDisplayRemoveSystemDecorations(int displayId) {}

        @Override
        public void onWalletLaunchGestureDetected() {}

        @Override
        public void onDisplayAddSystemDecorations(int displayId) {}

        @Override
        public void disableForAllDisplays(DisableStates disableStates) {}
    }

}
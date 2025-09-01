/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.keyguard;

import java.util.List;
import java.util.ArrayList;

import android.app.Service;
import android.app.ActivityManager;
import android.app.ActivityTaskManager;
import android.view.WindowManagerPolicyConstants;
import android.content.Intent;
import android.os.IBinder;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;
import android.os.Handler;
import android.os.Message;
import android.os.HandlerThread;
import android.os.RemoteException;
import android.content.pm.PackageManager;


import com.android.internal.policy.IKeyguardDrawnCallback;
import com.android.internal.policy.IKeyguardDismissCallback;
import com.android.internal.policy.IKeyguardStateCallback;
import com.android.internal.policy.IKeyguardExitCallback;
import com.android.internal.policy.IKeyguardService;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;

public class WatchKeyguardService extends Service {

    private static final String TAG = WatchKeyguardService.class.getSimpleName();

    private static final HandlerThread sWorker = new HandlerThread("Keyguard-Main");
    static {
        sWorker.start();
    }

    private static final int MSG_ON_FINISHED_GOING_TO_SLEEP = 0x1001;
    private static final int MSG_ON_STARTED_WAKING_UP       = 0x1002;

    private Handler mKeyguardMainHandler = new Handler(sWorker.getLooper(), new Handler.Callback() {
        @Override
        public boolean handleMessage(Message msg) {
            switch (msg.what) {
                case MSG_ON_FINISHED_GOING_TO_SLEEP:
                    // device is going to sleep, need showing the keyguard.
                    updateKeyguardState(KeyguardState.STATE_SHOWING);
                    break;
                case MSG_ON_STARTED_WAKING_UP:
                    // device is going to waking up, need dismiss the keyguard.
                    updateKeyguardState(KeyguardState.STATE_UNSHOWING);
                    break;
            }
            return true;
        }
    });

    private KeyguardServiceImpl mKeyguardImpl = new KeyguardServiceImpl();

    private List<IKeyguardStateCallback> mKeyguardStateCallbackList = new ArrayList<>();

    private enum KeyguardState {
        STATE_SHOWING,
        STATE_UNSHOWING,
        STATE_GOING_AWAY,
        UNKNOWN,
    }
    private KeyguardState mKeyguardState = KeyguardState.UNKNOWN;

    @Override
    public void onCreate() {
        super.onCreate();
        LogUtils.i(TAG, "onCreate() ...");
    }

    @Override
    public IBinder onBind(Intent intent) {
        LogUtils.i(TAG, "onBind() ...");
        return mKeyguardImpl;
    }

    private void handleSetOccluded(boolean isOccluded, boolean animate) {
    
    }

    private void handleDismiss(IKeyguardDismissCallback callback, CharSequence message) {
        LogUtils.i(TAG, "handleDismiss message = " + message);
        if (callback != null) {
            try {
                callback.onDismissSucceeded();
            } catch (RemoteException ex) {
                LogUtils.e(TAG, "failed to connect remove callback:", ex);
            }
        }
    }

    private void handleSetKeyguardEnabled(boolean enable) {
    
    }

    private void handleDoKeyguardTimeout(Bundle options) {
    
    }

    private void handleStartKeyguardExitAnimation(long startTime, long fadeoutDuration) {
    
    }

    private void handleDismissKeyguardToLaunch(Intent intentToLaunch) {
    
    }

    private void updateKeyguardState(KeyguardState newState) {
        if (mKeyguardState == newState) {
            // no state change happen, ignore it.
            return;
        }
        LogUtils.i(TAG, "keyguard state changed from:" + mKeyguardState + " to new state:" + newState);
        mKeyguardState = newState;
        
        // first, need notify ActivityTaskManager the keyguard state is changed.
        notifyKeyguardStateToATM();
        // then, update the keyguard UI.
        // TODO.
        // finally, notifiy all callbacks.
        for (IKeyguardStateCallback callback : mKeyguardStateCallbackList) {
            try {
                callback.onShowingStateChanged(isKeyguardShowing(), ActivityManager.getCurrentUser());
            } catch (RemoteException ex) {
                LogUtils.e(TAG, "remote cliend is died.", ex);
            }
        }
    }

    private boolean isKeyguardShowing() {
        return mKeyguardState == KeyguardState.STATE_SHOWING;
    }

    private void notifyKeyguardStateToATM() {
        switch (mKeyguardState) {
            case KeyguardState.STATE_SHOWING:
            case KeyguardState.STATE_UNSHOWING:
                try {
                    ActivityTaskManager.getService()
                        .setLockScreenShown(isKeyguardShowing(), false /* aod is always not showing */);
                } catch (RemoteException ex) { 
                    /* ignore */
                }
                break;
            case KeyguardState.STATE_GOING_AWAY:
                try {
                    ActivityTaskManager.getService()
                        .keyguardGoingAway(WindowManagerPolicyConstants.KEYGUARD_GOING_AWAY_FLAG_NO_WINDOW_ANIMATIONS);
                } catch (RemoteException ex) { 
                    /* ignore */
                }
                break;
            default:
                break;
        }
    }

    private void checkKeyguardPermission(String functionName) {
        if (Binder.getCallingUid() == Process.SYSTEM_UID) {
            // system process, just ignore it.
            return;
        }

        if (checkCallingOrSelfPermission(android.Manifest.permission.CONTROL_KEYGUARD)
                != PackageManager.PERMISSION_GRANTED) {
            LogUtils.e(TAG, "caller must have android.Manifest.permission.CONTROL_KEYGUARD to access this function:" + functionName);
            throw new SecurityException("Access denied to process :" + Binder.getCallingPid());
        }
    }

    private class KeyguardServiceImpl extends IKeyguardService.Stub {

        private static final String TAG = KeyguardServiceImpl.class.getSimpleName();
        
        @Override
        public void setOccluded(boolean isOccluded, boolean animate) {
            checkKeyguardPermission("setOccluded");
            LogUtils.i(TAG, "setOccluded to " + isOccluded);
            handleSetOccluded(isOccluded, animate);
        }

        @Override
        public void addStateMonitorCallback(IKeyguardStateCallback callback) {
            checkKeyguardPermission("addStateMonitorCallback");
            LogUtils.i(TAG, "addStateMonitorCallback:" + callback);
            mKeyguardStateCallbackList.add(callback);
            try {
                callback.onSimSecureStateChanged(false);
                callback.onShowingStateChanged(isKeyguardShowing(), ActivityManager.getCurrentUser());
                callback.onInputRestrictedStateChanged(isKeyguardShowing());
            } catch (RemoteException e) {
                LogUtils.d(TAG, "failed to call remote callback:", e);
            }
        }

        @Override
        public void verifyUnlock(IKeyguardExitCallback callback) {
            checkKeyguardPermission("verifyUnlock");
            LogUtils.i(TAG, "verifyUnlock:" + callback);
        }

        @Override
        public void dismiss(IKeyguardDismissCallback callback, CharSequence message) {
            checkKeyguardPermission("dismiss");
            LogUtils.i(TAG, "dismiss");
            handleDismiss(callback, message);
        }

        @Override
        public void onDreamingStarted() {
            checkKeyguardPermission("onDreamingStarted");
        }

        @Override
        public void onDreamingStopped() {
            checkKeyguardPermission("onDreamingStopped");
        }

        @Override
        public void onStartedGoingToSleep(int pmSleepReason) {
            checkKeyguardPermission("onStartedGoingToSleep");
            LogUtils.i(TAG, "onStartedGoingToSleep");
        }

        @Override
        public void onFinishedGoingToSleep(int pmSleepReason, boolean cameraGestureTriggered) {
            checkKeyguardPermission("onFinishedGoingToSleep");
            LogUtils.i(TAG, "onFinishedGoingToSleep");
            mKeyguardMainHandler.sendEmptyMessage(MSG_ON_FINISHED_GOING_TO_SLEEP);
        }

        @Override
        public void onStartedWakingUp(int pmWakeReason,  boolean cameraGestureTriggered) {
            checkKeyguardPermission("onStartedWakingUp");
            LogUtils.i(TAG, "onStartedWakingUp");
            mKeyguardMainHandler.sendEmptyMessage(MSG_ON_STARTED_WAKING_UP);
        }

        @Override
        public void onFinishedWakingUp() {
            checkKeyguardPermission("onFinishedWakingUp");
        }

        @Override
        public void onScreenTurningOn(IKeyguardDrawnCallback callback) {
            checkKeyguardPermission("onScreenTurningOn");
            if (callback == null) return;
            try {
                callback.onDrawn();
            } catch (RemoteException e) {
                LogUtils.e(TAG, "Exception calling onDrawn():", e);
            }
        }

        @Override
        public void onScreenTurnedOn() {
            checkKeyguardPermission("onScreenTurnedOn");
        }

        @Override
        public void onScreenTurningOff() {
            checkKeyguardPermission("onScreenTurningOff");
        }

        @Override
        public void onScreenTurnedOff() {
            checkKeyguardPermission("onScreenTurnedOff");
        }

        @Override
        public void setKeyguardEnabled(boolean enabled) {
            checkKeyguardPermission("setKeyguardEnabled");
            LogUtils.i(TAG, "setKeyguardEnabled :" + enabled);
            handleSetKeyguardEnabled(enabled);
        }

        @Override
        public void onSystemReady() {
            checkKeyguardPermission("onSystemReady");
        }

        @Override
        public void doKeyguardTimeout(Bundle options) {
            checkKeyguardPermission("doKeyguardTimeout");
            LogUtils.i(TAG, "doKeyguardTimeout");
            handleDoKeyguardTimeout(options);
        }

        @Override
        public void setSwitchingUser(boolean switching) {
            checkKeyguardPermission("setSwitchingUser");
        }

        @Override
        public void setCurrentUser(int userId) {
            checkKeyguardPermission("setCurrentUser");
        }

        @Override
        public void onBootCompleted() {
            checkKeyguardPermission("onBootCompleted");
        }

        @Override
        public void startKeyguardExitAnimation(long startTime, long fadeoutDuration) {
            checkKeyguardPermission("startKeyguardExitAnimation");
            LogUtils.i(TAG, "startKeyguardExitAnimation startTime = " + startTime);
            handleStartKeyguardExitAnimation(startTime, fadeoutDuration);
        }

        @Override
        public void onShortPowerPressedGoHome() {
            checkKeyguardPermission("onShortPowerPressedGoHome");
        }

        @Override
        public void dismissKeyguardToLaunch(Intent intentToLaunch) {
            checkKeyguardPermission("dismissKeyguardToLaunch");
            LogUtils.i(TAG, "dismissKeyguardToLaunch");
            handleDismissKeyguardToLaunch(intentToLaunch);
        }

        @Override
        public void onSystemKeyPressed(int keycode) {
            checkKeyguardPermission("onSystemKeyPressed");
        }

        @Override
        public void showDismissibleKeyguard() {
            checkKeyguardPermission("showDismissibleKeyguard");
        }
    }
}

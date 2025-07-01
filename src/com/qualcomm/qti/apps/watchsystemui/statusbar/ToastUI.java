/*
 * Copyright (C) 2020 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Changes from Qualcomm Technologies, Inc. are provided under the following license:
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.statusbar;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.annotation.Nullable;
import android.app.ITransientNotificationCallback;
import android.app.INotificationManager;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.ServiceManager;
import android.os.UserHandle;
import android.view.accessibility.IAccessibilityManager;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.ToastPresenter;
import com.qualcomm.qti.apps.watchsystemui.R;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.WatchSystemUIModule;
import com.qualcomm.qti.apps.watchsystemui.statusbar.StatusBarCallbackManager;
import java.util.Objects;



public class ToastUI extends WatchSystemUIModule implements StatusBarWrapper.Callback {
    private static final String TAG = ToastUI.class.getSimpleName();
    private StatusBarCallbackManager mStatusBarCallbackManager = StatusBarCallbackManager.getInstance();
    private Context mContext;
    private CharSequence mText;
    private IAccessibilityManager mIAccessibilityManager;
    private INotificationManager mNotificationManager;
    private ITransientNotificationCallback mCallback;
    private ToastPresenter mPresenter;
    private LayoutInflater mLayoutInflater;
    private boolean mHasCustomAnimation = false;
    private int mDefaultGravity = 17;
    private int mDefaultX = 0;
    private int mDefaultY = 0;
    private int mDefaultHorizontalMargin = 0;
    private int mDefaultVerticalMargin = 0;
    private Handler mHandler = new Handler(Looper.getMainLooper());


    public ToastUI(Context context) {
        super(context);
        mContext = context;
    }

    @Override
    protected void start() {
        LogUtils.i(TAG, "ToastUI start...");
        mStatusBarCallbackManager.registerCallback(this);
        mIAccessibilityManager = IAccessibilityManager.Stub.asInterface(ServiceManager.getService(Context.ACCESSIBILITY_SERVICE));
        mNotificationManager = INotificationManager.Stub.asInterface(ServiceManager.getService(Context.NOTIFICATION_SERVICE));
    }

    @Override
    protected void onBootCompleted() {
        LogUtils.i(TAG, "ToastUI onBootCompleted...");

    }

    @Override
    protected void stop() {
        LogUtils.i(TAG, "ToastUI stop...");
        mStatusBarCallbackManager.unregisterCallback(this);
    }

    @Override
    public void handleShowToastUI(int uid, String packageName, IBinder token, CharSequence text, IBinder windowToken, int duration,
            @Nullable ITransientNotificationCallback callback, int displayId) {
        mHandler.post(new Runnable() {
            @Override
            public void run() {
                showToast(uid, packageName, token, text, windowToken, duration, callback, displayId);
            }
        });
    }

    @Override
    public void handleHideToast(String packageName, IBinder token) {
        if (mPresenter == null || !Objects.equals(mPresenter.getPackageName(), packageName)
                || !Objects.equals(mPresenter.getToken(), token)) {
            LogUtils.e(TAG, "ToastUI...attempt to hide non-current toast from package " + packageName);
            return;
        }
        mHandler.post(new Runnable() {
            @Override
            public void run() {
                hideCurrentToast();
            }
        });
    }

    private void showToast(int uid, String packageName, IBinder token, CharSequence text, IBinder windowToken, int duration,
                    @Nullable ITransientNotificationCallback callback, int displayId) {
        if (mPresenter != null) {
            //if there's a toast already showing that we haven't tried hiding yet, hide it
            hideCurrentToast();
        } else {
            //else show toast
            UserHandle userHandle = UserHandle.getUserHandleForUid(uid);
            Context context;
            try {
                context = mContext.createContextAsUser(userHandle, 0);
            } catch (IllegalStateException e) {
                LogUtils.e(TAG, "ToastUI cannot create context:" + e);
                return;
            }

            DisplayManager mDisplayManager = mContext.getSystemService(DisplayManager.class);
            Display display = mDisplayManager.getDisplay(displayId);
            if (display == null) {
                LogUtils.e(TAG, "ToastUI stodisplay is null");
                return;
            }
            Context displayContext = context.createDisplayContext(display);
            mLayoutInflater = LayoutInflater.from(displayContext);
            mText = text;
            mCallback = callback;
            mPresenter = new ToastPresenter(displayContext, mIAccessibilityManager, mNotificationManager, packageName);
            mPresenter.getLayoutParams().setTrustedOverlay();
            mPresenter.show(inflateToastView(), token, windowToken, duration, mDefaultGravity, mDefaultX, mDefaultY,
                    mDefaultHorizontalMargin, mDefaultVerticalMargin, mCallback, mHasCustomAnimation);
        }
    }

    private View inflateToastView() {
        final View toastView = mLayoutInflater.inflate(R.layout.text_toast, null);
        final TextView textView = toastView.findViewById(R.id.text);
        textView.setText(mText);
        return toastView;
    }

    private void hideCurrentToast() {
        mPresenter.hide(mCallback);
        mPresenter = null;
        mCallback = null;
    }
}
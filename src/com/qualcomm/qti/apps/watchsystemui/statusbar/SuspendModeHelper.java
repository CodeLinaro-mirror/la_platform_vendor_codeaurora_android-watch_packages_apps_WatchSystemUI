/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */

package com.qualcomm.qti.apps.watchsystemui.statusbar;

import android.content.Context;
import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import android.os.Handler;
import static android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
import com.qualcomm.qti.apps.watchsystemui.R;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.offload.watchmode.AbstractModeCallback;
import com.qualcomm.qti.offload.watchmode.WatchModeManager;
import com.qualcomm.qti.offload.watchmode.WatchMode;

public class SuspendModeHelper {

    private static final String TAG = SuspendModeHelper.class.getSimpleName();
    public static final int USER_TRIGGER_DEEPSLEEP_MODE = 1;
    public static final int USER_TRIGGER_HIBERNATE_MODE = 2;
    private Context mContext;
    private Handler mHandler;
    private Dialog mDialog;

    private ModeCallbackImpl mModeCallback;
    private final WatchModeManager mWatchModeManager;

    public SuspendModeHelper(Context context, Handler handler) {
        mContext = context;
        mHandler = handler;
        mWatchModeManager = new WatchModeManager(mContext);
        mModeCallback = new ModeCallbackImpl();
        mWatchModeManager.registerModeCallback(mModeCallback);
    }

    public void requestEnterSuspendMode(int mode) {
        int res = -1;
        switch (mode) {
            case USER_TRIGGER_DEEPSLEEP_MODE:
                res = mWatchModeManager.requestEnterMode(WatchMode.MODE_DEEPSLEEP);
                break;

            case USER_TRIGGER_HIBERNATE_MODE:
                res = mWatchModeManager.requestEnterMode(WatchMode.MODE_HIBERNATE);
                break;

            default:
                break;
        }
        if (res == 0) {
            mHandler.post(() -> {
                showEnteringSuspendUI(mode);
            });
        } else {
            mHandler.post(() -> {
                toastEnterFail(mode);
            });
        }
    }

    private void dismissEnterUI() {
        if (mDialog == null) {
            LogUtils.i(TAG, "no ui to dismiss");
            return;
        }

        mDialog.dismiss();
        mDialog = null;
    }

    private void onPreEnterInternal(int mode) {
        mHandler.post(() -> {
            dismissEnterUI();
        });
    }

    private void onErrorInternal(int mode, int errCode) {
        mHandler.post(() -> {
            dismissEnterUI();
            toastEnterFail(mode);
        });
    }

    public void showEnteringSuspendUI(int mode) {
        LogUtils.i(TAG, "show entering suspend UI");
        mDialog = new Dialog(mContext, R.style.Theme_WatchSystemUI_Dialog_GlobalActions);
        Window window = mDialog.getWindow();
        window.requestFeature(Window.FEATURE_NO_TITLE);
        window.getAttributes().systemUiVisibility |= View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        window.getDecorView();
        window.getAttributes().width = ViewGroup.LayoutParams.MATCH_PARENT;
        window.getAttributes().height = ViewGroup.LayoutParams.MATCH_PARENT;
        window.getAttributes().layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        window.setType(WindowManager.LayoutParams.TYPE_VOLUME_OVERLAY);
        window.getAttributes().setFitInsetsTypes(0);
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.addFlags(
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR
                        | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
        window.setWindowAnimations(R.style.Animation_GlobalAction);
        mDialog.setContentView(R.layout.shutdownui);
        mDialog.setCancelable(false);
        TextView messageView = mDialog.findViewById(R.id.reasonText);
        messageView.setText("entering DeepSleep");

        mDialog.show();
    }

    public void toastEnterFail(int mode) {
        LogUtils.i(TAG, "toast enter fail");
    }

    private final class ModeCallbackImpl extends AbstractModeCallback {
        @Override
        public void onPreEnter(int mode) {
            LogUtils.i(TAG, "on pre enter");
            onPreEnterInternal(mode);
        }
        @Override
        public void onEnter(int mode) {
            LogUtils.i(TAG, "callback enter");
        }
        @Override
        public void onExit(int mode) {
            LogUtils.i(TAG, "callback exit");
        }

        @Override
        public void onError(int mode, int errCode) {
            LogUtils.i(TAG, "callback onError");
            onErrorInternal(mode, errCode);
        }
    }
}

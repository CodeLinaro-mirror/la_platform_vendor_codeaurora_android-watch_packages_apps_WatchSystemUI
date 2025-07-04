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
import android.widget.Toast;
import android.os.Handler;
import static android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
import com.qualcomm.qti.apps.watchsystemui.R;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.offload.watchmode.AbstractModeCallback;
import com.qualcomm.qti.offload.watchmode.WatchModeManager;
import com.qualcomm.qti.offload.watchmode.WatchMode;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public class SuspendModeHelper {
    private static final String TAG = SuspendModeHelper.class.getSimpleName();
    private static final Map<WatchMode, Integer> TOAST_TEXT_MAP = new HashMap<>();
    private static final Map<WatchMode, Integer> DIALOG_TEXT_MAP = new HashMap<>();
    private AtomicBoolean mRequesting = new AtomicBoolean(false);
    private Context mContext;
    private Handler mHandler;
    private Dialog mDialog;
    private ModeCallbackImpl mModeCallback;
    private final WatchModeManager mWatchModeManager;

    static {
        TOAST_TEXT_MAP.put(WatchMode.MODE_DEEPSLEEP, R.string.deepsleep_fail);
        TOAST_TEXT_MAP.put(WatchMode.MODE_HIBERNATE, R.string.hibernate_fail);

        DIALOG_TEXT_MAP.put(WatchMode.MODE_DEEPSLEEP, R.string.enter_deepsleep);
        DIALOG_TEXT_MAP.put(WatchMode.MODE_HIBERNATE, R.string.enter_hibernate);
    }

    public SuspendModeHelper(Context context, Handler handler) {
        mContext = context;
        mHandler = handler;
        mWatchModeManager = new WatchModeManager(mContext);
        mModeCallback = new ModeCallbackImpl();
        mWatchModeManager.registerModeCallback(mModeCallback);
    }

    public void requestEnterSuspendMode(WatchMode mode) {
        int res = mWatchModeManager.requestEnterMode(mode);
        if (res == WatchModeManager.REQUEST_SUCCESS) {
            mRequesting.set(true);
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
        if (mDialog != null) {
            mDialog.dismiss();
            mDialog = null;
        }
    }

    private void onPreEnterInternal() {
        mHandler.post(() -> {
            dismissEnterUI();
        });
    }

    private void onErrorInternal(WatchMode mode, int errCode) {
        mHandler.post(() -> {
            dismissEnterUI();
            toastEnterFail(mode);
        });
    }

    public void showEnteringSuspendUI(WatchMode mode) {
        LogUtils.d(TAG, "show entering suspend UI");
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
        TextView messageView = mDialog.findViewById(R.id.message);
        messageView.setText(getDialogTextFromMode(mode));
        mDialog.show();
    }

    public void toastEnterFail(WatchMode mode) {
        LogUtils.d(TAG, "toast enter fail");
        String messageText = getToastTextFromMode(mode);
        Toast.makeText(mContext, messageText, Toast.LENGTH_SHORT).show();
    }

    private String getDialogTextFromMode(WatchMode mode) {
        return getTextFromMode(DIALOG_TEXT_MAP, mode);
    }

    private String getToastTextFromMode(WatchMode mode) {
        return getTextFromMode(TOAST_TEXT_MAP, mode);
    }

    private String getTextFromMode(Map<WatchMode, Integer> resMap, WatchMode mode) {
        Integer resId = resMap.get(mode);
        return (resId != null) ? mContext.getString(resId) : "";
    }

    private final class ModeCallbackImpl extends AbstractModeCallback {
        @Override
        public void onPreEnter(int mode) {
            if (mRequesting.get()) {
                LogUtils.d(TAG, "on pre enter");
                onPreEnterInternal();
            }
        }

        @Override
        public void onEnter(int mode) {
            if (mRequesting.get()) {
                LogUtils.d(TAG, "callback enter");
            }
        }

        @Override
        public void onExit(int mode) {
            if (mRequesting.getAndSet(false)) {
                LogUtils.d(TAG, "callback exit");
            }
        }

        @Override
        public void onError(int mode, int errCode) {
            if (mRequesting.getAndSet(false)) {
                LogUtils.e(TAG, "callback onError");
                onErrorInternal(WatchMode.getModeByValue(mode), errCode);
            }
        }
    }
}

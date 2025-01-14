/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.statusbar;

import android.app.Dialog;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import com.qualcomm.qti.apps.watchsystemui.R;
import static android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.WatchSystemUIModule;
import com.qualcomm.qti.apps.watchsystemui.statusbar.StatusBarCallbackManager;

public class ShutdownUI extends WatchSystemUIModule implements StatusBarWrapper.Callback {
    private static final String TAG = ShutdownUI.class.getSimpleName();
    private StatusBarCallbackManager mStatusBarCallbackManager = StatusBarCallbackManager.getInstance();
    private Dialog mShutdownDialog;
    private static final String RECOVERY_UPDATE = "recovery-update";
    private static final String RECOVERY = "recovery";
    private static final String REBOOT_TO_UPDATE = "Android system update";
    private static final String REBOOT_TO_RESET = "Factory data reset";

    public ShutdownUI(Context context) {
        super(context);
    }

    @Override
    protected void start() {
        LogUtils.i(TAG, "ShutdownUI start...");
        mStatusBarCallbackManager.registerCallback(this);
    }

    @Override
    protected void onBootCompleted() {
        LogUtils.i(TAG, "ShutdownUI onBootCompleted...");

    }

    @Override
    protected void stop() {
        LogUtils.i(TAG, "ShutdownUI stop...");
        mShutdownDialog = null;
    }

    @Override
    public void handleShowShutdownUI(boolean isReboot, String reason) {
        createShutdownDialogPanel(isReboot, reason);
    }

    private void initShutdownUiDialog(Dialog dialog) {
        Window window = dialog.getWindow();
        window.setGravity(Gravity.CENTER);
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
        window.addFlags(
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR
                        | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
        window.setWindowAnimations(R.style.Animation_GlobalAction);
        dialog.setContentView(R.layout.shutdownui);
    }

    private void createShutdownDialogPanel(boolean isReboot, String reason) {
        Looper.prepare();
        Dialog dialog = new Dialog(mContext, R.style.Theme_WatchSystemUI_Dialog_ShutdownUI);

        initShutdownUiDialog(dialog);

        TextView reasonTextView = dialog.findViewById(R.id.reasonText);
        String reasonMessage = getReasonString(reason);
        if (reasonMessage != null) {
            reasonTextView.setVisibility(View.VISIBLE);
            reasonTextView.setText(reasonMessage);
        }

        TextView message = dialog.findViewById(R.id.message);
        message.setText(isReboot ? R.string.reboot_progress : R.string.shutdown_progress);

        mShutdownDialog = dialog;
        mShutdownDialog.show();
        Looper.loop();
    }

    private String getReasonString(String reason) {
        if (reason == null)
            return null;
        if (reason.startsWith(RECOVERY_UPDATE)) {
            return REBOOT_TO_UPDATE;
        } else if (reason.startsWith(RECOVERY)) {
            return REBOOT_TO_RESET;
        } else {
            return null;
        }
    }
}
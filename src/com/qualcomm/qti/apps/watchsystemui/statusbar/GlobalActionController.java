/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.statusbar;

import android.app.ActivityManager;
import android.app.ActivityManagerInternal;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Binder;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.UserHandle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import static android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
import com.qualcomm.qti.apps.watchsystemui.R;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.statusbar.StatusBarCallbackManager;
import com.qualcomm.qti.apps.watchsystemui.WatchSystemUIModule;
import com.qualcomm.qti.apps.watchsystemui.statusbar.StatusBarWrapper;
import java.util.ArrayList;

public class GlobalActionController extends WatchSystemUIModule implements StatusBarWrapper.Callback {
    private static final String TAG = GlobalActionController.class.getSimpleName();
    private static final String TWM_TYPE = "twm_type";
    private static final String REBOOT_TWM = "twm";
    private static final String ACTION_TRIGGER_HIBERNATE = "com.qualcomm.qti.intent.action.ACTION_TRIGGER_HIBERNATE";
    private static final String ACTION_TRIGGER_DEEPSLEEP = "com.qualcomm.qti.intent.action.ACTION_TRIGGER_DEEPSLEEP";
    private StatusBarCallbackManager mStatusBarCallbackManager = StatusBarCallbackManager.getInstance();
    private PowerManager mPowerManager;
    private Context mContext;
    private Dialog mDialog;
    private Handler mHandler = new Handler(Looper.getMainLooper());
    private final int TWM_HIBERNATE = 0;
    private final int TWM_SHUTDOWN = 1;

    public GlobalActionController(Context context) {
        super(context);
        mContext = context;
    }

    @Override
    protected void start() {
        LogUtils.i(TAG, "GlobalActionController start...");
        mStatusBarCallbackManager.registerCallback(this);
        mPowerManager  = (PowerManager) mContext.getSystemService(Context.POWER_SERVICE);
    }

    @Override
    protected void onBootCompleted() {
        LogUtils.i(TAG, "GlobalActionController onBootCompleted...");
    }

    @Override
    protected void stop() {
        LogUtils.i(TAG, "GlobalActionController stop...");
        mDialog = null;
        mPowerManager = null;
        mStatusBarCallbackManager = null;
    }

    @Override
    public void handleShowGlobalActionsMenu() {
        mHandler.post(new Runnable() {
            @Override
            public void run() {
                createGlobalActionPanel();
            }
        });
    }

    private void initGlobalActionDialog(Dialog dialog) {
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
        dialog.setContentView(R.layout.global_actions);
    }

    private void createGlobalActionPanel() {
        Dialog dialog = new Dialog(mContext, R.style.Theme_WatchSystemUI_Dialog_GlobalActions);
        initGlobalActionDialog(dialog);

        // Poweroff Module
        LinearLayout powerContainer = dialog.findViewById(R.id.poweroffLinear);
        bindViewAndAction(powerContainer, new PowerOffAction());

        // Restart module
        LinearLayout restartContainter = dialog.findViewById(R.id.restartLinear);
        bindViewAndAction(restartContainter,  new RestartAction());

        // TWM module
        LinearLayout twmContainer = dialog.findViewById(R.id.twmLinear);
        // set visibility with resouce config
        twmContainer.setVisibility(mContext.getResources().getBoolean(R.bool.support_twm) ? View.VISIBLE : View.INVISIBLE);
        bindViewAndAction(twmContainer, new TwmAction());

        // DeepSleep module
        LinearLayout deepsleepContainer = dialog.findViewById(R.id.deepsleepLinear);
        // set visibility with resouce config
        deepsleepContainer.setVisibility(mContext.getResources().getBoolean(R.bool.support_deepsleep) ? View.VISIBLE : View.INVISIBLE);
        bindViewAndAction(deepsleepContainer, new DeepSleepAction());

        // show dialog
        mDialog = dialog;
        mDialog.show();
    }

    private void bindViewAndAction(View containerView, GlobalAction action) {
        containerView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // dismiss dialog first.
                mDialog.dismiss();
                mDialog = null;
                // call the action
                action.onSelect();
            }
        });
    }

    private abstract class GlobalAction {
        abstract void onSelect();
    }

    private class PowerOffAction extends GlobalAction {
        @Override
        public void onSelect() {
            if (ActivityManager.isUserAMonkey()) {
                return;
            }
            String reason = PowerManager.SHUTDOWN_USER_REQUESTED;
            long identity = Binder.clearCallingIdentity();
            try {
                mHandler.post(() -> {
                    mPowerManager.shutdown(false, reason, true);
                });
            } catch (Exception e) {
                LogUtils.e(TAG, "failed to Power-off" + e);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }
    }

    private class RestartAction extends GlobalAction {
        @Override
        public void onSelect() {
            if (ActivityManager.isUserAMonkey()) {
                return;
            }
            String reason = PowerManager.SHUTDOWN_USER_REQUESTED;
            long identity = Binder.clearCallingIdentity();
            try {
                mHandler.post(() -> {
                    mPowerManager.reboot(reason);
                });
            } catch (Exception e) {
                LogUtils.e(TAG, "failed to Restart:" + e);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }
    }

    private class TwmAction extends GlobalAction {
        @Override
        public void onSelect() {
            int twmType = Settings.Global.getInt(mContext.getContentResolver(), TWM_TYPE,
                    mContext.getResources().getInteger(R.integer.config_twm));
            long identity = Binder.clearCallingIdentity();
            try {
                if (TWM_HIBERNATE == twmType) {
                    Intent intent = new Intent(ACTION_TRIGGER_HIBERNATE);
                    intent.addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY);
                    intent.setPackage("android");
                    LogUtils.i(TAG, "Send hibernate broadcast:" + intent);
                    mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
                } else if (TWM_SHUTDOWN == twmType) {
                    mHandler.post(() -> {
                        mPowerManager.shutdown(false, REBOOT_TWM, true);
                    });
                }
            } catch (Exception e) {
                LogUtils.e(TAG, "failed to enter TWM:" + e);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }
    }

    private class DeepSleepAction extends GlobalAction {
        @Override
        public void onSelect() {
            long identity = Binder.clearCallingIdentity();
            try {
                Intent intent = new Intent(ACTION_TRIGGER_DEEPSLEEP);
                intent.addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY);
                intent.setPackage("android");
                mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
            } catch (Exception e) {
                LogUtils.e(TAG, "failed to enter DeepSleep:" + e);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }
    }
}
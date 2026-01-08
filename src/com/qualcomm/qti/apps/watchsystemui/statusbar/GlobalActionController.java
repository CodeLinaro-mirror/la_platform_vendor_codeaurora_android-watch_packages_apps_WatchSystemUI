/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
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
import com.qualcomm.qti.apps.watchsystemui.statusbar.SuspendModeHelper;
import com.qualcomm.qti.offload.watchmode.WatchMode;
import java.util.ArrayList;
import android.content.pm.PackageManager;
import android.widget.Toast;

public class GlobalActionController extends WatchSystemUIModule implements StatusBarWrapper.Callback {
    private static final String TAG = GlobalActionController.class.getSimpleName();
    private static final String FEATURE_HIBERNATE = "qti.software.hibernate";
    private static final String FEATURE_DEEPSLEEP = "qti.software.deepsleep";
    private static final String FEATURE_TWM = "qti.software.twm";
    private SuspendModeHelper mSuspendModeHelper;
    private StatusBarCallbackManager mStatusBarCallbackManager = StatusBarCallbackManager.getInstance();
    private PowerManager mPowerManager;
    private PackageManager mPackageManager;
    private Context mContext;
    private Dialog mDialog;
    private Handler mHandler = new Handler(Looper.getMainLooper());

    public GlobalActionController(Context context) {
        super(context);
        mContext = context;
    }

    @Override
    protected void start() {
        LogUtils.i(TAG, "GlobalActionController start...");
        mStatusBarCallbackManager.registerCallback(this);
        mPowerManager  = (PowerManager) mContext.getSystemService(Context.POWER_SERVICE);
        mPackageManager = mContext.getPackageManager();
        mSuspendModeHelper = new SuspendModeHelper(mContext, mHandler);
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
        mPackageManager = null;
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
        // set visibility with system feature
        boolean isVisible = mPackageManager.hasSystemFeature(FEATURE_TWM)
                            || mPackageManager.hasSystemFeature(FEATURE_HIBERNATE);
        twmContainer.setVisibility(isVisible ? View.VISIBLE : View.INVISIBLE);
        bindViewAndAction(twmContainer, new TwmAction());

        // DeepSleep module
        LinearLayout deepsleepContainer = dialog.findViewById(R.id.deepsleepLinear);
        // set visibility with system feature
        deepsleepContainer.setVisibility(mPackageManager.hasSystemFeature(FEATURE_DEEPSLEEP) ? View.VISIBLE : View.INVISIBLE);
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
        private static final String DEFAULT_SHUTDOWN_BEHAVIOUR = "default_shutdown_behaviour";
        private static final String REBOOT_TWM = "twm";
        private static final int UNSET = -1;
        private static final int TWM_SHUTDOWN = 1;
        private static final int TWM_HIBERNATE = 2;
        @Override
        public void onSelect() {
            int twmType = Settings.Global.getInt(mContext.getContentResolver(),
                            DEFAULT_SHUTDOWN_BEHAVIOUR, UNSET);
            long identity = Binder.clearCallingIdentity();
            try {
                switch (twmType) {
                    case TWM_SHUTDOWN:
                        mHandler.post(() -> {
                            mPowerManager.shutdown(false, REBOOT_TWM, true);
                        });
                        break;
                    case TWM_HIBERNATE:
                        mSuspendModeHelper.requestEnterSuspendMode(WatchMode.MODE_HIBERNATE);
                        break;
                    default:
                        LogUtils.e(TAG, "unknown twm behavior type");
                        Toast.makeText(mContext, "Set twm behavior type first",
                                Toast.LENGTH_SHORT).show();
                        break;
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
                mSuspendModeHelper.requestEnterSuspendMode(WatchMode.MODE_DEEPSLEEP);
            } catch (Exception e) {
                LogUtils.e(TAG, "failed to enter DeepSleep:" + e);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }
    }
}

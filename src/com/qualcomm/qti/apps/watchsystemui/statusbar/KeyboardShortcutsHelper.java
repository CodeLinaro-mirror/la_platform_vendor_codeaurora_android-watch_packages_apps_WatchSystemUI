/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.statusbar;

import static android.content.Context.LAYOUT_INFLATER_SERVICE;
import static android.view.WindowManager.LayoutParams.TYPE_SYSTEM_DIALOG;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.view.WindowManager;
import android.view.KeyboardShortcutGroup;
import android.view.KeyboardShortcutInfo;
import android.view.LayoutInflater;
import android.view.View;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.R;

public class KeyboardShortcutsHelper {
    private static final String TAG = KeyboardShortcutsHelper.class.getSimpleName();

    private static KeyboardShortcutsHelper mInstance;
    private List<KeyboardShortcutGroup> mAppShortcutsGroup = null;
    private List<KeyboardShortcutGroup> mImeShortcutsGroup = null;
    private Dialog mShortcutsDialog;
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private Handler mThreadHandler;
    private Context mContext = null;

    private KeyboardShortcutsHelper() {
        if (mThreadHandler == null) {
            HandlerThread mHandlerThread = new HandlerThread("KeyboardShortcutHelper");
            mHandlerThread.start();
            mThreadHandler = new Handler(mHandlerThread.getLooper());
        }
    }

    public static KeyboardShortcutsHelper getInstance() {
        if (mInstance == null) {
            mInstance = new KeyboardShortcutsHelper();
        }
        return mInstance;
    }

    public void show(Context context) {
        if (context.equals(mContext)) {
            dismiss();
        }
        mContext = context;
        WindowManager windowManager = context.getSystemService(WindowManager.class);
        windowManager.requestAppKeyboardShortcuts(
                result -> {
                    mThreadHandler.post(() -> {
                        mAppShortcutsGroup = result == null ? Collections.emptyList() : result;
                        handleKeyboardShortcuts(context, mAppShortcutsGroup);
                    });
                }, -1);
        windowManager.requestImeKeyboardShortcuts(
                result -> {
                    mThreadHandler.post(() -> {
                        mImeShortcutsGroup = result == null ? Collections.emptyList() : result;
                        handleKeyboardShortcuts(context, mImeShortcutsGroup);
                    });
                }, -1);
    }

    private void handleKeyboardShortcuts(Context context, List<KeyboardShortcutGroup> result) {
        LogUtils.d(TAG, "handleKeyboardShortcuts:" + result.size());
        preProcessShortcuts(result);
        mMainHandler.post((Runnable) () -> showShortcutsDialog(context));
    }

    private void preProcessShortcuts(List<KeyboardShortcutGroup> shortcutGroups) {
        for (KeyboardShortcutGroup group : shortcutGroups) {
            for (KeyboardShortcutInfo info : group.getItems()) {
                info.clearIcon();
            }
        }
    }

    private void showShortcutsDialog(Context context) {
        if (mAppShortcutsGroup == null || mImeShortcutsGroup == null) {
            return;
        }
        LogUtils.d(TAG, "showShortcutsDialog");
        //flatten data
        List<KeyboardShortcutGroup> shortcutGroups = new ArrayList<>(mAppShortcutsGroup);
        shortcutGroups.addAll(mImeShortcutsGroup);
        List<KeyboardShortcutInfo> shortcuts = new ArrayList<>();
        for (KeyboardShortcutGroup group : shortcutGroups) {
            if (group.getItems() != null) {
                shortcuts.addAll(group.getItems());
            }
        }
        mAppShortcutsGroup = null;
        mImeShortcutsGroup = null;

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        LayoutInflater inflater = (LayoutInflater) context.getSystemService(
                LAYOUT_INFLATER_SERVICE);
        final View shortcutsView = inflater.inflate(R.layout.layout_keyboard_shortcuts, null);
        RecyclerView recyclerView = shortcutsView.findViewById(R.id.rv_shortcuts);
        recyclerView.setLayoutManager(new LinearLayoutManager(context));
        ShortcutAdapter shortcutAdapter = new ShortcutAdapter(context, shortcuts);
        recyclerView.setAdapter(shortcutAdapter);
        builder.setView(shortcutsView);
        builder.setPositiveButton(R.string.done, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int id) {
                dismiss();
            }
        });
        mShortcutsDialog = builder.create();
        mShortcutsDialog.setCanceledOnTouchOutside(true);
        mShortcutsDialog.getWindow().setType(TYPE_SYSTEM_DIALOG);
        mShortcutsDialog.show();
    }

    public void dismiss() {
        LogUtils.d(TAG, "dismiss");
        mAppShortcutsGroup = null;
        mImeShortcutsGroup = null;
        if (mShortcutsDialog != null) {
            mShortcutsDialog.dismiss();
            mShortcutsDialog = null;
        }
    }

}
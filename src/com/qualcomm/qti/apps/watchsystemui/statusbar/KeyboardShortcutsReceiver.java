/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.statusbar;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;

public class KeyboardShortcutsReceiver extends BroadcastReceiver {

    private static final String TAG = KeyboardShortcutsReceiver.class.getSimpleName();

    @Override
    public void onReceive(Context context, Intent intent) {
        LogUtils.d(TAG, "KeyboardShortcutsReceiver:" + intent.getAction());
        if (Intent.ACTION_SHOW_KEYBOARD_SHORTCUTS.equals(intent.getAction())) {
            KeyboardShortcutsHelper.getInstance().show(context);
        } else if (Intent.ACTION_DISMISS_KEYBOARD_SHORTCUTS.equals(intent.getAction())) {
            KeyboardShortcutsHelper.getInstance().dismiss();
        }
    }
}
/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.utils;

import android.util.Log;
import android.util.Slog;


public final class LogUtils {

    private static final String MAIN_TAG = "WatchSystemUI";
    private static final String MSG_PATTERN = "[%s][%s]%s";

    public static void i(String tag, String msg) {
       i(tag, msg, null); 
    }

    public static void i(String tag, String msg, Throwable throwable) {
        if (Log.isLoggable(tag, Log.INFO)) {
            Slog.i(tag, String.format(MSG_PATTERN, MAIN_TAG, tag, msg), throwable);
        }
    }

    public static void d(String tag, String msg) {
       d(tag, msg, null); 
    }

    public static void d(String tag, String msg, Throwable throwable) {
        if (Log.isLoggable(tag, Log.DEBUG)) {
            Slog.d(tag, String.format(MSG_PATTERN, MAIN_TAG, tag, msg), throwable);
        }
    }
    public static void e(String tag, String msg) {
       e(tag, msg, null); 
    }

    public static void e(String tag, String msg, Throwable throwable) {
        if (Log.isLoggable(tag, Log.ERROR)) {
            Slog.e(tag, String.format(MSG_PATTERN, MAIN_TAG, tag, msg), throwable);
        }
    }
    public static void v(String tag, String msg) {
       v(tag, msg, null); 
    }

    public static void v(String tag, String msg, Throwable throwable) {
        if (Log.isLoggable(tag, Log.VERBOSE)) {
            Slog.v(tag, String.format(MSG_PATTERN, MAIN_TAG, tag, msg), throwable);
        }
    }
}

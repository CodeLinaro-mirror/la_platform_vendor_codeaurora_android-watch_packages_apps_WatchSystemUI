/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui;

import android.content.Context;

public abstract class WatchSystemUIModule {

    protected Context mContext;

    public WatchSystemUIModule(Context context) {
        this.mContext = context;
    }

    abstract protected void start();

    abstract protected void onBootCompleted();

    abstract protected void stop();
}

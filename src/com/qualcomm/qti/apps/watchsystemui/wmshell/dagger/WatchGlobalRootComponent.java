/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */

package com.qualcomm.qti.apps.watchsystemui.wmshell;

import dagger.Component;
import javax.inject.Singleton;
import android.content.Context;
import dagger.BindsInstance;

@Singleton
@Component(modules = {WatchWMModule.class})
public interface WatchGlobalRootComponent {
    @Component.Builder
    interface Builder {

        @BindsInstance
        Builder applicationContext(Context context);

        WatchGlobalRootComponent build();
    }

    WatchWMComponent.Builder getWMComponentBuilder();
}

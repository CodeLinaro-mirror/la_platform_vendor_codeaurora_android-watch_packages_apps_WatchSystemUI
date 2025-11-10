/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */

package com.qualcomm.qti.apps.watchsystemui.wmshell;

import com.android.wm.shell.dagger.WMComponent;
import com.android.wm.shell.dagger.WMSingleton;
import com.android.wm.shell.startingsurface.StartingSurface;
import com.android.wm.shell.shared.ShellTransitions;
import com.android.wm.shell.taskview.TaskViewFactory;
import com.android.wm.shell.recents.RecentTasks;
import com.android.wm.shell.displayareahelper.DisplayAreaHelper;
import com.android.wm.shell.sysui.ShellInterface;
import com.android.wm.shell.onehanded.OneHanded;
import com.android.wm.shell.pip.Pip;
import com.android.wm.shell.desktopmode.DesktopMode;
import com.android.wm.shell.back.BackAnimation;
import com.android.wm.shell.keyguard.KeyguardTransitions;
import com.android.wm.shell.splitscreen.SplitScreen;
import com.android.wm.shell.bubbles.Bubbles;
import com.android.wm.shell.appzoomout.AppZoomOut;

import java.util.Optional;
import dagger.Subcomponent;

@WMSingleton
@Subcomponent(modules = {WatchWMShellModule.class})
public interface WatchWMComponent extends WMComponent {
    @Subcomponent.Builder
    interface Builder extends WMComponent.Builder {

        WatchWMComponent build();
    }

    @WMSingleton
    ShellInterface getShell();

    @WMSingleton
    Optional<StartingSurface> getStartingSurface();

    @WMSingleton
    Optional<TaskViewFactory> getTaskViewFactory();

    @WMSingleton
    Optional<DisplayAreaHelper> getDisplayAreaHelper();

    @WMSingleton
    Optional<RecentTasks> getRecentTasks();

    @WMSingleton
    Optional<Pip> getPip();

    @WMSingleton
    Optional<OneHanded> getOneHanded();

    @WMSingleton
    ShellTransitions getShellTransitions();

    @WMSingleton
    KeyguardTransitions getKeyguardTransitions();

    @WMSingleton
    Optional<BackAnimation> getBackAnimation();

    @WMSingleton
    Optional<DesktopMode> getDesktopMode();

    @WMSingleton
    Optional<SplitScreen> getSplitScreen();

    @WMSingleton
    Optional<Bubbles> getBubbles();

    @WMSingleton
    Optional<AppZoomOut> getAppZoomOut();
}

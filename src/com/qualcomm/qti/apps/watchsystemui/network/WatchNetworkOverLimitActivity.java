/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.network;

import android.content.Context;
import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.IBinder;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.DialogInterface;
import android.view.WindowManager;

import android.os.ServiceManager;
import android.net.NetworkPolicy;
import android.net.NetworkTemplate;
import android.net.NetworkPolicyManager;
import android.net.INetworkPolicyManager;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.R;

public class WatchNetworkOverLimitActivity extends Activity {

    private static final String TAG = WatchNetworkOverLimitActivity.class.getSimpleName();

    @Override
    public void onCreate(Bundle savedInstance) {
        super.onCreate(savedInstance);

        final NetworkTemplate mNetTemplate = getIntent().getParcelableExtra(NetworkPolicyManager.EXTRA_NETWORK_TEMPLATE);
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle(getDialogTitleForNetworkTemplate(mNetTemplate))
            .setMessage(getString(R.string.network_over_limitation))
            .setPositiveButton(android.R.string.ok, null)
            .setNegativeButton(R.string.resume_network_limit, (d, which)-> {
                resumeNetworkLimitation(mNetTemplate);
            })
            .create();
        dialog.getWindow().setType(WindowManager.LayoutParams.TYPE_SYSTEM_ALERT);
        dialog.setOnDismissListener((d)-> {
            WatchNetworkOverLimitActivity.this.finish();
        });

        dialog.show();
    }

    private int getDialogTitleForNetworkTemplate(NetworkTemplate template) {
        switch (template.getMatchRule()) {
            case NetworkTemplate.MATCH_MOBILE:
                return R.string.network_over_limitation_mobile_title;
            case NetworkTemplate.MATCH_WIFI:
                return R.string.network_over_limitation_wifi_title;
            default:
                return R.string.network_over_limitation_others_title;
        }
    }

    private void resumeNetworkLimitation(NetworkTemplate template) {
        INetworkPolicyManager mNetworkPolicyManager = INetworkPolicyManager.Stub.asInterface(
                ServiceManager.getService(Context.NETWORK_POLICY_SERVICE));
        try {
            mNetworkPolicyManager.snoozeLimit(template);
        } catch (Exception ex) {
            LogUtils.d(TAG, "failed to snooze limit from NETWORK_POLICY_SERVICE", ex);
        }
    }
}


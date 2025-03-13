/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.usb;

import android.content.Context;
import android.app.Activity;
import android.os.Bundle;
import android.os.IBinder;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;

import android.os.ServiceManager;
import android.debug.IAdbManager;

import android.widget.CheckBox;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Button;

import android.hardware.usb.UsbManager;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.R;

public class UsbDebuggingActivity extends Activity implements View.OnClickListener {
    private static final String TAG = UsbDebuggingActivity.class.getSimpleName();

    private CheckBox mCheckBox;
    private String mKey;
    private static final String GET_KEY_FINGERPRINTS = "fingerprints";
    private static final String GET_KEY_KEY = "key";
    private UsbStateReceiver mUsbStateReceiver;
    private boolean mIsRequestHandled;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.watch_usb_activity);
        LogUtils.i(TAG, "onCreate");

        String fringerprints = getIntent().getStringExtra(GET_KEY_FINGERPRINTS);
        mKey = getIntent().getStringExtra(GET_KEY_KEY);
        if (fringerprints == null || mKey == null) {
            LogUtils.e(TAG, "key error, finish");
            finish();
            return;
        }
        initView(fringerprints);

        mUsbStateReceiver = new UsbStateReceiver();
        registerReceiver(mUsbStateReceiver, new IntentFilter(UsbManager.ACTION_USB_STATE));
    }

    private void initView(String fringerprints) {
        TextView textViewFP = (TextView) findViewById(R.id.textView_fp);
        mCheckBox = (CheckBox) findViewById(R.id.checkBox);
        Button buttonAllow = (Button) findViewById(R.id.button_allow);
        Button buttonCancel = (Button) findViewById(R.id.button_cancel);

        textViewFP.setText(fringerprints);
        buttonAllow.setOnClickListener(this);
        buttonCancel.setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.button_allow :
                boolean isAlways = mCheckBox.isChecked();
                allowDebugging(isAlways, mKey);
                finish();
                break;
            case R.id.button_cancel :
                denyDebugging();
                finish();
                break;
            default :
                break;
        }
    }

    private class UsbStateReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            LogUtils.i(TAG, "Receive action : " + action);
            if (UsbManager.ACTION_USB_STATE.equals(action)) {
                boolean isUsbConnected = intent.getBooleanExtra(UsbManager.USB_CONNECTED, false);
                if (!isUsbConnected) {
                    LogUtils.i(TAG, "USB disconnected");
                    denyDebugging();
                    UsbDebuggingActivity.this.finish();
                }
            }
        }
    }

    protected void onDestroy() {
        LogUtils.i(TAG, "onDestroy");
        if (mUsbStateReceiver != null) {
            unregisterReceiver(mUsbStateReceiver);
        }

        //If the request is not processed, it will be denied by default.
        if (isFinishing() && !mIsRequestHandled) {
            denyDebugging();
        }
        super.onDestroy();
    }

    private void allowDebugging(boolean alwaysAllow, String key) {
        LogUtils.i(TAG, "allowDebugging " + alwaysAllow);
        try {
            IBinder b = ServiceManager.getService(ADB_SERVICE);
            IAdbManager service = IAdbManager.Stub.asInterface(b);
            service.allowDebugging(alwaysAllow, mKey);
            mIsRequestHandled = true;
        } catch (Exception e) {
            LogUtils.e(TAG, "Usb service error", e);
        }
    }

    private void denyDebugging() {
        LogUtils.i(TAG, "denyDebugging");
        try {
            IBinder b = ServiceManager.getService(ADB_SERVICE);
            IAdbManager service = IAdbManager.Stub.asInterface(b);
            service.denyDebugging();
            mIsRequestHandled = true;
        } catch (Exception e) {
            LogUtils.e(TAG, "Usb service error", e);
        }
    }
}
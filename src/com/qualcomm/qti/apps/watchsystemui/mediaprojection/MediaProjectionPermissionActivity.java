/*
 * Copyright (C) 2014 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 *
 * ​​​​​Changes from Qualcomm Technologies, Inc. are provided under the following license:
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */

package com.qualcomm.qti.apps.watchsystemui.mediaprojection;

import android.content.Context;
import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.view.Window;
import android.view.WindowManager;
import android.view.Display;
import android.app.AlertDialog;
import android.content.DialogInterface;
import static android.view.WindowManager.LayoutParams.SYSTEM_FLAG_HIDE_NON_SYSTEM_OVERLAY_WINDOWS;
import static android.media.projection.ReviewGrantedConsentResult.RECORD_CONTENT_DISPLAY;

import android.app.ActivityOptions.LaunchCookie;
import android.media.projection.IMediaProjection;
import android.media.projection.IMediaProjectionManager;
import android.media.projection.MediaProjectionManager;
import static android.media.projection.IMediaProjectionManager.EXTRA_PACKAGE_REUSING_GRANTED_CONSENT;
import static android.media.projection.ReviewGrantedConsentResult.RECORD_CANCEL;
import static android.media.projection.IMediaProjectionManager.EXTRA_USER_REVIEW_GRANTED_CONSENT;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.R;

public class MediaProjectionPermissionActivity extends Activity
        implements DialogInterface.OnClickListener, DialogInterface.OnCancelListener {
    private static final String TAG = MediaProjectionPermissionActivity.class.getSimpleName();

    private boolean mUserReviewGrantedConsent;
    private String mCallPackageName;
    private String mCallAppName;
    private int mCallUid;

    private IMediaProjectionManager mIMediaProjectionManager;
    private AlertDialog mDialog;
    private Intent mIntent;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!checkUserAppInfo()) {
            finish();
            return;
        }

        mIMediaProjectionManager = IMediaProjectionManager.Stub.asInterface(
                ServiceManager.getService(MEDIA_PROJECTION_SERVICE));
        try {
            if (savedInstanceState == null) {
                mIMediaProjectionManager.notifyPermissionRequestInitiated(
                        mCallUid, 0); //SessionCreationSource.APP = 0
            }
            if (mIMediaProjectionManager.hasProjectionPermission(mCallUid, mCallPackageName)) {
                LogUtils.i(TAG, mCallPackageName + " already has permission");

                IMediaProjection projection = getMediaProjection(mCallUid, mCallPackageName);
                LaunchCookie UserLaunchCookie = mIntent.getParcelableExtra(
                        MediaProjectionManager.EXTRA_LAUNCH_COOKIE, LaunchCookie.class);
                if (UserLaunchCookie != null) {
                    projection.setLaunchCookie(UserLaunchCookie);
                }
                Intent intent = new Intent();
                intent.putExtra(MediaProjectionManager.EXTRA_MEDIA_PROJECTION, projection.asBinder());

                setResult(RESULT_OK, intent);
                finish();
                return;
            } else {
                setupDialog();
            }
            if (savedInstanceState == null) {
                mIMediaProjectionManager.notifyPermissionRequestDisplayed(mCallUid);
            }
        } catch (RemoteException e) {
            LogUtils.e(TAG, "check permission error", e);
            finish();
            return;
        }
    }

    private boolean checkUserAppInfo() {
        mIntent = getIntent();
        mUserReviewGrantedConsent = mIntent.getBooleanExtra(
                EXTRA_USER_REVIEW_GRANTED_CONSENT, false);

        mCallPackageName = getLaunchedFromPackage();
        // if user launcher Mediaprojection by startActivity, callingpackage will be null
        if (getCallingPackage() == null) {
            LogUtils.i(TAG, "getCallingPackage is null");
            // reuse permission
            if (mIntent.hasExtra(EXTRA_PACKAGE_REUSING_GRANTED_CONSENT)) {
                mCallPackageName = mIntent.getStringExtra(
                        EXTRA_PACKAGE_REUSING_GRANTED_CONSENT);
            } else {
                // user was not launched for result
                setResult(RESULT_CANCELED);
                return false;
            }
        }

        PackageManager packageManager = getPackageManager();
        ApplicationInfo appInfo;
        try {
            appInfo = packageManager.getApplicationInfo(mCallPackageName, 0);
            mCallUid = appInfo.uid;
            mCallAppName = packageManager.getApplicationLabel(appInfo).toString();
            LogUtils.i(TAG, "Call Apk: " + mCallAppName + ", " + mCallPackageName +
                ", mUserReviewGrantedConsent = " + mUserReviewGrantedConsent);
        } catch (PackageManager.NameNotFoundException e) {
            LogUtils.e(TAG, "can not get call app info", e);
            return false;
        }

        return true;
    }

    private void setupDialog() {
        mDialog = new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle(getString(R.string.mediaprojection_dialog_title))
                .setMessage(getString(R.string.mediaprojection_dialog_text, mCallAppName))
                .setPositiveButton(R.string.mediaprojection_btn_start, this)
                .setNegativeButton(R.string.mediaprojection_btn_stop, this)
                .setOnCancelListener(this)
                .create();
        final Window w = mDialog.getWindow();
        w.setType(WindowManager.LayoutParams.TYPE_SYSTEM_ALERT);
        w.addSystemFlags(SYSTEM_FLAG_HIDE_NON_SYSTEM_OVERLAY_WINDOWS);
        mDialog.show();
    }

    private IMediaProjection getMediaProjection(int uid, String packageName) throws RemoteException {
        IMediaProjection projection = null;
        if (mUserReviewGrantedConsent) {
            projection = mIMediaProjectionManager.getProjection(uid, packageName);
            LaunchCookie launchCookie = mIntent.getParcelableExtra(
                MediaProjectionManager.EXTRA_LAUNCH_COOKIE, LaunchCookie.class);
            if (launchCookie != null) {
                projection.setLaunchCookie(launchCookie);
            }
            // if user re-use projection, need to send to the MediaProjectionManagerService
            mIMediaProjectionManager.setUserReviewGrantedConsentResult(RECORD_CONTENT_DISPLAY, projection);
        } else {
            projection = mIMediaProjectionManager.createProjection(
                uid, packageName, MediaProjectionManager.TYPE_SCREEN_CAPTURE, false, Display.DEFAULT_DISPLAY);
        }

        return projection;
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        try {
            if (which == AlertDialog.BUTTON_POSITIVE) {
                IMediaProjection mediaProjection = getMediaProjection(mCallUid, mCallPackageName);
                if (mediaProjection != null) {
                    Intent intent = new Intent();
                    intent.putExtra(MediaProjectionManager.EXTRA_MEDIA_PROJECTION, mediaProjection.asBinder());
                    setResult(RESULT_OK, intent);
                } else {
                    setResult(RESULT_CANCELED);
                }
            }
        } catch (RemoteException e) {
            LogUtils.e(TAG, "Error granting projection permission", e);
            setResult(RESULT_CANCELED);
        } finally {
            if (mDialog != null) {
                mDialog.dismiss();
            }
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mDialog != null) {
            mDialog.dismiss();
        }
    }

    @Override
    public void onCancel(DialogInterface dialog) {
        finish();
    }
}
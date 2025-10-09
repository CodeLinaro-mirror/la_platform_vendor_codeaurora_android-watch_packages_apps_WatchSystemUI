/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */

package com.qualcomm.qti.apps.watchsystemui.statusbar;

import android.app.IActivityTaskManager;

import android.provider.MediaStore;
import android.content.Intent;
import android.content.Context;
import android.os.RemoteException;
import android.os.ServiceManager;

import com.qualcomm.qti.apps.watchsystemui.R;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;

public class CameraLaunchHelper {

    private static final String TAG = CameraLaunchHelper.class.getSimpleName();

    private static final String INTENT_ACTION_SECURE_CAMERA = MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE;
    private static final String INTENT_ACTION_CAMERA        = MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA;
    private static final String EXTRA_PARAM_LAUNCH_SOURCE   = "com.android.systemui.camera_launch_source";


    private CameraLaunchHelper() {
        // empty & private Constructor.
    }

    private static class CameraLaunchHelperInstanceHolder {
        private static final CameraLaunchHelper sInstance = new CameraLaunchHelper();
    }

    public static CameraLaunchHelper getInstance() {
        return CameraLaunchHelperInstanceHolder.sInstance;
    }

    public void launchCamera(int source) {
        IActivityTaskManager activityTaskManager = IActivityTaskManager.Stub.asInterface(ServiceManager.getService(Context.ACTIVITY_TASK_SERVICE));
        boolean isSecureCameraNeeded = false; // using non-secure camera intent by default, as we not support lock screen features.
        Intent cameraIntent = new Intent(isSecureCameraNeeded ? INTENT_ACTION_SECURE_CAMERA : INTENT_ACTION_CAMERA);
        cameraIntent.putExtra(EXTRA_PARAM_LAUNCH_SOURCE, source);
        try {
            activityTaskManager.startActivity(
                    null, // IApplicationThread caller
                    "com.qualcomm.qti.apps.watchsystemui", // String callingPackage
                    null, // String callingFeatureId
                    cameraIntent, // Intent intent
                    null, // String resolvedType
                    null, // resultTo
                    null, // resultWho
                    0, // requestCode
                    Intent.FLAG_ACTIVITY_NEW_TASK, // flags
                    null, // profilerInfo
                    null // options
                    );
        } catch (RemoteException ex) {
            LogUtils.d(TAG, "unable to start camera with intent", ex);
        }
    }
}

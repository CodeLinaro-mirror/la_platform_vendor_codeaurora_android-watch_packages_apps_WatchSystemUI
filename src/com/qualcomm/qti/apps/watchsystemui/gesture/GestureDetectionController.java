/*
 * Copyright (c) 2024 Qualcomm Innovation Center, Inc. All rights reserved.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.gesture;

import android.hardware.input.InputManagerGlobal;
import android.os.Looper;
import android.util.MathUtils;
import android.view.BatchedInputEventReceiver;
import android.view.Choreographer;
import android.view.InputEvent;
import android.view.InputMonitor;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.WatchSystemUIModule;
import com.qualcomm.qti.apps.watchsystemui.gesture.ExclusionChecker;

public class GestureDetectionController {
    private static final String TAG = GestureDetectionController.class.getSimpleName();
    private ExclusionChecker mSystemGestureExclusionChecker = new ExclusionChecker();
    private BatchedInputEventReceiver mInputReceiver;
    private InputMonitor mInputMonitor;
    private VelocityTracker mVelocityTracker;
    private Callback mCallback;

    private float mStartX;
    private float mStartY;
    private float mEndX;
    private float mEndY;
    private float mDiffX;
    private float mDiffY;
    private float mBackGestureSlop = 25f;
    private boolean isNotInExclusionArea;
    private boolean isGestureDetected;

    public void init() {
        LogUtils.i(TAG, "GestureDetectionController...init()");
        mSystemGestureExclusionChecker.init();
    }

    public void startMonitorGesture() {
        String name = "edge-swip-disp";
        mInputMonitor = InputManagerGlobal.getInstance().monitorGestureInput(name, 0);
        LogUtils.i(TAG, "Input monitor (" + name + ") created.");
        mInputReceiver = new BatchedInputEventReceiver(mInputMonitor.getInputChannel(),
                    Looper.getMainLooper(), Choreographer.getInstance()) {
                        @Override
                        public void onInputEvent(InputEvent event) {
                            if (!(event instanceof MotionEvent)) return;
                            handleInputEventInternal((MotionEvent)event);
                            finishInputEvent(event, true);
                        }
                    };
    }

    public void registerGestureEventListener(Callback callback) {
        mCallback = callback;
    }

    public interface Callback {
        void onBackEvent(float x, float y, float velocityX, float velocityY);
    }

    private void handleInputEventInternal(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mStartX = event.getRawX();
                mStartY = event.getRawY();
                mVelocityTracker = VelocityTracker.obtain();
                mVelocityTracker.addMovement(event);
                isNotInExclusionArea = !mSystemGestureExclusionChecker.isInExclusionArea((int)mStartX, (int)mStartY);
                break;
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_UP:
                if (isNotInExclusionArea && isGestureDetected) {
                    mCallback.onBackEvent(event.getRawX(), event.getRawY(), mVelocityTracker.getXVelocity(), mVelocityTracker.getYVelocity());
                    isGestureDetected = false;
                    mStartX = 0;
                    mStartY = 0;
                }
                break;
            case MotionEvent.ACTION_MOVE:
                mEndX = event.getRawX();
                mEndY = event.getRawY();
                mDiffX = Math.abs(mEndX - mStartX);
                mDiffY = Math.abs(mEndY - mStartY);

                if (mDiffX > mDiffY && mDiffX > mBackGestureSlop) {
                    isGestureDetected = true;
                }
                break;
        }
    }

}

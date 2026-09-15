/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.gesture;

import android.content.Context;
import android.content.res.Resources;
import android.hardware.input.InputManagerGlobal;
import android.os.Looper;
import android.util.DisplayMetrics;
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
    private Context mContext;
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
    private float mEdgeSize;
    private float mBackGestureSlop;
    private float mScreenWidth;
    private boolean isNotInExclusionArea;
    private boolean isGestureDetected;

    public GestureDetectionController(Context context) {
        mContext = context;
    }

    public void init() {
        LogUtils.i(TAG, "GestureDetectionController...init()");
        mSystemGestureExclusionChecker.init();
        DisplayMetrics displayMetrics = mContext.getResources().getDisplayMetrics();
        mScreenWidth = (float) displayMetrics.widthPixels;
        mEdgeSize = (float) (mScreenWidth * 0.082);
        mBackGestureSlop = (float) (mScreenWidth * 0.08);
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
                if (isNotInExclusionArea && isGestureDetected && isInEdgeRegion(mStartX)) {
                    mCallback.onBackEvent(event.getRawX(), event.getRawY(), mVelocityTracker.getXVelocity(), mVelocityTracker.getYVelocity());
                }
                isGestureDetected = false;
                mStartX = 0;
                mStartY = 0;
                break;
            case MotionEvent.ACTION_MOVE:
                mEndX = event.getRawX();
                mEndY = event.getRawY();
                mDiffX = Math.abs(mEndX - mStartX);
                mDiffY = Math.abs(mEndY - mStartY);

                if (!isGestureDetected && mDiffX > mDiffY && mDiffX > mBackGestureSlop) {
                    isGestureDetected = true;
                    if (isNotInExclusionArea && isInEdgeRegion(mStartX)) {
                        // Cancel any pending click in the foreground window before back key fires.
                        mInputMonitor.pilferPointers();
                    }
                }
                break;
        }
    }

    private boolean isInEdgeRegion(float x) {
        if (x < mEdgeSize || x > mScreenWidth - mEdgeSize)
            return true;
        return false;
    }

}

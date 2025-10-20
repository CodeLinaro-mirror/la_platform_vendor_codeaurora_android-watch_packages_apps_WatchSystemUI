/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.wallpaper;

import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RecordingCanvas;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.hardware.display.DisplayManager.DisplayListener;
import android.os.HandlerThread;
import android.os.Handler;
import android.service.wallpaper.WallpaperService;
import android.service.wallpaper.WallpaperService.Engine;
import android.view.Surface;
import android.view.SurfaceHolder;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;

public class WatchImageWallpaper extends WallpaperService {

    private static final String TAG = WatchImageWallpaper.class.getSimpleName();

    private HandlerThread mHandlerThread;
    private Handler mThreadHandler;

    @Override
    public void onCreate() {
        super.onCreate();
        LogUtils.d(TAG, "onCreate");
        initHandleThread();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        LogUtils.d(TAG, "onDestroy");
        if(mHandlerThread != null) {
            mHandlerThread.quitSafely();
            mHandlerThread = null;
            mThreadHandler = null;
        }
    }

    @Override
    public Engine onCreateEngine() {
        return new WatchImageWallpaperEngine();
    }

    private void initHandleThread() {
        LogUtils.d(TAG, "initHandleThread");
        mHandlerThread = new HandlerThread(TAG);
        mHandlerThread.start();
        mThreadHandler = new Handler(mHandlerThread.getLooper());
    }

    private class WatchImageWallpaperEngine extends Engine {

        private WallpaperManager mWallpaperManager;
        private SurfaceHolder mSurfaceHolder;
        private boolean mDrawn = false;
        private Bitmap mBitmap;
        private int mBitmapUsageCount = 0;

        @Override
        public void onCreate(SurfaceHolder surfaceHolder) {
            mWallpaperManager = getDisplayContext().getSystemService(WallpaperManager.class);
            mSurfaceHolder = surfaceHolder;
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            LogUtils.d(TAG, "onSurfaceChanged");
        }

        @Override
        public void onSurfaceCreated(SurfaceHolder holder) {
            LogUtils.d(TAG, "onSurfaceCreated");
        }

        @Override
        public void onSurfaceRedrawNeeded(SurfaceHolder holder) {
            LogUtils.d(TAG, "onSurfaceRedrawNeeded");
            mThreadHandler.post(() -> {
                if (mDrawn) return;
                drawWallpaper();
            });
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            mThreadHandler.post(() -> {
                mSurfaceHolder = null;
            });
        }

        private void drawWallpaper() {
            LogUtils.d(TAG, "drawWallpaper");
            if (mSurfaceHolder == null) {
                LogUtils.i(TAG, "surface is null");
                return;
            }

            if (!isBitmapLoaded()) {
                Bitmap bitmap = loadWallpaper();
                if(bitmap != null) {
                    if (mBitmap != null) {
                        mBitmap.recycle();
                    }
                    mBitmap = bitmap;
                }
            }
            if(isBitmapLoaded()) {
                mBitmapUsageCount++;
                drawWallpaperOnCanvas(mBitmap);
                tryReleaseBitmap();
            }
        }

        private boolean isBitmapLoaded() {
            return mBitmap != null && !mBitmap.isRecycled();
        }

        private Bitmap loadWallpaper() {
            LogUtils.d(TAG, "loadWallpaper");
            Bitmap bitmap = null;
            try {
                bitmap = mWallpaperManager.getBitmap(false);
                if (bitmap != null && bitmap.getByteCount() > RecordingCanvas.MAX_BITMAP_SIZE) {
                    LogUtils.e(TAG, "Wallpaper is too large to draw!");
                    bitmap.recycle();
                    mWallpaperManager.clearWallpaper();
                    return null;
                }
            } catch (RuntimeException | OutOfMemoryError exception) {
                LogUtils.e(TAG, "Unable to load wallpaper!", exception);
                mWallpaperManager.clearWallpaper();
                return null;
            }

            if (bitmap == null) {
                LogUtils.e(TAG, "Could not load bitmap");
                return null;
            }
            if (bitmap.isRecycled()) {
                LogUtils.e(TAG, "Attempt to load a recycled bitmap");
                return null;
            }
            if (mBitmap == bitmap) {
                LogUtils.e(TAG, "Loaded a bitmap that was already loaded");
                return null;
            }

            return bitmap;
        }

        private void tryReleaseBitmap() {
            mBitmapUsageCount -= 1;
            if (mBitmapUsageCount <= 0) {
                mBitmapUsageCount = 0;
                if (mBitmap != null) {
                    mBitmap.recycle();
                }
                mBitmap = null;
                SurfaceHolder holder = getSurfaceHolder();
                if (holder != null) {
                    final Surface surface = holder.getSurface();
                    if (surface != null) {
                        surface.hwuiDestroy();
                    }
                }
                mWallpaperManager.forgetLoadedWallpaper();
            }
        }

        private void drawWallpaperOnCanvas(Bitmap bitmap) {
            LogUtils.d(TAG, "drawWallpaperOnCanvas:" + bitmap);
            if (mSurfaceHolder == null) {
                LogUtils.e(TAG, "Surface holder is null");
                return;
            }

            Surface surface = mSurfaceHolder.getSurface();
            if (surface == null) {
                LogUtils.e(TAG, "Surface is null");
                return;
            }
            Canvas canvas = null;
            try {
                canvas = surface.lockHardwareCanvas();
            } catch (IllegalStateException e) {
                LogUtils.e(TAG, "Unable to lock canvas", e);
            }
            if (canvas != null) {
                Rect dest = mSurfaceHolder.getSurfaceFrame();
                try {
                    canvas.drawBitmap(bitmap, null, dest, null);
                    mDrawn = true;
                } catch (Exception e) {
                    LogUtils.e(TAG, "Error drawing bitmap", e);
                } finally {
                    surface.unlockCanvasAndPost(canvas);
                }
            }
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            super.onVisibilityChanged(visible);
        }
    }
}
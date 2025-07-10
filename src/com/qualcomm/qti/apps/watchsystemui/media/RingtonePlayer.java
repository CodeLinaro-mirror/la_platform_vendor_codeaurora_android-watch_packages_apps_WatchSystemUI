/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */

package com.qualcomm.qti.apps.watchsystemui.media;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.MediaPlayer.OnCompletionListener;
import android.media.MediaPlayer.OnErrorListener;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.PowerManager;

import com.android.internal.annotations.GuardedBy;
import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;


public class RingtonePlayer {
    private static final String TAG = RingtonePlayer.class.getSimpleName();
    private static final boolean DEBUG = true;

    private static final int MSG_PLAY = 1;
    private static final int MSG_STOP = 2;

    private final Object mLock = new Object();
    private PowerManager.WakeLock mWakeLock;
    @GuardedBy("mLock")
    private AudioPlaybackThread mThread;
    @GuardedBy("mLock")
    private Handler mHandler;

    public void play(Context context, Uri uri, boolean looping, AudioAttributes attr,
                     float volume) {
        if (DEBUG) {
            LogUtils.d(TAG, "play uri=" + uri);
        }
        synchronized (mLock) {
            if (mHandler == null) {
                mThread = new AudioPlaybackThread();
                mThread.start();
                try {
                    mLock.wait();
                } catch (InterruptedException e) {
                    LogUtils.e(TAG, "Interrupted while waiting for handler creation", e);
                }
            }
            acquireWakeLock();
            Message msg = mHandler.obtainMessage(MSG_PLAY);
            msg.obj = new PlaybackInfo(context, uri, looping, attr, volume);
            mHandler.sendMessage(msg);
        }
    }

    public void stop() {
        if (DEBUG) {
            LogUtils.d(TAG, "stop");
        }
        synchronized (mLock) {
            if (mHandler != null) {
                acquireWakeLock();
                mHandler.sendEmptyMessage(MSG_STOP);
            }
        }
    }

    public void setUsesWakeLock(Context context) {
        synchronized (mLock) {
            if (mWakeLock != null || mThread != null) {
                throw new RuntimeException("setUsesWakeLock must be called before the first call " +
                        "to play()");
            }
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            mWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, TAG);
            mWakeLock.setReferenceCounted(true);
        }
    }

    private void acquireWakeLock() {
        if (mWakeLock != null) {
            mWakeLock.acquire(10000L);
        }
    }

    private void releaseWakeLock() {
        if (mWakeLock != null && mWakeLock.isHeld()) {
            mWakeLock.release();
        }
    }

    private final class AudioPlaybackThread extends Thread
            implements OnCompletionListener, OnErrorListener {
        private MediaPlayer mPlayer;
        private int mNotificationRampTimeMs = 0;
        private AudioAttributes mFocusAttributes;
        private AudioManager mAudioManagerWithAudioFocus;

        @Override
        public void run() {
            Looper.prepare();
            synchronized (mLock) {
                mHandler = new Handler(Looper.myLooper(), this::handleMessage);
                mLock.notify();
            }
            Looper.loop();

            if (mPlayer != null) {
                mPlayer.release();
                mPlayer = null;
            }
            abandonAudioFocus();
            releaseWakeLock();
        }

        private boolean handleMessage(Message msg) {
            switch (msg.what) {
                case MSG_PLAY:
                    startSound((PlaybackInfo) msg.obj);
                    break;
                case MSG_STOP:
                    stopSound(false);
                    break;
            }
            releaseWakeLock();
            return true;
        }

        private void startSound(PlaybackInfo info) {
            if (DEBUG) {
                LogUtils.d(TAG, "startSound " + info);
            }

            MediaPlayer player = null;
            try {
                player = new MediaPlayer();
                mFocusAttributes = info.attr;
                if (mFocusAttributes == null) {
                    mFocusAttributes = new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build();
                }
                player.setAudioAttributes(mFocusAttributes);
                player.setDataSource(info.context, info.uri);
                player.setLooping(info.looping);
                player.setVolume(info.volume);
                player.setOnCompletionListener(this);
                player.setOnErrorListener(this);
                player.prepare();

                AudioManager audioManager = (AudioManager) info.context
                        .getSystemService(Context.AUDIO_SERVICE);
                if (!audioManager.isMusicActiveRemotely()) {
                    if (DEBUG) {
                        LogUtils.d(TAG, "requesting AudioFocus");
                    }
                    int focusGain;
                    if (info.looping) {
                        focusGain = AudioManager.AUDIOFOCUS_GAIN;
                    } else {
                        focusGain = AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK;
                    }
                    mNotificationRampTimeMs = audioManager
                            .getFocusRampTimeMs(focusGain, mFocusAttributes);
                    audioManager.requestAudioFocus(null, mFocusAttributes, focusGain, 0);
                    mAudioManagerWithAudioFocus = audioManager;
                }

                if (mNotificationRampTimeMs > 0) {
                    if (DEBUG) {
                        LogUtils.d(TAG, "notification will be delayed by "
                                + mNotificationRampTimeMs + "ms");
                    }
                    Thread.sleep(mNotificationRampTimeMs);
                }

                player.start();

                //stop prev
                MediaPlayer mp = mPlayer;
                mPlayer = player;
                if (mp != null) {
                    if (DEBUG) {
                        LogUtils.d(TAG, "release first ");
                    }
                    mp.pause();
                    mp.release();
                }
            } catch (Exception e) {
                LogUtils.e(TAG, "error loading sound for " + info.uri, e);
                if (player != null) {
                    player.release();
                }
                abandonAudioFocus();
            }
        }

        private void stopSound(boolean fromCompletion) {
            if (DEBUG) {
                LogUtils.d(TAG, "stopSound " + fromCompletion);
            }
            if (mPlayer != null) {
                try {
                    mPlayer.stop();
                } catch (IllegalStateException e) {
                    LogUtils.e(TAG, "Failed to stop MediaPlayer, likely already stopped.");
                }
                mPlayer.release();
                mPlayer = null;
            }
            abandonAudioFocus();

            if (!fromCompletion) {
                if (Looper.myLooper() != null) {
                    if (DEBUG) {
                        LogUtils.d(TAG, "Quitting looper from explicit stop.");
                    }
                    Looper.myLooper().quit();
                    synchronized (mLock) {
                        mHandler = null;
                        mThread = null;
                    }
                }
            }
        }

        private void abandonAudioFocus() {
            if (mAudioManagerWithAudioFocus != null) {
                if (DEBUG) {
                    LogUtils.d(TAG, "abandoning AudioFocus");
                }
                mAudioManagerWithAudioFocus.abandonAudioFocus(null);
                mAudioManagerWithAudioFocus = null;
                mFocusAttributes = null;
            }
        }

        @Override
        public void onCompletion(MediaPlayer mp) {
            if (DEBUG) {
                LogUtils.d(TAG, "onCompletion() handled directly in AudioPlaybackThread.");
            }
            stopSound(true);
        }

        @Override
        public boolean onError(MediaPlayer mp, int what, int extra) {
            LogUtils.e(TAG, "error " + what + " (extra=" + extra + ") playing notification");
            stopSound(true);
            return true;
        }
    }

    private static class PlaybackInfo {
        final Context context;
        final Uri uri;
        final boolean looping;
        final AudioAttributes attr;
        final float volume;

        PlaybackInfo(Context context, Uri uri, boolean looping, AudioAttributes attr,
                     float volume) {
            this.context = context;
            this.uri = uri;
            this.looping = looping;
            this.attr = attr;
            this.volume = volume;
        }

        @Override
        public String toString() {
            return "PlaybackInfo {  uri=" + uri + " looping=" + looping + " attributes=" + attr
                    + " volume=" + volume + " }";
        }
    }

}

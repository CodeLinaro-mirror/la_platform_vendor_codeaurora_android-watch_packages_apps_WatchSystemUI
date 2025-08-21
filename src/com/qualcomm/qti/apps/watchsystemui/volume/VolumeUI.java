/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.volume;

import android.content.Context;
import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.os.Bundle;
import android.os.Message;
import android.view.KeyEvent;
import android.view.View;
import android.media.AudioManager;
import android.widget.TextView;
import android.widget.SeekBar;

import android.media.MediaPlayer;
import java.io.IOException;
import android.media.RingtoneManager;
import android.net.Uri;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;
import com.qualcomm.qti.apps.watchsystemui.R;

public class VolumeUI extends Activity implements View.OnClickListener {
    private static final String TAG = VolumeUI.class.getSimpleName();

    private AudioManager mAudioManager;
    private int mStreamType;
    private SeekBar mSeekBarVolume;

    public static final String STREAM_TYPE = "stream_type";
    public static final String IS_PLAY_SOUND = "is_play_sound";
    private static final int STREAM_TYPE_UNKNOWN = -1;
    private static final int VALUE_MULTIPLIER = 100;
    private static final int MSG_FINISH_DELAY = 5000; //5s
    private static final int MSG_FINISH_ACTIVITY = 0;
    private static final int MSG_PLAYAUDIO_COMPLETED = 1;

    private int mCurrentVolume;
    private int mMaxVolume;
    private int mMinVolume;
    private VolumeUIHandler mVolumeUIHandler;
    private MediaPlayer mMediaPlayer;
    private int mAudioFileDuration;
    private boolean mIsPlaySound = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.watch_volume_activity);

        mVolumeUIHandler = new VolumeUIHandler(Looper.getMainLooper());
        mStreamType = getIntent().getIntExtra(STREAM_TYPE, STREAM_TYPE_UNKNOWN);
        mIsPlaySound = getIntent().getBooleanExtra(IS_PLAY_SOUND, false);
        LogUtils.i(TAG, "streamType " + mStreamType + ", isPlaySound " + mIsPlaySound);

        mAudioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        mMaxVolume = mAudioManager.getStreamMaxVolume(mStreamType);
        mMinVolume = mAudioManager.getStreamMinVolume(mStreamType);
        mCurrentVolume = mAudioManager.getStreamVolume(mStreamType);
        LogUtils.i(TAG, "streamType " + mStreamType + ", max " + mMaxVolume + ", min " + mMinVolume + ", current " + mCurrentVolume);

        if (mIsPlaySound) {
            initPlayer();
        }
        initView();
        initSeekBar();
    }

    private void initPlayer() {
        mMediaPlayer = new MediaPlayer();
        try {
            Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            mMediaPlayer.setDataSource(this, uri);
            mMediaPlayer.setAudioStreamType(mStreamType);
            mMediaPlayer.prepare();
            mAudioFileDuration = mMediaPlayer.getDuration();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void initView() {
        TextView textViewStream = findViewById(R.id.text_stream);
        TextView textViewUp = findViewById(R.id.text_up);
        textViewUp.setOnClickListener(this);
        TextView textViewDown = findViewById(R.id.text_down);
        textViewDown.setOnClickListener(this);
        String streamName = getStreamTypeName(mStreamType);
        textViewStream.setText(streamName);
    }

    private void initSeekBar() {
        mSeekBarVolume = findViewById(R.id.seekBar_volume);
        mSeekBarVolume.setMax(mMaxVolume * VALUE_MULTIPLIER);
        mSeekBarVolume.setMin(0); //some stream type Min is not 0
        mSeekBarVolume.setProgress(volume2Progress(mCurrentVolume));
        mSeekBarVolume.setOnSeekBarChangeListener(new VolumeSeekBarChangedListener());
    }

    @Override
    protected void onResume() {
        super.onResume();
        LogUtils.i(TAG, "onResume");
        scheduleAutoFinish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        LogUtils.i(TAG, "onPause");
        mVolumeUIHandler.removeCallbacksAndMessages(null);
        if (mIsPlaySound) {
            onPlayCompleted();
        }
    }

    @Override
    protected void onDestroy() {
        LogUtils.i(TAG, "onDestroy");
        if (mMediaPlayer != null) {
            if (mMediaPlayer.isPlaying()) {
                mMediaPlayer.stop();
            }
            mMediaPlayer.release();
        }

        super.onDestroy();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_VOLUME_UP:
                if (mCurrentVolume < mMaxVolume) {
                    mAudioManager.adjustStreamVolume(mStreamType, AudioManager.ADJUST_RAISE, 0);
                    mSeekBarVolume.setProgress(volume2Progress(mCurrentVolume + 1));
                    onVolumeChanged(mCurrentVolume + 1);
                }
                return true;

            case KeyEvent.KEYCODE_VOLUME_DOWN:
                if (mCurrentVolume > mMinVolume) {
                    mAudioManager.adjustStreamVolume(mStreamType, AudioManager.ADJUST_LOWER, 0);
                    mSeekBarVolume.setProgress(volume2Progress(mCurrentVolume - 1));
                    onVolumeChanged(mCurrentVolume - 1);
                }
                return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.text_up:
                clickTextRaiseVolume();
                break;
            case R.id.text_down:
                clickTextLowerVolume();
                break;
            default:
                break;
        }
    }

    private void clickTextRaiseVolume() {
        LogUtils.i(TAG, "click up, CurrentVolume " + mCurrentVolume);
        if (mCurrentVolume < mMaxVolume) {
            mAudioManager.adjustStreamVolume(mStreamType, AudioManager.ADJUST_RAISE, 0);
            mSeekBarVolume.setProgress(volume2Progress(mCurrentVolume + 1));
            onVolumeChanged(mCurrentVolume + 1);
        }
    }

    private void clickTextLowerVolume() {
        LogUtils.i(TAG, "click down, CurrentVolume " + mCurrentVolume);
        if (mCurrentVolume > mMinVolume) {
            mAudioManager.adjustStreamVolume(mStreamType, AudioManager.ADJUST_LOWER, 0);
            mSeekBarVolume.setProgress(volume2Progress(mCurrentVolume - 1));
            onVolumeChanged(mCurrentVolume - 1);
        }
    }

    class VolumeSeekBarChangedListener implements SeekBar.OnSeekBarChangeListener {
        public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            LogUtils.d(TAG, "onProgressChanged " + progress + ", fromUser " + fromUser);
            if (!fromUser) {
                return;
            }

            int volume = progress2Volume(progress);
            if (volume < mMinVolume) {
                seekBar.setProgress(volume2Progress(mMinVolume));
                mAudioManager.setStreamVolume(mStreamType, mMinVolume, 0);
                onVolumeChanged(mMinVolume);
            } else {
                seekBar.setProgress(volume2Progress(volume));
                mAudioManager.setStreamVolume(mStreamType, volume, 0);
                onVolumeChanged(volume);
            }
        }

        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
            //not use
        }

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {
            //not use
        }
    }

    private int volume2Progress(int volume) {
        return volume * VALUE_MULTIPLIER;
    }

    private int progress2Volume(int progress) {
        double result = (double) progress / VALUE_MULTIPLIER;
        int volume = (int) Math.round(result);
        return volume;
    }

    private void onVolumeChanged(int volume) {
        LogUtils.i(TAG, "onVolumeChanged current " + mCurrentVolume + ", new volume " + volume);
        mCurrentVolume = volume;
        scheduleAutoFinish();
        if (mIsPlaySound) {
            playNotificationSound();
        }
    }

    private void playNotificationSound() {
        LogUtils.i(TAG, "play audio");
        if (mMediaPlayer.isPlaying()) {
            mMediaPlayer.pause();
            mMediaPlayer.seekTo(0);
        }
        mVolumeUIHandler.removeMessages(MSG_PLAYAUDIO_COMPLETED);
        mMediaPlayer.start();

        Message msg = mVolumeUIHandler.obtainMessage(MSG_PLAYAUDIO_COMPLETED);
        mVolumeUIHandler.sendMessageDelayed(msg, mAudioFileDuration);
    }

    private void onPlayCompleted() {
        LogUtils.d(TAG, "onPlayCompleted");
        //audio file meta set Loop true, must pause
        if (mMediaPlayer.isPlaying()) {
            mMediaPlayer.pause();
            mMediaPlayer.seekTo(0);
        }
    }

    private void scheduleAutoFinish() {
        LogUtils.i(TAG, "scheduleAutoFinish");
        mVolumeUIHandler.removeMessages(MSG_FINISH_ACTIVITY);
        Message msg = mVolumeUIHandler.obtainMessage(MSG_FINISH_ACTIVITY);
        mVolumeUIHandler.sendMessageDelayed(msg, MSG_FINISH_DELAY);
    }

    private class VolumeUIHandler extends Handler {
        public VolumeUIHandler(Looper looper) {
            super(looper);
        }

        @Override
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case MSG_FINISH_ACTIVITY:
                    LogUtils.i(TAG, "No action, finish activity");
                    finish();
                    break;
                case MSG_PLAYAUDIO_COMPLETED:
                    onPlayCompleted();
                    break;
                default:
                    break;
            }
        }
    }

    private String getStreamTypeName(int streamType) {
        switch (streamType) {
            case AudioManager.STREAM_RING:
                return "Ring Volume";
            case AudioManager.STREAM_MUSIC:
                return "Media Volume";
            case AudioManager.STREAM_ALARM:
                return "Alarm Volume";
            case AudioManager.STREAM_ACCESSIBILITY:
                return "Accessibility Volume";
            case AudioManager.STREAM_NOTIFICATION:
                return "Notification Volume";
            case AudioManager.STREAM_VOICE_CALL:
                return "Voice Call Volume";
            default:
                return "Unknow Volume";
        }
    }
}

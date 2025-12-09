/*
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
 */
package com.qualcomm.qti.apps.watchsystemui.media;

import com.qualcomm.qti.apps.watchsystemui.WatchSystemUIModule;

import android.annotation.Nullable;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager.NameNotFoundException;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.media.IAudioService;
import android.media.IRingtonePlayer;
import android.media.Ringtone;
import android.media.VolumeShaper;
import android.net.Uri;
import android.os.Binder;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.UserHandle;
import android.provider.MediaStore;
import android.provider.MediaStore.Audio.Media;

import com.qualcomm.qti.apps.watchsystemui.utils.LogUtils;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;


public class RingtoneModule extends WatchSystemUIModule {

    private static final String TAG = RingtoneModule.class.getSimpleName();
    private RingtonePlayer mRingtonePlayer;
    private final ConcurrentHashMap<IBinder, RingtoneClient> mBinderMap = new ConcurrentHashMap<>();

    private final IRingtonePlayer mRingtonePlayerClient = new IRingtonePlayer.Stub() {

        private UserHandle getUser() {
            return Binder.getCallingUserHandle();
        }

        private Context getUserContext(UserHandle user) {
            try {
                return mContext.createPackageContextAsUser(mContext.getPackageName(), 0, user);
            } catch (NameNotFoundException e) {
                throw new RuntimeException(String.valueOf(e));
            }
        }

        @Override
        public void play(IBinder token, Uri uri, AudioAttributes aa, float volume, boolean looping)
                throws RemoteException {
            LogUtils.d(TAG, "play(token=" + token + ")");
            playWithVolumeShaping(token, uri, aa, volume, looping, null);
        }

        @Override
        public void stop(IBinder token) {
            LogUtils.d(TAG, "stop(token=" + token + ")");
            RingtoneClient ringtoneClient = mBinderMap.remove(token);
            if (ringtoneClient != null) {
                ringtoneClient.stop();
            }
        }

        @Override
        public boolean isPlaying(IBinder token) {
            LogUtils.d(TAG, "isPlaying(token=" + token + ")");
            RingtoneClient ringtoneClient = mBinderMap.get(token);
            return (ringtoneClient != null) && ringtoneClient.isPlaying();
        }

        @Override
        public void playWithVolumeShaping(IBinder token, Uri uri, AudioAttributes attributes,
                                          float volume, boolean looping,
                                          VolumeShaper.Configuration volumeShaperConfig)
                throws RemoteException {
            LogUtils.d(TAG, "playWithVolumeShaping " + " uri=" + uri);
            RingtoneClient ringtoneClient = mBinderMap.get(token);
            if (ringtoneClient == null) {
                LogUtils.d(TAG, "create client");
                Context context = getUserContext(getUser());
                ringtoneClient = new RingtoneClient(token, uri, context, attributes,
                    volumeShaperConfig);
                mBinderMap.put(token, ringtoneClient);
            }
            ringtoneClient.play(volume, looping);
        }

        @Override
        public void setPlaybackProperties(IBinder token, float volume, boolean looping,
                                          boolean hapticGeneratorEnabled) {
            LogUtils.d(TAG, "setPlaybackProperties " + " volume=" + volume +
                " looping=" + looping);

            RingtoneClient ringtoneClient = mBinderMap.get(token);
            if (ringtoneClient != null) {
                ringtoneClient.setProperties(volume, looping, hapticGeneratorEnabled);
            }
        }

        @Override
        public void playAsync(Uri uri, UserHandle user, boolean looping,
                              AudioAttributes aa, float volume) {
            LogUtils.d(TAG, "===> playAsync(uri=" + uri + ", user=" + user + ")");
            mRingtonePlayer.play(getUserContext(user), uri, looping, aa, volume);
        }

        @Override
        public void stopAsync() {
            LogUtils.d(TAG, "stopAsync()");
            mRingtonePlayer.stop();
        }

        @Override
        public String getTitle(Uri uri) {
            LogUtils.d(TAG, "getTitle(uri=" + uri + ")");
            return Ringtone.getTitle(getUserContext(getUser()), uri, false, false);
        }

        @Override
        public ParcelFileDescriptor openRingtone(Uri uri) {
            LogUtils.d(TAG, "openRingtone(uri=" + uri + ")");
            final ContentResolver resolver = getUserContext(getUser()).getContentResolver();
            String[] projection = {
                    MediaStore.Audio.AudioColumns.IS_ALARM,
                    MediaStore.Audio.AudioColumns.IS_NOTIFICATION,
                    MediaStore.Audio.AudioColumns.IS_RINGTONE,
            };
            if (uri != null && uri.toString().startsWith(Media.EXTERNAL_CONTENT_URI.toString())) {
                try (Cursor cursor = resolver.query(uri, projection, null, null, null)) {
                    if (cursor != null && cursor.moveToFirst()) {
                        boolean isRingtone = cursor.getInt(0) != 0;
                        boolean isAlarm = cursor.getInt(1) != 0;
                        boolean isNotification = cursor.getInt(2) != 0;

                        if (isRingtone || isAlarm || isNotification) {
                            try {
                                return resolver.openFileDescriptor(uri, "r");
                            } catch (IOException e) {
                                throw new RuntimeException("Failed to open : " + uri, e);
                            }
                        }
                    }
                }
            }
            throw new RuntimeException("Uri is not ringtone, alarm, or notification: " + uri);
        }
    };

    class RingtoneClient implements IBinder.DeathRecipient {
        private final IBinder mToken;
        private final Ringtone mRingtone;

        RingtoneClient(IBinder token, Uri uri, Context context, AudioAttributes attributes,
            VolumeShaper.Configuration volumeShaperConfig) throws RemoteException {
            mRingtone = createRingtone(uri, context, attributes, volumeShaperConfig);
            mToken = token;
            mToken.linkToDeath(this, 0);
        }

        private Ringtone createRingtone(Uri uri, Context context, AudioAttributes attributes,
                                        @Nullable VolumeShaper.Configuration volumeShaperConfig) {
            Ringtone ringtone = new Ringtone(context, false);
            ringtone.setUri(uri, volumeShaperConfig);
            ringtone.setAudioAttributesField(attributes);
            ringtone.createLocalMediaPlayer();
            return ringtone;
        }

        @Override
        public void binderDied() {
            LogUtils.d(TAG, "binderDied");
            mBinderMap.remove(mToken);
            mRingtone.stop();
        }

        public void setProperties(float volume, boolean looping, boolean hapticGeneratorEnabled) {
            mRingtone.setVolume(volume);
            mRingtone.setLooping(looping);
            mRingtone.setHapticGeneratorEnabled(hapticGeneratorEnabled);
        }

        public void play(float volume, boolean looping) {
            mRingtone.setLooping(looping);
            mRingtone.setVolume(volume);
            mRingtone.play();
        }

        public void stop() {
            mToken.unlinkToDeath(this, 0);
            mRingtone.stop();
        }

        public boolean isPlaying() {
            return mRingtone.isPlaying();
        }
    }

    public RingtoneModule(Context context) {
        super(context);
    }

    @Override
    protected void start() {
        LogUtils.d(TAG, "Ringtone Module start");
        mRingtonePlayer = new RingtonePlayer();
        mRingtonePlayer.setUsesWakeLock(mContext);
        try {
            IAudioService audioService = IAudioService.Stub.asInterface(
                    ServiceManager.getService(Context.AUDIO_SERVICE));
            audioService.setRingtonePlayer(mRingtonePlayerClient);
        } catch (RemoteException e) {
            LogUtils.e(TAG, "Problem registering RingtonePlayer: " + e);
        }
    }

    @Override
    protected void onBootCompleted() {
        LogUtils.d(TAG, "Ringtone Module receive onBootCompleted");
    }

    @Override
    protected void stop() {
        LogUtils.d(TAG, "Ringtone Module stop");
    }

}

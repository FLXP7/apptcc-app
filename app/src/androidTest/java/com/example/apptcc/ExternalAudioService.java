package com.example.apptcc;

import android.app.*;
import android.content.Intent;
import android.media.*;
import android.os.IBinder;

/** Test APK runs independently, without the target application's Kotlin runtime. */
public class ExternalAudioService extends Service {
    private AudioManager audio;
    private AudioFocusRequest request;
    @Override public IBinder onBind(Intent intent) { return null; }
    @Override public void onCreate() {
        super.onCreate();
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("qa_audio", "Validação de áudio", NotificationManager.IMPORTANCE_LOW));
        startForeground(1, new Notification.Builder(this,"qa_audio")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Teste temporário de interrupção do jogo").build());
        audio = getSystemService(AudioManager.class);
        request = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setOnAudioFocusChangeListener(change -> {}).build();
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        int granted = audio.requestAudioFocus(request);
        sendBroadcast(new Intent("com.example.apptcc.QA_FOCUS").setPackage("com.example.app").putExtra("result",granted));
        return START_NOT_STICKY;
    }
    @Override public void onDestroy() {
        audio.abandonAudioFocusRequest(request);
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}

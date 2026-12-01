package com.grovetycoon.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.util.SparseBooleanArray;
import android.view.HapticFeedbackConstants;
import android.view.View;

import com.grovetycoon.game.core.Platform;
import com.grovetycoon.game.core.Sfx;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicIntegerArray;

/** Saves to SharedPreferences, plays the synthesised sounds through SoundPool, and does haptics. */
final class AndroidPlatform implements Platform {
    private static final String KEY = "save";
    private final MainActivity activity;
    private final SharedPreferences prefs;
    private final SoundPool pool;
    private final AtomicIntegerArray ids = new AtomicIntegerArray(Sfx.COUNT);
    private final SparseBooleanArray loaded = new SparseBooleanArray();
    View view;

    AndroidPlatform(MainActivity a) {
        activity = a;
        prefs = a.getSharedPreferences("grove", Context.MODE_PRIVATE);
        pool = new SoundPool.Builder()
                .setMaxStreams(8)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .build();
        pool.setOnLoadCompleteListener(new SoundPool.OnLoadCompleteListener() {
            @Override
            public void onLoadComplete(SoundPool sp, int sampleId, int status) {
                if (status == 0) loaded.put(sampleId, true);
            }
        });
        final File dir = a.getCacheDir();
        new Thread(new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < Sfx.COUNT; i++) {
                    File f = new File(dir, "sfx2_" + i + ".wav");
                    try {
                        if (!f.exists() || f.length() < 64) {
                            FileOutputStream o = new FileOutputStream(f);
                            try {
                                o.write(Sfx.wav(Sfx.gen(i)));
                            } finally {
                                o.close();
                            }
                        }
                        ids.set(i, pool.load(f.getPath(), 1));
                    } catch (IOException ignored) {
                        // that sound simply stays silent
                    }
                }
            }
        }, "sfx").start();
    }

    @Override
    public String load() {
        return prefs.getString(KEY, null);
    }

    @Override
    public void save(String data) {
        prefs.edit().putString(KEY, data).apply();
    }

    @Override
    public void sound(int id) {
        if (id < 0 || id >= Sfx.COUNT) return;
        int s = ids.get(id);
        if (s != 0 && loaded.get(s)) pool.play(s, 1f, 1f, 1, 0, 1f);
    }

    @Override
    public void haptic(int strength) {
        if (view == null) return;
        int k = strength == 0 ? HapticFeedbackConstants.CLOCK_TICK
                : strength == 1 ? HapticFeedbackConstants.KEYBOARD_TAP : HapticFeedbackConstants.LONG_PRESS;
        view.performHapticFeedback(k);
    }

    @Override
    public long now() {
        return System.currentTimeMillis();
    }

    @Override
    public void backIntercept(boolean on) {
        activity.setBackIntercept(on);
    }

    void release() {
        pool.release();
    }
}

package com.grovetycoon.game.core;

import java.util.Random;

/**
 * Procedurally synthesised sound effects, so the APK ships no audio files.
 * {@link #gen} returns 16-bit mono PCM at {@link #RATE} Hz.
 */
public final class Sfx {
    private Sfx() {}

    public static final int TAP = 0, PLANT = 1, HARVEST = 2, GOLD = 3, BUY = 4, ERR = 5, CLAIM = 6,
            BIRD = 7, REBIRTH = 8, COIN = 9, OPEN = 10, COUNT = 11;
    public static final int RATE = 22050;

    private static final int SINE = 0, TRI = 1, SQUARE = 2;

    public static short[] gen(int id) {
        float[] b;
        switch (id) {
            case TAP:
                b = buf(0.09f);
                tone(b, 0, 0.07f, 650, 1500, 0.32f, SINE, 0.004f);
                tone(b, 0.01f, 0.05f, 1300, 2300, 0.10f, SINE, 0.004f);
                break;
            case PLANT:
                b = buf(0.14f);
                tone(b, 0, 0.11f, 200, 520, 0.5f, SINE, 0.006f);
                noise(b, 0, 0.05f, 0.16f, 0.25f);
                break;
            case HARVEST:
                b = buf(0.42f);
                noise(b, 0, 0.06f, 0.35f, 0.35f);
                tone(b, 0, 0.07f, 180, 90, 0.35f, SINE, 0.002f);
                tone(b, 0.04f, 0.26f, 1318, 1318, 0.22f, TRI, 0.003f);
                tone(b, 0.09f, 0.32f, 1976, 1976, 0.20f, TRI, 0.003f);
                break;
            case GOLD:
                b = buf(0.75f);
                float[] gn = {1046, 1318, 1568, 2093, 2637};
                for (int i = 0; i < gn.length; i++) tone(b, i * 0.065f, 0.4f, gn[i], gn[i], 0.17f, TRI, 0.004f);
                tone(b, 0.33f, 0.4f, 3136, 3136, 0.06f, SINE, 0.01f);
                break;
            case BUY:
                b = buf(0.38f);
                noise(b, 0, 0.04f, 0.12f, 0.6f);
                tone(b, 0, 0.08f, 784, 784, 0.22f, SQUARE, 0.003f);
                tone(b, 0.07f, 0.28f, 1046, 1046, 0.24f, TRI, 0.003f);
                tone(b, 0.07f, 0.28f, 1568, 1568, 0.10f, SINE, 0.003f);
                break;
            case ERR:
                b = buf(0.2f);
                tone(b, 0, 0.09f, 220, 180, 0.2f, SQUARE, 0.004f);
                tone(b, 0.1f, 0.09f, 180, 150, 0.2f, SQUARE, 0.004f);
                break;
            case CLAIM:
                b = buf(0.8f);
                float[] cn = {784, 1046, 1318, 1568};
                for (int i = 0; i < cn.length; i++) tone(b, i * 0.08f, 0.45f, cn[i], cn[i], 0.18f, TRI, 0.004f);
                tone(b, 0.32f, 0.45f, 2093, 2093, 0.12f, SINE, 0.01f);
                break;
            case BIRD:
                b = buf(0.4f);
                tone(b, 0, 0.09f, 2300, 3400, 0.18f, SINE, 0.005f);
                tone(b, 0.12f, 0.09f, 2500, 3600, 0.18f, SINE, 0.005f);
                tone(b, 0.24f, 0.12f, 3600, 2600, 0.14f, SINE, 0.005f);
                break;
            case REBIRTH:
                b = buf(1.8f);
                tone(b, 0, 1.3f, 160, 900, 0.3f, TRI, 0.5f);
                float[] rn = {523, 659, 784, 1046, 1318, 1568, 2093};
                for (int i = 0; i < rn.length; i++) tone(b, 0.7f + i * 0.09f, 0.7f, rn[i], rn[i], 0.13f, TRI, 0.005f);
                break;
            case COIN:
                b = buf(0.06f);
                tone(b, 0, 0.05f, 2400, 2600, 0.12f, SINE, 0.002f);
                break;
            default: // OPEN
                b = buf(0.08f);
                noise(b, 0, 0.05f, 0.08f, 0.15f);
                tone(b, 0, 0.05f, 480, 720, 0.14f, SINE, 0.004f);
                break;
        }
        return pcm(b);
    }

    private static float[] buf(float sec) {
        return new float[(int) (sec * RATE)];
    }

    private static void tone(float[] b, float t0, float dur, float f0, float f1, float vol, int wave, float atk) {
        int s = (int) (t0 * RATE), n = (int) (dur * RATE), a = Math.max(1, (int) (atk * RATE));
        double ph = 0;
        for (int i = 0; i < n && s + i < b.length; i++) {
            float t = i / (float) n;
            double f = f0 + (f1 - f0) * t;
            ph += 2 * Math.PI * f / RATE;
            float env = Math.min(1f, i / (float) a) * (1 - t) * (1 - t);
            double w;
            if (wave == SINE) {
                w = Math.sin(ph);
            } else if (wave == TRI) {
                double p = (ph / (2 * Math.PI)) % 1.0;
                w = 4 * Math.abs(p - 0.5) - 1;
            } else {
                w = Math.sin(ph) > 0 ? 0.6 : -0.6;
            }
            b[s + i] += (float) (w * vol * env);
        }
    }

    private static void noise(float[] b, float t0, float dur, float vol, float smooth) {
        Random r = new Random(7);
        int s = (int) (t0 * RATE), n = (int) (dur * RATE);
        float last = 0;
        for (int i = 0; i < n && s + i < b.length; i++) {
            float t = i / (float) n;
            last += (r.nextFloat() * 2 - 1 - last) * (1 - smooth);
            b[s + i] += last * vol * (1 - t) * (1 - t);
        }
    }

    private static short[] pcm(float[] b) {
        short[] out = new short[b.length];
        int fade = Math.min(200, b.length / 4);
        for (int i = 0; i < b.length; i++) {
            float v = b[i];
            if (i >= b.length - fade) v *= (b.length - i) / (float) fade;
            v = v > 1 ? 1 : v < -1 ? -1 : v;
            out[i] = (short) (v * 32000);
        }
        return out;
    }

    /** Wraps PCM in a WAV container (used by Android's SoundPool and the desktop tools). */
    public static byte[] wav(short[] pcm) {
        int dataLen = pcm.length * 2;
        byte[] o = new byte[44 + dataLen];
        put(o, 0, "RIFF");
        le32(o, 4, 36 + dataLen);
        put(o, 8, "WAVEfmt ");
        le32(o, 16, 16);
        le16(o, 20, 1);
        le16(o, 22, 1);
        le32(o, 24, RATE);
        le32(o, 28, RATE * 2);
        le16(o, 32, 2);
        le16(o, 34, 16);
        put(o, 36, "data");
        le32(o, 40, dataLen);
        for (int i = 0; i < pcm.length; i++) le16(o, 44 + i * 2, pcm[i]);
        return o;
    }

    private static void put(byte[] o, int at, String s) {
        for (int i = 0; i < s.length(); i++) o[at + i] = (byte) s.charAt(i);
    }

    private static void le32(byte[] o, int at, int v) {
        o[at] = (byte) v;
        o[at + 1] = (byte) (v >> 8);
        o[at + 2] = (byte) (v >> 16);
        o[at + 3] = (byte) (v >> 24);
    }

    private static void le16(byte[] o, int at, int v) {
        o[at] = (byte) v;
        o[at + 1] = (byte) (v >> 8);
    }
}

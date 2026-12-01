package com.grovetycoon.game.core;

/** Colour and easing helpers. */
final class C {
    private C() {}

    static int a(int c, float alpha) {
        int a = (int) (((c >>> 24) & 255) * clamp01(alpha));
        return (a << 24) | (c & 0xFFFFFF);
    }

    static int lerp(int c1, int c2, float t) {
        t = clamp01(t);
        int a1 = (c1 >>> 24) & 255, r1 = (c1 >> 16) & 255, g1 = (c1 >> 8) & 255, b1 = c1 & 255;
        int a2 = (c2 >>> 24) & 255, r2 = (c2 >> 16) & 255, g2 = (c2 >> 8) & 255, b2 = c2 & 255;
        return ((int) (a1 + (a2 - a1) * t) << 24) | ((int) (r1 + (r2 - r1) * t) << 16)
                | ((int) (g1 + (g2 - g1) * t) << 8) | (int) (b1 + (b2 - b1) * t);
    }

    static float clamp01(float v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : v > hi ? hi : v;
    }

    static float ease(float t) {
        t = clamp01(t);
        return t * t * (3 - 2 * t);
    }

    static float backOut(float t) {
        t = clamp01(t) - 1;
        return 1 + t * t * (2.7f * t + 1.7f);
    }

    static float sin(float v) {
        return (float) Math.sin(v);
    }

    static float cos(float v) {
        return (float) Math.cos(v);
    }
}

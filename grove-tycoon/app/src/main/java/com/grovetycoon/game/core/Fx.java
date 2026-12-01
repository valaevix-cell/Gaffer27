package com.grovetycoon.game.core;

import java.util.Random;

/** Pooled particles and floating texts. Fixed arrays, so nothing is allocated per frame. */
final class Fx {
    static final int DOT = 0, LEAF = 1, COIN = 2, DROP = 3, SPARK = 4, PETAL = 5, CONF = 6, EMBER = 7, DUST = 8;
    private static final int MAX = 420, TMAX = 24;

    final float[] x = new float[MAX], y = new float[MAX], vx = new float[MAX], vy = new float[MAX];
    final float[] life = new float[MAX], max = new float[MAX], size = new float[MAX], rot = new float[MAX];
    final float[] vr = new float[MAX], grav = new float[MAX];
    final int[] col = new int[MAX];
    final byte[] kind = new byte[MAX];
    int n;

    /** Where flying coins go (the coin counter). */
    float tx, ty;
    /** Coins that reached the counter since the game last read this. */
    int arrived;

    private final String[] tStr = new String[TMAX];
    private final float[] tX = new float[TMAX], tY = new float[TMAX], tLife = new float[TMAX], tMax = new float[TMAX];
    private final float[] tSize = new float[TMAX];
    private final int[] tCol = new int[TMAX];
    private int tn;

    private final Random r = new Random();
    private final float[] p = new float[16];

    void clear() {
        n = 0;
        tn = 0;
    }

    float rnd(float a, float b) {
        return a + r.nextFloat() * (b - a);
    }

    void spawn(int k, float px, float py, float pvx, float pvy, float lifeSec, float sz, int c, float g) {
        if (n >= MAX) return;
        int i = n++;
        kind[i] = (byte) k;
        x[i] = px;
        y[i] = py;
        vx[i] = pvx;
        vy[i] = pvy;
        life[i] = max[i] = lifeSec;
        size[i] = sz;
        col[i] = c;
        grav[i] = g;
        rot[i] = r.nextFloat() * 360;
        vr[i] = rnd(-360, 360);
    }

    /** A radial burst of one particle kind. */
    void burst(int k, float px, float py, int count, float speed, float lifeSec, float sz, int c, float g) {
        for (int j = 0; j < count; j++) {
            float a = r.nextFloat() * 6.2832f, s = speed * (0.35f + r.nextFloat() * 0.65f);
            spawn(k, px, py, C.cos(a) * s, C.sin(a) * s - speed * 0.3f, lifeSec * (0.7f + r.nextFloat() * 0.5f),
                    sz * (0.7f + r.nextFloat() * 0.6f), c, g);
        }
    }

    void confetti(float px, float py, int count, float u) {
        int[] cols = {0xFFFF5D73, 0xFFFFC928, 0xFF4CC35A, 0xFF4AA3F0, 0xFFB07CFF, 0xFFFFFFFF};
        for (int j = 0; j < count; j++) {
            float a = rnd(-2.8f, -0.35f), s = rnd(180, 520) * u;
            spawn(CONF, px, py, C.cos(a) * s, C.sin(a) * s, rnd(1.1f, 1.8f), rnd(3.5f, 6f) * u,
                    cols[r.nextInt(cols.length)], 520 * u);
        }
    }

    void text(String s, float px, float py, float sz, int c, float lifeSec) {
        int i;
        if (tn < TMAX) {
            i = tn++;
        } else {
            i = 0;
            for (int j = 1; j < TMAX; j++) if (tLife[j] < tLife[i]) i = j;
        }
        tStr[i] = s;
        tX[i] = px;
        tY[i] = py;
        tLife[i] = tMax[i] = lifeSec;
        tSize[i] = sz;
        tCol[i] = c;
    }

    void update(float dt, float u) {
        for (int i = 0; i < n; ) {
            life[i] -= dt;
            if (life[i] <= 0) {
                kill(i);
                continue;
            }
            int k = kind[i];
            if (k == COIN && max[i] - life[i] > 0.32f) {
                float dx = tx - x[i], dy = ty - y[i];
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d < 16 * u) {
                    arrived++;
                    kill(i);
                    continue;
                }
                float sp = Math.min(1700 * u, (300 + (max[i] - life[i]) * 2600) * u);
                float k2 = Math.min(1, dt * 9);
                vx[i] += (dx / d * sp - vx[i]) * k2;
                vy[i] += (dy / d * sp - vy[i]) * k2;
                life[i] = Math.max(life[i], 0.05f);
            } else {
                vy[i] += grav[i] * dt;
                if (k == LEAF || k == PETAL || k == CONF) {
                    vx[i] += C.sin(life[i] * 7 + rot[i]) * 260 * u * dt;
                    float drag = (float) Math.exp(-dt * (k == CONF ? 1.6f : 2.4f));
                    vx[i] *= drag;
                    vy[i] *= drag;
                } else if (k == EMBER || k == SPARK || k == DOT) {
                    float drag = (float) Math.exp(-dt * 2f);
                    vx[i] *= drag;
                    vy[i] *= drag;
                }
            }
            x[i] += vx[i] * dt;
            y[i] += vy[i] * dt;
            rot[i] += vr[i] * dt;
            i++;
        }
        for (int i = 0; i < tn; ) {
            tLife[i] -= dt;
            if (tLife[i] <= 0) {
                tn--;
                tStr[i] = tStr[tn];
                tX[i] = tX[tn];
                tY[i] = tY[tn];
                tLife[i] = tLife[tn];
                tMax[i] = tMax[tn];
                tSize[i] = tSize[tn];
                tCol[i] = tCol[tn];
                tStr[tn] = null;
                continue;
            }
            tY[i] -= 46 * u * dt;
            i++;
        }
    }

    private void kill(int i) {
        n--;
        kind[i] = kind[n];
        x[i] = x[n];
        y[i] = y[n];
        vx[i] = vx[n];
        vy[i] = vy[n];
        life[i] = life[n];
        max[i] = max[n];
        size[i] = size[n];
        col[i] = col[n];
        grav[i] = grav[n];
        rot[i] = rot[n];
        vr[i] = vr[n];
    }

    void draw(Gfx g, float u) {
        for (int i = 0; i < n; i++) {
            float t = life[i] / max[i];
            float s = size[i];
            switch (kind[i]) {
                case LEAF:
                case PETAL:
                    g.color(C.a(col[i], Math.min(1, t * 3)));
                    g.save();
                    g.translate(x[i], y[i]);
                    g.rotate(rot[i]);
                    g.oval(0, 0, s, s * 0.55f);
                    g.restore();
                    break;
                case CONF:
                    g.color(C.a(col[i], Math.min(1, t * 3)));
                    g.save();
                    g.translate(x[i], y[i]);
                    g.rotate(rot[i]);
                    g.scale(1, Math.abs(C.cos(rot[i] * 0.05f)) + 0.15f);
                    g.rect(-s * 0.5f, -s * 0.3f, s, s * 0.6f);
                    g.restore();
                    break;
                case COIN:
                    float sq = Math.abs(C.cos(rot[i] * 0.03f)) * 0.7f + 0.3f;
                    g.color(0xFFC98A12);
                    g.oval(x[i], y[i] + s * 0.15f, s * sq, s);
                    g.color(0xFFFFC928);
                    g.oval(x[i], y[i], s * sq, s);
                    g.color(0xFFFFE680);
                    g.oval(x[i] - s * 0.2f * sq, y[i] - s * 0.25f, s * 0.35f * sq, s * 0.35f);
                    break;
                case DROP:
                    g.color(C.a(col[i], Math.min(1, t * 2)));
                    g.oval(x[i], y[i], s * 0.7f, s * 1.15f);
                    break;
                case SPARK:
                    float a = Math.min(1, t * 2.5f);
                    float ss = s * (0.5f + 0.5f * Math.abs(C.sin(life[i] * 9)));
                    g.color(C.a(col[i], a));
                    star(g, x[i], y[i], ss);
                    break;
                case EMBER:
                    g.glow(x[i], y[i], s * 3, C.a(col[i], t * 0.5f));
                    g.color(C.a(0xFFFFF3C0, t));
                    g.circle(x[i], y[i], s * 0.55f);
                    break;
                case DUST:
                    g.color(C.a(col[i], t));
                    g.circle(x[i], y[i], s * (0.4f + 0.6f * t));
                    break;
                default:
                    g.color(C.a(col[i], t));
                    g.circle(x[i], y[i], s * t);
                    break;
            }
        }
        for (int i = 0; i < tn; i++) {
            float age = tMax[i] - tLife[i];
            float sc = age < 0.18f ? C.backOut(age / 0.18f) : 1;
            float al = Math.min(1, tLife[i] / (tMax[i] * 0.35f));
            float sz = tSize[i] * Math.max(0.2f, sc);
            g.color(C.a(0xFF3A2414, al * 0.85f));
            g.text(tStr[i], tX[i], tY[i] + sz * 0.08f, sz, Gfx.CENTER, Gfx.DISPLAY);
            g.color(C.a(tCol[i], al));
            g.text(tStr[i], tX[i], tY[i], sz, Gfx.CENTER, Gfx.DISPLAY);
        }
    }

    /** Four-point sparkle. */
    void star(Gfx g, float cx, float cy, float s) {
        p[0] = cx;
        p[1] = cy - s;
        p[2] = cx + s * 0.25f;
        p[3] = cy - s * 0.25f;
        p[4] = cx + s;
        p[5] = cy;
        p[6] = cx + s * 0.25f;
        p[7] = cy + s * 0.25f;
        p[8] = cx;
        p[9] = cy + s;
        p[10] = cx - s * 0.25f;
        p[11] = cy + s * 0.25f;
        p[12] = cx - s;
        p[13] = cy;
        p[14] = cx - s * 0.25f;
        p[15] = cy - s * 0.25f;
        g.poly(p, 8);
    }
}

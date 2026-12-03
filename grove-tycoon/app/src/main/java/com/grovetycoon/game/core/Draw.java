package com.grovetycoon.game.core;

import java.util.Random;

/** Draws the world (sky, land, trees, weather) plus shared icons. Pure vector shapes, no bitmaps. */
final class Draw {
    private final Game m;
    final float[] P = new float[128];

    private static final int NH = 28;
    private final float[] farHill = new float[(NH + 2) * 2], nearHill = new float[(NH + 2) * 2];
    private final float[] starX = new float[46], starY = new float[46], starP = new float[46];
    private final float[] cloudX = new float[5], cloudY = new float[5], cloudS = new float[5], cloudV = new float[5];
    private final float[] decoX = new float[64], decoY = new float[64];
    private final int[] decoT = new int[64];
    private final float[] rainX = new float[70], rainY = new float[70];
    private final float[] flyX = new float[14], flyY = new float[14], flyP = new float[14];
    private float millX, millY, barnX, barnY;

    // per-frame sky state
    int skyTop, skyBot;
    float night, rain;

    private static final float[] KT = {0f, 0.06f, 0.56f, 0.63f, 0.70f, 0.93f, 1f};
    private static final int[] KTOP = {0xFF5B6FB8, 0xFF48A6EE, 0xFF48A6EE, 0xFF6A5BB0, 0xFF0E1640, 0xFF0E1640, 0xFF5B6FB8};
    private static final int[] KBOT = {0xFFFFB38A, 0xFFC6EDFF, 0xFFC6EDFF, 0xFFFF9C6B, 0xFF2E3C7E, 0xFF2E3C7E, 0xFFFFB38A};
    private static final float[] KN = {0.35f, 0f, 0f, 0.25f, 1f, 1f, 0.35f};

    Draw(Game m) {
        this.m = m;
    }

    void layout() {
        float W = m.W, u = m.u, hz = m.horizon;
        Random r = new Random(42);
        for (int i = 0; i < NH; i++) {
            float x = W * i / (NH - 1);
            farHill[i * 2] = x;
            farHill[i * 2 + 1] = farY(x);
            nearHill[i * 2] = x;
            nearHill[i * 2 + 1] = hz - 8 * u - 12 * u * C.sin(x / (110 * u) + 0.4f) - 5 * u * C.sin(x / (41 * u));
        }
        farHill[NH * 2] = W;
        farHill[NH * 2 + 1] = hz + 12 * u;
        farHill[NH * 2 + 2] = 0;
        farHill[NH * 2 + 3] = hz + 12 * u;
        nearHill[NH * 2] = W;
        nearHill[NH * 2 + 1] = hz + 12 * u;
        nearHill[NH * 2 + 2] = 0;
        nearHill[NH * 2 + 3] = hz + 12 * u;
        millX = m.ox + m.cw * 0.84f;
        millY = farY(millX) + 4 * u;
        barnX = m.ox + m.cw * 0.13f;
        barnY = hz - 6 * u - 12 * u * C.sin(barnX / (110 * u) + 0.4f) - 5 * u * C.sin(barnX / (41 * u)) + 6 * u;
        float skyH = Math.max(40 * u, hz - 30 * u);
        for (int i = 0; i < starX.length; i++) {
            starX[i] = r.nextFloat() * W;
            starY[i] = r.nextFloat() * skyH;
            starP[i] = r.nextFloat() * 6.28f;
        }
        for (int i = 0; i < cloudX.length; i++) {
            cloudX[i] = r.nextFloat() * (W + 220 * u);
            cloudY[i] = m.insTop + 120 * u + r.nextFloat() * Math.max(20 * u, hz - m.insTop - 210 * u);
            cloudS[i] = 0.7f + r.nextFloat() * 0.6f;
            cloudV[i] = (6 + r.nextFloat() * 10) * u;
        }
        float gy0 = hz + 14 * u, gy1 = m.navY - 4 * u;
        for (int i = 0; i < decoX.length; i++) {
            decoX[i] = r.nextFloat() * W;
            decoY[i] = gy0 + r.nextFloat() * Math.max(10, gy1 - gy0);
            decoT[i] = i < 40 ? 0 : i < 58 ? 1 + r.nextInt(4) : 5;
        }
        for (int i = 0; i < rainX.length; i++) {
            rainX[i] = r.nextFloat() * (W + 60 * u);
            rainY[i] = r.nextFloat() * m.H;
        }
        for (int i = 0; i < flyX.length; i++) {
            flyX[i] = r.nextFloat() * W;
            flyY[i] = hz + r.nextFloat() * Math.max(10, m.navY - hz - 20 * u);
            flyP[i] = r.nextFloat() * 6.28f;
        }
    }

    private float farY(float x) {
        float u = m.u;
        return m.horizon - 26 * u - 20 * u * C.sin(x / (140 * u) + 1.3f) - 9 * u * C.sin(x / (57 * u));
    }

    private void sky() {
        float t = m.dayT;
        int k = 0;
        while (k < KT.length - 2 && t > KT[k + 1]) k++;
        float f = (t - KT[k]) / (KT[k + 1] - KT[k]);
        f = C.ease(f);
        skyTop = C.lerp(KTOP[k], KTOP[k + 1], f);
        skyBot = C.lerp(KBOT[k], KBOT[k + 1], f);
        night = KN[k] + (KN[k + 1] - KN[k]) * f;
        float target = m.rainT > 0 ? 1 : 0;
        rain += (target - rain) * Math.min(1, 0.03f);
        if (rain > 0.01f) {
            skyTop = C.lerp(skyTop, C.lerp(0xFF6F7D8F, 0xFF1A2236, night), rain * 0.75f);
            skyBot = C.lerp(skyBot, C.lerp(0xFFAFBBC8, 0xFF2F3A55, night), rain * 0.75f);
        }
    }

    // ================================================================ world
    void world(Gfx g) {
        Game m = this.m;
        float W = m.W, H = m.H, u = m.u, hz = m.horizon, t = m.time;
        sky();
        g.save();
        if (m.shake > 0) {
            float s = m.shake * 9 * u;
            g.translate(C.sin(t * 90) * s, C.cos(t * 77) * s);
        }
        g.vgrad(-20 * u, -20 * u, W + 40 * u, hz + 40 * u, skyTop, skyBot);

        if (night > 0.05f) {
            for (int i = 0; i < starX.length; i++) {
                float a = night * (0.45f + 0.55f * Math.abs(C.sin(t * 1.3f + starP[i])));
                g.color(C.a(0xFFFFFFFF, a * (1 - rain)));
                g.circle(starX[i], starY[i], (i % 5 == 0 ? 1.6f : 1f) * u);
            }
        }
        celestial(g);
        clouds(g);

        g.color(C.lerp(0xFF8CC8A0, skyBot, 0.25f));
        g.poly(farHill, NH + 2);
        windmill(g);
        g.color(0xFF79BF58);
        g.poly(nearHill, NH + 2);
        barn(g);
        fence(g, hz + 6 * u);

        g.vgrad(-20 * u, hz + 4 * u, W + 40 * u, H - hz + 20 * u, 0xFF92D16A, 0xFF5BA343);
        g.color(0x1A000000);
        g.rect(-20 * u, hz + 4 * u, W + 40 * u, 3 * u);
        decor(g);

        for (int fr = 3; fr >= 0; fr--) {
            for (int c = 0; c < 3; c++) plot(g, fr * 3 + c);
        }

        if (night > 0.01f) {
            g.color(C.a(0xFF0B1235, night * 0.42f));
            g.rect(-20 * u, -20 * u, W + 40 * u, H + 40 * u);
            glowPass(g);
        }
        if (rain > 0.02f) rainFx(g);
        if (m.birdOn) bird(g);
        m.fx.draw(g, u);
        g.restore();
    }

    private void celestial(Gfx g) {
        float t = m.dayT, u = m.u, hz = m.horizon;
        float span = Math.max(60 * u, hz - m.insTop - 150 * u);
        if (t < 0.66f) {
            float p = t / 0.66f;
            float x = m.ox + m.cw * (0.08f + 0.84f * p), y = hz - 10 * u - C.sin(p * 3.1416f) * span;
            g.glow(x, y, 70 * u, C.a(0xFFFFF1B0, 0.55f * (1 - rain)));
            g.color(C.a(0xFFFFE27A, 1 - rain * 0.6f));
            g.circle(x, y, 21 * u);
            g.color(C.a(0xFFFFF4C2, 1 - rain * 0.6f));
            g.circle(x - 4 * u, y - 4 * u, 13 * u);
        }
        if (t > 0.6f) {
            float p = (t - 0.6f) / 0.4f;
            float x = m.ox + m.cw * (0.1f + 0.8f * p), y = hz - 10 * u - C.sin(p * 3.1416f) * span;
            g.glow(x, y, 54 * u, C.a(0xFFDDE6FF, 0.35f * (1 - rain)));
            g.color(0xFFF2F0E2);
            g.circle(x, y, 16 * u);
            g.color(0xFFD9D5C2);
            g.circle(x - 5 * u, y - 3 * u, 3.5f * u);
            g.circle(x + 4 * u, y + 5 * u, 2.6f * u);
            g.circle(x + 6 * u, y - 6 * u, 1.8f * u);
        }
    }

    private void clouds(Gfx g) {
        float u = m.u, W = m.W;
        int col = C.lerp(C.lerp(0xFFFFFFFF, 0xFF9AA5B8, rain), 0xFF56608A, night * 0.8f);
        for (int i = 0; i < cloudX.length; i++) {
            float span = W + 220 * u;
            float x = (cloudX[i] + cloudV[i] * m.time) % span - 110 * u, y = cloudY[i], s = cloudS[i] * u;
            g.color(C.a(col, 0.35f));
            g.oval(x, y + 12 * s, 34 * s, 6 * s);
            g.color(C.a(col, 0.95f));
            g.circle(x, y, 18 * s);
            g.circle(x - 19 * s, y + 5 * s, 13 * s);
            g.circle(x + 19 * s, y + 5 * s, 14 * s);
            g.circle(x - 6 * s, y - 10 * s, 14 * s);
            g.circle(x + 9 * s, y - 8 * s, 13 * s);
            g.rrect(x - 30 * s, y + 2 * s, 60 * s, 14 * s, 7 * s);
        }
    }

    private void windmill(Gfx g) {
        float u = m.u, x = millX, y = millY;
        float[] p = P;
        p[0] = x - 8 * u; p[1] = y;
        p[2] = x + 8 * u; p[3] = y;
        p[4] = x + 4.5f * u; p[5] = y - 38 * u;
        p[6] = x - 4.5f * u; p[7] = y - 38 * u;
        g.color(0xFFF1E6D6);
        g.poly(p, 4);
        p[0] = x - 7 * u; p[1] = y - 37 * u;
        p[2] = x + 7 * u; p[3] = y - 37 * u;
        p[4] = x; p[5] = y - 47 * u;
        g.color(0xFFB5523B);
        g.poly(p, 3);
        g.color(0xFF8A5A3C);
        g.rrect(x - 2.5f * u, y - 9 * u, 5 * u, 9 * u, 2 * u);
        g.save();
        g.translate(x, y - 37 * u);
        g.rotate(m.time * 45);
        for (int b = 0; b < 4; b++) {
            g.color(0xFFE9DCC8);
            g.rect(-1.2f * u, -27 * u, 2.4f * u, 27 * u);
            g.color(0xFFFFFAF0);
            g.rect(1.2f * u, -26 * u, 6 * u, 18 * u);
            g.rotate(90);
        }
        g.color(0xFF8A5A3C);
        g.circle(0, 0, 2.6f * u);
        g.restore();
    }

    private void barn(Gfx g) {
        float u = m.u, x = barnX, y = barnY;
        float[] p = P;
        g.color(0xFFB8432F);
        g.rect(x - 15 * u, y - 18 * u, 30 * u, 18 * u);
        p[0] = x - 18 * u; p[1] = y - 17 * u;
        p[2] = x; p[3] = y - 31 * u;
        p[4] = x + 18 * u; p[5] = y - 17 * u;
        g.color(0xFF7A2E22);
        g.poly(p, 3);
        g.color(0xFFF4EBDD);
        g.rect(x - 6 * u, y - 12 * u, 12 * u, 12 * u);
        g.color(0xFFB8432F);
        g.rect(x - 4.5f * u, y - 10.5f * u, 9 * u, 9 * u);
        g.color(0xFFF4EBDD);
        g.line(x - 4.5f * u, y - 10.5f * u, x + 4.5f * u, y - 1.5f * u, 1.3f * u);
        g.line(x + 4.5f * u, y - 10.5f * u, x - 4.5f * u, y - 1.5f * u, 1.3f * u);
    }

    private void fence(Gfx g, float y) {
        float u = m.u, W = m.W;
        g.color(0xFFC79A69);
        g.rect(-10 * u, y - 10 * u, W + 20 * u, 2.6f * u);
        g.rect(-10 * u, y - 4 * u, W + 20 * u, 2.6f * u);
        g.color(0xFFDDB384);
        for (float x = 4 * u; x < W; x += 22 * u) g.rrect(x, y - 14 * u, 3.6f * u, 16 * u, 1.4f * u);
    }

    private void decor(Gfx g) {
        float u = m.u;
        int[] fc = {0xFFFFFFFF, 0xFFFFE066, 0xFFFF8FB8, 0xFFB79CFF};
        for (int i = 0; i < decoX.length; i++) {
            float x = decoX[i], y = decoY[i];
            int t = decoT[i];
            if (t == 0) {
                g.color(0xFF4F9C3B);
                float[] p = P;
                p[0] = x - 4 * u; p[1] = y;
                p[2] = x - 2.5f * u; p[3] = y - 7 * u;
                p[4] = x - 0.6f * u; p[5] = y;
                p[6] = x + 0.4f * u; p[7] = y - 9 * u;
                p[8] = x + 2 * u; p[9] = y;
                p[10] = x + 3.6f * u; p[11] = y - 6 * u;
                p[12] = x + 4.5f * u; p[13] = y;
                g.poly(p, 7);
            } else if (t <= 4) {
                g.color(fc[t - 1]);
                float s = 2.1f * u;
                g.circle(x - s, y, s);
                g.circle(x + s, y, s);
                g.circle(x, y - s, s);
                g.circle(x, y + s, s);
                g.color(0xFFFFB300);
                g.circle(x, y, s * 0.8f);
            } else {
                g.color(0xFF9AA0A6);
                g.oval(x, y, 6 * u, 3.6f * u);
                g.color(0xFFC3C8CC);
                g.oval(x - 1.5f * u, y - 1 * u, 3.5f * u, 1.8f * u);
            }
        }
    }

    // ================================================================ plots
    private void plot(Gfx g, int i) {
        float x = m.px[i], y = m.py[i], s = m.ps[i] * m.u;
        if (i >= m.plots) {
            locked(g, i, x, y, s);
            return;
        }
        float pp = m.pop[i];
        float ps = 1 + 0.18f * C.sin(pp * 3.1416f);
        g.color(0x30000000);
        g.oval(x, y + 5 * s, 48 * s * ps, 15 * s * ps);
        g.color(0xFF6B4226);
        g.oval(x, y + 2.5f * s, 45 * s * ps, 14 * s * ps);
        g.color(0xFF8E5C36);
        g.oval(x, y, 43 * s * ps, 12.5f * s * ps);
        g.color(0xFF7A4C2C);
        g.oval(x - 16 * s, y + 1 * s, 10 * s, 2.6f * s);
        g.oval(x + 16 * s, y + 1 * s, 10 * s, 2.6f * s);
        g.oval(x, y + 3 * s, 12 * s, 2.6f * s);
        g.color(0x24FFFFFF);
        g.oval(x - 12 * s, y - 5 * s, 18 * s, 3.5f * s);
        int sp = m.plotSp[i];
        if (sp < 0) {
            float a = 0.45f + 0.25f * C.sin(m.time * 4 + i);
            g.color(C.a(0xFFFFF4DD, a));
            g.rrect(x - 1.8f * s, y - 9 * s, 3.6f * s, 14 * s, 1.8f * s);
            g.rrect(x - 7 * s, y - 3.8f * s, 14 * s, 3.6f * s, 1.8f * s);
            return;
        }
        float prog = m.plotProg[i];
        boolean ready = prog >= 1;
        tree(g, sp, x, y, s, prog, m.plotGold[i] && ready, m.phase[i], m.bounce[i], m.time);
        if (!ready) {
            float bw = 54 * s, bh = 7 * s, bx = x - bw / 2, by = y + 13 * s;
            g.color(0x66000000);
            g.rrect(bx - 1.5f * s, by - 1.5f * s, bw + 3 * s, bh + 3 * s, (bh + 3 * s) / 2);
            g.color(m.rainT > 0 ? 0xFF7FD3FF : 0xFF9BE15D);
            g.rrect(bx, by, Math.max(bh, bw * prog), bh, bh / 2);
            g.color(0x40FFFFFF);
            g.rrect(bx + 1.5f * s, by + 1 * s, Math.max(0, bw * prog - 3 * s), bh * 0.35f, bh * 0.2f);
        } else {
            float bob = Math.abs(C.sin(m.time * 3.2f + m.phase[i])) * 6 * s;
            float by = y - 116 * s - bob, r = 12.5f * s;
            boolean gold = m.plotGold[i];
            if (gold) g.glow(x, by, 30 * s, 0x88FFE066);
            g.color(0x40000000);
            g.circle(x, by + 2.5f * s, r);
            g.color(gold ? 0xFFFFF3B0 : 0xFFFFFFFF);
            g.circle(x, by, r);
            P[0] = x - 5 * s; P[1] = by + r * 0.75f;
            P[2] = x + 5 * s; P[3] = by + r * 0.75f;
            P[4] = x; P[5] = by + r + 6 * s;
            g.poly(P, 3);
            coin(g, x, by, r * 0.68f);
        }
    }

    private void locked(Gfx g, int i, float x, float y, float s) {
        if (i != m.plots) {
            g.color(0x14000000);
            g.oval(x, y, 43 * s, 12.5f * s);
            return;
        }
        boolean afford = m.coins >= m.plotCost();
        float bob = afford ? Math.abs(C.sin(m.time * 3)) * 4 * s : 0;
        g.color(0x22000000);
        g.oval(x, y + 2 * s, 43 * s, 12.5f * s);
        g.color(0xFF7A4C2C);
        g.rrect(x - 2.6f * s, y - 36 * s - bob, 5.2f * s, 38 * s + bob, 2 * s);
        float bx = x - 38 * s, byy = y - 66 * s - bob, bw = 76 * s, bh = 36 * s;
        if (afford) g.glow(x, byy + bh / 2, 60 * s, 0x66FFF59D);
        g.color(0xFF7A4C2C);
        g.rrect(bx - 2 * s, byy - 2 * s, bw + 4 * s, bh + 6 * s, 7 * s);
        g.color(0xFFD9A066);
        g.rrect(bx, byy, bw, bh, 6 * s);
        g.color(0x33FFFFFF);
        g.rrect(bx + 3 * s, byy + 2 * s, bw - 6 * s, bh * 0.35f, 4 * s);
        g.color(0xFF6B3F1F);
        g.text("FOR SALE", x, byy + 13 * s, 10.5f * s, Gfx.CENTER, Gfx.DISPLAY);
        String price = Fmt.money(m.plotCost());
        float tw = g.textWidth(price, 14 * s, Gfx.DISPLAY);
        coin(g, x - tw / 2 - 2 * s, byy + 25 * s, 6 * s);
        g.color(afford ? 0xFF2E7D32 : 0xFF6B3F1F);
        g.text(price, x + 6 * s, byy + 30 * s, 14 * s, Gfx.CENTER, Gfx.DISPLAY);
    }

    // ================================================================ trees
    /** Draws a tree with its base at (x, y). {@code s} is pixels per tree unit; a full tree is ~100 units tall. */
    void tree(Gfx g, int sp, float x, float y, float s, float prog, boolean gold, float ph, float bounce, float t) {
        int[] col = gold ? Data.GOLD_COL : Data.SP_COL[sp];
        g.save();
        g.translate(x, y);
        if (prog < 0.25f) {
            sapling(g, s, prog / 0.25f, Data.SP_COL[sp]);
            g.restore();
            return;
        }
        float gs = 0.42f + 0.58f * C.ease((prog - 0.25f) / 0.75f);
        float sway = C.sin(t * 1.4f + ph) * 2.0f + C.sin(t * 2.3f + ph * 2) * 0.7f;
        if (m.rainT > 0) sway *= 1.8f;
        g.rotate(sway);
        float b = C.sin(bounce * 18) * bounce * 0.11f;
        g.scale(s * gs * (1 + b), s * gs * (1 - b));
        if (gold || Data.SP_GLOW[sp]) {
            int gc = gold ? 0x99FFE066 : C.a(col[4], 0.45f + 0.15f * C.sin(t * 2 + ph));
            g.glow(0, -66, 70, gc);
        }
        int type = Data.SP_TYPE[sp];
        int trunk = Data.SP_COL[sp][3];
        switch (type) {
            case Data.T_BIRCH: birch(g, col, trunk); break;
            case Data.T_PINE: pine(g, col, trunk); break;
            case Data.T_PALM: palm(g, col, trunk, prog >= 1 && !gold); break;
            case Data.T_BAOBAB: baobab(g, col, trunk); break;
            case Data.T_REDWOOD: redwood(g, col, trunk); break;
            case Data.T_CRYSTAL: crystal(g, col, trunk, t, ph); break;
            default: round(g, sp, col, trunk, prog, gold, t, ph); break;
        }
        g.restore();
    }

    private void sapling(Gfx g, float s, float p, int[] col) {
        if (p < 0.25f) {
            g.color(0xFF7A4C2C);
            g.oval(0, -1.5f * s, 9 * s, 4.5f * s);
            g.color(0xFF9B6A42);
            g.oval(-1.5f * s, -3 * s, 4 * s, 2 * s);
        }
        float h = (6 + 34 * p) * s;
        g.color(0xFF5E8E2C);
        g.line(0, 0, 0, -h, Math.max(1.5f * s, 2.6f * s));
        float l = (5 + 9 * p) * s;
        int lc = col[1];
        g.save();
        g.translate(0, -h);
        g.rotate(-35);
        g.color(lc);
        g.oval(-l * 0.9f, 0, l, l * 0.45f);
        g.restore();
        g.save();
        g.translate(0, -h + 1.5f * s);
        g.rotate(30);
        g.color(col[2]);
        g.oval(l * 0.9f, 0, l, l * 0.45f);
        g.restore();
    }

    private void trunk(Gfx g, int c, float wb, float wt, float h) {
        float[] p = P;
        p[0] = -wb; p[1] = 0;
        p[2] = wb; p[3] = 0;
        p[4] = wt; p[5] = -h;
        p[6] = -wt; p[7] = -h;
        g.color(c);
        g.poly(p, 4);
        g.color(0x26000000);
        p[0] = wb * 0.2f; p[1] = 0;
        p[2] = wb; p[3] = 0;
        p[4] = wt; p[5] = -h;
        p[6] = wt * 0.2f; p[7] = -h;
        g.poly(p, 4);
        g.color(0x33000000);
        g.oval(0, 0, wb * 1.7f, 2.2f);
    }

    private void round(Gfx g, int sp, int[] col, int trunk, float prog, boolean gold, float t, float ph) {
        trunk(g, trunk, 5.5f, 3.4f, 48);
        g.color(trunk);
        g.line(0, -33, -12, -50, 3.2f);
        g.line(0, -37, 11, -52, 3.2f);
        float[] L = Data.LAYOUT[Data.SP_LAYOUT[sp]];
        int n = L.length / 3;
        g.color(col[0]);
        for (int i = 0; i < n; i++) g.circle(L[i * 3], L[i * 3 + 1] + 4, L[i * 3 + 2] + 1);
        g.color(col[1]);
        for (int i = 0; i < n; i++) g.circle(L[i * 3], L[i * 3 + 1], L[i * 3 + 2]);
        g.color(col[2]);
        for (int i = 0; i < n; i++) {
            float r = L[i * 3 + 2];
            g.circle(L[i * 3] - r * 0.3f, L[i * 3 + 1] - r * 0.35f, r * 0.42f);
        }
        int ex = Data.SP_EXTRA[sp];
        float[] f = Data.FRUIT;
        if (ex == Data.X_FRUIT && prog > 0.8f && !gold) {
            float fs = C.clamp01((prog - 0.8f) * 5);
            for (int i = 0; i < 6; i++) {
                g.color(0xFF9E1B1B);
                g.circle(f[i * 2], f[i * 2 + 1] + 0.8f, 4.6f * fs);
                g.color(col[4]);
                g.circle(f[i * 2], f[i * 2 + 1], 4.3f * fs);
                g.color(0xB3FFFFFF);
                g.circle(f[i * 2] - 1.4f, f[i * 2 + 1] - 1.4f, 1.3f * fs);
            }
        } else if (ex == Data.X_PETALS && !gold) {
            g.color(col[4]);
            for (int i = 0; i < 8; i++) g.circle(f[i * 2] * 1.1f, f[i * 2 + 1] + 2, 2.6f);
        } else if (ex == Data.X_COINS && prog > 0.7f) {
            float fs = C.clamp01((prog - 0.7f) * 3.4f);
            for (int i = 0; i < 7; i++) {
                float sw = C.sin(t * 3 + i + ph) * 0.8f;
                coin(g, f[i * 2] + sw, f[i * 2 + 1], 5 * fs);
            }
        } else if (ex == Data.X_STARS) {
            for (int i = 0; i < 8; i++) {
                float a = 0.35f + 0.65f * Math.abs(C.sin(t * 2.2f + i * 1.7f + ph));
                g.color(C.a(0xFFFFFFFF, a));
                g.circle(f[i * 2] * 1.05f, f[i * 2 + 1], 1.2f + a);
            }
        } else if (ex == Data.X_EMBER && !gold) {
            for (int i = 0; i < 7; i++) {
                float a = 0.5f + 0.5f * C.sin(t * 5 + i * 2.1f + ph);
                g.color(C.a(0xFFFFE082, a));
                g.circle(f[i * 2], f[i * 2 + 1], 2.4f);
            }
        }
    }

    private void birch(Gfx g, int[] col, int trunk) {
        trunk(g, trunk, 3.6f, 2.4f, 72);
        g.color(0xFF3A3A3A);
        float[] marks = {-10, -22, -35, -47, -58};
        for (int i = 0; i < marks.length; i++) {
            float off = i % 2 == 0 ? -3.4f : 0.4f;
            g.rect(off, marks[i], 3, 1.6f);
        }
        g.color(col[0]);
        g.oval(0, -62, 20, 31);
        g.oval(-12, -52, 13, 20);
        g.oval(12, -56, 13, 22);
        g.color(col[1]);
        g.oval(0, -65, 17, 28);
        g.oval(-11, -55, 11, 17);
        g.oval(11, -59, 11, 19);
        g.color(col[2]);
        g.oval(-6, -76, 6, 11);
        g.oval(-14, -58, 4, 7);
    }

    private void pine(Gfx g, int[] col, int trunk) {
        trunk(g, trunk, 4, 3, 22);
        float[] p = P;
        for (int k = 0; k < 3; k++) {
            float base = -14 - 22 * k, w = 31 - 7 * k, apex = base - 40 + 2 * k;
            p[0] = -w; p[1] = base;
            p[2] = w; p[3] = base;
            p[4] = 0; p[5] = apex;
            g.color(col[0]);
            g.poly(p, 3);
            p[0] = -w + 2; p[1] = base - 2;
            p[2] = w * 0.1f; p[3] = base - 2;
            p[4] = 0; p[5] = apex + 3;
            g.color(col[1]);
            g.poly(p, 3);
            p[0] = -w * 0.55f; p[1] = base - 4;
            p[2] = -w * 0.25f; p[3] = base - 4;
            p[4] = -1; p[5] = apex + 8;
            g.color(C.a(col[2], 0.7f));
            g.poly(p, 3);
        }
    }

    private void redwood(Gfx g, int[] col, int trunk) {
        trunk(g, trunk, 6.5f, 3.4f, 92);
        g.color(0x33000000);
        g.line(-1.5f, -4, -1, -80, 1.2f);
        g.color(col[0]);
        g.oval(0, -60, 16, 15);
        g.oval(0, -78, 14, 14);
        g.oval(0, -95, 11, 12);
        g.oval(0, -108, 7, 8);
        g.oval(-13, -68, 9, 6);
        g.oval(13, -86, 9, 6);
        g.color(col[1]);
        g.oval(-2, -62, 13, 12);
        g.oval(-2, -80, 11, 11);
        g.oval(-1, -97, 8, 9);
        g.oval(-13, -69, 7, 4.5f);
        g.oval(12, -87, 7, 4.5f);
        g.color(col[2]);
        g.oval(-6, -66, 4, 4);
        g.oval(-5, -84, 3.5f, 3.5f);
    }

    private void palm(Gfx g, int[] col, int trunk, boolean nuts) {
        float tx = 8, ty = -84;
        for (int i = 0; i <= 10; i++) {
            float t = i / 10f, it = 1 - t;
            float x = it * it * 0 + 2 * it * t * (-14) + t * t * tx;
            float y = 2 * it * t * (-45) + t * t * ty;
            g.color(i % 2 == 0 ? trunk : C.lerp(trunk, 0xFF000000, 0.18f));
            g.oval(x, y, 5.2f - 1.6f * t, 3.6f);
        }
        float[] p = P;
        float[] ang = {-172, -145, -118, -62, -35, -8, 200};
        for (int k = 0; k < ang.length; k++) {
            float a = ang[k] * 0.017453f, len = 36;
            float ca = C.cos(a), sa = C.sin(a);
            float mx = tx + ca * len * 0.5f, my = ty + sa * len * 0.5f - 6;
            float ex = tx + ca * len, ey = ty + sa * len + 14;
            float nx = -sa * 6, ny = ca * 6;
            p[0] = tx; p[1] = ty;
            p[2] = mx + nx; p[3] = my + ny;
            p[4] = ex; p[5] = ey;
            p[6] = mx - nx; p[7] = my - ny;
            g.color(k % 2 == 0 ? col[0] : col[1]);
            g.poly(p, 4);
            g.color(C.a(col[2], 0.8f));
            g.line(tx, ty, mx, my, 1.2f);
        }
        if (nuts) {
            g.color(Data.SP_COL[6][4]);
            g.circle(tx - 3, ty + 4, 4);
            g.circle(tx + 3.5f, ty + 5, 4);
            g.circle(tx, ty + 8, 3.6f);
        }
    }

    private void baobab(Gfx g, int[] col, int trunk) {
        float[] p = P;
        p[0] = -13; p[1] = 0;
        p[2] = 13; p[3] = 0;
        p[4] = 10; p[5] = -26;
        p[6] = 6; p[7] = -50;
        p[8] = -6; p[9] = -50;
        p[10] = -10; p[11] = -26;
        g.color(trunk);
        g.poly(p, 6);
        g.color(0x22000000);
        g.line(-3, -6, -2, -44, 1.5f);
        g.line(4, -8, 3, -42, 1.5f);
        g.color(trunk);
        g.line(-4, -46, -24, -60, 3.6f);
        g.line(4, -46, 24, -62, 3.6f);
        g.line(0, -48, 0, -64, 3.6f);
        g.color(col[0]);
        g.oval(-24, -62, 17, 8);
        g.oval(24, -64, 17, 8);
        g.oval(0, -70, 23, 10);
        g.color(col[1]);
        g.oval(-24, -64, 15, 6.5f);
        g.oval(24, -66, 15, 6.5f);
        g.oval(0, -72, 21, 8.5f);
        g.color(col[2]);
        g.oval(-6, -76, 9, 3);
        g.oval(18, -69, 6, 2.4f);
    }

    private void crystal(Gfx g, int[] col, int trunk, float t, float ph) {
        trunk(g, trunk, 3.4f, 2, 46);
        g.color(trunk);
        g.line(0, -30, -13, -48, 2.4f);
        g.line(0, -34, 13, -50, 2.4f);
        float[] sh = {0, -72, 14, 30, -17, -58, 10, 22, 17, -60, 10, 22, -9, -88, 8, 17, 10, -89, 8, 17, 0, -104, 6, 13};
        float[] p = P;
        for (int i = 0; i < sh.length / 4; i++) {
            float cx = sh[i * 4], cy = sh[i * 4 + 1], w = sh[i * 4 + 2], h = sh[i * 4 + 3];
            p[0] = cx; p[1] = cy - h;
            p[2] = cx + w; p[3] = cy;
            p[4] = cx; p[5] = cy + h * 0.6f;
            p[6] = cx - w; p[7] = cy;
            g.color(col[0]);
            g.poly(p, 4);
            p[2] = cx; p[3] = cy - h;
            p[0] = cx - w; p[1] = cy;
            p[4] = cx; p[5] = cy + h * 0.6f;
            g.color(col[1]);
            g.poly(p, 3);
            float a = 0.5f + 0.5f * C.sin(t * 2.5f + i + ph);
            g.color(C.a(col[2], 0.55f + 0.45f * a));
            g.line(cx - w * 0.55f, cy - h * 0.1f, cx - 1, cy - h * 0.8f, 1.4f);
        }
    }

    // ================================================================ overlays
    private void glowPass(Gfx g) {
        float u = m.u, t = m.time;
        for (int i = 0; i < m.plots; i++) {
            int sp = m.plotSp[i];
            if (sp < 0 || m.plotProg[i] < 0.25f) continue;
            boolean gold = m.plotGold[i] && m.plotProg[i] >= 1;
            if (!gold && !Data.SP_GLOW[sp]) continue;
            int c = gold ? 0xFFFFE066 : Data.SP_COL[sp][4];
            float s = m.ps[i] * u;
            g.glow(m.px[i], m.py[i] - 60 * s, 62 * s, C.a(c, night * (0.4f + 0.1f * C.sin(t * 2 + i))));
        }
        for (int i = 0; i < flyX.length; i++) {
            float x = flyX[i] + C.sin(t * 0.7f + flyP[i]) * 40 * u, y = flyY[i] + C.sin(t * 1.1f + flyP[i] * 2) * 16 * u;
            float a = night * (0.4f + 0.6f * Math.max(0, C.sin(t * 2.4f + flyP[i] * 3)));
            g.glow(x, y, 9 * u, C.a(0xFFE6FF7A, a * 0.6f));
            g.color(C.a(0xFFF6FFB8, a));
            g.circle(x, y, 1.6f * u);
        }
    }

    private void rainFx(Gfx g) {
        float u = m.u, H = m.H, W = m.W;
        g.color(C.a(0xFF1A2440, rain * 0.12f));
        g.rect(-20 * u, -20 * u, W + 40 * u, H + 40 * u);
        g.color(C.a(0xFFCFE6FF, rain * 0.55f));
        float span = H + 40 * u;
        for (int i = 0; i < rainX.length; i++) {
            float y = (rainY[i] + m.time * 620 * u) % span - 20 * u;
            float x = rainX[i] - (y * 0.18f) % (W + 60 * u);
            if (x < -30 * u) x += W + 60 * u;
            g.line(x, y, x - 3.5f * u, y + 15 * u, 1.4f * u);
        }
    }

    private void bird(Gfx g) {
        float u = m.u, x = m.birdX, y = m.birdY, t = m.time;
        g.save();
        g.translate(x, y);
        g.scale(m.birdDir * u * 1.35f, u * 1.35f);
        g.glow(0, 0, 40, 0x77FFE680);
        float flap = C.sin(t * 16);
        float[] p = P;
        p[0] = -12; p[1] = -1;
        p[2] = -23; p[3] = -7;
        p[4] = -21; p[5] = 5;
        g.color(0xFFE0A21A);
        g.poly(p, 3);
        g.color(0xFFFFC928);
        g.oval(0, 0, 13, 8.5f);
        g.color(0xFFFFE680);
        g.oval(2, 3, 8, 4);
        g.color(0xFFFFC928);
        g.circle(11, -4, 6.5f);
        g.color(0xFF2A1B0F);
        g.circle(13, -5.5f, 1.6f);
        p[0] = 17; p[1] = -5;
        p[2] = 24; p[3] = -3;
        p[4] = 17; p[5] = -1;
        g.color(0xFFFF8A3D);
        g.poly(p, 3);
        p[0] = -4; p[1] = -2;
        p[2] = 7; p[3] = -2;
        p[4] = -8; p[5] = -2 - 16 * flap;
        g.color(0xFFE0A21A);
        g.poly(p, 3);
        g.restore();
    }

    // ================================================================ icons
    void coin(Gfx g, float cx, float cy, float r) {
        g.color(0xFFC98A12);
        g.circle(cx, cy + r * 0.14f, r);
        g.color(0xFFFFC928);
        g.circle(cx, cy, r);
        g.color(0xFFFFE27A);
        g.circle(cx, cy, r * 0.7f);
        g.color(0xFFDB9A16);
        g.text("$", cx, cy + r * 0.42f, r * 1.2f, Gfx.CENTER, Gfx.DISPLAY);
    }

    void spirit(Gfx g, float cx, float cy, float r) {
        g.glow(cx, cy, r * 2, 0x885EF2C8);
        float[] p = P;
        p[0] = cx; p[1] = cy - r * 1.15f;
        p[2] = cx + r * 0.78f; p[3] = cy + r * 0.05f;
        p[4] = cx - r * 0.78f; p[5] = cy + r * 0.05f;
        g.color(0xFF2FBF9B);
        g.poly(p, 3);
        g.circle(cx, cy + r * 0.25f, r * 0.8f);
        g.color(0xFF5EF2C8);
        g.circle(cx - r * 0.05f, cy + r * 0.18f, r * 0.62f);
        g.color(0xCCFFFFFF);
        g.circle(cx - r * 0.28f, cy - r * 0.02f, r * 0.2f);
    }

    void star(Gfx g, float cx, float cy, float r, int c) {
        float[] p = P;
        for (int i = 0; i < 10; i++) {
            float a = -1.5708f + i * 0.6283f, rr = i % 2 == 0 ? r : r * 0.45f;
            p[i * 2] = cx + C.cos(a) * rr;
            p[i * 2 + 1] = cy + C.sin(a) * rr;
        }
        g.color(c);
        g.poly(p, 10);
    }

    void gear(Gfx g, float cx, float cy, float r, int c) {
        g.color(c);
        g.save();
        g.translate(cx, cy);
        for (int i = 0; i < 8; i++) {
            g.rrect(-r * 0.2f, -r, r * 0.4f, r * 0.5f, r * 0.08f);
            g.rotate(45);
        }
        g.restore();
        g.circle(cx, cy, r * 0.72f);
    }

    void lock(Gfx g, float cx, float cy, float r) {
        g.color(0xFF8D7B66);
        g.arc(cx, cy - r * 0.25f, r * 0.5f, 180, 180, r * 0.22f);
        g.rrect(cx - r * 0.7f, cy - r * 0.2f, r * 1.4f, r * 1.05f, r * 0.2f);
        g.color(0xFFF6E3BF);
        g.circle(cx, cy + r * 0.25f, r * 0.17f);
    }

    /** Tab and upgrade icons. */
    void icon(Gfx g, int which, float cx, float cy, float r) {
        float[] p = P;
        switch (which) {
            case 0: // sprout (seeds tab)
                g.color(0xFF8E5C36);
                g.oval(cx, cy + r * 0.7f, r * 0.8f, r * 0.28f);
                g.color(0xFF7BC74D);
                g.line(cx, cy + r * 0.6f, cx, cy - r * 0.1f, r * 0.16f);
                g.save();
                g.translate(cx, cy - r * 0.1f);
                g.rotate(-35);
                g.oval(-r * 0.42f, 0, r * 0.48f, r * 0.24f);
                g.restore();
                g.save();
                g.translate(cx, cy - r * 0.25f);
                g.rotate(30);
                g.color(0xFFA6E36E);
                g.oval(r * 0.42f, 0, r * 0.52f, r * 0.26f);
                g.restore();
                break;
            case 1: // arrow up (upgrades tab)
                g.color(0xFF4CC35A);
                g.circle(cx, cy, r * 0.85f);
                p[0] = cx; p[1] = cy - r * 0.55f;
                p[2] = cx + r * 0.45f; p[3] = cy - r * 0.02f;
                p[4] = cx + r * 0.17f; p[5] = cy - r * 0.02f;
                p[6] = cx + r * 0.17f; p[7] = cy + r * 0.5f;
                p[8] = cx - r * 0.17f; p[9] = cy + r * 0.5f;
                p[10] = cx - r * 0.17f; p[11] = cy - r * 0.02f;
                p[12] = cx - r * 0.45f; p[13] = cy - r * 0.02f;
                g.color(0xFFFFFFFF);
                g.poly(p, 7);
                break;
            case 2: // trophy (goals tab)
                g.color(0xFFFFC928);
                g.rrect(cx - r * 0.5f, cy - r * 0.75f, r, r * 0.8f, r * 0.35f);
                g.arc(cx - r * 0.5f, cy - r * 0.4f, r * 0.26f, 90, 180, r * 0.14f);
                g.arc(cx + r * 0.5f, cy - r * 0.4f, r * 0.26f, -90, 180, r * 0.14f);
                g.rect(cx - r * 0.1f, cy, r * 0.2f, r * 0.4f);
                g.rrect(cx - r * 0.42f, cy + r * 0.38f, r * 0.84f, r * 0.3f, r * 0.08f);
                g.color(0xFFFFE680);
                g.rrect(cx - r * 0.32f, cy - r * 0.62f, r * 0.2f, r * 0.45f, r * 0.1f);
                break;
            case 3: // spirit seed (rebirth tab)
                spirit(g, cx, cy, r * 0.62f);
                break;
            case 10: // fertilizer bag
                g.color(0xFFC9A26B);
                g.rrect(cx - r * 0.6f, cy - r * 0.55f, r * 1.2f, r * 1.3f, r * 0.25f);
                g.color(0xFFA67C45);
                g.rect(cx - r * 0.6f, cy - r * 0.55f, r * 1.2f, r * 0.22f);
                g.color(0xFF4CAF50);
                g.save();
                g.translate(cx, cy + r * 0.15f);
                g.rotate(-30);
                g.oval(0, 0, r * 0.38f, r * 0.2f);
                g.restore();
                g.color(0xFF2E7D32);
                g.line(cx - r * 0.25f, cy + r * 0.45f, cx + r * 0.15f, cy - r * 0.05f, r * 0.08f);
                break;
            case 11: // coin stack
                for (int i = 0; i < 3; i++) {
                    float y = cy + r * 0.5f - i * r * 0.32f;
                    g.color(0xFFC98A12);
                    g.oval(cx - r * 0.15f, y + r * 0.08f, r * 0.55f, r * 0.2f);
                    g.color(0xFFFFC928);
                    g.oval(cx - r * 0.15f, y, r * 0.55f, r * 0.2f);
                }
                coin(g, cx + r * 0.35f, cy + r * 0.15f, r * 0.45f);
                break;
            case 12: // watering can
                g.color(0xFF4AA3F0);
                g.rrect(cx - r * 0.55f, cy - r * 0.3f, r * 0.85f, r * 0.85f, r * 0.15f);
                g.line(cx + r * 0.25f, cy + r * 0.25f, cx + r * 0.8f, cy - r * 0.35f, r * 0.17f);
                g.arc(cx - r * 0.12f, cy - r * 0.3f, r * 0.35f, 180, 180, r * 0.12f);
                g.color(0xFF62C2FF);
                g.circle(cx + r * 0.95f, cy - r * 0.05f, r * 0.08f);
                g.circle(cx + r * 0.85f, cy + r * 0.18f, r * 0.08f);
                g.color(0x55FFFFFF);
                g.rect(cx - r * 0.45f, cy - r * 0.2f, r * 0.15f, r * 0.6f);
                break;
            case 13: // axe
                g.color(0xFF8A5A30);
                g.save();
                g.translate(cx, cy);
                g.rotate(35);
                g.rrect(-r * 0.09f, -r * 0.8f, r * 0.18f, r * 1.6f, r * 0.08f);
                g.color(0xFFB0BEC5);
                p[0] = r * 0.05f; p[1] = -r * 0.78f;
                p[2] = r * 0.6f; p[3] = -r * 0.95f;
                p[4] = r * 0.6f; p[5] = -r * 0.2f;
                p[6] = r * 0.05f; p[7] = -r * 0.38f;
                g.poly(p, 4);
                g.color(0xFFE3EBEF);
                g.rect(r * 0.5f, -r * 0.93f, r * 0.1f, r * 0.7f);
                g.restore();
                break;
            case 14: // clover
                g.color(0xFF2E9E4F);
                g.line(cx, cy + r * 0.1f, cx + r * 0.3f, cy + r * 0.85f, r * 0.12f);
                for (int i = 0; i < 4; i++) {
                    float a = i * 1.5708f + 0.785f;
                    g.circle(cx + C.cos(a) * r * 0.34f, cy + C.sin(a) * r * 0.34f, r * 0.34f);
                }
                g.color(0xFF5FCF7E);
                g.circle(cx - r * 0.24f, cy - r * 0.24f, r * 0.14f);
                break;
            case 15: // moon
                g.color(0xFFFFE27A);
                g.circle(cx, cy, r * 0.7f);
                g.color(0xFF2E3C7E);
                g.circle(cx + r * 0.32f, cy - r * 0.2f, r * 0.58f);
                star(g, cx + r * 0.55f, cy + r * 0.5f, r * 0.2f, 0xFFFFE27A);
                break;
            default: // land sign
                g.color(0xFF7A4C2C);
                g.rect(cx - r * 0.07f, cy - r * 0.1f, r * 0.14f, r * 0.9f);
                g.color(0xFFD9A066);
                g.rrect(cx - r * 0.7f, cy - r * 0.7f, r * 1.4f, r * 0.75f, r * 0.12f);
                g.color(0xFF2E7D32);
                g.text("+", cx, cy - r * 0.12f, r * 0.8f, Gfx.CENTER, Gfx.DISPLAY);
                break;
        }
    }
}

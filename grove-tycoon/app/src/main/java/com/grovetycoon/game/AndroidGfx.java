package com.grovetycoon.game;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import com.grovetycoon.game.core.Gfx;

/** Canvas implementation of {@link Gfx}. Reuses its paints, path and rect so frames allocate nothing. */
final class AndroidGfx implements Gfx {
    Canvas c;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Typeface display, ui;
    private final Path path = new Path();
    private final RectF rf = new RectF();
    /** White radial falloff as an alpha mask; drawn tinted with the paint colour. */
    private final Bitmap glowBmp;

    private static final int GN = 24;
    private final int[] gTop = new int[GN], gBot = new int[GN];
    private final float[] gY = new float[GN], gH = new float[GN];
    private final LinearGradient[] gShader = new LinearGradient[GN];
    private int gNext;

    AndroidGfx(Typeface display, Typeface ui) {
        this.display = display;
        this.ui = ui;
        fill.setStyle(Paint.Style.FILL);
        shade.setStyle(Paint.Style.FILL);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        int n = 128;
        int[] px = new int[n * n];
        float h = n / 2f;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                float dx = (x + 0.5f - h) / h, dy = (y + 0.5f - h) / h;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                float a = d >= 1 ? 0 : (1 - d) * (1 - d) * (0.6f + 0.4f * (1 - d));
                px[y * n + x] = ((int) (a * 255) << 24);
            }
        }
        Bitmap argb = Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888);
        glowBmp = argb.extractAlpha();
        argb.recycle();
    }

    @Override public void save() { c.save(); }
    @Override public void restore() { c.restore(); }
    @Override public void translate(float x, float y) { c.translate(x, y); }
    @Override public void scale(float sx, float sy) { c.scale(sx, sy); }
    @Override public void rotate(float degrees) { c.rotate(degrees); }

    @Override
    public void clipRect(float x, float y, float w, float h) {
        c.clipRect(x, y, x + w, y + h);
    }

    @Override
    public void color(int argb) {
        fill.setColor(argb);
        stroke.setColor(argb);
        text.setColor(argb);
    }

    @Override
    public void rect(float x, float y, float w, float h) {
        c.drawRect(x, y, x + w, y + h, fill);
    }

    @Override
    public void rrect(float x, float y, float w, float h, float r) {
        r = Math.min(r, Math.min(w, h) / 2);
        rf.set(x, y, x + w, y + h);
        c.drawRoundRect(rf, r, r, fill);
    }

    @Override
    public void circle(float cx, float cy, float r) {
        if (r > 0) c.drawCircle(cx, cy, r, fill);
    }

    @Override
    public void oval(float cx, float cy, float rx, float ry) {
        rf.set(cx - rx, cy - ry, cx + rx, cy + ry);
        c.drawOval(rf, fill);
    }

    @Override
    public void poly(float[] xy, int n) {
        path.rewind();
        path.moveTo(xy[0], xy[1]);
        for (int i = 1; i < n; i++) path.lineTo(xy[i * 2], xy[i * 2 + 1]);
        path.close();
        c.drawPath(path, fill);
    }

    @Override
    public void line(float x1, float y1, float x2, float y2, float w) {
        stroke.setStrokeWidth(w);
        c.drawLine(x1, y1, x2, y2, stroke);
    }

    @Override
    public void arc(float cx, float cy, float r, float start, float sweep, float w) {
        stroke.setStrokeWidth(w);
        rf.set(cx - r, cy - r, cx + r, cy + r);
        c.drawArc(rf, start, sweep, false, stroke);
    }

    @Override
    public void strokeRRect(float x, float y, float w, float h, float r, float sw) {
        stroke.setStrokeWidth(sw);
        r = Math.min(r, Math.min(w, h) / 2);
        rf.set(x, y, x + w, y + h);
        c.drawRoundRect(rf, r, r, stroke);
    }

    @Override
    public void vgrad(float x, float y, float w, float h, int top, int bottom) {
        LinearGradient s = null;
        for (int i = 0; i < GN; i++) {
            if (gShader[i] != null && gTop[i] == top && gBot[i] == bottom && gY[i] == y && gH[i] == h) {
                s = gShader[i];
                break;
            }
        }
        if (s == null) {
            s = new LinearGradient(0, y, 0, y + h, top, bottom, Shader.TileMode.CLAMP);
            int i = gNext;
            gNext = (gNext + 1) % GN;
            gShader[i] = s;
            gTop[i] = top;
            gBot[i] = bottom;
            gY[i] = y;
            gH[i] = h;
        }
        shade.setShader(s);
        c.drawRect(x, y, x + w, y + h, shade);
    }

    @Override
    public void glow(float cx, float cy, float r, int argb) {
        if (r <= 0 || (argb >>> 24) == 0) return;
        glowPaint.setColor(argb);
        rf.set(cx - r, cy - r, cx + r, cy + r);
        c.drawBitmap(glowBmp, null, rf, glowPaint);
    }

    private void font(float size, int f, int align) {
        text.setTypeface(f == DISPLAY ? display : ui);
        text.setTextSize(size);
        text.setTextAlign(align == CENTER ? Paint.Align.CENTER : align == RIGHT ? Paint.Align.RIGHT : Paint.Align.LEFT);
    }

    @Override
    public void text(String s, float x, float y, float size, int align, int f) {
        if (size < 0.5f) return;
        font(size, f, align);
        c.drawText(s, x, y, text);
    }

    @Override
    public float textWidth(String s, float size, int f) {
        if (size < 0.5f) return 0;
        font(size, f, LEFT);
        return text.measureText(s);
    }
}

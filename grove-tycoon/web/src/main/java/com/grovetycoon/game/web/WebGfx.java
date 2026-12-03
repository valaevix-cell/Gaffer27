package com.grovetycoon.game.web;

import com.grovetycoon.game.core.Gfx;

import org.teavm.jso.JSBody;

/** {@link Gfx} on an HTML canvas. Each call goes straight to the small GT helper in the page. */
final class WebGfx implements Gfx {
    @Override public void save() { jsSave(); }
    @Override public void restore() { jsRestore(); }
    @Override public void translate(float x, float y) { jsTranslate(x, y); }
    @Override public void scale(float sx, float sy) { jsScale(sx, sy); }
    @Override public void rotate(float degrees) { jsRotate(degrees); }
    @Override public void clipRect(float x, float y, float w, float h) { jsClip(x, y, w, h); }
    @Override public void color(int argb) { jsColor(argb); }
    @Override public void rect(float x, float y, float w, float h) { jsRect(x, y, w, h); }
    @Override public void rrect(float x, float y, float w, float h, float r) { jsRRect(x, y, w, h, r); }
    @Override public void circle(float cx, float cy, float r) { jsCircle(cx, cy, r); }
    @Override public void oval(float cx, float cy, float rx, float ry) { jsOval(cx, cy, rx, ry); }

    @Override
    public void poly(float[] xy, int n) {
        jsPathStart(xy[0], xy[1]);
        for (int i = 1; i < n; i++) jsPathLine(xy[i * 2], xy[i * 2 + 1]);
        jsPathFill();
    }

    @Override public void line(float x1, float y1, float x2, float y2, float w) { jsLine(x1, y1, x2, y2, w); }
    @Override public void arc(float cx, float cy, float r, float s, float sw, float w) { jsArc(cx, cy, r, s, sw, w); }
    @Override public void strokeRRect(float x, float y, float w, float h, float r, float sw) { jsStrokeRRect(x, y, w, h, r, sw); }
    @Override public void vgrad(float x, float y, float w, float h, int top, int bottom) { jsVGrad(x, y, w, h, top, bottom); }
    @Override public void glow(float cx, float cy, float r, int argb) { jsGlow(cx, cy, r, argb); }
    @Override public void text(String s, float x, float y, float size, int align, int font) { jsText(s, x, y, size, align, font); }
    @Override public float textWidth(String s, float size, int font) { return (float) jsTextWidth(s, size, font); }

    @JSBody(script = "GT.save();") private static native void jsSave();
    @JSBody(script = "GT.restore();") private static native void jsRestore();
    @JSBody(params = {"x", "y"}, script = "GT.c.translate(x, y);") private static native void jsTranslate(float x, float y);
    @JSBody(params = {"x", "y"}, script = "GT.c.scale(x, y);") private static native void jsScale(float x, float y);
    @JSBody(params = "d", script = "GT.c.rotate(d * 0.017453292519943295);") private static native void jsRotate(float d);
    @JSBody(params = {"x", "y", "w", "h"}, script = "GT.clip(x, y, w, h);") private static native void jsClip(float x, float y, float w, float h);
    @JSBody(params = "v", script = "GT.color(v);") private static native void jsColor(int v);
    @JSBody(params = {"x", "y", "w", "h"}, script = "GT.c.fillRect(x, y, w, h);") private static native void jsRect(float x, float y, float w, float h);
    @JSBody(params = {"x", "y", "w", "h", "r"}, script = "GT.rrect(x, y, w, h, r);") private static native void jsRRect(float x, float y, float w, float h, float r);
    @JSBody(params = {"x", "y", "r"}, script = "GT.circle(x, y, r);") private static native void jsCircle(float x, float y, float r);
    @JSBody(params = {"x", "y", "rx", "ry"}, script = "GT.oval(x, y, rx, ry);") private static native void jsOval(float x, float y, float rx, float ry);
    @JSBody(params = {"x", "y"}, script = "GT.c.beginPath(); GT.c.moveTo(x, y);") private static native void jsPathStart(float x, float y);
    @JSBody(params = {"x", "y"}, script = "GT.c.lineTo(x, y);") private static native void jsPathLine(float x, float y);
    @JSBody(script = "GT.c.closePath(); GT.c.fill();") private static native void jsPathFill();
    @JSBody(params = {"a", "b", "c", "d", "w"}, script = "GT.line(a, b, c, d, w);") private static native void jsLine(float a, float b, float c, float d, float w);
    @JSBody(params = {"x", "y", "r", "s", "sw", "w"}, script = "GT.arc(x, y, r, s, sw, w);") private static native void jsArc(float x, float y, float r, float s, float sw, float w);
    @JSBody(params = {"x", "y", "w", "h", "r", "sw"}, script = "GT.srrect(x, y, w, h, r, sw);") private static native void jsStrokeRRect(float x, float y, float w, float h, float r, float sw);
    @JSBody(params = {"x", "y", "w", "h", "t", "b"}, script = "GT.vgrad(x, y, w, h, t, b);") private static native void jsVGrad(float x, float y, float w, float h, int t, int b);
    @JSBody(params = {"x", "y", "r", "v"}, script = "GT.glow(x, y, r, v);") private static native void jsGlow(float x, float y, float r, int v);
    @JSBody(params = {"s", "x", "y", "size", "a", "f"}, script = "GT.text(s, x, y, size, a, f);") private static native void jsText(String s, float x, float y, float size, int a, int f);
    @JSBody(params = {"s", "size", "f"}, script = "return GT.tw(s, size, f);") private static native double jsTextWidth(String s, float size, int f);
}

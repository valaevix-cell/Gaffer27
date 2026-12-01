package com.grovetycoon.game.web;

import com.grovetycoon.game.core.Platform;

import org.teavm.jso.JSBody;

/** Saving, sound and vibration through the page's GT helper. */
final class WebPlatform implements Platform {
    @Override public String load() { return jsLoad(); }
    @Override public void save(String data) { jsStore(data); }
    @Override public void sound(int id) { jsSound(id); }
    @Override public void haptic(int strength) { jsVibrate(strength); }
    @Override public long now() { return (long) jsNow(); }
    @Override public void backIntercept(boolean on) { }

    @JSBody(script = "return GT.load();") private static native String jsLoad();
    @JSBody(params = "d", script = "GT.store(d);") private static native void jsStore(String d);
    @JSBody(params = "i", script = "GT.sound(i);") private static native void jsSound(int i);
    @JSBody(params = "s", script = "GT.vibrate(s);") private static native void jsVibrate(int s);
    @JSBody(script = "return Date.now();") private static native double jsNow();
}

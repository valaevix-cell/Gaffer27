package com.grovetycoon.game.web;

import com.grovetycoon.game.core.Game;
import com.grovetycoon.game.core.Platform;
import com.grovetycoon.game.core.Sfx;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/** Browser entry point: the same game core as the Android app, driven by the page's GT helper. */
public final class WebMain {
    @JSFunctor
    public interface Frame extends JSObject {
        void run(double dtMs);
    }

    @JSFunctor
    public interface Touch extends JSObject {
        void run(int action, double x, double y);
    }

    @JSFunctor
    public interface Resize extends JSObject {
        void run(int w, int h);
    }

    /** 0 pause, 1 resume, 2 back, 3 wheel(arg), 4 reload from GT.load(). */
    @JSFunctor
    public interface Call extends JSObject {
        void run(int what, double arg);
    }

    @JSFunctor
    public interface Export extends JSObject {
        String get();
    }

    static final String PRIVACY = "Grove Tycoon collects no personal data. There are no ads, no accounts and no "
            + "tracking.\n\nYour progress is saved in this browser. When you play on claude.ai while signed in, it is "
            + "also kept in your own private save for this page, so it follows you between devices. Nobody else can "
            + "read it.";

    private static final WebGfx GFX = new WebGfx();
    private static final Platform PF = new WebPlatform();
    private static Game game;
    private static int width, height;
    private static int frameCount;
    private static float pending;

    private WebMain() {}

    public static void main(String[] args) {
        for (int i = 0; i < Sfx.COUNT; i++) {
            short[] s = Sfx.gen(i);
            sfxBegin(i, s.length, Sfx.RATE);
            for (int j = 0; j < s.length; j++) sfxPut(j, s[j] / 32768.0);
            sfxEnd();
        }
        boot();
        bind(new Frame() {
            @Override
            public void run(double dtMs) {
                float dt = (float) (dtMs / 1000.0);
                if (game.batterySaver()) {
                    pending += dt;
                    if ((++frameCount & 1) == 1) return;
                    dt = pending;
                }
                pending = 0;
                game.frame(GFX, dt);
            }
        }, new Touch() {
            @Override
            public void run(int action, double x, double y) {
                if (action == 9) game.extraTap((float) x, (float) y);
                else game.touch(action, (float) x, (float) y);
            }
        }, new Resize() {
            @Override
            public void run(int w, int h) {
                width = w;
                height = h;
                game.resize(w, h, 0, 0);
            }
        }, new Call() {
            @Override
            public void run(int what, double arg) {
                switch (what) {
                    case 0: game.pause(); break;
                    case 1: game.resume(); break;
                    case 2: game.back(); break;
                    case 3: game.wheel((float) arg); break;
                    default:
                        boot();
                        if (width > 0) game.resize(width, height, 0, 0);
                        game.resume();
                        break;
                }
            }
        }, new Export() {
            @Override
            public String get() {
                return game.exportSave();
            }
        });
        game.resume();
    }

    private static void boot() {
        game = new Game(PF);
        game.setPrivacyText(PRIVACY);
    }

    @JSBody(params = {"id", "n", "rate"}, script = "GT.sfxBegin(id, n, rate);")
    private static native void sfxBegin(int id, int n, int rate);

    @JSBody(params = {"i", "v"}, script = "GT.pcm[i] = v;")
    private static native void sfxPut(int i, double v);

    @JSBody(script = "GT.sfxEnd();")
    private static native void sfxEnd();

    @JSBody(params = {"f", "t", "r", "c", "e"}, script = "GT.bind(f, t, r, c, e);")
    private static native void bind(Frame f, Touch t, Resize r, Call c, Export e);
}

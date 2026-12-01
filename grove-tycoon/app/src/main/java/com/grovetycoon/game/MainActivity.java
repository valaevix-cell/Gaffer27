package com.grovetycoon.game;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;

import com.grovetycoon.game.core.Game;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

public final class MainActivity extends Activity {
    private Game game;
    private GameView view;
    private AndroidPlatform platform;
    private Object backCallback;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = w.getAttributes();
            setField(lp, "layoutInDisplayCutoutMode", 1);
            w.setAttributes(lp);
        }

        Typeface display;
        try {
            display = Typeface.createFromAsset(getAssets(), "fonts/LilitaOne-Regular.ttf");
        } catch (RuntimeException e) {
            display = Typeface.DEFAULT_BOLD;
        }
        platform = new AndroidPlatform(this);
        game = new Game(platform);
        view = new GameView(this, game, new AndroidGfx(display, Typeface.DEFAULT_BOLD));
        platform.view = view;
        view.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        view.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                int top = Math.max(in.getSystemWindowInsetTop(), cutoutTop(in));
                view.setInsets(top, in.getSystemWindowInsetBottom());
                return in;
            }
        });
        setContentView(view);
    }

    @Override
    protected void onResume() {
        super.onResume();
        game.resume();
        view.start();
    }

    @Override
    protected void onPause() {
        view.stop();
        game.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        platform.release();
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (!game.back()) super.onBackPressed();
    }

    /**
     * Android 13+ delivers back gestures through OnBackInvokedDispatcher (and only that way for apps
     * targeting Android 16). Register a callback only while a panel or dialog is open, so the
     * predictive "back to home" animation still works on the main screen. Done by reflection because
     * this project compiles against an older SDK.
     */
    void setBackIntercept(boolean on) {
        if (Build.VERSION.SDK_INT < 33) return;
        try {
            Object dispatcher = getClass().getMethod("getOnBackInvokedDispatcher").invoke(this);
            Class<?> cbClass = Class.forName("android.window.OnBackInvokedCallback");
            Class<?> dClass = Class.forName("android.window.OnBackInvokedDispatcher");
            if (on && backCallback == null) {
                backCallback = Proxy.newProxyInstance(cbClass.getClassLoader(), new Class<?>[]{cbClass},
                        new InvocationHandler() {
                            @Override
                            public Object invoke(Object proxy, Method m, Object[] args) {
                                String n = m.getName();
                                if (n.equals("onBackInvoked")) {
                                    game.back();
                                    return null;
                                }
                                if (n.equals("hashCode")) return System.identityHashCode(proxy);
                                if (n.equals("equals")) return proxy == (args != null ? args[0] : null);
                                if (n.equals("toString")) return "GroveBack";
                                return null;
                            }
                        });
                dClass.getMethod("registerOnBackInvokedCallback", int.class, cbClass).invoke(dispatcher, 0, backCallback);
            } else if (!on && backCallback != null) {
                dClass.getMethod("unregisterOnBackInvokedCallback", cbClass).invoke(dispatcher, backCallback);
                backCallback = null;
            }
        } catch (Throwable ignored) {
            // older behaviour (onBackPressed) still works
        }
    }

    private static int cutoutTop(WindowInsets in) {
        if (Build.VERSION.SDK_INT < 28) return 0;
        try {
            Object cut = WindowInsets.class.getMethod("getDisplayCutout").invoke(in);
            if (cut == null) return 0;
            return (Integer) cut.getClass().getMethod("getSafeInsetTop").invoke(cut);
        } catch (Throwable t) {
            return 0;
        }
    }

    private static void setField(Object o, String name, int value) {
        try {
            o.getClass().getField(name).setInt(o, value);
        } catch (Throwable ignored) {
            // not available on this device
        }
    }
}

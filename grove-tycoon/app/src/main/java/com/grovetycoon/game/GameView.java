package com.grovetycoon.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;

import com.grovetycoon.game.core.Game;

/** Full-screen view that runs the game loop on vsync and forwards touches. */
@SuppressLint("ViewConstructor")
final class GameView extends View implements Choreographer.FrameCallback {
    private final Game game;
    private final AndroidGfx gfx;
    private boolean running;
    private long lastNs;
    private int frame;
    private int insetTop, insetBottom;

    GameView(Context c, Game game, AndroidGfx gfx) {
        super(c);
        this.game = game;
        this.gfx = gfx;
        setHapticFeedbackEnabled(true);
        setContentDescription("Grove Tycoon");
    }

    void start() {
        if (running) return;
        running = true;
        lastNs = 0;
        Choreographer.getInstance().postFrameCallback(this);
    }

    void stop() {
        running = false;
        Choreographer.getInstance().removeFrameCallback(this);
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!running) return;
        if (!game.batterySaver() || (frame++ & 1) == 0) invalidate();
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = System.nanoTime();
        float dt = lastNs == 0 ? 1 / 60f : (now - lastNs) / 1e9f;
        lastNs = now;
        gfx.c = canvas;
        game.frame(gfx, dt);
        gfx.c = null;
    }

    void setInsets(int top, int bottom) {
        insetTop = top;
        insetBottom = bottom;
        if (getWidth() > 0) game.resize(getWidth(), getHeight(), top, bottom);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        game.resize(w, h, insetTop, insetBottom);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                game.touch(Game.DOWN, e.getX(), e.getY());
                break;
            case MotionEvent.ACTION_MOVE:
                game.touch(Game.MOVE, e.getX(0), e.getY(0));
                break;
            case MotionEvent.ACTION_POINTER_DOWN: {
                int i = e.getActionIndex();
                game.extraTap(e.getX(i), e.getY(i));
                break;
            }
            case MotionEvent.ACTION_UP:
                game.touch(Game.UP, e.getX(), e.getY());
                break;
            case MotionEvent.ACTION_CANCEL:
                game.touch(Game.CANCEL, e.getX(), e.getY());
                break;
            default:
                break;
        }
        return true;
    }
}

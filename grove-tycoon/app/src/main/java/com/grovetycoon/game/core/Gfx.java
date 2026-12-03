package com.grovetycoon.game.core;

/**
 * The small set of 2D drawing calls the game needs. Android implements it with
 * Canvas; the desktop tools implement it with Java2D so the exact same game code
 * can render store screenshots and run balance simulations.
 */
public interface Gfx {
    int LEFT = 0, CENTER = 1, RIGHT = 2;
    /** Font ids: the chunky display face, and the system UI face for small text. */
    int DISPLAY = 0, UI = 1;

    void save();
    void restore();
    void translate(float x, float y);
    void scale(float sx, float sy);
    void rotate(float degrees);
    void clipRect(float x, float y, float w, float h);

    /** Sets the colour (ARGB) used by every following fill, stroke and text call. */
    void color(int argb);

    void rect(float x, float y, float w, float h);
    void rrect(float x, float y, float w, float h, float r);
    void circle(float cx, float cy, float r);
    void oval(float cx, float cy, float rx, float ry);
    /** Fills a polygon made of the first {@code points} (x, y) pairs in {@code xy}. */
    void poly(float[] xy, int points);
    void line(float x1, float y1, float x2, float y2, float width);
    void arc(float cx, float cy, float r, float startDeg, float sweepDeg, float width);
    void strokeRRect(float x, float y, float w, float h, float r, float width);
    void vgrad(float x, float y, float w, float h, int top, int bottom);
    /** Soft radial glow: {@code argb} at the centre fading to transparent at radius r. */
    void glow(float cx, float cy, float r, int argb);

    /** Draws text with its baseline at y. */
    void text(String s, float x, float y, float size, int align, int font);
    float textWidth(String s, float size, int font);
}

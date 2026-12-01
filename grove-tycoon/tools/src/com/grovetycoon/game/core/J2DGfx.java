package com.grovetycoon.game.core;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayDeque;

/** Java2D implementation of {@link Gfx}, used only by the desktop tools (screenshots, icons). */
final class J2DGfx implements Gfx {
    private Graphics2D g;
    private final ArrayDeque<Graphics2D> stack = new ArrayDeque<Graphics2D>();
    private final Font display, ui;
    private final FontRenderContext frc = new FontRenderContext(null, true, true);
    private int argb = 0xFF000000;
    /** When set, every colour is drawn as white keeping its alpha (for monochrome icons). */
    boolean mono;

    J2DGfx(Font display, Font ui) {
        this.display = display;
        this.ui = ui;
    }

    void begin(Graphics2D g2) {
        g = g2;
        stack.clear();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setComposite(AlphaComposite.SrcOver);
    }

    private Color col(int c) {
        if (mono) c = (c & 0xFF000000) | 0xFFFFFF;
        return new Color(c, true);
    }

    public void save() {
        stack.push(g);
        g = (Graphics2D) g.create();
    }

    public void restore() {
        g.dispose();
        g = stack.pop();
    }

    public void translate(float x, float y) {
        g.translate(x, y);
    }

    public void scale(float sx, float sy) {
        g.scale(sx, sy);
    }

    public void rotate(float degrees) {
        g.rotate(Math.toRadians(degrees));
    }

    public void clipRect(float x, float y, float w, float h) {
        g.clip(new Rectangle2D.Float(x, y, w, h));
    }

    public void color(int c) {
        argb = c;
        g.setPaint(col(c));
    }

    public void rect(float x, float y, float w, float h) {
        g.fill(new Rectangle2D.Float(x, y, w, h));
    }

    public void rrect(float x, float y, float w, float h, float r) {
        r = Math.min(r, Math.min(w, h) / 2);
        g.fill(new RoundRectangle2D.Float(x, y, w, h, r * 2, r * 2));
    }

    public void circle(float cx, float cy, float r) {
        g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
    }

    public void oval(float cx, float cy, float rx, float ry) {
        g.fill(new Ellipse2D.Float(cx - rx, cy - ry, rx * 2, ry * 2));
    }

    public void poly(float[] xy, int n) {
        Path2D.Float p = new Path2D.Float();
        p.moveTo(xy[0], xy[1]);
        for (int i = 1; i < n; i++) p.lineTo(xy[i * 2], xy[i * 2 + 1]);
        p.closePath();
        g.fill(p);
    }

    public void line(float x1, float y1, float x2, float y2, float w) {
        g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(x1, y1, x2, y2));
    }

    public void arc(float cx, float cy, float r, float start, float sweep, float w) {
        g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Float(cx - r, cy - r, r * 2, r * 2, -start, -sweep, Arc2D.OPEN));
    }

    public void strokeRRect(float x, float y, float w, float h, float r, float sw) {
        g.setStroke(new BasicStroke(sw));
        r = Math.min(r, Math.min(w, h) / 2);
        g.draw(new RoundRectangle2D.Float(x, y, w, h, r * 2, r * 2));
    }

    public void vgrad(float x, float y, float w, float h, int top, int bottom) {
        g.setPaint(new GradientPaint(x, y, col(top), x, y + h, col(bottom)));
        g.fill(new Rectangle2D.Float(x, y, w, h));
        g.setPaint(col(argb));
    }

    public void glow(float cx, float cy, float r, int c) {
        if (r <= 0) return;
        Color a = col(c), b = col(c & 0x00FFFFFF);
        g.setPaint(new RadialGradientPaint(cx, cy, r, new float[]{0f, 1f}, new Color[]{a, b}));
        g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
        g.setPaint(col(argb));
    }

    private Font font(float size, int f) {
        return (f == DISPLAY ? display : ui).deriveFont(size);
    }

    public void text(String s, float x, float y, float size, int align, int f) {
        if (size <= 0.5f) return;
        Font fo = font(size, f);
        g.setFont(fo);
        float w = (float) fo.getStringBounds(s, frc).getWidth();
        if (align == CENTER) x -= w / 2;
        else if (align == RIGHT) x -= w;
        g.drawString(s, x, y);
    }

    public float textWidth(String s, float size, int f) {
        if (size <= 0.5f) return 0;
        return (float) font(size, f).getStringBounds(s, frc).getWidth();
    }
}

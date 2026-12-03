package com.grovetycoon.game.core;

import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Renders launcher icons and store graphics with the game's own tree renderer. */
final class Icons {
    private Icons() {}

    static void all(File out, File store, J2DGfx g) throws Exception {
        Game m = Shots.game(1080, 1920, 0, 0);
        String[] dn = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        float[] ds = {1, 1.5f, 2, 3, 4};
        for (int i = 0; i < dn.length; i++) {
            File dir = new File(out, "res/mipmap-" + dn[i]);
            dir.mkdirs();
            float d = ds[i];
            int s108 = Math.round(108 * d), s48 = Math.round(48 * d);

            BufferedImage img = argb(s108);
            Graphics2D g2 = begin(g, img);
            fg(g, m, d);
            g2.dispose();
            ImageIO.write(img, "png", new File(dir, "ic_launcher_foreground.png"));

            img = argb(s108);
            g2 = begin(g, img);
            bg(g, d);
            g2.dispose();
            ImageIO.write(img, "png", new File(dir, "ic_launcher_background.png"));

            img = argb(s108);
            g2 = begin(g, img);
            g.mono = true;
            fg(g, m, d);
            g.mono = false;
            g2.dispose();
            ImageIO.write(img, "png", new File(dir, "ic_launcher_monochrome.png"));

            img = argb(s48);
            g2 = begin(g, img);
            g2.setClip(new RoundRectangle2D.Float(0, 0, s48, s48, s48 * 0.44f, s48 * 0.44f));
            full(g, m, s48);
            g2.dispose();
            ImageIO.write(img, "png", new File(dir, "ic_launcher.png"));
        }
        store.mkdirs();
        BufferedImage icon = new BufferedImage(512, 512, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = begin(g, icon);
        full(g, m, 512);
        g2.dispose();
        ImageIO.write(icon, "png", new File(store, "icon-512.png"));

        BufferedImage fgImg = new BufferedImage(1024, 500, BufferedImage.TYPE_INT_RGB);
        g2 = begin(g, fgImg);
        feature(g, m);
        g2.dispose();
        ImageIO.write(fgImg, "png", new File(store, "feature-graphic.png"));
        System.out.println("icons and store graphics written");
    }

    private static BufferedImage argb(int s) {
        return new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
    }

    private static Graphics2D begin(J2DGfx g, BufferedImage img) {
        Graphics2D g2 = img.createGraphics();
        g.begin(g2);
        return g2;
    }

    /** The visible 72dp middle of the adaptive icon, scaled to a square of {@code px}. */
    private static void full(J2DGfx g, Game m, int px) {
        float d = px / 72f;
        g.save();
        g.translate(-18 * d, -18 * d);
        bg(g, d);
        fg(g, m, d);
        g.restore();
    }

    static void bg(J2DGfx g, float d) {
        float s = 108 * d;
        g.vgrad(0, 0, s, s, 0xFF3FB4F0, 0xFFBDEBFF);
        g.glow(80 * d, 30 * d, 34 * d, 0x99FFF3B0);
        g.color(0xFFFFF0A8);
        g.circle(80 * d, 30 * d, 8 * d);
        g.color(0xFF8FD16B);
        g.oval(20 * d, 104 * d, 60 * d, 26 * d);
        g.color(0xFF79C257);
        g.oval(92 * d, 102 * d, 56 * d, 24 * d);
        g.color(0xFF5FAE45);
        g.rect(0, 92 * d, s, s - 92 * d);
        g.color(0xFF6CBD4F);
        g.oval(54 * d, 92 * d, 70 * d, 9 * d);
    }

    static void fg(J2DGfx g, Game m, float d) {
        g.color(0x40000000);
        g.oval(54 * d, 83 * d, 24 * d, 6 * d);
        g.color(0xFF6B4226);
        g.oval(54 * d, 81 * d, 22 * d, 6 * d);
        g.color(0xFF8E5C36);
        g.oval(54 * d, 80 * d, 20 * d, 5 * d);
        m.draw.tree(g, 12, 54 * d, 80 * d, 0.47f * d, 1, false, 0, 0, 0);
        m.draw.coin(g, 75 * d, 77 * d, 5.5f * d);
        m.draw.coin(g, 34 * d, 79 * d, 4.5f * d);
    }

    private static void feature(J2DGfx g, Game m) {
        int W = 1024, H = 500;
        g.vgrad(0, 0, W, H, 0xFF3FA9EE, 0xFFCDEFFF);
        g.glow(860, 90, 190, 0x99FFF3B0);
        g.color(0xFFFFE27A);
        g.circle(860, 90, 46);
        cloud(g, 150, 80, 1.3f);
        cloud(g, 640, 60, 1.0f);
        g.color(0xFF9ED3AE);
        g.oval(220, 360, 360, 90);
        g.oval(820, 350, 330, 100);
        g.color(0xFF7CC35B);
        g.oval(520, 395, 560, 90);
        g.vgrad(0, 380, W, H - 380, 0xFF8ACF63, 0xFF5BA343);
        int[] sp = {4, 9, 12, 5, 11, 3};
        float[] xs = {95, 265, 512, 760, 930, 395};
        float[] sc = {1.35f, 1.45f, 1.85f, 1.45f, 1.4f, 1.2f};
        float[] by = {455, 470, 488, 470, 455, 440};
        int[] order = {5, 0, 4, 1, 3, 2};
        for (int k : order) {
            g.color(0xFF6B4226);
            g.oval(xs[k], by[k] + 3, 46 * sc[k] / 1.4f, 13 * sc[k] / 1.4f);
            g.color(0xFF8E5C36);
            g.oval(xs[k], by[k], 42 * sc[k] / 1.4f, 11 * sc[k] / 1.4f);
            m.draw.tree(g, sp[k], xs[k], by[k], sc[k], 1, k == 1, k * 1.7f, 0, 0.3f);
        }
        float[][] coins = {{380, 300, 13}, {640, 250, 15}, {700, 330, 11}, {330, 230, 10}, {590, 180, 9}};
        for (float[] c : coins) m.draw.coin(g, c[0], c[1], c[2]);
        String title = "Grove Tycoon";
        float size = 104;
        float tx = W / 2f, ty = 150;
        g.color(0x55000000);
        g.text(title, tx, ty + 9, size, Gfx.CENTER, Gfx.DISPLAY);
        g.color(0xFF2E5E1E);
        for (int i = 0; i < 16; i++) {
            float a = i * 0.3927f;
            g.text(title, tx + C.cos(a) * 6, ty + C.sin(a) * 6, size, Gfx.CENTER, Gfx.DISPLAY);
        }
        g.color(0xFFFFFFFF);
        g.text(title, tx, ty, size, Gfx.CENTER, Gfx.DISPLAY);
        g.color(0xFFFFE066);
        g.save();
        g.clipRect(0, ty - 30, W, 40);
        g.text(title, tx, ty, size, Gfx.CENTER, Gfx.DISPLAY);
        g.restore();
        String sub = "Plant. Grow. Get rich.";
        float sw = g.textWidth(sub, 34, Gfx.DISPLAY) + 50;
        g.color(0xCC2E5E1E);
        g.rrect(tx - sw / 2, ty + 22, sw, 50, 25);
        g.color(0xFFFFFFFF);
        g.text(sub, tx, ty + 58, 34, Gfx.CENTER, Gfx.DISPLAY);
    }

    private static void cloud(J2DGfx g, float x, float y, float s) {
        g.color(0xF2FFFFFF);
        g.circle(x, y, 26 * s);
        g.circle(x - 28 * s, y + 8 * s, 19 * s);
        g.circle(x + 28 * s, y + 8 * s, 20 * s);
        g.circle(x - 8 * s, y - 14 * s, 20 * s);
        g.rrect(x - 44 * s, y + 4 * s, 88 * s, 22 * s, 11 * s);
    }
}

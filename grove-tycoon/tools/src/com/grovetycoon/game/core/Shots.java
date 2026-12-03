package com.grovetycoon.game.core;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Desktop tool (not shipped): renders the real game to PNGs for testing and the store
 * listing, draws the launcher icons, and runs a bot to check game balance.
 *
 * Usage: Shots shots|icons|sim <outDir> <fontFile>
 */
public final class Shots {
    static final class Mem implements Platform {
        String data;
        long clock = 1_800_000_000_000L;
        int sounds;

        public String load() { return data; }
        public void save(String d) { data = d; }
        public void sound(int id) { sounds++; }
        public void haptic(int s) { }
        public long now() { return clock; }
        public void backIntercept(boolean on) { }
    }

    static J2DGfx gfx;

    public static void main(String[] a) throws Exception {
        String mode = a[0];
        File out = new File(a[1]);
        out.mkdirs();
        Font display = Font.createFont(Font.TRUETYPE_FONT, new File(a[2]));
        Font ui = new Font("Inter", Font.BOLD, 12);
        gfx = new J2DGfx(display, ui);
        if (mode.equals("shots")) shots(out);
        else if (mode.equals("icons")) Icons.all(out, new File(a[3]), gfx);
        else if (mode.equals("sim")) {
            sim(Double.parseDouble(a.length > 3 ? a[3] : "3"), a.length > 4 ? Float.parseFloat(a[4]) : 3f);
            sim(Double.parseDouble(a.length > 3 ? a[3] : "3"), 0f);
            saveLoadCheck();
        }
    }

    static Game game(int w, int h, float top, float bot) {
        Mem p = new Mem();
        Game m = new Game(p);
        m.resume();
        m.resize(w, h, top, bot);
        return m;
    }

    static void run(Game m, float sec) {
        for (float t = 0; t < sec; t += 1 / 60f) m.update(1 / 60f);
    }

    static void png(Game m, File dir, String name) throws Exception {
        BufferedImage img = new BufferedImage(m.W, m.H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        gfx.begin(g2);
        m.frame(gfx, 1e-4f);
        g2.dispose();
        ImageIO.write(img, "png", new File(dir, name));
        System.out.println("wrote " + name);
    }

    static void settle(Game m) {
        run(m, 0.6f);
        m.ui.clearToast();
        m.fx.clear();
    }

    static void tap(Game m, float x, float y) {
        m.touch(Game.DOWN, x, y);
        m.touch(Game.UP, x, y);
    }

    static void tab(Game m, int k) {
        tap(m, m.ox + m.cw * (k + 0.5f) / 4, m.navY + 30 * m.u);
        run(m, 0.6f);
    }

    static void midGame(Game m) {
        m.coins = 1.84e6;
        m.runEarned = 2.4e6;
        m.totalEarned = 3.1e6;
        m.unlocked = 7;
        m.maxSpecies = 7;
        m.selected = 6;
        m.plots = 10;
        m.maxPlots = 10;
        m.upLv[0] = 8;
        m.upLv[1] = 10;
        m.upLv[2] = 5;
        m.upLv[4] = 3;
        m.harvested = 1830;
        m.golden = 41;
        m.taps = 5200;
        int[] sp = {3, 4, 5, 6, 2, 1, 0, 4, 3, 5};
        float[] pr = {1, 0.62f, 1, 0.8f, 1, 0.35f, 1, 0.12f, 0.9f, 1};
        for (int i = 0; i < sp.length; i++) {
            m.plotSp[i] = sp[i];
            m.plotProg[i] = pr[i];
        }
        m.plotGold[2] = true;
        m.questIdx = 17;
        m.dayT = 0.28f;
        m.rainNext = m.boomNext = m.birdNext = 9999;
        m.time = 3;
    }

    static void lateGame(Game m) {
        m.coins = 4.2e12;
        m.runEarned = 6.1e12;
        m.totalEarned = 9.8e13;
        m.unlocked = 13;
        m.maxSpecies = 13;
        m.selected = 12;
        m.plots = 12;
        m.maxPlots = 12;
        m.seeds = 37;
        m.rebirths = 3;
        for (int i = 0; i < Data.UP_N; i++) m.upLv[i] = Math.min(Data.UP_MAX[i], 12);
        int[] sp = {9, 10, 11, 12, 9, 10, 11, 12, 8, 7, 6, 12};
        float[] pr = {1, 0.7f, 1, 1, 0.55f, 1, 0.85f, 1, 1, 0.4f, 1, 0.9f};
        for (int i = 0; i < sp.length; i++) {
            m.plotSp[i] = sp[i];
            m.plotProg[i] = pr[i];
        }
        m.plotGold[3] = true;
        m.questIdx = 30;
        m.questTarget = 2e14;
        m.questBase = m.totalEarned;
        m.dayT = 0.8f;
        m.rainNext = m.boomNext = m.birdNext = 9999;
        m.upLv[Data.UP_CREW] = 0;
        m.time = 7;
    }

    static void shots(File dir) throws Exception {
        int W = 1080, H = 1920;
        float top = 66, bot = 44;

        Game m = game(W, H, top, bot);
        run(m, 0.6f);
        png(m, dir, "t00-intro.png");
        run(m, 2.0f);
        png(m, dir, "t01-fresh.png");
        tap(m, m.px[1], m.py[1] - 20);
        run(m, 1.2f);
        for (int i = 0; i < 6; i++) {
            tap(m, m.px[1], m.py[1] - 60);
            run(m, 0.1f);
        }
        png(m, dir, "t02-first-tree.png");

        m = game(W, H, top, bot);
        midGame(m);
        m.startQuest();
        settle(m);
        run(m, 0.4f);
        tap(m, m.px[6], m.py[6] - 60 * m.u);
        run(m, 0.12f);
        tap(m, m.px[4], m.py[4] - 60 * m.u);
        run(m, 0.3f);
        png(m, dir, "s1-grove.png");
        tab(m, 0);
        png(m, dir, "s3-seeds.png");
        tab(m, 1);
        png(m, dir, "s4-upgrades.png");
        tab(m, 2);
        png(m, dir, "t03-goals.png");
        tab(m, 3);
        png(m, dir, "t04-rebirth.png");
        tap(m, m.ox + m.cw - 31 * m.u, m.insTop + 31 * m.u);
        run(m, 0.6f);
        png(m, dir, "t05-settings.png");

        m = game(W, H, top, bot);
        lateGame(m);
        m.startQuest();
        settle(m);
        run(m, 1.5f);
        tap(m, m.px[3], m.py[3] - 60 * m.u);
        run(m, 0.25f);
        png(m, dir, "s2-night.png");

        m = game(W, H, top, bot);
        midGame(m);
        m.startQuest();
        settle(m);
        m.dayT = 0.12f;
        m.rainT = 18;
        m.draw.rain = 1;
        m.boomSp = 4;
        m.boomT = 31;
        m.birdOn = true;
        m.birdDir = 1;
        m.birdX = m.W * 0.36f;
        m.birdY = m.horizon - 36 * m.u;
        m.birdNext = 9999;
        run(m, 0.5f);
        png(m, dir, "s5-rain-bird.png");
        tap(m, m.birdX, m.birdY);
        run(m, 0.35f);
        png(m, dir, "t06-bird-caught.png");

        m = game(W, H, top, bot);
        midGame(m);
        m.upLv[Data.UP_CREW] = 3;
        m.startQuest();
        settle(m);
        ((Mem) m.pf).clock += 3_600_000L * 3;
        m.resume();
        run(m, 0.5f);
        png(m, dir, "t07-welcome.png");

        m = game(2560, 1600, 60, 0);
        midGame(m);
        m.startQuest();
        settle(m);
        run(m, 0.5f);
        png(m, dir, "t08-tablet.png");
        tab(m, 0);
        png(m, dir, "t09-tablet-seeds.png");

        m = game(720, 1280, 50, 96);
        midGame(m);
        m.startQuest();
        settle(m);
        run(m, 0.5f);
        png(m, dir, "t10-small.png");
        tab(m, 1);
        png(m, dir, "t11-small-upgrades.png");

        store(dir, "s1-grove.png", "Grow your own grove", "Plant, water and harvest for coins", 0xFF3FAE5A, "store-1.png");
        store(dir, "s2-night.png", "Unlock 13 magical trees", "From humble oaks to cosmic money trees", 0xFF3A2E8C, "store-2.png");
        store(dir, "s5-rain-bird.png", "Catch golden birds", "Rain showers, price booms and lucky bonuses", 0xFF2F7FCC, "store-3.png");
        store(dir, "s3-seeds.png", "Build a tree empire", "Better seeds, more land, bigger profits", 0xFFE0881F, "store-4.png");
        store(dir, "s4-upgrades.png", "Upgrade everything", "Hire a crew and earn while you're away", 0xFF7B4FD6, "store-5.png");

        m = game(1080, 2400, 90, 60);
        midGame(m);
        m.startQuest();
        settle(m);
        png(m, dir, "t13-tall.png");

        m = game(2400, 1080, 0, 0);
        lateGame(m);
        m.startQuest();
        settle(m);
        run(m, 0.5f);
        png(m, dir, "t12-landscape-phone.png");
    }

    /** A 1080x1920 store screenshot: caption on top, the game screenshot framed below. */
    static void store(File dir, String src, String title, String sub, int bg, String out) throws Exception {
        BufferedImage shot = ImageIO.read(new File(dir, src));
        BufferedImage img = new BufferedImage(1080, 1920, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        gfx.begin(g2);
        J2DGfx g = gfx;
        g.vgrad(0, 0, 1080, 1920, bg, C.lerp(bg, 0xFF000000, 0.45f));
        g.glow(540, 160, 520, 0x33FFFFFF);
        g.color(0x40000000);
        g.text(title, 540, 168, 88, Gfx.CENTER, Gfx.DISPLAY);
        g.color(0xFFFFFFFF);
        g.text(title, 540, 160, 88, Gfx.CENTER, Gfx.DISPLAY);
        g.color(0xDDFFFFFF);
        g.text(sub, 540, 232, 40, Gfx.CENTER, Gfx.UI);
        float s = 0.8f, w = 1080 * s, h = 1920 * s, x = (1080 - w) / 2, y = 300;
        g.color(0x55000000);
        g.rrect(x - 6, y + 14, w + 12, h + 12, 64);
        g.color(0xFF15151A);
        g.rrect(x - 16, y - 16, w + 32, h + 60, 70);
        g2.setClip(new java.awt.geom.RoundRectangle2D.Float(x, y, w, h + 40, 108, 108));
        g2.drawImage(shot, (int) x, (int) y, (int) w, (int) h, null);
        g2.dispose();
        ImageIO.write(img, "png", new File(dir, out));
        System.out.println("wrote " + out);
    }

    // ================================================================ balance bot
    static void sim(double hours, float tapRate) {
        Game m = game(1080, 1920, 60, 40);
        System.out.println("\n=== bot: " + (tapRate > 0 ? tapRate + " taps/s" : "idle (no taps)") + " ===");
        double t = 0, dt = 0.1, tapAcc = 0, shopAcc = 0;
        int lastUnlocked = m.unlocked, lastPlots = m.plots;
        boolean rebirthSeen = false;
        int rebirthsDone = 0;
        double runStart = 0;
        while (t < hours * 3600) {
            m.update((float) dt);
            t += dt;
            tapAcc += dt * tapRate;
            while (tapAcc >= 1) {
                tapAcc -= 1;
                int best = -1;
                for (int i = 0; i < m.plots; i++) {
                    if (m.plotSp[i] < 0) { best = i; break; }
                    if (m.plotProg[i] >= 1) { best = i; break; }
                    if (best < 0 || m.plotProg[i] > m.plotProg[best]) best = i;
                }
                if (best >= 0) {
                    m.cool[best] = 0;
                    m.tapPlot(best, false);
                }
            }
            if (tapRate <= 0) {
                for (int i = 0; i < m.plots; i++) {
                    if (m.plotSp[i] < 0) m.tapPlot(i, false);
                }
            }
            shopAcc += dt;
            if (shopAcc >= 1) {
                shopAcc = 0;
                if (m.questDone()) m.claimQuest();
                shop(m, tapRate > 0);
                if (tapRate <= 0 && m.upLv[Data.UP_CREW] == 0) {
                    for (int i = 0; i < m.plots; i++) if (m.plotSp[i] >= 0 && m.plotProg[i] >= 1) m.tapPlot(i, false);
                }
            }
            if (m.unlocked != lastUnlocked) {
                System.out.printf("%8s  run %-8s unlock %-15s coins/s %s%n", Fmt.time(t), Fmt.time(t - runStart),
                        Data.SP_NAME[m.unlocked - 1], Fmt.rate(m.incomeRate()));
                lastUnlocked = m.unlocked;
            }
            if (m.plots != lastPlots) lastPlots = m.plots;
            if (!rebirthSeen && m.runEarned >= Game.REBIRTH_MIN) {
                rebirthSeen = true;
                System.out.printf("%8s  run %-8s rebirth possible%n", Fmt.time(t), Fmt.time(t - runStart));
            }
            if (t - runStart > 600 && m.rebirthGain() >= Math.max(3, m.seeds)) {
                int g = m.rebirthGain();
                m.rebirth();
                rebirthsDone++;
                runStart = t;
                lastUnlocked = m.unlocked;
                lastPlots = m.plots;
                rebirthSeen = false;
                System.out.printf("%8s  REBIRTH #%d  +%d seeds (total %d)%n", Fmt.time(t), rebirthsDone, g, m.seeds);
            }
        }
        System.out.printf("end: %s coins, total earned %s, unlocked %d, plots %d, ups %s, quest %d, ach %d%n",
                Fmt.money(m.coins), Fmt.money(m.totalEarned), m.unlocked, m.plots,
                java.util.Arrays.toString(m.upLv), m.questIdx, m.achCount());
    }

    static void shop(Game m, boolean active) {
        for (int guard = 0; guard < 50; guard++) {
            double best = Double.MAX_VALUE;
            int what = -1;
            if (m.unlocked < Data.SP_N && Data.SP_UNLOCK[m.unlocked] < best) {
                best = Data.SP_UNLOCK[m.unlocked];
                what = 100;
            }
            if (m.plots < Game.PLOTS && m.plotCost() < best) {
                best = m.plotCost();
                what = 200;
            }
            for (int k = 0; k < Data.UP_N; k++) {
                if (!active && k == Data.UP_CAN) continue;
                if (m.upLv[k] >= Data.UP_MAX[k]) continue;
                double c = m.upCost(k) * (k == Data.UP_NIGHT ? 4 : 1);
                if (c < best) {
                    best = c;
                    what = k;
                }
            }
            if (what < 0 || m.coins < best) return;
            if (what == 100) m.unlockSpecies(m.unlocked);
            else if (what == 200) m.buyPlot();
            else if (!m.buyUpgrade(what)) return;
        }
    }

    static void saveLoadCheck() {
        Game a = game(1080, 1920, 60, 40);
        midGame(a);
        a.seeds = 5;
        a.save();
        String s = ((Mem) a.pf).data;
        Mem p = new Mem();
        p.data = s;
        Game b = new Game(p);
        boolean ok = b.coins == a.coins && b.unlocked == a.unlocked && b.plots == a.plots && b.seeds == a.seeds
                && b.upLv[1] == a.upLv[1] && b.plotSp[4] == a.plotSp[4] && b.plotGold[2] == a.plotGold[2]
                && b.questIdx == a.questIdx;
        System.out.println("\nsave/load round trip: " + (ok ? "OK" : "MISMATCH") + " (" + s.length() + " bytes)");
        p.data = "garbage\nno=equals\ncoins=notanumber\nfield=1,2";
        Game c = new Game(p);
        System.out.println("corrupt save handled: coins=" + c.coins + " plots=" + c.plots);
    }
}

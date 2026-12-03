package com.grovetycoon.game.core;

/** HUD, panels, dialogs and touch handling, drawn immediate-mode on top of the world. */
final class Ui {
    static final int P_NONE = 0, P_SEEDS = 1, P_UPG = 2, P_GOALS = 3, P_REBIRTH = 4, P_SETTINGS = 5;
    static final int M_NONE = 0, M_REBIRTH = 1, M_RESET = 2, M_WELCOME = 3, M_PRIVACY = 4, M_HELP = 5;
    static final int GREEN = 0xFF3E9F4C, RED = 0xFFD9443F, GOLD = 0xFFE09A00, BLUE = 0xFF2F7FCC,
            ORANGE = 0xFFE0661F, PURPLE = 0xFF7B4FD6;

    private static final int B_GREEN = 0xFF4CC35A, B_BLUE = 0xFF4AA3F0, B_GOLD = 0xFFFFB82E, B_RED = 0xFFEF5350,
            B_PURPLE = 0xFF9C6BFF, B_GREY = 0xFF9E9483;
    private static final int INK = 0xFF4A2E1A, INK2 = 0xFF7A5B3E, CARD = 0xFFF6E3BF, SHEET = 0xFFFFF4DD;

    private static final int ID_BG = 1, ID_GEAR = 2, ID_QUEST = 3, ID_CLOSE = 4, ID_CLAIM = 5, ID_REBIRTH = 6,
            ID_PLOT = 7, ID_MOK = 8, ID_MCANCEL = 9, ID_TAB = 10, ID_SEED = 100, ID_UPG = 200, ID_SET = 300;
    private static final String[] TABS = {"Seeds", "Upgrades", "Goals", "Rebirth"};
    private static final String[] TITLES = {"", "Seeds", "Upgrades", "Goals", "Rebirth", "Settings"};

    private final Game m;
    int panel, modal;
    private int shown;
    private float panelA, modalA;
    float flash;
    private int shownModal;
    private float intro = 2.4f;
    String privacyText;

    private String toastS;
    private int toastC;
    private float toastT;

    private String mTitle = "", mBody = "", mBig, mFoot, mOk = "OK", mCancel;
    private int mColor = GREEN, mOkColor = B_GREEN;

    // touch
    private int pressId = -1, lastPlot = -1;
    private float downY, lastY;
    private long lastMoveNs;
    private boolean fieldDrag, listTouch, scrolling, backOn;
    private float scroll, scrollV, scrollMax, panelTop, listTop, listBot;

    // hit zones for this frame
    private static final int ZMAX = 96;
    private int zn;
    private final float[] zx = new float[ZMAX], zy = new float[ZMAX], zw = new float[ZMAX], zh = new float[ZMAX];
    private final int[] zid = new int[ZMAX];
    private boolean clipZones;

    // word-wrap cache
    private final String[] wKey = new String[6];
    private final float[] wW = new float[6];
    private final String[][] wLines = new String[6][];
    private int wNext;

    Ui(Game m) {
        this.m = m;
    }

    // ================================================================ state
    void clearToast() {
        toastT = 0;
    }

    void toast(String s, int c) {
        toastS = s;
        toastC = c;
        toastT = 2.6f;
    }

    private void open(int p) {
        if (panel == p) {
            close();
            return;
        }
        panel = p;
        shown = p;
        scroll = 0;
        scrollV = 0;
        m.sound(Sfx.OPEN);
        m.haptic(0);
    }

    private void close() {
        if (panel == P_NONE) return;
        panel = P_NONE;
        m.sound(Sfx.OPEN);
    }

    private void openModal(int which) {
        modal = which;
        shownModal = which;
        mBig = null;
        mFoot = null;
        mCancel = null;
        mOk = "OK";
        mOkColor = B_GREEN;
        mColor = GREEN;
        switch (which) {
            case M_REBIRTH: {
                int gain = m.rebirthGain();
                mTitle = "Rebirth?";
                mColor = PURPLE;
                mBody = "You'll gain " + gain + " Spirit Seed" + (gain == 1 ? "" : "s") + " (+" + (gain * 10)
                        + "% income, forever).\n\nCoins, land, seeds and upgrades will reset. Spirit Seeds, "
                        + "achievements and quests are kept.";
                mOk = "REBIRTH";
                mOkColor = B_PURPLE;
                mCancel = "CANCEL";
                break;
            }
            case M_RESET:
                mTitle = "Reset everything?";
                mColor = RED;
                mBody = "This deletes ALL progress, including Spirit Seeds and achievements. It can't be undone.";
                mOk = "RESET";
                mOkColor = B_RED;
                mCancel = "CANCEL";
                break;
            case M_PRIVACY:
                mTitle = "Privacy";
                mColor = BLUE;
                mBody = privacyText != null ? privacyText
                        : "Grove Tycoon collects no personal data. There are no ads, no accounts and no tracking, "
                        + "and the game never connects to the internet.\n\nYour progress is saved only on this "
                        + "device (and in your phone's own backup, if you have that turned on).";
                break;
            case M_HELP:
                mTitle = "How to play";
                mColor = GREEN;
                mBody = "Tap an empty plot to plant the selected seed.\n\nTap growing trees to water them, and "
                        + "tap or swipe across ready trees to harvest them for coins.\n\nSpend coins on better "
                        + "seeds, more land and upgrades. Hire a Lumberjack Crew to harvest for you, even while "
                        + "you're away.\n\nCatch the golden bird for a bonus. Once you've earned $1M in a run, "
                        + "rebirth for Spirit Seeds that boost income forever.";
                mOk = "GOT IT";
                break;
            default:
                break;
        }
        m.sound(Sfx.OPEN);
    }

    void welcome(double away, double earned, long count) {
        if (away < 60 && earned <= 0) return;
        openModal(M_WELCOME);
        mTitle = "Welcome back!";
        mColor = GREEN;
        StringBuilder b = new StringBuilder("You were away for ").append(Fmt.time(away)).append('.');
        if (earned > 0) {
            b.append("\nYour Lumberjack Crew harvested ").append(Fmt.num(count)).append(" tree")
                    .append(count == 1 ? "" : "s").append(" and earned:");
            mBig = Fmt.money(earned);
        } else if (m.upLv[Data.UP_CREW] == 0) {
            b.append("\nYour trees kept growing. Hire a Lumberjack Crew to earn coins while you're away!");
        } else {
            b.append("\nYour trees kept growing while you were gone.");
        }
        if (m.upLv[Data.UP_CREW] > 0 && away > m.offlineCap()) {
            mFoot = "Offline earnings stop after " + (int) (m.offlineCap() / 3600)
                    + "h. Upgrade Night Shift to earn for longer.";
        }
        mBody = b.toString();
        mOk = earned > 0 ? "COLLECT" : "LET'S GO";
    }

    boolean back() {
        if (modal != M_NONE) {
            click(modal == M_WELCOME ? ID_MOK : ID_MCANCEL, m.W / 2f, m.H / 2f);
            return true;
        }
        if (panel != P_NONE) {
            close();
            return true;
        }
        return false;
    }

    void update(float dt) {
        panelA = approach(panelA, panel != P_NONE ? 1 : 0, dt * 5.5f);
        if (panel == P_NONE && panelA == 0) shown = P_NONE;
        modalA = approach(modalA, modal != M_NONE ? 1 : 0, dt * 7f);
        toastT -= dt;
        intro = Math.max(0, intro - dt);
        flash = Math.max(0, flash - dt * 1.4f);
        if (!listTouch) {
            scroll += scrollV * dt;
            scrollV *= (float) Math.exp(-dt * 3.2f);
            if (Math.abs(scrollV) < 5) scrollV = 0;
        }
        if (scroll > scrollMax) {
            scroll = scrollMax;
            scrollV = 0;
        }
        if (scroll < 0) {
            scroll = 0;
            scrollV = 0;
        }
        boolean want = panel != P_NONE || modal != M_NONE;
        if (want != backOn) {
            backOn = want;
            m.pf.backIntercept(want);
        }
    }

    private static float approach(float v, float target, float step) {
        if (v < target) return Math.min(target, v + step);
        return Math.max(target, v - step);
    }

    // ================================================================ input
    void touch(int action, float x, float y) {
        float u = m.u;
        switch (action) {
            case Game.DOWN: {
                downY = lastY = y;
                lastMoveNs = System.nanoTime();
                scrolling = false;
                fieldDrag = false;
                listTouch = false;
                pressId = hit(x, y);
                if (modal != M_NONE) return;
                if (panel != P_NONE && y >= listTop && y <= listBot && pressId != ID_CLOSE && pressId < ID_TAB
                        || panel != P_NONE && pressId >= ID_SEED) {
                    listTouch = true;
                    scrollV = 0;
                }
                if (pressId >= 0) return;
                if (panel != P_NONE) {
                    if (y < panelTop) close();
                    return;
                }
                if (m.birdOn) {
                    float dx = x - m.birdX, dy = y - m.birdY;
                    if (dx * dx + dy * dy < 52 * u * 52 * u) {
                        m.catchBird();
                        return;
                    }
                }
                fieldDrag = true;
                lastPlot = m.plotAt(x, y);
                if (lastPlot >= 0) m.tapPlot(lastPlot, false);
                return;
            }
            case Game.MOVE: {
                if (fieldDrag) {
                    int p = m.plotAt(x, y);
                    if (p >= 0 && p < m.plots) m.tapPlot(p, true);
                    lastPlot = p;
                } else if (listTouch) {
                    long now = System.nanoTime();
                    float dy = y - lastY;
                    if (!scrolling && Math.abs(y - downY) > 9 * u) {
                        scrolling = true;
                        pressId = -1;
                    }
                    if (scrolling) {
                        scroll = C.clamp(scroll - dy, 0, scrollMax);
                        float dts = Math.max(0.004f, (now - lastMoveNs) / 1e9f);
                        scrollV = scrollV * 0.3f + (-dy / dts) * 0.7f;
                    }
                    lastMoveNs = now;
                    lastY = y;
                }
                return;
            }
            case Game.UP: {
                if (pressId >= 0 && hit(x, y) == pressId) click(pressId, x, y);
                if (listTouch && (System.nanoTime() - lastMoveNs) > 80_000_000L) scrollV = 0;
                pressId = -1;
                fieldDrag = false;
                listTouch = false;
                return;
            }
            default:
                pressId = -1;
                fieldDrag = false;
                listTouch = false;
        }
    }

    void wheel(float dy) {
        if (panel == P_NONE || modal != M_NONE) return;
        scroll = C.clamp(scroll + dy, 0, scrollMax);
        scrollV = 0;
    }

    void extraTap(float x, float y) {
        if (panel != P_NONE || modal != M_NONE) return;
        if (m.birdOn) {
            float dx = x - m.birdX, dy = y - m.birdY, r = 52 * m.u;
            if (dx * dx + dy * dy < r * r) {
                m.catchBird();
                return;
            }
        }
        int p = m.plotAt(x, y);
        if (p >= 0 && p < m.plots) m.tapPlot(p, false);
    }

    private void click(int id, float x, float y) {
        float u = m.u;
        if (id == ID_BG) return;
        if (modal != M_NONE) {
            if (id == ID_MOK) {
                int which = modal;
                modal = M_NONE;
                if (which == M_REBIRTH) {
                    close();
                    m.rebirth();
                } else if (which == M_RESET) {
                    close();
                    m.resetAll();
                    toast("Progress reset. A fresh grove awaits!", GREEN);
                } else if (which == M_WELCOME && mBig != null) {
                    for (int j = 0; j < 14; j++) {
                        m.fx.spawn(Fx.COIN, x, y, m.fx.rnd(-260, 260) * u, m.fx.rnd(-380, -120) * u, 3f, 7 * u, 0, 500 * u);
                    }
                    m.sound(Sfx.CLAIM);
                    m.haptic(1);
                } else {
                    m.sound(Sfx.OPEN);
                }
            } else if (id == ID_MCANCEL) {
                modal = M_NONE;
                m.sound(Sfx.OPEN);
            }
            return;
        }
        if (id == ID_GEAR) {
            open(P_SETTINGS);
        } else if (id == ID_QUEST) {
            if (m.questDone()) {
                m.claimQuest();
                m.fx.confetti(x, y, 30, u);
            } else {
                open(P_GOALS);
            }
        } else if (id >= ID_TAB && id < ID_TAB + 4) {
            open(id - ID_TAB + 1);
        } else if (id == ID_CLOSE) {
            close();
        } else if (id == ID_CLAIM) {
            if (m.questDone()) {
                m.claimQuest();
                m.fx.confetti(x, y, 30, u);
            } else {
                toast("Quest not finished yet", RED);
                m.sound(Sfx.ERR);
            }
        } else if (id >= ID_SEED && id < ID_SEED + Data.SP_N) {
            int s = id - ID_SEED;
            if (s < m.unlocked) {
                m.select(s);
            } else if (m.unlockSpecies(s)) {
                m.fx.confetti(x, y, 30, u);
            }
        } else if (id == ID_PLOT) {
            int before = m.plots;
            m.buyPlot();
            if (m.plots > before) m.fx.burst(Fx.SPARK, x, y, 10, 200 * u, 0.7f, 6 * u, 0xFFFFF2A8, 0);
        } else if (id >= ID_UPG && id < ID_UPG + Data.UP_N) {
            if (m.buyUpgrade(id - ID_UPG)) m.fx.burst(Fx.SPARK, x, y, 10, 200 * u, 0.7f, 6 * u, 0xFFFFF2A8, 0);
        } else if (id == ID_REBIRTH) {
            if (m.rebirthGain() >= 1) {
                openModal(M_REBIRTH);
            } else {
                toast("Earn " + Fmt.money(Game.REBIRTH_MIN) + " in this run first", RED);
                m.sound(Sfx.ERR);
            }
        } else if (id >= ID_SET && id < ID_SET + 10) {
            switch (id - ID_SET) {
                case 0:
                    m.soundOn = !m.soundOn;
                    m.sound(Sfx.OPEN);
                    break;
                case 1:
                    m.hapticsOn = !m.hapticsOn;
                    m.haptic(1);
                    m.sound(Sfx.OPEN);
                    break;
                case 2:
                    m.saver = !m.saver;
                    m.sound(Sfx.OPEN);
                    break;
                case 3:
                    openModal(M_HELP);
                    break;
                case 4:
                    openModal(M_PRIVACY);
                    break;
                default:
                    openModal(M_RESET);
                    break;
            }
            m.save();
        }
    }

    private void zone(int id, float x, float y, float w, float h) {
        if (zn >= ZMAX) return;
        if (clipZones) {
            float t = Math.max(y, listTop), b = Math.min(y + h, listBot);
            if (b <= t) return;
            y = t;
            h = b - t;
        }
        zx[zn] = x;
        zy[zn] = y;
        zw[zn] = w;
        zh[zn] = h;
        zid[zn] = id;
        zn++;
    }

    private int hit(float x, float y) {
        for (int i = zn - 1; i >= 0; i--) {
            if (x >= zx[i] && x <= zx[i] + zw[i] && y >= zy[i] && y <= zy[i] + zh[i]) return zid[i];
        }
        return -1;
    }

    // ================================================================ render
    void render(Gfx g) {
        zn = 0;
        clipZones = false;
        hud(g);
        quest(g);
        banners(g);
        if (intro > 0 && panel == P_NONE) intro(g);
        if (panel == P_NONE && modal == M_NONE) hint(g);
        if (shown != P_NONE && panelA > 0) panel(g);
        nav(g);
        toastDraw(g);
        if (modal != M_NONE || modalA > 0) modal(g);
        if (flash > 0) {
            g.color(C.a(0xFFFFFFFF, flash));
            g.rect(0, 0, m.W, m.H);
        }
    }

    private void label(Gfx g, String s, float x, float y, float size, int align, int font, int color) {
        g.color(0x66000000);
        g.text(s, x, y + size * 0.07f, size, align, font);
        g.color(color);
        g.text(s, x, y, size, align, font);
    }

    private float fit(Gfx g, String s, float size, int font, float maxW) {
        float w = g.textWidth(s, size, font);
        return w > maxW ? size * maxW / w : size;
    }

    private void hud(Gfx g) {
        float u = m.u, x = m.ox + 10 * u, y = m.insTop + 8 * u, h = 46 * u;
        g.vgrad(0, 0, m.W, m.insTop + 76 * u, 0x59000000, 0x00000000);
        String cs = Fmt.num(m.shownCoins);
        String rs = "+$" + Fmt.rate(m.incomeRate()) + "/s";
        float tw = Math.max(g.textWidth(cs, 24 * u, Gfx.DISPLAY), g.textWidth(rs, 12 * u, Gfx.UI));
        float w = 56 * u + tw;
        g.color(0x80000000);
        g.rrect(x, y, w, h, h / 2);
        m.draw.coin(g, x + 23 * u, y + h / 2, 15 * u * (1 + 0.22f * m.coinPulse));
        label(g, cs, x + 44 * u, y + 26 * u, 24 * u, Gfx.LEFT, Gfx.DISPLAY, 0xFFFFFFFF);
        g.color(0xFFB9F6A0);
        g.text(rs, x + 44 * u, y + 40 * u, 12 * u, Gfx.LEFT, Gfx.UI);
        if (m.seeds > 0) {
            String ss = Fmt.num(m.seeds);
            float sx = x + w + 8 * u, sw = 42 * u + g.textWidth(ss, 18 * u, Gfx.DISPLAY);
            if (sx + sw < m.ox + m.cw - 60 * u) {
                g.color(0x80000000);
                g.rrect(sx, y + 6 * u, sw, h - 12 * u, (h - 12 * u) / 2);
                m.draw.spirit(g, sx + 18 * u, y + h / 2 + 1 * u, 9 * u);
                label(g, ss, sx + 33 * u, y + 30 * u, 18 * u, Gfx.LEFT, Gfx.DISPLAY, 0xFFB8FFE9);
            }
        }
        float gx = m.ox + m.cw - 31 * u, gy = y + h / 2;
        g.color(0x80000000);
        g.circle(gx, gy, 22 * u);
        m.draw.gear(g, gx, gy + (pressId == ID_GEAR ? 1.5f * u : 0), 13 * u, 0xFFFFFFFF);
        g.color(0xFF3A3A3A);
        g.circle(gx, gy + (pressId == ID_GEAR ? 1.5f * u : 0), 4.5f * u);
        zone(ID_GEAR, gx - 26 * u, gy - 26 * u, 52 * u, 52 * u);
    }

    private void quest(Gfx g) {
        float u = m.u, x = m.ox + 10 * u, y = m.insTop + 62 * u, w = m.cw - 20 * u, h = 40 * u;
        boolean done = m.questDone();
        float sc = done ? 1 + 0.025f * C.sin(m.time * 6) : 1;
        if (pressId == ID_QUEST) sc *= 0.97f;
        g.save();
        g.translate(x + w / 2, y + h / 2);
        g.scale(sc, sc);
        g.translate(-(x + w / 2), -(y + h / 2));
        g.color(0x40000000);
        g.rrect(x, y + 3 * u, w, h, h / 2);
        g.color(done ? 0xFFFFD54F : 0xF5FFF6E5);
        g.rrect(x, y, w, h, h / 2);
        if (done) {
            g.color(0x55FFFFFF);
            g.rrect(x + 6 * u, y + 3 * u, w - 12 * u, h * 0.38f, h * 0.2f);
        }
        g.color(done ? 0xFFF57C00 : 0xFFFFC928);
        g.circle(x + 20 * u, y + h / 2, 14 * u);
        m.draw.star(g, x + 20 * u, y + h / 2, 9 * u, 0xFFFFFFFF);
        String right;
        if (done) {
            right = "+" + Fmt.money(m.questReward());
        } else {
            double p = Math.max(0, Math.min(m.questProgress(), m.questTarget));
            right = m.questType() == Data.Q_EARN ? Fmt.money(p) + "/" + Fmt.money(m.questTarget)
                    : Fmt.num(p) + "/" + Fmt.num(m.questTarget);
        }
        float rw = g.textWidth(right, 14 * u, Gfx.DISPLAY);
        g.color(done ? 0xFF8A4B00 : 0xFF3E8E41);
        g.text(right, x + w - 14 * u, y + h / 2 + 5 * u, 14 * u, Gfx.RIGHT, Gfx.DISPLAY);
        String s = done ? "Quest complete! Tap to claim" : m.questStr;
        float maxW = w - 52 * u - rw - 20 * u;
        g.color(INK);
        g.text(s, x + 40 * u, y + h / 2 + (done ? 5 : 2) * u, fit(g, s, 13.5f * u, Gfx.UI, maxW), Gfx.LEFT, Gfx.UI);
        if (!done) {
            float bw = w - 56 * u, f = (float) C.clamp01((float) (m.questProgress() / m.questTarget));
            g.color(0x1F000000);
            g.rrect(x + 40 * u, y + h - 10 * u, bw, 4 * u, 2 * u);
            g.color(0xFF6CC04A);
            g.rrect(x + 40 * u, y + h - 10 * u, Math.max(4 * u, bw * f), 4 * u, 2 * u);
        }
        g.restore();
        zone(ID_QUEST, x, y, w, h);
    }

    /** Title card that pops in over the sky at launch and fades away. */
    private void intro(Gfx g) {
        float u = m.u, age = 2.4f - intro;
        float a = Math.min(1, intro / 0.7f) * Math.min(1, age * 5);
        float s = C.backOut(age / 0.45f);
        float cx = m.ox + m.cw / 2, cy = Math.min(m.insTop + 196 * u, (m.insTop + 110 * u + m.horizon) / 2 + 10 * u);
        g.save();
        g.translate(cx, cy);
        g.scale(s, s);
        float size = 50 * u;
        g.color(C.a(0xFF000000, a * 0.25f));
        g.text("Grove Tycoon", 0, 5 * u, size, Gfx.CENTER, Gfx.DISPLAY);
        g.color(C.a(0xFF2E5E1E, a));
        for (int i = 0; i < 12; i++) {
            float an = i * 0.5236f;
            g.text("Grove Tycoon", C.cos(an) * 3 * u, C.sin(an) * 3 * u, size, Gfx.CENTER, Gfx.DISPLAY);
        }
        g.color(C.a(0xFFFFFFFF, a));
        g.text("Grove Tycoon", 0, 0, size, Gfx.CENTER, Gfx.DISPLAY);
        g.save();
        g.clipRect(-200 * u, -16 * u, 400 * u, 20 * u);
        g.color(C.a(0xFFFFE066, a));
        g.text("Grove Tycoon", 0, 0, size, Gfx.CENTER, Gfx.DISPLAY);
        g.restore();
        String sub = "Plant \u00B7 Grow \u00B7 Get rich";
        float sw = g.textWidth(sub, 15 * u, Gfx.DISPLAY) + 26 * u;
        g.color(C.a(0xFF2E5E1E, a * 0.85f));
        g.rrect(-sw / 2, 10 * u, sw, 26 * u, 13 * u);
        g.color(C.a(0xFFFFFFFF, a));
        g.text(sub, 0, 28 * u, 15 * u, Gfx.CENTER, Gfx.DISPLAY);
        g.restore();
    }

    private void banners(Gfx g) {
        float u = m.u, y = m.insTop + 112 * u;
        if (m.rainT > 0) {
            banner(g, "Rain shower  ·  growth x2  ·  " + Fmt.clock(m.rainT), 0xE62A6FB8, y);
            y += 30 * u;
        }
        if (m.boomT > 0 && m.boomSp >= 0) {
            banner(g, Data.SP_NAME[m.boomSp] + " price x2  ·  " + Fmt.clock(m.boomT), 0xE6D2601A, y);
        }
    }

    private void banner(Gfx g, String s, int c, float y) {
        float u = m.u, w = g.textWidth(s, 12.5f * u, Gfx.UI) + 28 * u, x = m.ox + (m.cw - w) / 2;
        g.color(c);
        g.rrect(x, y, w, 24 * u, 12 * u);
        g.color(0xFFFFFFFF);
        g.text(s, x + w / 2, y + 16.5f * u, 12.5f * u, Gfx.CENTER, Gfx.UI);
    }

    private void hint(Gfx g) {
        if (m.questIdx > 9 || m.questDone()) return;
        float u = m.u, tx = -1, ty = -1;
        int type = m.questType();
        if (type == Data.Q_PLANT || type == Data.Q_WATER || type == Data.Q_HARVEST) {
            for (int i = 0; i < m.plots; i++) {
                int s = m.plotSp[i];
                boolean ok = type == Data.Q_PLANT ? s < 0
                        : type == Data.Q_WATER ? s >= 0 && m.plotProg[i] < 1 : s >= 0 && m.plotProg[i] >= 1;
                if (ok) {
                    tx = m.px[i];
                    ty = m.py[i] - (type == Data.Q_PLANT ? 6 : 64) * u * m.ps[i];
                    break;
                }
            }
        } else if (type == Data.Q_UNLOCK) {
            if (m.coins >= Data.SP_UNLOCK[Math.min(m.unlocked, Data.SP_N - 1)]) {
                tx = m.ox + m.cw / 8;
                ty = m.navY + 24 * u;
            }
        } else if (type == Data.Q_PLOTS) {
            if (m.plots < Game.PLOTS && m.coins >= m.plotCost()) {
                tx = m.px[m.plots];
                ty = m.py[m.plots] - 50 * u * m.ps[m.plots];
            }
        } else if (type == Data.Q_UPG && m.questIdx < Data.QUESTS.length) {
            if (m.coins >= m.upCost((int) Data.QUESTS[m.questIdx][1])) {
                tx = m.ox + m.cw * 3 / 8;
                ty = m.navY + 24 * u;
            }
        }
        if (tx < 0) return;
        float t = m.time;
        for (int k = 0; k < 2; k++) {
            float p = (t * 1.2f + k * 0.5f) % 1f;
            g.color(C.a(0xFFFFFFFF, (1 - p) * 0.8f));
            g.arc(tx, ty, (10 + 26 * p) * u, 0, 360, 3 * u);
        }
        float bob = Math.abs(C.sin(t * 4)) * 10 * u;
        float ay = ty - 30 * u - bob;
        float[] p = m.draw.P;
        p[0] = tx - 13 * u; p[1] = ay - 12 * u;
        p[2] = tx + 13 * u; p[3] = ay - 12 * u;
        p[4] = tx; p[5] = ay + 6 * u;
        g.color(0x55000000);
        g.rrect(tx - 6 * u, ay - 34 * u + 2 * u, 12 * u, 24 * u, 4 * u);
        g.color(0xFFFFD54F);
        g.rrect(tx - 6 * u, ay - 34 * u, 12 * u, 24 * u, 4 * u);
        g.poly(p, 3);
    }

    private void nav(Gfx g) {
        float u = m.u, y = m.navY, W = m.W;
        g.vgrad(0, y - 14 * u, W, 14 * u, 0x00000000, 0x40000000);
        g.color(0xFF3B2A1E);
        g.rrect(-30 * u, y, W + 60 * u, m.H - y + 40 * u, 20 * u);
        g.color(0xFF5C4532);
        g.rrect(-30 * u, y, W + 60 * u, 4 * u, 2 * u);
        float tw = m.cw / 4;
        for (int k = 0; k < 4; k++) {
            float cx = m.ox + tw * (k + 0.5f);
            boolean act = panel == k + 1;
            boolean pr = pressId == ID_TAB + k;
            if (act) {
                g.color(0xFF56402E);
                g.rrect(cx - tw / 2 + 5 * u, y + 7 * u, tw - 10 * u, 55 * u, 14 * u);
            }
            float lift = act ? -3 * u : pr ? 2 * u : 0;
            m.draw.icon(g, k, cx, y + 25 * u + lift, 15 * u);
            g.color(act ? 0xFFFFD54F : 0xFFEADBC3);
            g.text(TABS[k], cx, y + 54 * u, 12.5f * u, Gfx.CENTER, Gfx.DISPLAY);
            if (badge(k)) {
                float bx = cx + 17 * u, by = y + 12 * u;
                float bs = 1 + 0.12f * C.sin(m.time * 7);
                g.color(0xFFEF5350);
                g.circle(bx, by, 7.5f * u * bs);
                g.color(0xFFFFFFFF);
                g.text("!", bx, by + 4.2f * u, 12 * u, Gfx.CENTER, Gfx.DISPLAY);
            }
            zone(ID_TAB + k, cx - tw / 2, y, tw, 66 * u);
        }
    }

    private boolean badge(int k) {
        switch (k) {
            case 0:
                return m.unlocked < Data.SP_N && m.coins >= Data.SP_UNLOCK[m.unlocked];
            case 1:
                if (m.plots < Game.PLOTS && m.coins >= m.plotCost()) return true;
                for (int i = 0; i < Data.UP_N; i++) {
                    if (m.upLv[i] < Data.UP_MAX[i] && m.coins >= m.upCost(i)) return true;
                }
                return false;
            case 2:
                return m.questDone();
            default:
                int gain = m.rebirthGain();
                return gain >= 1 && gain >= m.seeds;
        }
    }

    // ================================================================ panels
    private void panel(Gfx g) {
        float u = m.u;
        float full = Math.min(480 * u, m.navY - m.insTop - 118 * u);
        float a = C.ease(panelA);
        float top = m.navY - full + (1 - a) * (full + 24 * u);
        panelTop = top;
        g.color(C.a(0xFF000000, 0.3f * a));
        g.rect(0, 0, m.W, m.navY);
        float x = m.ox + 6 * u, w = m.cw - 12 * u;
        g.color(0x59000000);
        g.rrect(x, top + 4 * u, w, full + 44 * u, 22 * u);
        g.color(SHEET);
        g.rrect(x, top, w, full + 44 * u, 22 * u);
        int hc = shown == P_REBIRTH ? PURPLE : shown == P_SETTINGS ? 0xFF7A5638 : 0xFF3FAE5A;
        g.color(hc);
        g.rrect(x, top, w, 54 * u, 22 * u);
        g.rect(x, top + 30 * u, w, 24 * u);
        label(g, TITLES[shown], x + 20 * u, top + 37 * u, 25 * u, Gfx.LEFT, Gfx.DISPLAY, 0xFFFFFFFF);
        String sub = subtitle();
        if (sub != null) {
            g.color(0xD9FFFFFF);
            g.text(sub, x + w - 58 * u, top + 33 * u, 12.5f * u, Gfx.RIGHT, Gfx.UI);
        }
        float cx = x + w - 30 * u, cy = top + 27 * u;
        g.color(pressId == ID_CLOSE ? 0x55000000 : 0x33000000);
        g.circle(cx, cy, 16 * u);
        g.color(0xFFFFFFFF);
        g.line(cx - 6 * u, cy - 6 * u, cx + 6 * u, cy + 6 * u, 3 * u);
        g.line(cx + 6 * u, cy - 6 * u, cx - 6 * u, cy + 6 * u, 3 * u);
        zone(ID_BG, x, top, w, m.navY - top);
        zone(ID_CLOSE, cx - 24 * u, cy - 24 * u, 48 * u, 48 * u);

        listTop = top + 56 * u;
        listBot = m.navY - 2 * u;
        g.save();
        g.clipRect(x, listTop, w, listBot - listTop);
        clipZones = true;
        float y0 = listTop + 8 * u - scroll, end;
        float lx = x + 10 * u, lw = w - 20 * u;
        switch (shown) {
            case P_SEEDS: end = seeds(g, lx, y0, lw); break;
            case P_UPG: end = upgrades(g, lx, y0, lw); break;
            case P_GOALS: end = goals(g, lx, y0, lw); break;
            case P_REBIRTH: end = rebirth(g, lx, y0, lw); break;
            default: end = settings(g, lx, y0, lw); break;
        }
        clipZones = false;
        g.restore();
        scrollMax = Math.max(0, end - y0 + 12 * u - (listBot - listTop));
        g.vgrad(x, listTop, w, 8 * u, 0x26000000, 0x00000000);
        if (scrollMax > 0) {
            float vh = listBot - listTop, bh = Math.max(30 * u, vh * vh / (vh + scrollMax));
            float by = listTop + (vh - bh) * (scroll / scrollMax);
            g.color(0x33000000);
            g.rrect(x + w - 6 * u, by, 3.5f * u, bh, 2 * u);
        }
    }

    private String subtitle() {
        switch (shown) {
            case P_SEEDS: return m.unlocked + "/" + Data.SP_N + " unlocked";
            case P_UPG: return m.plots + "/" + Game.PLOTS + " plots";
            case P_GOALS: return "+" + (m.achCount() * 2) + "% income";
            case P_REBIRTH: return m.seeds > 0 ? "+" + (m.seeds * 10) + "% income" : null;
            default: return null;
        }
    }

    private boolean visible(float y, float h) {
        return y + h > listTop - 4 && y < listBot + 4;
    }

    private void card(Gfx g, float x, float y, float w, float h, int c) {
        g.color(0x1F7A5B3E);
        g.rrect(x, y + 3 * m.u, w, h, 16 * m.u);
        g.color(c);
        g.rrect(x, y, w, h, 16 * m.u);
    }

    private void iconBox(Gfx g, float x, float y, float s, boolean sky) {
        float u = m.u;
        if (sky) {
            g.vgrad(x, y, s, s, 0xFFA9DCFF, 0xFFE3F5FF);
            g.save();
            g.clipRect(x, y + s * 0.76f, s, s * 0.24f + 1);
            g.color(0xFF8CCB63);
            g.rrect(x, y, s, s, 12 * u);
            g.restore();
            g.color(0x33FFFFFF);
            g.strokeRRect(x, y, s, s, 12 * u, 2 * u);
        } else {
            g.color(0xFFEBD3A6);
            g.rrect(x, y, s, s, 12 * u);
        }
    }

    private float rowTitle(Gfx g, String s, float x, float y, float maxW, int c) {
        g.color(c);
        float size = fit(g, s, 17.5f * m.u, Gfx.DISPLAY, maxW);
        g.text(s, x, y, size, Gfx.LEFT, Gfx.DISPLAY);
        return size;
    }

    private void rowText(Gfx g, String s, float x, float y, float maxW, int c) {
        g.color(c);
        g.text(s, x, y, fit(g, s, 12.2f * m.u, Gfx.UI, maxW), Gfx.LEFT, Gfx.UI);
    }

    private void btn(Gfx g, int id, float x, float y, float w, float h, String label, String small, int face,
                     boolean enabled, boolean pulse) {
        float u = m.u, d = 4.5f * u, r = 13 * u;
        int edge = C.lerp(face, 0xFF000000, 0.28f);
        if (!enabled) {
            face = 0xFFCBBFAB;
            edge = 0xFFA5977F;
        }
        boolean pr = pressId == id;
        float off = pr ? d * 0.8f : 0;
        g.save();
        if (pulse) {
            float s = 1 + 0.05f * C.sin(m.time * 7);
            g.translate(x + w / 2, y + h / 2);
            g.scale(s, s);
            g.translate(-(x + w / 2), -(y + h / 2));
            g.glow(x + w / 2, y + h / 2, w * 0.9f, 0x66FFF59D);
        }
        g.color(0x2A000000);
        g.rrect(x, y + d + 2 * u, w, h - d, r);
        g.color(edge);
        g.rrect(x, y + d, w, h - d, r);
        g.color(face);
        g.rrect(x, y + off, w, h - d, r);
        g.color(0x30FFFFFF);
        g.rrect(x + 4 * u, y + off + 3 * u, w - 8 * u, (h - d) * 0.36f, r * 0.6f);
        int tc = enabled ? 0xFFFFFFFF : 0xFFF8F2E8;
        float fh = h - d;
        if (small != null) {
            g.color(enabled ? 0xE6FFFFFF : 0xFFF8F2E8);
            g.text(small, x + w / 2, y + off + fh * 0.38f, 10 * u, Gfx.CENTER, Gfx.DISPLAY);
            float sz = fit(g, label, 16 * u, Gfx.DISPLAY, w - 12 * u);
            label(g, label, x + w / 2, y + off + fh * 0.82f, sz, Gfx.CENTER, Gfx.DISPLAY, tc);
        } else {
            float sz = fit(g, label, Math.min(17 * u, fh * 0.5f), Gfx.DISPLAY, w - 14 * u);
            label(g, label, x + w / 2, y + off + fh / 2 + sz * 0.36f, sz, Gfx.CENTER, Gfx.DISPLAY, tc);
        }
        g.restore();
        zone(id, x, y, w, h);
    }

    private float seeds(Gfx g, float x, float y, float w) {
        float u = m.u, h = 80 * u;
        double sp = m.growth();
        boolean questUnlock = m.questType() == Data.Q_UNLOCK && !m.questDone();
        for (int s = 0; s < Data.SP_N; s++) {
            if (visible(y, h)) {
                boolean un = s < m.unlocked, next = s == m.unlocked, sel = s == m.selected;
                card(g, x, y, w, h, sel ? 0xFFDDF2C9 : CARD);
                if (sel) {
                    g.color(0xFF6CC04A);
                    g.strokeRRect(x + 1.25f * u, y + 1.25f * u, w - 2.5f * u, h - 2.5f * u, 15 * u, 2.5f * u);
                }
                float bs = h - 18 * u, bx = x + 9 * u, by = y + 9 * u;
                iconBox(g, bx, by, bs, un || next);
                if (un || next) {
                    g.save();
                    g.clipRect(bx, by, bs, bs);
                    m.draw.tree(g, s, bx + bs / 2, by + bs * 0.86f, bs * 0.0066f, 1, false, s * 1.3f, 0, m.time);
                    g.restore();
                    if (next) {
                        g.color(0x8C3B2A1E);
                        g.rrect(bx, by, bs, bs, 12 * u);
                        m.draw.lock(g, bx + bs / 2, by + bs / 2 - 2 * u, 12 * u);
                    }
                } else {
                    m.draw.lock(g, bx + bs / 2, by + bs / 2 - 2 * u, 12 * u);
                }
                float tx = bx + bs + 11 * u, bw = 98 * u, maxW = x + w - bw - 18 * u - tx;
                if (un || next) {
                    rowTitle(g, Data.SP_NAME[s], tx, y + 27 * u, maxW, INK);
                    double grow = Data.SP_GROW[s] / sp, v = m.value(s, false), c = Data.SP_COST[s];
                    rowText(g, "Grows " + Fmt.time(Math.max(1, grow)) + "  ·  sells " + Fmt.money(v), tx, y + 47 * u, maxW, INK2);
                    rowText(g, (c <= 0 ? "Free seeds" : "Seed " + Fmt.money(c)) + "  ·  "
                            + "$" + Fmt.rate((v - c) / (grow + 0.8)) + "/s per plot", tx, y + 64 * u, maxW, 0xFF3E8E41);
                } else {
                    rowTitle(g, "???", tx, y + 34 * u, maxW, 0xFFA08A6E);
                    rowText(g, "Unlock " + Data.SP_NAME[s - 1] + " first", tx, y + 54 * u, maxW, 0xFFA08A6E);
                }
                float bty = y + (h - 46 * u) / 2, btx = x + w - bw - 9 * u;
                if (un && sel) {
                    g.color(0xFF6CC04A);
                    g.rrect(btx + 6 * u, bty + 8 * u, bw - 12 * u, 28 * u, 14 * u);
                    g.color(0xFFFFFFFF);
                    g.text("PLANTING", btx + bw / 2, bty + 27 * u, 13 * u, Gfx.CENTER, Gfx.DISPLAY);
                } else if (un) {
                    btn(g, ID_SEED + s, btx, bty, bw, 46 * u, "PLANT", null, B_BLUE, true, false);
                } else if (next) {
                    boolean ok = m.coins >= Data.SP_UNLOCK[s];
                    btn(g, ID_SEED + s, btx, bty, bw, 46 * u, Fmt.money(Data.SP_UNLOCK[s]), "UNLOCK", B_GOLD, ok,
                            ok && questUnlock);
                }
            }
            y += h + 8 * u;
        }
        return y;
    }

    private float upgrades(Gfx g, float x, float y, float w) {
        float u = m.u, h = 76 * u;
        int qUp = m.questType() == Data.Q_UPG && !m.questDone() && m.questIdx < Data.QUESTS.length
                ? (int) Data.QUESTS[m.questIdx][1] : -1;
        for (int k = -1; k < Data.UP_N; k++) {
            if (visible(y, h)) {
                card(g, x, y, w, h, CARD);
                float bs = h - 18 * u, bx = x + 9 * u, by = y + 9 * u;
                iconBox(g, bx, by, bs, false);
                m.draw.icon(g, k < 0 ? 16 : 10 + k, bx + bs / 2, by + bs / 2, bs * 0.36f);
                float tx = bx + bs + 11 * u, bw = 98 * u, maxW = x + w - bw - 18 * u - tx;
                float bty = y + (h - 46 * u) / 2, btx = x + w - bw - 9 * u;
                if (k < 0) {
                    rowTitle(g, "Expand Land", tx, y + 30 * u, maxW, INK);
                    rowText(g, m.plots < Game.PLOTS ? "Plot " + (m.plots + 1) + " of " + Game.PLOTS + "  ·  more trees!"
                            : "All " + Game.PLOTS + " plots owned", tx, y + 52 * u, maxW, INK2);
                    if (m.plots < Game.PLOTS) {
                        boolean ok = m.coins >= m.plotCost();
                        btn(g, ID_PLOT, btx, bty, bw, 46 * u, Fmt.money(m.plotCost()), "BUY", B_GREEN, ok,
                                ok && m.questType() == Data.Q_PLOTS && !m.questDone());
                    } else {
                        maxBadge(g, btx, bty, bw);
                    }
                } else {
                    int lv = m.upLv[k];
                    boolean max = lv >= Data.UP_MAX[k];
                    float ts = rowTitle(g, Data.UP_NAME[k], tx, y + 30 * u, maxW - 46 * u, INK);
                    float nw = g.textWidth(Data.UP_NAME[k], ts, Gfx.DISPLAY);
                    g.color(0xFF9C7A55);
                    g.text("Lv " + lv, tx + nw + 7 * u, y + 30 * u, 12.5f * u, Gfx.LEFT, Gfx.UI);
                    rowText(g, upDesc(k, lv, max), tx, y + 52 * u, maxW, INK2);
                    if (max) {
                        maxBadge(g, btx, bty, bw);
                    } else {
                        boolean ok = m.coins >= m.upCost(k);
                        btn(g, ID_UPG + k, btx, bty, bw, 46 * u, Fmt.money(m.upCost(k)), lv == 0 ? "BUY" : "UPGRADE",
                                B_GREEN, ok, ok && qUp == k);
                    }
                }
            }
            y += h + 8 * u;
        }
        return y;
    }

    private void maxBadge(Gfx g, float x, float y, float w) {
        float u = m.u;
        g.color(0xFFE2CFAA);
        g.rrect(x + 6 * u, y + 8 * u, w - 12 * u, 28 * u, 14 * u);
        g.color(0xFF9C7A55);
        g.text("MAX", x + w / 2, y + 27 * u, 14 * u, Gfx.CENTER, Gfx.DISPLAY);
    }

    private String upDesc(int k, int lv, boolean max) {
        String arrow = "  →  ";
        switch (k) {
            case Data.UP_FERT:
                return "Growth +" + (15 * lv) + "%" + (max ? "" : arrow + "+" + (15 * (lv + 1)) + "%");
            case Data.UP_MARKET:
                return "Sell price +" + (20 * lv) + "%" + (max ? "" : arrow + "+" + (20 * (lv + 1)) + "%");
            case Data.UP_CAN: {
                String a = Fmt.fix((1.5 + 0.5 * lv), 1) + "%";
                return "Each tap grows " + a + (max ? "" : arrow + Fmt.fix(1.5 + 0.5 * (lv + 1), 1) + "%");
            }
            case Data.UP_CREW: {
                if (lv == 0) return "Auto-harvests ready trees";
                String a = Fmt.fix(Math.max(0.25, 2.5 * Math.pow(0.72, lv - 1)), 2) + "s";
                return "Harvests within " + a + (max ? "" : arrow + Fmt.fix(Math.max(0.25, 2.5 * Math.pow(0.72, lv)), 2) + "s");
            }
            case Data.UP_LUCKY:
                return "Golden chance " + (2 + lv) + "%" + (max ? "" : arrow + (3 + lv) + "%");
            default:
                return "Offline " + (50 + 5 * lv) + "% for " + (2 + 2 * lv) + "h"
                        + (max ? "" : arrow + (55 + 5 * lv) + "% for " + (4 + 2 * lv) + "h");
        }
    }

    private float goals(Gfx g, float x, float y, float w) {
        float u = m.u;
        float h = 118 * u;
        if (visible(y, h)) {
            boolean done = m.questDone();
            card(g, x, y, w, h, done ? 0xFFFFE9A8 : 0xFFEAF6DD);
            g.color(0xFF9C7A55);
            g.text("QUEST " + (m.questIdx + 1), x + 16 * u, y + 24 * u, 12.5f * u, Gfx.LEFT, Gfx.DISPLAY);
            rowTitle(g, m.questStr, x + 16 * u, y + 48 * u, w - 32 * u, INK);
            double p = Math.max(0, Math.min(m.questProgress(), m.questTarget));
            float f = (float) (p / m.questTarget), bw = w - 150 * u;
            g.color(0x26000000);
            g.rrect(x + 16 * u, y + 66 * u, bw, 12 * u, 6 * u);
            g.color(done ? 0xFFFFB300 : 0xFF6CC04A);
            g.rrect(x + 16 * u, y + 66 * u, Math.max(12 * u, bw * C.clamp01(f)), 12 * u, 6 * u);
            String ps = m.questType() == Data.Q_EARN ? Fmt.money(p) + " / " + Fmt.money(m.questTarget)
                    : Fmt.num(p) + " / " + Fmt.num(m.questTarget);
            rowText(g, ps, x + 16 * u, y + 98 * u, bw, INK2);
            btn(g, ID_CLAIM, x + w - 122 * u, y + 56 * u, 110 * u, 48 * u, "+" + Fmt.money(m.questReward()), "CLAIM",
                    B_GOLD, done, done);
        }
        y += h + 16 * u;
        g.color(INK);
        g.text("Achievements", x + 4 * u, y + 16 * u, 19 * u, Gfx.LEFT, Gfx.DISPLAY);
        g.color(INK2);
        g.text(m.achCount() + "/" + Data.achTotal() + "  ·  +2% income each", x + w - 4 * u, y + 16 * u,
                12 * u, Gfx.RIGHT, Gfx.UI);
        y += 28 * u;
        int[] tierCol = {0xFFB8AD9C, 0xFFCD7F32, 0xFFB9C3CC, 0xFFFFC928, 0xFF4CE0B3, 0xFF8FD8FF};
        float rh = 66 * u;
        for (int c = 0; c < Data.ACH_N; c++) {
            if (visible(y, rh)) {
                int t = m.achTier[c];
                double[] goal = Data.ACH_GOAL[c];
                boolean maxed = t >= goal.length;
                card(g, x, y, w, rh, CARD);
                float mx = x + 34 * u, my = y + rh / 2;
                g.color(C.lerp(tierCol[Math.min(t, 5)], 0xFF000000, 0.25f));
                g.circle(mx, my + 2 * u, 20 * u);
                g.color(tierCol[Math.min(t, 5)]);
                g.circle(mx, my, 20 * u);
                g.color(0x66FFFFFF);
                g.circle(mx - 6 * u, my - 6 * u, 6 * u);
                if (t > 0) label(g, Fmt.roman(t), mx, my + 6.5f * u, 17 * u, Gfx.CENTER, Gfx.DISPLAY, 0xFFFFFFFF);
                else m.draw.lock(g, mx, my - 1 * u, 9 * u);
                float tx = x + 64 * u, tw = w - 80 * u;
                rowTitle(g, Data.ACH_NAME[c] + (t > 0 ? " " + Fmt.roman(t) : ""), tx, y + 25 * u, tw * 0.6f, INK);
                double v = m.achValue(c);
                String prog = maxed ? "Complete!" : (c == 1 ? Fmt.money(v) + " / " + Fmt.money(goal[t])
                        : Fmt.num(v) + " / " + Fmt.num(goal[t]));
                g.color(INK2);
                g.text(prog, x + w - 12 * u, y + 25 * u, fit(g, prog, 12 * u, Gfx.UI, tw * 0.4f), Gfx.RIGHT, Gfx.UI);
                rowText(g, Data.ACH_DESC[c], tx, y + 42 * u, tw, INK2);
                float f = maxed ? 1 : (float) Math.min(1, v / goal[t]);
                g.color(0x1F000000);
                g.rrect(tx, y + 50 * u, tw, 7 * u, 3.5f * u);
                g.color(maxed ? 0xFFFFB300 : 0xFF6CC04A);
                g.rrect(tx, y + 50 * u, Math.max(7 * u, tw * f), 7 * u, 3.5f * u);
            }
            y += rh + 7 * u;
        }
        return y;
    }

    private float rebirth(Gfx g, float x, float y, float w) {
        float u = m.u;
        int gain = m.rebirthGain();
        float h = 112 * u;
        if (visible(y, h)) {
            card(g, x, y, w, h, 0xFFEDE3FF);
            m.draw.spirit(g, x + 52 * u, y + 58 * u, 26 * u + 1.5f * u * C.sin(m.time * 3));
            g.color(0xFF5B3BA8);
            g.text(Fmt.num(m.seeds), x + 100 * u, y + 50 * u, 32 * u, Gfx.LEFT, Gfx.DISPLAY);
            float nw = g.textWidth(Fmt.num(m.seeds), 32 * u, Gfx.DISPLAY);
            g.text("Spirit Seeds", x + 108 * u + nw, y + 50 * u, fit(g, "Spirit Seeds", 17 * u, Gfx.DISPLAY,
                    w - 118 * u - nw), Gfx.LEFT, Gfx.DISPLAY);
            rowText(g, "+" + (m.seeds * 10) + "% income from all trees", x + 100 * u, y + 72 * u, w - 110 * u, 0xFF7B5BBF);
            rowText(g, "Each seed adds +10%, forever", x + 100 * u, y + 90 * u, w - 110 * u, 0xFF9C86C9);
        }
        y += h + 10 * u;
        h = 150 * u;
        if (visible(y, h)) {
            card(g, x, y, w, h, CARD);
            g.color(INK2);
            g.text("THIS RUN", x + 16 * u, y + 24 * u, 12 * u, Gfx.LEFT, Gfx.DISPLAY);
            rowTitle(g, "Earned " + Fmt.money(m.runEarned), x + 16 * u, y + 48 * u, w - 32 * u, INK);
            if (gain >= 1) {
                rowText(g, "Rebirth now for +" + gain + " Spirit Seed" + (gain == 1 ? "" : "s"), x + 16 * u, y + 70 * u, w - 32 * u, 0xFF3E8E41);
                double nextAt = Game.seedsAt(gain + 1);
                rowText(g, "Next seed at " + Fmt.money(nextAt) + " earned", x + 16 * u, y + 88 * u, w - 32 * u, INK2);
            } else {
                rowText(g, "Earn " + Fmt.money(Game.REBIRTH_MIN) + " in one run to rebirth", x + 16 * u, y + 70 * u, w - 32 * u, INK2);
                float bw = w - 32 * u, f = (float) Math.min(1, m.runEarned / Game.REBIRTH_MIN);
                g.color(0x1F000000);
                g.rrect(x + 16 * u, y + 80 * u, bw, 9 * u, 4.5f * u);
                g.color(0xFF9C6BFF);
                g.rrect(x + 16 * u, y + 80 * u, Math.max(9 * u, bw * f), 9 * u, 4.5f * u);
            }
            btn(g, ID_REBIRTH, x + 16 * u, y + 98 * u, w - 32 * u, 44 * u,
                    gain >= 1 ? "REBIRTH  +" + gain : "REBIRTH", null, B_PURPLE, gain >= 1, gain >= 1 && gain >= m.seeds);
        }
        y += h + 10 * u;
        String info = REBIRTH_INFO;
        float size = 12.5f * u;
        int n = wrap(g, info, w - 32 * u, size, Gfx.UI);
        String[] ls = wLast;
        h = n * 18 * u + 22 * u;
        if (visible(y, h)) {
            card(g, x, y, w, h, CARD);
            g.color(INK2);
            for (int i = 0; i < n; i++) g.text(ls[i], x + 16 * u, y + 24 * u + i * 18 * u, size, Gfx.LEFT, Gfx.UI);
        }
        y += h + 16 * u;
        g.color(INK);
        g.text("Stats", x + 4 * u, y + 16 * u, 19 * u, Gfx.LEFT, Gfx.DISPLAY);
        y += 26 * u;
        String[] k = {"Trees harvested", "Golden trees", "Lucky birds caught", "Total earned", "Rebirths", "Time played"};
        String[] v = {Fmt.num(m.harvested), Fmt.num(m.golden), Fmt.num(m.birds), Fmt.money(m.totalEarned),
                Integer.toString(m.rebirths), Fmt.time(m.playTime)};
        h = k.length * 26 * u + 14 * u;
        if (visible(y, h)) {
            card(g, x, y, w, h, CARD);
            for (int i = 0; i < k.length; i++) {
                float ry = y + 25 * u + i * 26 * u;
                g.color(INK2);
                g.text(k[i], x + 16 * u, ry, 13 * u, Gfx.LEFT, Gfx.UI);
                g.color(INK);
                g.text(v[i], x + w - 16 * u, ry, 15 * u, Gfx.RIGHT, Gfx.DISPLAY);
            }
        }
        return y + h;
    }

    private static final String REBIRTH_INFO = "Rebirth restarts your grove: coins, land, seeds and upgrades "
            + "reset. You keep your Spirit Seeds, achievements, quests and stats. The more you earn in a run, "
            + "the more seeds you get.";

    private float settings(Gfx g, float x, float y, float w) {
        float u = m.u, h = 60 * u;
        String[] names = {"Sound effects", "Vibration", "Battery saver", "How to play", "Privacy", "Reset progress"};
        String[] desc = {"Taps, coins and chimes", "Haptic feedback on taps", "Caps the game at 30 FPS",
                "A quick guide", "What this game stores", "Start over from scratch"};
        for (int i = 0; i < names.length; i++) {
            if (visible(y, h)) {
                card(g, x, y, w, h, CARD);
                rowTitle(g, names[i], x + 16 * u, y + 27 * u, w - 120 * u, i == 5 ? 0xFFC62828 : INK);
                rowText(g, desc[i], x + 16 * u, y + 46 * u, w - 120 * u, INK2);
                if (i < 3) {
                    boolean on = i == 0 ? m.soundOn : i == 1 ? m.hapticsOn : m.saver;
                    float sw = 56 * u, sh = 32 * u, sx = x + w - sw - 14 * u, sy = y + (h - sh) / 2;
                    g.color(on ? 0xFF4CC35A : 0xFFC9BCA8);
                    g.rrect(sx, sy, sw, sh, sh / 2);
                    float kx = on ? sx + sw - sh / 2 : sx + sh / 2;
                    g.color(0x33000000);
                    g.circle(kx, sy + sh / 2 + 1.5f * u, sh / 2 - 3 * u);
                    g.color(0xFFFFFFFF);
                    g.circle(kx, sy + sh / 2, sh / 2 - 3 * u);
                    zone(ID_SET + i, x, y, w, h);
                } else {
                    btn(g, ID_SET + i, x + w - 96 * u, y + (h - 42 * u) / 2, 84 * u, 42 * u, i == 5 ? "RESET" : "OPEN",
                            null, i == 5 ? B_RED : B_BLUE, true, false);
                }
            }
            y += h + 8 * u;
        }
        y += 6 * u;
        g.color(INK2);
        g.text("Grove Tycoon 1.0.0", x + w / 2, y + 14 * u, 13 * u, Gfx.CENTER, Gfx.DISPLAY);
        g.color(0xFFA08A6E);
        g.text("Font: Lilita One · SIL Open Font License", x + w / 2, y + 32 * u, 11 * u, Gfx.CENTER, Gfx.UI);
        return y + 40 * u;
    }

    // ================================================================ dialog, toast
    private void modal(Gfx g) {
        float u = m.u, a = C.ease(modalA);
        g.color(C.a(0xFF000000, 0.55f * a));
        g.rect(0, 0, m.W, m.H);
        if (modal != M_NONE) zone(ID_BG, 0, 0, m.W, m.H);
        float w = Math.min(m.cw - 36 * u, 330 * u), x = (m.W - w) / 2;
        float size = 14 * u, lh = 20 * u;
        int n = wrap(g, mBody, w - 40 * u, size, Gfx.UI);
        String[] ls = wLast;
        int nf = mFoot != null ? wrap(g, mFoot, w - 40 * u, 12.5f * u, Gfx.UI) : 0;
        String[] fl = wLast;
        float h = 64 * u + n * lh + (mBig != null ? 46 * u : 0) + (nf > 0 ? nf * 17 * u + 8 * u : 0) + 84 * u;
        float y = (m.H - h) / 2 + (1 - a) * 30 * u;
        g.save();
        float s = 0.92f + 0.08f * a;
        g.translate(m.W / 2f, y + h / 2);
        g.scale(s, s);
        g.translate(-m.W / 2f, -(y + h / 2));
        g.color(C.a(0xFF000000, 0.35f * a));
        g.rrect(x, y + 6 * u, w, h, 24 * u);
        g.color(C.a(SHEET, a));
        g.rrect(x, y, w, h, 24 * u);
        g.color(C.a(mColor, a));
        g.rrect(x, y, w, 56 * u, 24 * u);
        g.rect(x, y + 30 * u, w, 26 * u);
        label(g, mTitle, x + w / 2, y + 38 * u, fit(g, mTitle, 24 * u, Gfx.DISPLAY, w - 30 * u), Gfx.CENTER,
                Gfx.DISPLAY, C.a(0xFFFFFFFF, a));
        float ty = y + 56 * u + 26 * u;
        g.color(C.a(INK, a));
        for (int i = 0; i < n; i++) {
            if (ls[i].length() > 0) g.text(ls[i], m.W / 2f, ty, size, Gfx.CENTER, Gfx.UI);
            ty += lh;
        }
        if (mBig != null) {
            float bs = fit(g, mBig, 32 * u, Gfx.DISPLAY, w - 80 * u);
            float bw = g.textWidth(mBig, bs, Gfx.DISPLAY);
            m.draw.coin(g, m.W / 2f - bw / 2 - 6 * u, ty + 12 * u, 15 * u);
            label(g, mBig, m.W / 2f + 14 * u, ty + 24 * u, bs, Gfx.CENTER, Gfx.DISPLAY, 0xFFE09A00);
            ty += 46 * u;
        }
        if (nf > 0) {
            ty += 4 * u;
            g.color(C.a(INK2, a));
            for (int i = 0; i < nf; i++) {
                g.text(fl[i], m.W / 2f, ty, 12.5f * u, Gfx.CENTER, Gfx.UI);
                ty += 17 * u;
            }
        }
        float by = y + h - 66 * u;
        if (mCancel != null) {
            float bw = (w - 52 * u) / 2;
            btn(g, ID_MCANCEL, x + 18 * u, by, bw, 50 * u, mCancel, null, B_GREY, true, false);
            btn(g, ID_MOK, x + w - 18 * u - bw, by, bw, 50 * u, mOk, null, mOkColor, true, false);
        } else {
            btn(g, ID_MOK, x + w / 2 - 80 * u, by, 160 * u, 50 * u, mOk, null, mOkColor, true, false);
        }
        g.restore();
        if (modal == M_NONE) zn = Math.max(0, zn - (mCancel != null ? 2 : 1));
    }

    private void toastDraw(Gfx g) {
        if (toastT <= 0 || toastS == null) return;
        float u = m.u;
        float a = Math.min(1, toastT * 3) * Math.min(1, (2.6f - toastT) * 8);
        float size = 14 * u;
        float tw = Math.min(g.textWidth(toastS, size, Gfx.UI), m.cw - 70 * u);
        float sz = fit(g, toastS, size, Gfx.UI, m.cw - 70 * u);
        float w = tw + 36 * u, h = 36 * u, x = m.ox + (m.cw - w) / 2;
        float base = shown != P_NONE && panelA > 0.5f ? Math.max(m.insTop + 64 * u, panelTop - 44 * u) : m.insTop + 178 * u;
        float y = base - (1 - Math.min(1, (2.6f - toastT) * 6)) * 12 * u;
        g.color(C.a(0xFF000000, a * 0.25f));
        g.rrect(x, y + 3 * u, w, h, h / 2);
        g.color(C.a(toastC, a * 0.96f));
        g.rrect(x, y, w, h, h / 2);
        g.color(C.a(0xFFFFFFFF, a));
        g.text(toastS, x + w / 2, y + h / 2 + sz * 0.36f, sz, Gfx.CENTER, Gfx.UI);
    }

    // ================================================================ word wrap
    private String[] wLast;

    private int wrap(Gfx g, String s, float maxW, float size, int font) {
        for (int i = 0; i < wKey.length; i++) {
            if (wKey[i] == s && wW[i] == maxW) {
                wLast = wLines[i];
                return wLast.length;
            }
        }
        java.util.ArrayList<String> out = new java.util.ArrayList<String>();
        int start = 0, len = s.length();
        while (start < len) {
            int end = start, brk = -1;
            boolean nl = false;
            while (end < len) {
                char ch = s.charAt(end);
                if (ch == '\n') {
                    nl = true;
                    break;
                }
                if (ch == ' ') brk = end;
                if (end > start && g.textWidth(s.substring(start, end + 1), size, font) > maxW) {
                    if (brk > start) end = brk;
                    break;
                }
                end++;
            }
            out.add(s.substring(start, end));
            start = end;
            if (nl) start++;
            else while (start < len && s.charAt(start) == ' ') start++;
        }
        String[] r = out.toArray(new String[0]);
        int slot = wNext++ % wKey.length;
        wKey[slot] = s;
        wW[slot] = maxW;
        wLines[slot] = r;
        wLast = r;
        return r.length;
    }
}

package com.grovetycoon.game.core;

import java.util.Random;

/** Game state and rules. All calls happen on one thread (Android's UI thread). */
public final class Game {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    static final int PLOTS = Data.PLOT_N;
    static final double REBIRTH_MIN = 1e7;
    static final float DAY_LEN = 480;

    final Platform pf;
    final Random rnd = new Random();
    final Fx fx = new Fx();
    final Draw draw;
    final Ui ui;

    // ------------------------------------------------------------ saved state
    double coins, runEarned, totalEarned, playTime;
    long harvested, taps, planted, golden, birds;
    int rebirths, seeds, plots, unlocked, selected, questIdx, maxSpecies, maxPlots;
    double questBase, questTarget;
    final int[] upLv = new int[Data.UP_N];
    final int[] achTier = new int[Data.ACH_N];
    final int[] plotSp = new int[PLOTS];
    final float[] plotProg = new float[PLOTS];
    final boolean[] plotGold = new boolean[PLOTS];
    boolean soundOn = true, hapticsOn = true, saver;
    long lastActive;

    // ------------------------------------------------------------ live state
    float time, dayT = 0.1f;
    final float[] readyT = new float[PLOTS], bounce = new float[PLOTS], pop = new float[PLOTS];
    final float[] cool = new float[PLOTS], phase = new float[PLOTS];
    float rainT, rainNext, boomT, boomNext;
    int boomSp = -1;
    boolean birdOn;
    float birdX, birdY, birdT, birdNext, birdDir = 1;
    float saveT, achT, tapSnd, harvSnd, coinSnd, hapT, shake;
    double shownCoins;
    float coinPulse;
    String questStr = "";
    private int questType, questParam;

    // ------------------------------------------------------------ layout (pixels)
    int W, H;
    float u = 1, ox, cw, insTop, insBot, navY, horizon;
    final float[] px = new float[PLOTS], py = new float[PLOTS], ps = new float[PLOTS];

    public Game(Platform pf) {
        this.pf = pf;
        draw = new Draw(this);
        ui = new Ui(this);
        for (int i = 0; i < PLOTS; i++) phase[i] = rnd.nextFloat() * 6.28f;
        newGame();
        String s = pf.load();
        if (s != null && s.length() > 0) {
            try {
                parse(s);
            } catch (RuntimeException e) {
                newGame();
            }
        }
        if (lastActive <= 0) lastActive = pf.now();
        shownCoins = coins;
        startQuestText();
    }

    private void newGame() {
        coins = runEarned = totalEarned = playTime = 0;
        harvested = taps = planted = golden = birds = 0;
        rebirths = seeds = questIdx = selected = 0;
        plots = 3;
        unlocked = maxSpecies = 1;
        maxPlots = 3;
        questBase = 0;
        questTarget = 0;
        for (int i = 0; i < Data.UP_N; i++) upLv[i] = 0;
        for (int i = 0; i < Data.ACH_N; i++) achTier[i] = 0;
        clearPlots();
        resetEvents();
        lastActive = pf.now();
        startQuest();
    }

    private void clearPlots() {
        for (int i = 0; i < PLOTS; i++) {
            plotSp[i] = -1;
            plotProg[i] = 0;
            plotGold[i] = false;
            readyT[i] = 0;
        }
    }

    private void resetEvents() {
        rainT = boomT = 0;
        boomSp = -1;
        rainNext = 140 + rnd.nextFloat() * 120;
        boomNext = 75 + rnd.nextFloat() * 60;
        birdOn = false;
        birdNext = 50 + rnd.nextFloat() * 40;
    }

    // ================================================================ rules
    double growth() {
        return (1 + 0.15 * upLv[Data.UP_FERT]) * (rainT > 0 ? 2 : 1);
    }

    int achCount() {
        int n = 0;
        for (int t : achTier) n += t;
        return n;
    }

    double valueMult() {
        return (1 + 0.2 * upLv[Data.UP_MARKET]) * (1 + 0.1 * seeds) * (1 + 0.02 * achCount());
    }

    double value(int s, boolean gold) {
        double v = Data.SP_VALUE[s] * valueMult();
        if (gold) v *= 5;
        if (boomT > 0 && boomSp == s) v *= 2;
        return v;
    }

    double goldChance() {
        return 0.02 + 0.01 * upLv[Data.UP_LUCKY];
    }

    float tapPower() {
        return 0.015f + 0.005f * upLv[Data.UP_CAN];
    }

    float crewDelay() {
        int l = upLv[Data.UP_CREW];
        return l == 0 ? -1 : (float) Math.max(0.25, 2.5 * Math.pow(0.72, l - 1));
    }

    double offlineCap() {
        return 3600.0 * (2 + 2 * upLv[Data.UP_NIGHT]);
    }

    double offlineEff() {
        return 0.5 + 0.05 * upLv[Data.UP_NIGHT];
    }

    double upCost(int k) {
        return Math.floor(Data.UP_BASE[k] * Math.pow(Data.UP_MULT[k], upLv[k]));
    }

    double plotCost() {
        return plots < PLOTS ? Data.PLOT_PRICE[plots] : 0;
    }

    int rebirthGain() {
        return runEarned < REBIRTH_MIN ? 0 : (int) Math.floor(3 * Math.cbrt(runEarned / REBIRTH_MIN) + 1e-9);
    }

    /** Run earnings needed for the given number of seeds. */
    static double seedsAt(int n) {
        double k = n / 3.0;
        return Math.max(REBIRTH_MIN, k * k * k * REBIRTH_MIN);
    }

    /** Expected coins per second with the current setup. */
    double incomeRate() {
        double sp = growth(), r = 0;
        double delay = upLv[Data.UP_CREW] > 0 ? crewDelay() : 0.8;
        double gm = 1 + 4 * goldChance();
        for (int i = 0; i < plots; i++) {
            int s = plotSp[i];
            if (s < 0) continue;
            r += (value(s, false) * gm - Data.SP_COST[s]) / (Data.SP_GROW[s] / sp + delay);
        }
        return Math.max(0, r);
    }

    // ================================================================ actions
    void earn(double v) {
        coins += v;
        runEarned += v;
        totalEarned += v;
    }

    boolean plant(int i, int s) {
        double c = Data.SP_COST[s];
        if (coins < c) return false;
        coins -= c;
        plotSp[i] = s;
        plotProg[i] = 0;
        plotGold[i] = rnd.nextFloat() < goldChance();
        readyT[i] = 0;
        pop[i] = 1;
        planted++;
        return true;
    }

    void tapPlot(int i, boolean swipe) {
        if (i >= plots) {
            if (!swipe && i == plots) buyPlot();
            return;
        }
        int s = plotSp[i];
        if (s < 0) {
            if (plant(i, selected)) {
                plantFx(i, false);
            } else if (!swipe) {
                ui.toast("Need " + Fmt.money(Data.SP_COST[selected]) + " for " + Data.SP_NAME[selected], Ui.RED);
                sound(Sfx.ERR);
            }
        } else if (plotProg[i] >= 1) {
            harvest(i, false);
        } else {
            water(i, swipe);
        }
    }

    private void plantFx(int i, boolean quiet) {
        float x = px[i], y = py[i];
        for (int j = 0; j < 7; j++) {
            fx.spawn(Fx.DUST, x + fx.rnd(-16, 16) * u * ps[i], y, fx.rnd(-90, 90) * u, fx.rnd(-170, -60) * u,
                    fx.rnd(0.4f, 0.7f), fx.rnd(2.5f, 4.5f) * u, 0xFF8B5A35, 600 * u);
        }
        if (!quiet) {
            sound(Sfx.PLANT);
            haptic(0);
        }
    }

    private void water(int i, boolean swipe) {
        if (cool[i] > 0) return;
        cool[i] = swipe ? 0.12f : 0.07f;
        plotProg[i] = Math.min(1, plotProg[i] + tapPower());
        taps++;
        bounce[i] = 1;
        float x = px[i], top = py[i] - 78 * u * ps[i];
        for (int j = 0; j < 4; j++) {
            fx.spawn(Fx.DROP, x + fx.rnd(-24, 24) * u * ps[i], top + fx.rnd(-10, 10) * u, fx.rnd(-30, 30) * u,
                    fx.rnd(40, 140) * u, 0.5f, fx.rnd(2.6f, 3.8f) * u, 0xFF62C2FF, 900 * u);
        }
        if (tapSnd <= 0) {
            sound(Sfx.TAP);
            tapSnd = 0.06f;
        }
        haptic(0);
    }

    void harvest(int i, boolean auto) {
        int s = plotSp[i];
        boolean gold = plotGold[i];
        double v = value(s, gold);
        earn(v);
        harvested++;
        if (gold) golden++;
        float x = px[i], sc = ps[i], cy = py[i] - 62 * u * sc;
        int[] col = gold ? Data.GOLD_COL : Data.SP_COL[s];
        int leaves = auto ? 5 : 13;
        for (int j = 0; j < leaves; j++) {
            fx.spawn(s == 4 && !gold ? Fx.PETAL : Fx.LEAF, x + fx.rnd(-26, 26) * u * sc, cy + fx.rnd(-22, 22) * u * sc,
                    fx.rnd(-140, 140) * u, fx.rnd(-260, -40) * u, fx.rnd(0.8f, 1.3f), fx.rnd(3.5f, 6f) * u,
                    col[fx.rnd(0, 1) < 0.5f ? 1 : 2], 420 * u);
        }
        int coinN = auto ? 1 : gold ? 10 : 4;
        for (int j = 0; j < coinN; j++) {
            fx.spawn(Fx.COIN, x + fx.rnd(-10, 10) * u, cy, fx.rnd(-170, 170) * u, fx.rnd(-330, -140) * u, 3f,
                    6.5f * u, 0, 700 * u);
        }
        if (gold) {
            fx.burst(Fx.SPARK, x, cy, 16, 260 * u, 0.9f, 7 * u, 0xFFFFF2A8, 0);
            shake = 0.35f;
        }
        fx.text("+" + Fmt.money(v), x, cy - 30 * u * sc, (gold ? 27 : auto ? 15 : 20) * u,
                gold ? 0xFFFFD84D : 0xFFFFFFFF, auto ? 0.8f : 1.1f);
        if (!auto || harvSnd <= 0) {
            sound(gold ? Sfx.GOLD : Sfx.HARVEST);
            harvSnd = auto ? 0.3f : 0.02f;
        }
        if (!auto) haptic(gold ? 2 : 1);
        plotSp[i] = -1;
        bounce[i] = 0;
        if (plant(i, selected) || plant(i, 0)) plantFx(i, true);
    }

    void buyPlot() {
        if (plots >= PLOTS) return;
        double c = plotCost();
        if (coins < c) {
            ui.toast("Need " + Fmt.money(c) + " for this plot", Ui.RED);
            sound(Sfx.ERR);
            return;
        }
        coins -= c;
        int i = plots++;
        maxPlots = Math.max(maxPlots, plots);
        fx.confetti(px[i], py[i] - 20 * u, 30, u);
        sound(Sfx.BUY);
        haptic(1);
        if (plant(i, selected) || plant(i, 0)) plantFx(i, true);
        ui.toast("New plot! " + plots + "/" + PLOTS, Ui.GREEN);
    }

    boolean unlockSpecies(int s) {
        if (s != unlocked || s >= Data.SP_N) return false;
        double c = Data.SP_UNLOCK[s];
        if (coins < c) {
            ui.toast("Need " + Fmt.money(c) + " to unlock " + Data.SP_NAME[s], Ui.RED);
            sound(Sfx.ERR);
            return false;
        }
        coins -= c;
        unlocked++;
        maxSpecies = Math.max(maxSpecies, unlocked);
        selected = s;
        sound(Sfx.CLAIM);
        haptic(1);
        ui.toast(Data.SP_NAME[s] + " unlocked! Now planting it", Ui.GREEN);
        return true;
    }

    void select(int s) {
        if (s >= unlocked) return;
        selected = s;
        sound(Sfx.OPEN);
        haptic(0);
        ui.toast("Now planting " + Data.SP_NAME[s], Ui.GREEN);
    }

    boolean buyUpgrade(int k) {
        if (upLv[k] >= Data.UP_MAX[k]) return false;
        double c = upCost(k);
        if (coins < c) {
            ui.toast("Need " + Fmt.money(c), Ui.RED);
            sound(Sfx.ERR);
            return false;
        }
        coins -= c;
        upLv[k]++;
        sound(Sfx.BUY);
        haptic(1);
        if (k == Data.UP_CREW && upLv[k] == 1) ui.toast("Your crew now harvests ready trees!", Ui.GREEN);
        return true;
    }

    void catchBird() {
        if (!birdOn) return;
        birdOn = false;
        birdNext = 110 + rnd.nextFloat() * 120;
        birds++;
        double v = Math.max(25, incomeRate() * 75);
        earn(v);
        fx.confetti(birdX, birdY, 36, u);
        fx.burst(Fx.SPARK, birdX, birdY, 14, 240 * u, 0.9f, 7 * u, 0xFFFFE680, 0);
        for (int j = 0; j < 8; j++) {
            fx.spawn(Fx.COIN, birdX, birdY, fx.rnd(-200, 200) * u, fx.rnd(-300, -60) * u, 3f, 6.5f * u, 0, 600 * u);
        }
        fx.text("LUCKY! +" + Fmt.money(v), birdX, birdY - 24 * u, 25 * u, 0xFFFFE066, 1.4f);
        sound(Sfx.BIRD);
        sound(Sfx.CLAIM);
        haptic(2);
    }

    void rebirth() {
        int gain = rebirthGain();
        if (gain < 1) return;
        seeds += gain;
        rebirths++;
        coins = 0;
        runEarned = 0;
        plots = 3;
        unlocked = 1;
        selected = 0;
        for (int i = 0; i < Data.UP_N; i++) upLv[i] = 0;
        clearPlots();
        resetEvents();
        shownCoins = 0;
        fx.clear();
        ui.flash = 1;
        for (int j = 0; j < 60; j++) {
            fx.spawn(Fx.LEAF, fx.rnd(0, W), fx.rnd(-40 * u, H * 0.6f), fx.rnd(-120, 120) * u, fx.rnd(0, 160) * u,
                    fx.rnd(1.5f, 2.6f), fx.rnd(4, 7) * u, j % 2 == 0 ? 0xFF7FEFD0 : 0xFFB9F6A0, 120 * u);
        }
        sound(Sfx.REBIRTH);
        haptic(2);
        ui.toast("Reborn! +" + gain + " Spirit Seeds", Ui.PURPLE);
        save();
    }

    void resetAll() {
        pf.save("");
        boolean s = soundOn, h = hapticsOn, b = saver;
        newGame();
        soundOn = s;
        hapticsOn = h;
        saver = b;
        shownCoins = 0;
        fx.clear();
        startQuestText();
        save();
    }

    // ================================================================ quests
    private int qType(int k) {
        return k < Data.QUESTS.length ? (int) Data.QUESTS[k][0] : Data.ENDLESS[(k - Data.QUESTS.length) % 3];
    }

    private double stat(int type, int param) {
        switch (type) {
            case Data.Q_PLANT: return planted;
            case Data.Q_WATER: return taps;
            case Data.Q_HARVEST: return harvested;
            case Data.Q_UNLOCK: return unlocked;
            case Data.Q_PLOTS: return plots;
            case Data.Q_UPG: return upLv[param];
            case Data.Q_EARN: return totalEarned;
            case Data.Q_GOLDEN: return golden;
            case Data.Q_BIRD: return birds;
            default: return rebirths;
        }
    }

    private static boolean isCounter(int type) {
        return type != Data.Q_UNLOCK && type != Data.Q_PLOTS && type != Data.Q_UPG;
    }

    void startQuest() {
        int k = questIdx;
        questType = qType(k);
        questParam = k < Data.QUESTS.length ? (int) Data.QUESTS[k][1] : 0;
        if (k < Data.QUESTS.length) {
            questTarget = Data.QUESTS[k][2];
        } else {
            int e = (k - Data.QUESTS.length) / 3;
            if (questType == Data.Q_HARVEST) questTarget = Fmt.nice(60 * Math.pow(1.3, e));
            else if (questType == Data.Q_EARN) questTarget = Fmt.nice(Math.max(1e4, incomeRate() * 300));
            else questTarget = Math.min(25, 2 + e);
        }
        questBase = isCounter(questType) ? stat(questType, questParam) : 0;
        startQuestText();
    }

    private void startQuestText() {
        int k = questIdx;
        questType = qType(k);
        questParam = k < Data.QUESTS.length ? (int) Data.QUESTS[k][1] : 0;
        long t = (long) questTarget;
        switch (questType) {
            case Data.Q_PLANT: questStr = "Tap an empty plot to plant a tree"; break;
            case Data.Q_WATER: questStr = "Tap growing trees to water them"; break;
            case Data.Q_HARVEST: questStr = t <= 3 ? "Tap ready trees to harvest them" : "Harvest " + Fmt.num(t) + " trees"; break;
            case Data.Q_UNLOCK: questStr = "Unlock " + Data.SP_NAME[(int) t - 1] + " in Seeds"; break;
            case Data.Q_PLOTS: questStr = t == 4 ? "Tap the sign to buy more land" : "Own " + t + " plots of land"; break;
            case Data.Q_UPG:
                questStr = t == 1 ? "Buy " + Data.UP_NAME[questParam] + " in Upgrades"
                        : "Get " + Data.UP_NAME[questParam] + " to level " + t;
                break;
            case Data.Q_EARN: questStr = "Earn " + Fmt.money(questTarget); break;
            case Data.Q_GOLDEN: questStr = t == 1 ? "Find a golden tree" : "Find " + t + " golden trees"; break;
            case Data.Q_BIRD: questStr = "Catch a lucky golden bird"; break;
            default: questStr = "Rebirth for Spirit Seeds"; break;
        }
    }

    int questType() {
        return questType;
    }

    double questProgress() {
        double v = stat(questType, questParam);
        return isCounter(questType) ? v - questBase : v;
    }

    boolean questDone() {
        return questProgress() >= questTarget;
    }

    double questReward() {
        if (questIdx < Data.QUESTS.length) return Data.QUESTS[questIdx][3];
        return Fmt.nice(Math.max(100, incomeRate() * 90));
    }

    void claimQuest() {
        if (!questDone()) return;
        double r = questReward();
        earn(r);
        questIdx++;
        startQuest();
        sound(Sfx.CLAIM);
        haptic(1);
        ui.toast("Quest complete! +" + Fmt.money(r), Ui.GOLD);
    }

    // ================================================================ achievements
    private double achStat(int c) {
        switch (c) {
            case 0: return harvested;
            case 1: return totalEarned;
            case 2: return golden;
            case 3: return taps;
            case 4: return maxSpecies;
            case 5: return maxPlots;
            case 6: return birds;
            default: return rebirths;
        }
    }

    double achValue(int c) {
        return achStat(c);
    }

    private void checkAchievements() {
        for (int c = 0; c < Data.ACH_N; c++) {
            double[] g = Data.ACH_GOAL[c];
            double v = achStat(c);
            while (achTier[c] < g.length && v >= g[achTier[c]]) {
                achTier[c]++;
                ui.toast("Achievement: " + Data.ACH_NAME[c] + " " + Fmt.roman(achTier[c]) + "  +2% income", Ui.GOLD);
                sound(Sfx.CLAIM);
            }
        }
    }

    // ================================================================ loop
    void sound(int id) {
        if (soundOn) pf.sound(id);
    }

    void haptic(int s) {
        if (!hapticsOn) return;
        if (s == 0) {
            if (hapT > 0) return;
            hapT = 0.05f;
        }
        pf.haptic(s);
    }

    public void frame(Gfx g, float dt) {
        if (dt > 0.1f) dt = 0.1f;
        if (dt < 0) dt = 0;
        update(dt);
        draw.world(g);
        ui.render(g);
    }

    void update(float dt) {
        time += dt;
        playTime += dt;
        dayT = (dayT + dt / DAY_LEN) % 1f;
        tapSnd -= dt;
        harvSnd -= dt;
        coinSnd -= dt;
        hapT -= dt;
        shake = Math.max(0, shake - dt);

        // events
        rainNext -= dt;
        if (rainT > 0) {
            rainT -= dt;
        } else if (rainNext <= 0) {
            rainT = 25;
            rainNext = 170 + rnd.nextFloat() * 200;
            ui.toast("Rain shower! Trees grow 2x faster", Ui.BLUE);
        }
        boomNext -= dt;
        if (boomT > 0) {
            boomT -= dt;
        } else if (boomNext <= 0 && unlocked >= 2) {
            int pick = rnd.nextInt(plots);
            boomSp = plotSp[pick] >= 0 ? plotSp[pick] : rnd.nextInt(unlocked);
            boomT = 40;
            boomNext = 100 + rnd.nextFloat() * 120;
            ui.toast(Data.SP_NAME[boomSp] + " prices doubled!", Ui.ORANGE);
        }
        updateBird(dt);

        // plots
        double sp = growth();
        float delay = crewDelay();
        for (int i = 0; i < PLOTS; i++) {
            bounce[i] = Math.max(0, bounce[i] - dt * 3.2f);
            pop[i] = Math.max(0, pop[i] - dt * 2.8f);
            cool[i] -= dt;
            if (i >= plots) continue;
            int s = plotSp[i];
            if (s < 0) continue;
            if (plotProg[i] < 1) {
                plotProg[i] += (float) (dt * sp / Data.SP_GROW[s]);
                if (plotProg[i] >= 1) {
                    plotProg[i] = 1;
                    readyT[i] = 0;
                    onReady(i);
                }
            } else {
                readyT[i] += dt;
                if (delay >= 0 && readyT[i] >= delay) harvest(i, true);
            }
            ambient(i, s, dt);
        }

        // coins flying into the counter
        fx.update(dt, u);
        if (fx.arrived > 0) {
            coinPulse = 1;
            if (coinSnd <= 0) {
                sound(Sfx.COIN);
                coinSnd = 0.07f;
            }
            fx.arrived = 0;
        }
        coinPulse = Math.max(0, coinPulse - dt * 4);
        if (shownCoins > coins) shownCoins = coins;
        else shownCoins += (coins - shownCoins) * Math.min(1, dt * 7) + 1e-9;
        if (coins - shownCoins < 0.5) shownCoins = coins;

        achT -= dt;
        if (achT <= 0) {
            achT = 0.5f;
            checkAchievements();
        }
        saveT += dt;
        if (saveT > 15) save();
        ui.update(dt);
    }

    private void onReady(int i) {
        bounce[i] = 0.7f;
        if (plotGold[i]) {
            float x = px[i], y = py[i] - 62 * u * ps[i];
            fx.burst(Fx.SPARK, x, y, 18, 300 * u, 1f, 8 * u, 0xFFFFF2A8, 0);
            fx.text("GOLDEN!", x, y - 40 * u * ps[i], 24 * u, 0xFFFFD84D, 1.3f);
            sound(Sfx.GOLD);
        }
    }

    private void ambient(int i, int s, float dt) {
        if (plotProg[i] < 0.5f) return;
        float x = px[i], sc = ps[i], y = py[i] - 62 * u * sc;
        int ex = Data.SP_EXTRA[s];
        if (plotGold[i] && plotProg[i] >= 1 && rnd.nextFloat() < dt * 5) {
            fx.spawn(Fx.SPARK, x + fx.rnd(-30, 30) * u * sc, y + fx.rnd(-30, 25) * u * sc, 0, -20 * u, 0.8f,
                    fx.rnd(4, 7) * u, 0xFFFFF6C8, 0);
        }
        if (ex == Data.X_PETALS && rnd.nextFloat() < dt * 1.2f) {
            fx.spawn(Fx.PETAL, x + fx.rnd(-30, 30) * u * sc, y + fx.rnd(-10, 20) * u * sc, fx.rnd(-30, 30) * u,
                    20 * u, 2.2f, fx.rnd(2.5f, 3.6f) * u, 0xFFFFC0DA, 40 * u);
        } else if (ex == Data.X_EMBER && rnd.nextFloat() < dt * 3) {
            fx.spawn(Fx.EMBER, x + fx.rnd(-26, 26) * u * sc, y + fx.rnd(-20, 20) * u * sc, fx.rnd(-15, 15) * u,
                    -fx.rnd(30, 70) * u, 1.4f, fx.rnd(1.6f, 2.6f) * u, 0xFFFF8A3D, 0);
        } else if (ex == Data.X_STARS && rnd.nextFloat() < dt * 2) {
            fx.spawn(Fx.SPARK, x + fx.rnd(-34, 34) * u * sc, y + fx.rnd(-30, 30) * u * sc, 0, -10 * u, 1.1f,
                    fx.rnd(3, 5) * u, 0xFFE9D7FF, 0);
        } else if (s == 9 && rnd.nextFloat() < dt * 2) {
            fx.spawn(Fx.SPARK, x + fx.rnd(-28, 28) * u * sc, y + fx.rnd(-35, 25) * u * sc, 0, -8 * u, 0.9f,
                    fx.rnd(3, 5) * u, 0xFFD4F8FF, 0);
        }
    }

    private void updateBird(float dt) {
        if (!birdOn) {
            birdNext -= dt;
            if (birdNext <= 0 && ui.panel == Ui.P_NONE && ui.modal == Ui.M_NONE && W > 0) {
                birdOn = true;
                birdT = 0;
                birdDir = rnd.nextBoolean() ? 1 : -1;
                birdX = birdDir > 0 ? -30 * u : W + 30 * u;
                float top = insTop + 150 * u, bottom = horizon + 60 * u;
                birdY = top + rnd.nextFloat() * Math.max(10 * u, bottom - top);
            } else if (birdNext <= 0) {
                birdNext = 5;
            }
            return;
        }
        birdT += dt;
        birdX += birdDir * 105 * u * dt;
        birdY += C.cos(birdT * 2.4f) * 34 * u * dt;
        if (rnd.nextFloat() < dt * 22) {
            fx.spawn(Fx.SPARK, birdX - birdDir * 14 * u, birdY + fx.rnd(-6, 6) * u, -birdDir * 20 * u, 10 * u, 0.7f,
                    fx.rnd(3, 5) * u, 0xFFFFE680, 0);
        }
        if (birdX < -60 * u || birdX > W + 60 * u) {
            birdOn = false;
            birdNext = 100 + rnd.nextFloat() * 120;
        }
    }

    // ================================================================ input / lifecycle
    public void touch(int action, float x, float y) {
        ui.touch(action, x, y);
    }

    /** Mouse-wheel or trackpad scrolling of the open panel. */
    public void wheel(float dy) {
        ui.wheel(dy);
    }

    /** The current save, for platforms that keep their own copy. */
    public String exportSave() {
        lastActive = pf.now();
        return serialize();
    }

    /** Replaces the privacy text shown in Settings (the web build says what it stores). */
    public void setPrivacyText(String text) {
        ui.privacyText = text;
    }

    /** A second finger tapping the field while the first one is down. */
    public void extraTap(float x, float y) {
        ui.extraTap(x, y);
    }

    /** Returns true when the back press was used (closed a panel or dialog). */
    public boolean back() {
        return ui.back();
    }

    public boolean batterySaver() {
        return saver;
    }

    public void resize(int w, int h, float insetTop, float insetBottom) {
        W = w;
        H = h;
        insTop = insetTop;
        insBot = insetBottom;
        layout();
    }

    private void layout() {
        u = Math.min(W / 360f, H / 700f);
        cw = 360 * u;
        ox = (W - cw) / 2;
        navY = H - insBot - 66 * u;
        float cx = ox + cw / 2, y = navY - 44 * u;
        for (int fr = 0; fr < 4; fr++) {
            float s = 1 - 0.07f * fr;
            for (int c = 0; c < 3; c++) {
                int i = fr * 3 + c;
                ps[i] = s;
                px[i] = cx + (c - 1) * 112 * u * s;
                py[i] = y;
            }
            y -= 90 * u * s;
        }
        horizon = py[9] - 64 * u;
        fx.tx = ox + 34 * u;
        fx.ty = insTop + 31 * u;
        draw.layout();
    }

    /** The plot under (x, y), front rows first; the next plot for sale counts too. */
    int plotAt(float x, float y) {
        int best = -1;
        float bestD = Float.MAX_VALUE;
        for (int i = 0; i < PLOTS && i <= plots; i++) {
            float s = ps[i] * u;
            if (x > px[i] - 52 * s && x < px[i] + 52 * s && y > py[i] - (i < plots ? 110 : 72) * s && y < py[i] + 22 * s) {
                float cy = py[i] - (i < plots && plotSp[i] >= 0 ? 55 : 20) * s;
                float d = (x - px[i]) * (x - px[i]) + (y - cy) * (y - cy);
                if (d < bestD) {
                    bestD = d;
                    best = i;
                }
            }
        }
        return best;
    }

    public void pause() {
        save();
    }

    public void resume() {
        long now = pf.now();
        double el = (now - lastActive) / 1000.0;
        lastActive = now;
        if (el > 30) offline(el);
    }

    private void offline(double el) {
        double sp = (1 + 0.15 * upLv[Data.UP_FERT]);
        int crew = upLv[Data.UP_CREW];
        double cap = Math.min(el, offlineCap()), eff = offlineEff();
        double delay = crewDelay();
        double earned = 0;
        long count = 0;
        boomT = 0;
        rainT = 0;
        for (int i = 0; i < plots; i++) {
            int s = plotSp[i];
            if (s < 0) continue;
            double g = Data.SP_GROW[s];
            if (crew == 0) {
                plotProg[i] = (float) Math.min(1, plotProg[i] + el * sp / g);
                continue;
            }
            double first = (1 - plotProg[i]) * g / sp + Math.max(0, delay - readyT[i]);
            if (cap < first) {
                plotProg[i] = (float) Math.min(1, plotProg[i] + cap * sp / g);
                continue;
            }
            earned += value(s, plotGold[i]) * eff;
            count++;
            int n = selected;
            double gn = Data.SP_GROW[n], cyc = gn / sp + delay, t = cap - first;
            double k = Math.floor(t / cyc);
            earned += k * value(n, false) * (1 + 4 * goldChance()) * eff - (k + 1) * Data.SP_COST[n];
            count += (long) k;
            plotSp[i] = n;
            plotGold[i] = rnd.nextFloat() < goldChance();
            plotProg[i] = (float) Math.min(1, (t - k * cyc) * sp / gn);
            readyT[i] = 0;
        }
        earned = Math.max(0, earned);
        if (earned > 0) {
            earn(earned);
            harvested += count;
        }
        ui.welcome(el, earned, count);
    }

    // ================================================================ save / load
    void save() {
        saveT = 0;
        lastActive = pf.now();
        pf.save(serialize());
    }

    String serialize() {
        StringBuilder b = new StringBuilder(640);
        kv(b, "v", "1");
        kv(b, "coins", Double.toString(coins));
        kv(b, "run", Double.toString(runEarned));
        kv(b, "total", Double.toString(totalEarned));
        kv(b, "play", Double.toString(playTime));
        kv(b, "harv", Long.toString(harvested));
        kv(b, "taps", Long.toString(taps));
        kv(b, "planted", Long.toString(planted));
        kv(b, "golden", Long.toString(golden));
        kv(b, "birds", Long.toString(birds));
        kv(b, "rebirths", Integer.toString(rebirths));
        kv(b, "seeds", Integer.toString(seeds));
        kv(b, "plots", Integer.toString(plots));
        kv(b, "unlocked", Integer.toString(unlocked));
        kv(b, "selected", Integer.toString(selected));
        kv(b, "quest", Integer.toString(questIdx));
        kv(b, "qbase", Double.toString(questBase));
        kv(b, "qtarget", Double.toString(questTarget));
        kv(b, "maxsp", Integer.toString(maxSpecies));
        kv(b, "maxplots", Integer.toString(maxPlots));
        kv(b, "sound", soundOn ? "1" : "0");
        kv(b, "haptics", hapticsOn ? "1" : "0");
        kv(b, "saver", saver ? "1" : "0");
        kv(b, "last", Long.toString(lastActive));
        kv(b, "day", Float.toString(dayT));
        StringBuilder a = new StringBuilder();
        for (int i = 0; i < Data.UP_N; i++) a.append(i == 0 ? "" : ",").append(upLv[i]);
        kv(b, "up", a.toString());
        a.setLength(0);
        for (int i = 0; i < Data.ACH_N; i++) a.append(i == 0 ? "" : ",").append(achTier[i]);
        kv(b, "ach", a.toString());
        a.setLength(0);
        for (int i = 0; i < PLOTS; i++) {
            if (i > 0) a.append(';');
            a.append(plotSp[i]).append(',').append(plotProg[i]).append(',').append(plotGold[i] ? 1 : 0);
        }
        kv(b, "field", a.toString());
        return b.toString();
    }

    private static void kv(StringBuilder b, String k, String v) {
        b.append(k).append('=').append(v).append('\n');
    }

    private void parse(String s) {
        String[] lines = s.split("\n");
        for (String line : lines) {
            int eq = line.indexOf('=');
            if (eq <= 0) continue;
            String k = line.substring(0, eq), v = line.substring(eq + 1);
            try {
                switch (k) {
                    case "coins": coins = Double.parseDouble(v); break;
                    case "run": runEarned = Double.parseDouble(v); break;
                    case "total": totalEarned = Double.parseDouble(v); break;
                    case "play": playTime = Double.parseDouble(v); break;
                    case "harv": harvested = Long.parseLong(v); break;
                    case "taps": taps = Long.parseLong(v); break;
                    case "planted": planted = Long.parseLong(v); break;
                    case "golden": golden = Long.parseLong(v); break;
                    case "birds": birds = Long.parseLong(v); break;
                    case "rebirths": rebirths = Integer.parseInt(v); break;
                    case "seeds": seeds = Integer.parseInt(v); break;
                    case "plots": plots = clampI(Integer.parseInt(v), 3, PLOTS); break;
                    case "unlocked": unlocked = clampI(Integer.parseInt(v), 1, Data.SP_N); break;
                    case "selected": selected = clampI(Integer.parseInt(v), 0, Data.SP_N - 1); break;
                    case "quest": questIdx = Math.max(0, Integer.parseInt(v)); break;
                    case "qbase": questBase = Double.parseDouble(v); break;
                    case "qtarget": questTarget = Double.parseDouble(v); break;
                    case "maxsp": maxSpecies = Integer.parseInt(v); break;
                    case "maxplots": maxPlots = Integer.parseInt(v); break;
                    case "sound": soundOn = v.equals("1"); break;
                    case "haptics": hapticsOn = v.equals("1"); break;
                    case "saver": saver = v.equals("1"); break;
                    case "last": lastActive = Long.parseLong(v); break;
                    case "day": dayT = Float.parseFloat(v) % 1f; break;
                    case "up": ints(v, upLv); break;
                    case "ach": ints(v, achTier); break;
                    case "field": field(v); break;
                    default: break;
                }
            } catch (NumberFormatException ignored) {
                // keep the default for a damaged field
            }
        }
        if (selected >= unlocked) selected = 0;
        for (int i = 0; i < Data.UP_N; i++) upLv[i] = clampI(upLv[i], 0, Data.UP_MAX[i]);
        for (int i = 0; i < Data.ACH_N; i++) achTier[i] = clampI(achTier[i], 0, Data.ACH_GOAL[i].length);
        for (int i = 0; i < PLOTS; i++) {
            if (plotSp[i] >= unlocked && plotSp[i] >= Data.SP_N) plotSp[i] = -1;
            if (i >= plots) plotSp[i] = -1;
        }
        if (coins != coins || coins < 0) coins = 0;
    }

    private void ints(String v, int[] out) {
        String[] p = v.split(",");
        for (int i = 0; i < p.length && i < out.length; i++) out[i] = Integer.parseInt(p[i].trim());
    }

    private void field(String v) {
        String[] p = v.split(";");
        for (int i = 0; i < p.length && i < PLOTS; i++) {
            String[] f = p[i].split(",");
            if (f.length < 3) continue;
            int s = Integer.parseInt(f[0]);
            plotSp[i] = s >= 0 && s < Data.SP_N ? s : -1;
            plotProg[i] = C.clamp01(Float.parseFloat(f[1]));
            plotGold[i] = f[2].equals("1");
        }
    }

    private static int clampI(int v, int lo, int hi) {
        return v < lo ? lo : v > hi ? hi : v;
    }
}

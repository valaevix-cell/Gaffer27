package com.grovetycoon.game.core;

/** Game tables: tree species, upgrades, land prices, quests and achievements. */
final class Data {
    private Data() {}

    // ---------------------------------------------------------------- species
    static final int T_ROUND = 0, T_BIRCH = 1, T_PINE = 2, T_PALM = 3, T_BAOBAB = 4, T_REDWOOD = 5, T_CRYSTAL = 6;
    static final int X_NONE = 0, X_FRUIT = 1, X_PETALS = 2, X_COINS = 3, X_EMBER = 4, X_STARS = 5, X_COCONUT = 6;

    static final String[] SP_NAME = {"Oak", "Birch", "Pine", "Apple", "Cherry Blossom", "Maple", "Palm",
            "Baobab", "Redwood", "Crystal Tree", "Ember Tree", "Cosmic Tree", "Money Tree"};
    static final int SP_N = SP_NAME.length;
    static final double[] SP_UNLOCK = {0, 100, 1.2e3, 1.5e4, 2e5, 2.6e6, 3.4e7, 4.5e8, 6e9, 1.2e11, 2.4e12, 5e13, 1e15};
    static final double[] SP_COST = {0, 5, 30, 180, 1e3, 6e3, 3.6e4, 2.2e5, 1.3e6, 8e6, 5e7, 3e8, 1.8e9};
    static final double[] SP_VALUE = {3, 20, 110, 600, 3.4e3, 2e4, 1.15e5, 6.8e5, 4e6, 2.4e7, 1.45e8, 8.8e8, 5.4e9};
    static final float[] SP_GROW = {5, 9, 14, 22, 32, 46, 64, 90, 125, 170, 230, 310, 420};
    static final int[] SP_TYPE = {T_ROUND, T_BIRCH, T_PINE, T_ROUND, T_ROUND, T_ROUND, T_PALM, T_BAOBAB,
            T_REDWOOD, T_CRYSTAL, T_ROUND, T_ROUND, T_ROUND};
    static final int[] SP_LAYOUT = {0, 0, 0, 1, 3, 2, 0, 0, 0, 0, 4, 4, 4};
    static final int[] SP_EXTRA = {X_NONE, X_NONE, X_NONE, X_FRUIT, X_PETALS, X_NONE, X_COCONUT, X_NONE,
            X_NONE, X_NONE, X_EMBER, X_STARS, X_COINS};
    static final boolean[] SP_GLOW = {false, false, false, false, false, false, false, false, false,
            true, true, true, false};
    /** dark, mid, light, trunk, accent */
    static final int[][] SP_COL = {
            {0xFF2F7D32, 0xFF43A047, 0xFF7CCB5A, 0xFF7A4A2A, 0},
            {0xFF7FA531, 0xFFA8CC40, 0xFFDDEE80, 0xFFF4F1E8, 0xFF3A3A3A},
            {0xFF1C5A37, 0xFF2E7D4F, 0xFF55A870, 0xFF6B4226, 0},
            {0xFF2E8B3E, 0xFF4CAF50, 0xFF8BD65E, 0xFF7A4A2A, 0xFFE53935},
            {0xFFE0709A, 0xFFF495BB, 0xFFFFD3E6, 0xFF5D3A2E, 0xFFFFF0F6},
            {0xFFB93A0E, 0xFFF06A1D, 0xFFFFB03A, 0xFF6B3F25, 0},
            {0xFF26835A, 0xFF37B26F, 0xFF86DCA2, 0xFFB08350, 0xFF6D4C2F},
            {0xFF557F27, 0xFF79AC35, 0xFFAAD25D, 0xFF9C7A5B, 0},
            {0xFF1E4A2A, 0xFF2D6A3A, 0xFF4E9254, 0xFFA0482E, 0},
            {0xFF1B8FB5, 0xFF4DD8F0, 0xFFD4F8FF, 0xFF3A4A5C, 0xFF7FEFFF},
            {0xFFB71C1C, 0xFFF4511E, 0xFFFFC107, 0xFF3A2A25, 0xFFFF8A3D},
            {0xFF3A1F9C, 0xFF7B2FB0, 0xFFC09BFF, 0xFF2A1B3D, 0xFFE9D7FF},
            {0xFF1B7A3A, 0xFF2EA05A, 0xFF7EDB8F, 0xFF6E4B2A, 0xFFFFC928},
    };
    static final int[] GOLD_COL = {0xFFD49A12, 0xFFFFCF3A, 0xFFFFF0A0, 0, 0xFFFFF6C8};

    /** Canopy layouts for round trees as (x, y, r) triples in tree units (base at 0,0; ~100 tall). */
    static final float[][] LAYOUT = {
            {0, -64, 26, -22, -56, 19, 22, -56, 19, -13, -79, 19, 14, -80, 18, 0, -92, 14},
            {0, -66, 25, -17, -58, 18, 17, -58, 18, -9, -82, 17, 10, -83, 16},
            {0, -58, 22, -18, -52, 15, 18, -52, 15, -10, -74, 17, 10, -74, 17, 0, -90, 15, 0, -103, 9},
            {0, -62, 22, -26, -58, 18, 26, -58, 18, -14, -76, 18, 14, -76, 18, -38, -52, 12, 38, -52, 12},
            {0, -66, 28, -24, -58, 19, 24, -58, 19, -13, -84, 19, 14, -85, 18, 0, -98, 13},
    };
    static final float[] FRUIT = {-14, -60, 12, -67, -4, -81, 19, -52, -21, -72, 6, -53, 23, -72, -24, -52};

    // ---------------------------------------------------------------- upgrades
    static final int UP_FERT = 0, UP_MARKET = 1, UP_CAN = 2, UP_CREW = 3, UP_LUCKY = 4, UP_NIGHT = 5, UP_N = 6;
    static final String[] UP_NAME = {"Fertilizer", "Market Deals", "Watering Can", "Lumberjack Crew",
            "Lucky Clover", "Night Shift"};
    static final double[] UP_BASE = {80, 200, 50, 500, 1500, 3000};
    static final double[] UP_MULT = {2.2, 2.5, 2.0, 4.0, 3.0, 3.2};
    static final int[] UP_MAX = {25, 40, 15, 10, 15, 10};

    static final int PLOT_N = 12;
    static final double[] PLOT_PRICE = {0, 0, 0, 60, 500, 4e3, 3.5e4, 3e5, 2.8e6, 2.6e7, 2.5e8, 2.5e9};

    // ---------------------------------------------------------------- quests
    static final int Q_PLANT = 0, Q_WATER = 1, Q_HARVEST = 2, Q_UNLOCK = 3, Q_PLOTS = 4, Q_UPG = 5,
            Q_EARN = 6, Q_GOLDEN = 7, Q_BIRD = 8, Q_REBIRTH = 9;
    /** type, param, target, reward */
    static final double[][] QUESTS = {
            {Q_PLANT, 0, 1, 5},
            {Q_WATER, 0, 15, 10},
            {Q_HARVEST, 0, 3, 15},
            {Q_UNLOCK, 0, 2, 25},
            {Q_PLOTS, 0, 4, 40},
            {Q_UPG, UP_FERT, 1, 60},
            {Q_HARVEST, 0, 25, 120},
            {Q_UNLOCK, 0, 3, 250},
            {Q_UPG, UP_CREW, 1, 400},
            {Q_UPG, UP_MARKET, 3, 600},
            {Q_GOLDEN, 0, 1, 1000},
            {Q_PLOTS, 0, 6, 1500},
            {Q_UNLOCK, 0, 4, 3000},
            {Q_BIRD, 0, 1, 3000},
            {Q_EARN, 0, 5e4, 8000},
            {Q_UNLOCK, 0, 5, 2e4},
            {Q_UPG, UP_CAN, 10, 3e4},
            {Q_PLOTS, 0, 9, 8e4},
            {Q_UNLOCK, 0, 6, 1.5e5},
            {Q_EARN, 0, 1e7, 1e6},
            {Q_REBIRTH, 0, 1, 5000},
    };
    /** Quests after the scripted line cycle through these. */
    static final int[] ENDLESS = {Q_HARVEST, Q_EARN, Q_GOLDEN};

    // ---------------------------------------------------------------- achievements
    static final String[] ACH_NAME = {"Lumberjack", "Tycoon", "Golden Touch", "Green Thumb", "Collector",
            "Landowner", "Bird Watcher", "Reborn"};
    static final String[] ACH_DESC = {"Harvest trees", "Earn coins (all time)", "Find golden trees",
            "Water trees", "Unlock tree species", "Own plots of land", "Catch lucky birds", "Rebirth"};
    static final int ACH_N = ACH_NAME.length;
    static final double[][] ACH_GOAL = {
            {10, 100, 1e3, 1e4, 1e5},
            {1e3, 1e6, 1e9, 1e12, 1e15},
            {1, 10, 100, 500},
            {100, 1e3, 1e4, 5e4},
            {4, 7, 10, 13},
            {6, 9, 12},
            {1, 10, 50},
            {1, 3, 10, 25},
    };
    static int achTotal() {
        int n = 0;
        for (double[] g : ACH_GOAL) n += g.length;
        return n;
    }
}

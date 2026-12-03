package com.grovetycoon.game.core;

/** Locale-independent number formatting (1.25K, 3.4M, 12B ...). */
final class Fmt {
    private Fmt() {}

    private static final String[] SUF = {"", "K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp", "Oc", "No", "Dc",
            "Ud", "Dd", "Td", "Qad", "Qid", "Sxd", "Spd", "Ocd", "Nod", "Vg"};

    static String num(double v) {
        if (v != v) return "0";
        if (v < 0) return "-" + num(-v);
        if (v < 1000) return Long.toString((long) Math.floor(v + 1e-9));
        int e = 0;
        while (v >= 999.995 && e < SUF.length - 1) {
            v /= 1000;
            e++;
        }
        if (v >= 1000) return "∞";
        String s = v >= 100 ? Long.toString((long) Math.floor(v)) : v >= 10 ? fix(v, 1) : fix(v, 2);
        return s + SUF[e];
    }

    static String money(double v) {
        return "$" + num(v);
    }

    /** Like {@link #num} but keeps one decimal for small rates such as 0.6/s. */
    static String rate(double v) {
        if (v > 0 && v < 10) return fix(v, 1);
        return num(v);
    }

    static String fix(double v, int digits) {
        long m = digits == 1 ? 10 : 100;
        long x = (long) Math.floor(v * m + 1e-7);
        long ip = x / m, fp = x % m;
        if (fp == 0) return Long.toString(ip);
        String f;
        if (digits == 2) {
            f = fp < 10 ? "0" + fp : Long.toString(fp);
            if (f.charAt(1) == '0') f = f.substring(0, 1);
        } else {
            f = Long.toString(fp);
        }
        return ip + "." + f;
    }

    static String time(double sec) {
        long s = (long) sec;
        if (s < 60) return s + "s";
        long m = s / 60;
        if (m < 60) return m + "m " + (s % 60) + "s";
        long h = m / 60;
        if (h < 24) return h + "h " + (m % 60) + "m";
        return (h / 24) + "d " + (h % 24) + "h";
    }

    static String clock(float sec) {
        int s = (int) Math.ceil(sec);
        int m = s / 60;
        s %= 60;
        return m + (s < 10 ? ":0" : ":") + s;
    }

    static String roman(int n) {
        switch (n) {
            case 1: return "I";
            case 2: return "II";
            case 3: return "III";
            case 4: return "IV";
            case 5: return "V";
            default: return Integer.toString(n);
        }
    }

    /** Rounds to two significant digits so generated goals read nicely. */
    static double nice(double v) {
        if (v < 10) return Math.ceil(v);
        double p = Math.pow(10, Math.floor(Math.log10(v)) - 1);
        return Math.ceil(v / p) * p;
    }
}

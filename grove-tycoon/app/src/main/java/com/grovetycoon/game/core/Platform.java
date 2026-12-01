package com.grovetycoon.game.core;

/** Everything the game needs from the device. */
public interface Platform {
    /** Returns the saved game, or null when there is none. */
    String load();
    void save(String data);
    /** Plays one of the {@link Sfx} sounds. */
    void sound(int id);
    /** 0 = light tick, 1 = medium, 2 = strong. */
    void haptic(int strength);
    /** Wall-clock time in milliseconds. */
    long now();
    /** True while the game wants the back gesture (a panel or dialog is open). */
    void backIntercept(boolean on);
}

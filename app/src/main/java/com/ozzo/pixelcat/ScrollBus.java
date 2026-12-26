package com.ozzo.pixelcat;

import android.os.SystemClock;

/**
 * The only thing the optional accessibility service publishes: "someone just scrolled".
 * No content, ever. It also tracks how long the current scroll streak has been going,
 * so the cat can tell when a scroll has gone on for too long.
 */
final class ScrollBus {
    static volatile long lastScrollAt = 0L;
    private static volatile long streakStart = 0L;

    private ScrollBus() { }

    static void mark() {
        long now = SystemClock.uptimeMillis();
        if (now - lastScrollAt > 12000L) streakStart = now;
        lastScrollAt = now;
    }

    static boolean active() { return SystemClock.uptimeMillis() - lastScrollAt < 1500L; }

    /** How long the current scroll streak has lasted, 0 if she is not scrolling any more. */
    static long streakMs() {
        if (streakStart == 0L) return 0L;
        long now = SystemClock.uptimeMillis();
        if (now - lastScrollAt > 20000L) {
            streakStart = 0L;
            return 0L;
        }
        return now - streakStart;
    }

    static void reset() {
        lastScrollAt = 0L;
        streakStart = 0L;
    }
}

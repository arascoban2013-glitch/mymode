package dev.dmenu;

import net.minecraft.util.Util;

/** Zaman ve yumuşatma. */
public final class Util3 {
    private static long first;

    public static float seconds() {
        long now = Util.getMeasuringTimeMs();
        if (first == 0) first = now;
        return (now - first) / 1000f;
    }

    public static float clamp(float t) { return Math.max(0, Math.min(1, t)); }

    public static float smooth(float t) {
        t = clamp(t);
        return t * t * (3 - 2 * t);
    }
}

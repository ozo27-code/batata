package com.ozzo.pixelcat;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    private static final String F = "cat";

    static SharedPreferences of(Context c) { return c.getSharedPreferences(F, Context.MODE_PRIVATE); }

    static int skin(Context c) { return of(c).getInt("skin", CatSkin.PATCHWORK); }

    static void skin(Context c, int v) { of(c).edit().putInt("skin", v).apply(); }

    static int scale(Context c) { return of(c).getInt("scale", 3); }

    static void scale(Context c, int v) { of(c).edit().putInt("scale", v).apply(); }

    static boolean ghost(Context c) { return of(c).getBoolean("ghost", false); }

    static void ghost(Context c, boolean v) { of(c).edit().putBoolean("ghost", v).apply(); }

    static boolean running(Context c) { return of(c).getBoolean("running", false); }

    static void running(Context c, boolean v) { of(c).edit().putBoolean("running", v).apply(); }

    static boolean sound(Context c) { return of(c).getBoolean("sound", true); }

    static void sound(Context c, boolean v) { of(c).edit().putBoolean("sound", v).apply(); }

    /** how many times the system has killed the cat, inside the last hour */
    static int kills(Context c) {
        SharedPreferences p = of(c);
        long last = p.getLong("kill_at", 0L);
        if (System.currentTimeMillis() - last > 3600000L) return 0;
        return p.getInt("kills", 0);
    }

    static void noteKill(Context c) {
        SharedPreferences p = of(c);
        long now = System.currentTimeMillis();
        long last = p.getLong("kill_at", 0L);
        int n = now - last > 3600000L ? 1 : p.getInt("kills", 0) + 1;
        p.edit().putInt("kills", n).putLong("kill_at", now).apply();
    }

    static void clearKills(Context c) { of(c).edit().remove("kills").remove("kill_at").apply(); }

    /** the battery line has been shown once; it comes back if she keeps dying */
    static boolean batteryHintShown(Context c) { return of(c).getBoolean("battery_hint", false); }

    static void batteryHintShown(Context c, boolean v) {
        of(c).edit().putBoolean("battery_hint", v).apply();
    }

    /** "" = the phone's language, or "en" / "ar" */
    static String lang(Context c) { return of(c).getString("lang", CatApp.LANG_SYSTEM); }

    static void lang(Context c, String v) { of(c).edit().putString("lang", v == null ? CatApp.LANG_SYSTEM : v).apply(); }
}

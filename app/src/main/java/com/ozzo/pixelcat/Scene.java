package com.ozzo.pixelcat;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Build;

/**
 * What is in front of the cat right now.
 * The optional accessibility service publishes a package name; nothing else.
 * No window content, no text, no keystrokes - ever.
 */
final class Scene {
    static final int KIND_OTHER = 0, KIND_GAME = 1, KIND_SOCIAL = 2, KIND_MUSIC = 3;

    /** package-name fragments that are usually games (used when the store category is unknown) */
    private static final String[] GAME_HINTS = {
            "game", "supercell", "mojang", "roblox", "minecraft", "candycrush", "king.candy",
            "gameloft", "zynga", "playrix", "outfit7", "tocaboca", "pubg", "freefire",
            "subway", "dreamgames", "brawl", "clash", "amongus", "ludo", "carrom", "8ball",
            "solitaire", "chess", "uno", "fifa", "pes", "stumble", "hillclimb", "temple",
            "asphalt", "gta", "racing", "puzzle", "word"
    };

    private static final String[] SOCIAL = {
            "com.instagram.android", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill",
            "com.snapchat.android", "com.twitter.android", "com.facebook.katana",
            "com.google.android.youtube", "com.reddit.frontpage", "com.pinterest",
            "com.facebook.orca", "com.whatsapp", "com.discord", "com.tiktok"
    };

    private static final String[] MUSIC = {
            "com.spotify.music", "com.google.android.apps.youtube.music", "com.apple.android.music",
            "deezer.android.app", "com.soundcloud.android", "com.amazon.mp3", "com.anghami",
            "com.gaana", "com.music", "com.netease.cloudmusic"
    };

    private static volatile String pkg = "";
    private static volatile long changedAt = 0L;

    private Scene() { }

    static String pkg() { return pkg; }

    static long changedAt() { return changedAt; }

    static void setApp(String p) {
        if (p == null || p.length() == 0 || p.equals(pkg)) return;
        if (p.equals("com.ozzo.pixelcat")) return;   // ignore our own screens
        pkg = p;
        changedAt = System.currentTimeMillis();
    }

    static int kind(Context c, String p) {
        if (p == null || p.length() == 0) return KIND_OTHER;
        for (String m : MUSIC) if (p.equals(m) || p.startsWith(m)) return KIND_MUSIC;
        for (String s : SOCIAL) if (p.equals(s) || p.startsWith(s)) return KIND_SOCIAL;
        try {
            ApplicationInfo ai = c.getPackageManager().getApplicationInfo(p, 0);
            if (Build.VERSION.SDK_INT >= 26 && ai.category == ApplicationInfo.CATEGORY_GAME) return KIND_GAME;
        } catch (Throwable ignored) { }
        String lower = p.toLowerCase();
        for (String g : GAME_HINTS) if (lower.contains(g)) return KIND_GAME;
        return KIND_OTHER;
    }
}

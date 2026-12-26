package com.ozzo.pixelcat;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;

import java.util.Locale;

/**
 * Holds the language choice. The app has its own English and Arabic copy and lets
 * the reader pick one; "system" follows the phone.
 */
public class CatApp extends Application {

    /** "" = follow the phone, "en", "ar" */
    static final String LANG_SYSTEM = "";

    @Override
    public void onCreate() {
        super.onCreate();
        Locale.setDefault(localeFor(this, Prefs.lang(this)));
    }

    static Locale localeFor(Context c, String code) {
        if ("ar".equals(code)) return new Locale("ar");
        if ("en".equals(code)) return Locale.ENGLISH;
        return systemLocale(c);
    }

    private static Locale systemLocale(Context c) {
        try {
            Configuration cfg = c.getResources().getConfiguration();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && !cfg.getLocales().isEmpty()) {
                return cfg.getLocales().get(0);
            }
        } catch (Throwable ignored) { }
        return Locale.getDefault();
    }

    /** a context that speaks the chosen language and lays out right-to-left for Arabic */
    static Context wrap(Context base) {
        Locale l = localeFor(base, Prefs.lang(base));
        Locale.setDefault(l);
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.setLocale(l);
        cfg.setLayoutDirection(l);
        return base.createConfigurationContext(cfg);
    }

    static void setLang(Context c, String code) {
        Prefs.lang(c, code);
        Locale.setDefault(localeFor(c, code));
    }
}

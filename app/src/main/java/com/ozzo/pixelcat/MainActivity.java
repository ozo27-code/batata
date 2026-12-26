package com.ozzo.pixelcat;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/** The one screen: a preview, three permissions, a few settings. */
public class MainActivity extends Activity {

    private TextView overlayStatus, batteryStatus, accessStatus;
    private CatView preview;
    private Button startBtn;
    private final Button[] skinButtons = new Button[CatSkin.SKIN_COUNT];
    private final Button[] langButtons = new Button[3];

    private static final String[] LANGS = {CatApp.LANG_SYSTEM, "en", "ar"};
    private static final int[] LANG_LABELS = {R.string.lang_system, R.string.lang_english, R.string.lang_arabic};

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(CatApp.wrap(base));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        buildUi();
        maybeAskNotifications();
    }

    // ------------------------------------------------------------------ ui

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(color(R.color.bg));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(TextUtils.getLayoutDirectionFromLocale(Locale.getDefault()));
        int pad = dp(22);
        root.setPadding(pad, dp(30), pad, dp(30));
        scroll.addView(root);

        // header
        root.addView(text(getString(R.string.app_name), 32, R.color.text, true));
        TextView tagline = text(getString(R.string.tagline), 15, R.color.text_dim, false);
        tagline.setPadding(0, dp(6), 0, dp(18));
        root.addView(tagline);

        // the cat herself, tap to change the coat
        preview = new CatView(this);
        preview.setScale(4);
        preview.setSkin(Prefs.skin(this));
        preview.setListener(new CatView.Listener() {
            @Override
            public void onTap() { cycleSkin(); }

            @Override
            public void onDragBy(int dx, int dy) { }

            @Override
            public void onDragStart() { }

            @Override
            public void onDrop() { }

            @Override
            public void onLook(int dx, int dy) { }

            @Override
            public void onTouch(int dx, int dy) { }
        });
        LinearLayout previewBox = new LinearLayout(this);
        previewBox.setGravity(Gravity.CENTER);
        previewBox.addView(preview);
        root.addView(previewBox, lp(-1, -2, 0, 0));

        TextView hint = text(getString(R.string.preview_hint), 13, R.color.text_dim, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(8), 0, dp(20));
        root.addView(hint);

        // start / stop
        startBtn = new Button(this);
        startBtn.setTextSize(18);
        startBtn.setAllCaps(false);
        startBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        startBtn.setTextColor(color(R.color.accent_text));
        startBtn.setBackgroundResource(R.drawable.bg_primary);
        startBtn.setStateListAnimator(null);
        startBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { toggle(); }
        });
        root.addView(startBtn, lp(-1, dp(60), 0, 6));

        // permissions
        section(root, getString(R.string.section_permissions));
        overlayStatus = permCard(root, R.string.perm_overlay_title, R.string.perm_overlay_body,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) { openOverlay(); }
                });
        batteryStatus = permCard(root, R.string.perm_battery_title, R.string.perm_battery_body,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) { openBattery(); }
                });
        accessStatus = permCard(root, R.string.perm_access_title, R.string.perm_access_body,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) { openAccessibility(); }
                });

        // one line about battery settings: on the first run, and again if she keeps dying
        if (!Prefs.batteryHintShown(this) || Prefs.kills(this) >= 2) {
            LinearLayout hintCard = card(root);
            hintCard.addView(text(getString(R.string.battery_hint_title), 16, R.color.warn, true));
            TextView body = text(getString(R.string.battery_hint_body), 14, R.color.text_dim, false);
            body.setLineSpacing(dp(3), 1f);
            body.setPadding(0, dp(6), 0, dp(12));
            hintCard.addView(body);
            Button open = new Button(this);
            open.setText(R.string.open_settings);
            open.setAllCaps(false);
            open.setTextSize(15);
            open.setTextColor(color(R.color.text));
            open.setBackgroundResource(R.drawable.bg_secondary);
            open.setStateListAnimator(null);
            open.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) { openBattery(); }
            });
            hintCard.addView(open, lp(-1, dp(50), 0, 0));
            Prefs.batteryHintShown(this, true);
        }

        // settings
        section(root, getString(R.string.section_settings));

        LinearLayout soundCard = card(root);
        LinearLayout soundRow = new LinearLayout(this);
        soundRow.setOrientation(LinearLayout.HORIZONTAL);
        soundRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView soundLabel = text(getString(R.string.meow_label), 16, R.color.text, false);
        soundRow.addView(soundLabel, lp(0, -2, 1f, 0));
        Switch meow = new Switch(this);
        meow.setChecked(Prefs.sound(this));
        meow.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton b, boolean v) {
                Prefs.sound(MainActivity.this, v);
            }
        });
        soundRow.addView(meow);
        soundCard.addView(soundRow);
        TextView meowHint = text(getString(R.string.meow_hint), 13, R.color.text_dim, false);
        meowHint.setPadding(0, dp(4), 0, 0);
        soundCard.addView(meowHint);

        LinearLayout skinCard = card(root);
        skinCard.addView(text(getString(R.string.skin_label), 16, R.color.text, false));
        // four coats: two rows of two, because four names on one row get squeezed
        LinearLayout skinRow = null;
        for (int i = 0; i < CatSkin.SKIN_COUNT; i++) {
            if (i % 2 == 0) {
                skinRow = new LinearLayout(this);
                skinRow.setOrientation(LinearLayout.HORIZONTAL);
                if (i == 0) skinRow.setPadding(0, dp(10), 0, 0);
                skinCard.addView(skinRow, lp(-1, -2, 0, i == 0 ? 0 : dp(6)));
            }
            final int skin = i;
            Button b = chip(CatSkin.get(i).nameRes);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) { pickSkin(skin); }
            });
            skinButtons[i] = b;
            skinRow.addView(b, lp(0, dp(44), 1f, 0, i % 2 == 0 ? 0 : dp(4)));
        }

        LinearLayout langCard = card(root);
        langCard.addView(text(getString(R.string.language_label), 16, R.color.text, false));
        LinearLayout langRow = new LinearLayout(this);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        langRow.setPadding(0, dp(10), 0, 0);
        for (int i = 0; i < LANGS.length; i++) {
            final String code = LANGS[i];
            Button b = chip(LANG_LABELS[i]);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) { pickLang(code); }
            });
            langButtons[i] = b;
            langRow.addView(b, lp(0, dp(44), 1f, 0, i == 0 ? 0 : dp(4)));
        }
        langCard.addView(langRow);

        // footer: one version number, nothing else
        TextView version = text(getString(R.string.version, versionName()), 13, R.color.text_dim, false);
        version.setGravity(Gravity.CENTER);
        version.setPadding(0, dp(22), 0, 0);
        root.addView(version);

        setContentView(scroll);
    }

    private void section(LinearLayout root, String title) {
        TextView tv = text(title.toUpperCase(Locale.getDefault()), 12, R.color.accent, true);
        // letter spacing breaks the joins in Arabic script
        tv.setLetterSpacing(root.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? 0f : 0.12f);
        tv.setPadding(0, dp(26), 0, dp(2));
        root.addView(tv);
    }

    /** a permission card: title, one line, status, big button. Returns the status line. */
    private TextView permCard(LinearLayout root, int titleRes, int bodyRes, View.OnClickListener l) {
        LinearLayout card = card(root);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(text(getString(titleRes), 17, R.color.text, true), lp(0, -2, 1f, 0));
        TextView status = text("", 13, R.color.text_dim, true);
        row.addView(status);
        card.addView(row);

        TextView body = text(getString(bodyRes), 14, R.color.text_dim, false);
        body.setLineSpacing(dp(3), 1f);
        body.setPadding(0, dp(6), 0, dp(14));
        card.addView(body);

        Button open = new Button(this);
        open.setText(R.string.open_settings);
        open.setAllCaps(false);
        open.setTextSize(15);
        open.setTextColor(color(R.color.text));
        open.setBackgroundResource(R.drawable.bg_secondary);
        open.setStateListAnimator(null);
        open.setOnClickListener(l);
        card.addView(open, lp(-1, dp(50), 0, 0));
        return status;
    }

    private LinearLayout card(LinearLayout root) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        int p = dp(16);
        card.setPadding(p, p, p, p);
        root.addView(card, lp(-1, -2, 0, dp(10)));
        return card;
    }

    private Button chip(int labelRes) {
        Button b = new Button(this);
        b.setText(labelRes);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setStateListAnimator(null);
        return b;
    }

    private TextView text(String s, int sp, int colorRes, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(sp);
        tv.setTextColor(color(colorRes));
        if (bold) tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return tv;
    }

    /** width/height: -1 = match, -2 = wrap; weight applies when width is 0 */
    private LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return lp(w, h, weight, 0, 0);
    }

    private LinearLayout.LayoutParams lp(int w, int h, float weight, int top) {
        return lp(w, h, weight, top, 0);
    }

    private LinearLayout.LayoutParams lp(int w, int h, float weight, int top, int start) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                w < 0 ? (w == -1 ? LinearLayout.LayoutParams.MATCH_PARENT : LinearLayout.LayoutParams.WRAP_CONTENT) : w,
                h < 0 ? (h == -1 ? LinearLayout.LayoutParams.MATCH_PARENT : LinearLayout.LayoutParams.WRAP_CONTENT) : h);
        p.weight = weight;
        p.topMargin = top;
        p.setMarginStart(start);
        return p;
    }

    // ------------------------------------------------------------------ state

    private void refresh() {
        boolean overlay = Settings.canDrawOverlays(this);
        status(overlayStatus, overlay ? R.string.status_on : R.string.status_required,
                overlay ? R.color.ok : R.color.warn);

        boolean unrestricted;
        try {
            android.os.PowerManager pw = (android.os.PowerManager) getSystemService(POWER_SERVICE);
            unrestricted = pw == null || pw.isIgnoringBatteryOptimizations(getPackageName());
        } catch (Throwable t) {
            unrestricted = true;
        }
        status(batteryStatus, unrestricted ? R.string.status_on : R.string.status_recommended,
                unrestricted ? R.color.ok : R.color.warn);

        boolean acc = accessEnabled();
        status(accessStatus, acc ? R.string.status_on : R.string.status_optional,
                acc ? R.color.ok : R.color.text_dim);

        startBtn.setText(Prefs.running(this) ? R.string.stop_cat : R.string.start_cat);
        paintChips();
    }

    private void status(TextView tv, int labelRes, int colorRes) {
        if (tv == null) return;
        tv.setText(labelRes);
        tv.setTextColor(color(colorRes));
    }

    private void paintChips() {
        int skin = Prefs.skin(this);
        for (int i = 0; i < skinButtons.length; i++) paintChip(skinButtons[i], i == skin);
        String lang = Prefs.lang(this);
        for (int i = 0; i < langButtons.length; i++) paintChip(langButtons[i], LANGS[i].equals(lang));
    }

    private void paintChip(Button b, boolean on) {
        if (b == null) return;
        b.setBackgroundResource(on ? R.drawable.bg_chip_on : R.drawable.bg_chip_off);
        b.setTextColor(color(on ? R.color.accent_text : R.color.text));
    }

    private void cycleSkin() {
        pickSkin((Prefs.skin(this) + 1) % CatSkin.SKIN_COUNT);
    }

    private void pickSkin(int skin) {
        Prefs.skin(this, skin);
        if (preview != null) preview.setSkin(skin);
        paintChips();
        if (Prefs.running(this)) reload();
    }

    private void pickLang(String code) {
        if (code.equals(Prefs.lang(this))) return;
        CatApp.setLang(this, code);
        reload();
        recreate();
    }

    private void reload() {
        Intent i = new Intent(this, CatService.class).setAction(CatService.ACTION_RELOAD);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i);
        else startService(i);
    }

    private void toggle() {
        if (Prefs.running(this)) {
            stopService(new Intent(this, CatService.class).setAction(CatService.ACTION_STOP));
            Prefs.running(this, false);
            refresh();
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            toast(getString(R.string.toast_need_overlay));
            openOverlay();
            return;
        }
        try {
            Intent i = new Intent(this, CatService.class).setAction(CatService.ACTION_START);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i);
            else startService(i);
            toast(getString(R.string.toast_started));
        } catch (Throwable t) {
            toast(getString(R.string.toast_failed, t.getClass().getSimpleName()));
        }
        refresh();
    }

    private void openOverlay() {
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
            } catch (Throwable t2) {
                toast(getString(R.string.toast_no_settings));
            }
        }
    }

    private void openBattery() {
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Throwable t2) {
                toast(getString(R.string.toast_no_settings));
            }
        }
    }

    private void openAccessibility() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Throwable t) {
            toast(getString(R.string.toast_no_settings));
        }
    }

    private void maybeAskNotifications() {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
            } catch (Throwable ignored) { }
        }
    }

    private boolean accessEnabled() {
        try {
            String flat = Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return flat != null && flat.contains(getPackageName() + "/");
        } catch (Throwable t) {
            return false;
        }
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "";
        }
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    private int color(int res) {
        return getResources().getColor(res);
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
        if (preview != null) {
            preview.setPose(CatRenderer.SIT, 0, 1);
            preview.setSkin(Prefs.skin(this));
        }
    }
}

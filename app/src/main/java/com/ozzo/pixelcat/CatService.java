package com.ozzo.pixelcat;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.WindowManager;

import java.util.Calendar;
import java.util.Random;

/**
 * Foreground service that owns the floating cat window and her behaviour.
 *
 * Pacing: one state lasts 20 to 30 seconds, never less. Reactions to something that
 * just happened (a tap, being picked up, a song starting, a scroll) are short overlays
 * that play once and then give the screen back to whatever she was doing.
 *
 * The rotation: everything she can do goes into one bag, the bag is shuffled, and she
 * works through it in that order. The bag is reshuffled every time and is never dealt
 * twice in the same order. When the bag runs out she dozes, naps, wakes up and the next
 * shuffled bag starts. Nothing about the order is fixed, and she never gets bored
 * before she has shown everything she knows.
 */
public class CatService extends Service implements CatView.Listener {

    static final String ACTION_START = "com.ozzo.pixelcat.START";
    static final String ACTION_STOP = "com.ozzo.pixelcat.STOP";
    static final String ACTION_RELOAD = "com.ozzo.pixelcat.RELOAD";
    private static final String CHANNEL = "cat";
    private static final int NOTIF_ID = 42;

    /** one state lasts between these two, and never less */
    private static final long STATE_MIN_MS = 20000L;
    private static final long STATE_MAX_MS = 30000L;

    private static long slotMs(Random r) {
        return STATE_MIN_MS + r.nextInt((int) (STATE_MAX_MS - STATE_MIN_MS));
    }

    /**
     * Everything she does while awake, one entry per appearance. She goes through the
     * whole bag before she sleeps, so nothing is left out; the states that repeat are
     * the idle ones (sitting, looking around, loafing, being bored), which is how a real
     * cat spends most of an afternoon. The bag is shuffled, so boredom turns up between
     * a run and a groom, not as a phase of its own.
     */
    private static final int[] REPERTOIRE = {
            CatRenderer.SIT, CatRenderer.SIT, CatRenderer.LOOK, CatRenderer.LOOK,
            CatRenderer.WALK, CatRenderer.GROOM, CatRenderer.TAILFLICK, CatRenderer.PERCH,
            CatRenderer.STRETCHUP, CatRenderer.BLEP, CatRenderer.SNIFF, CatRenderer.LOAF,
            CatRenderer.LOAF, CatRenderer.BISCUIT, CatRenderer.PEEK, CatRenderer.EAT,
            CatRenderer.PLAY, CatRenderer.SCRATCH, CatRenderer.BORED, CatRenderer.BORED,
            CatRenderer.BORED, CatRenderer.YAWN, CatRenderer.STRETCH, CatRenderer.SHY,
            CatRenderer.BOX, CatRenderer.ZOOMIES, CatRenderer.CHASE, CatRenderer.RUN,
            CatRenderer.SPIN, CatRenderer.HIGHFIVE, CatRenderer.HAIRBALL, CatRenderer.WAVE,
            CatRenderer.DIZZY, CatRenderer.MEOW,
            CatRenderer.BALL_BAT, CatRenderer.BALL_PUSH, CatRenderer.BALL_CARRY,
            CatRenderer.GROOM_FACE, CatRenderer.GROOM_CHEST, CatRenderer.GROOM_TAIL,
            CatRenderer.LICK_PAW, CatRenderer.KNEAD_SOFT, CatRenderer.STRETCH_DOWN,
            CatRenderer.ROLL_OVER, CatRenderer.FLOP, CatRenderer.SIT_TALL,
            CatRenderer.PERCH_LOOK, CatRenderer.SCRATCH_POST, CatRenderer.CHASE_TAIL,
            CatRenderer.PLAY_PAW, CatRenderer.MEOW_SOFT, CatRenderer.MEOW_LOUD,
            CatRenderer.SLOW_BLINK, CatRenderer.HEAD_TILT, CatRenderer.TAIL_WRAP,
            CatRenderer.YAWN_BIG
    };

    /** the ways she can fall asleep; one is picked each time */
    private static final int[] SLEEP_POSES = {
            CatRenderer.SLEEP, CatRenderer.SLEEP_CURL, CatRenderer.SLEEP_SIDE,
            CatRenderer.SLEEP_BELLY, CatRenderer.SLEEP_TWITCH
    };

    /** when music is playing */
    private static final int[] MUSIC_POOL = {
            CatRenderer.MUSIC_BOP, CatRenderer.MUSIC_SWAY, CatRenderer.MUSIC_PAW,
            CatRenderer.MUSIC_SING, CatRenderer.MUSIC_BOP, CatRenderer.MUSIC_SWAY
    };

    /** when a game is in front */
    private static final int[] GAME_POOL = {
            CatRenderer.GAME_STICK, CatRenderer.GAME_LEAN, CatRenderer.GAME_FOCUS,
            CatRenderer.GAME_STICK, CatRenderer.GAME_WIN, CatRenderer.GAME_LOSE
    };

    /** petted: every one of these shows hearts, so a pet always lands */
    private static final int[] TAP_POOL = {
            CatRenderer.LOVE, CatRenderer.HAPPY, CatRenderer.PURR, CatRenderer.LOVE,
            CatRenderer.NUZZLE, CatRenderer.PET_ROLL, CatRenderer.HAPPY, CatRenderer.NUZZLE
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private WindowManager wm;
    private CatView view;
    private WindowManager.LayoutParams params;
    private int state = CatRenderer.SIT, frame = 0, facing = 1;
    private int posX, posY;
    private long stateStartedAt, lastInteraction, lastReactionAt;
    private long stateLengthMs;
    private boolean asleep, added;
    private BroadcastReceiver screenReceiver;

    // walking somewhere
    private boolean moving;
    private int targetX, targetY;
    private float speed;
    private long lastMoveAt;

    // picked up and dropped
    private boolean holding, falling;
    private long holdStartedAt;
    private float fallSpeed;

    // the state she goes back to when a brief reaction is over
    private boolean reacting;
    private int backState = CatRenderer.SIT;
    private long backStartedAt, backLengthMs;

    // a reaction that follows the current one (land, then shake it off)
    private int queuedState = -1;
    private long queuedAt;

    // pacing
    private long asleepSince = 0L;

    // the rotation: one shuffled bag of everything she can do
    private static final int PHASE_AWAKE = 0, PHASE_DOZE = 1, PHASE_NAP = 2;
    private int phase = PHASE_AWAKE;
    private int[] queue = new int[0];
    private int queuePos = 0;
    private int[] lastQueue = null;

    // being alive rather than animated
    private long startedAt = 0L;
    private long nextBlinkAt = 0L, blinkUntil = 0L;
    private long nextGlanceAt = 0L, lookUntil = 0L;
    private long nextMeowAt = 0L;
    private int lookX = 0, lookY = 0;

    // chasing his finger: crouch, wiggle, spring, miss, look around
    private static final int[] CHASE = {
            CatRenderer.CROUCH, CatRenderer.WIGGLE, CatRenderer.SPRING,
            CatRenderer.MISS, CatRenderer.LOOKAROUND
    };
    private int[] chain = new int[0];
    private int chainPos = 0;
    private int chaseDir = 1;
    private long lastChaseAt = 0L;
    private long lastFingerAt = 0L;

    // context
    private long lastMusicCheck = 0L, lastMusicChangeAt = 0L, lastAppCheck = 0L, lastWatchAt = 0L,
            lastScrollReactAt = 0L, lastNagAt = 0L, lastComplainAt = 0L;
    private boolean musicOn = false, prevScrolling = false;
    private String lastPkg = "";

    // sound
    private SoundPool soundPool;
    private int meowId = 0;

    /**
     * If the overlay is gone while the service still believes it is running, put it back.
     * Some launchers drop the window on a display change; the service itself carries on.
     */
    private final Runnable watchdog = new Runnable() {
        @Override
        public void run() {
            try {
                if (Prefs.running(CatService.this) && Settings.canDrawOverlays(CatService.this)) {
                    boolean gone = added && (view == null || view.getWindowToken() == null);
                    if (!added || gone) {
                        if (added) hide();
                        if (view == null) buildView();
                        add();
                    }
                }
            } catch (Throwable ignored) { }
            handler.postDelayed(this, 30000L);
        }
    };

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(CatApp.wrap(base));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        startForegroundCompat();
        if (!Settings.canDrawOverlays(this)) {
            // nothing to float over: say so and stop instead of crashing
            Prefs.running(this, false);
            stopSelf();
            return;
        }
        buildView();
        initSound();
        screenReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) hide();
                else if (Intent.ACTION_SCREEN_ON.equals(i.getAction())) show();
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        registerReceiver(screenReceiver, f);
        lastInteraction = System.currentTimeMillis();
        lastMoveAt = lastInteraction;
        lastPkg = Scene.pkg();
        startedAt = lastInteraction;
        nextMeowAt = lastInteraction + 240000L + rnd.nextInt(300000);
        nextBlinkAt = lastInteraction + 1500L + rnd.nextInt(4000);
        newCycle();
        enterBase(takeNext());
        handler.post(tick);
        handler.postDelayed(watchdog, 20000L);
    }

    private void initSound() {
        try {
            soundPool = new SoundPool.Builder().setMaxStreams(2).build();
            meowId = soundPool.load(this, R.raw.meow, 1);
        } catch (Throwable t) {
            soundPool = null;
        }
    }

    private void meow() {
        if (soundPool == null || meowId == 0) return;
        if (!Prefs.sound(this)) return;
        try {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            // silent or vibrate: stay quiet
            if (am != null && am.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return;
            soundPool.play(meowId, 0.55f, 0.55f, 0, 0, 1f);
        } catch (Throwable ignored) { }
    }

    private void startForegroundCompat() {
        // the service context keeps the language it was created with, so read the copy
        // through a context that has the language picked in settings right now
        Context loc = CatApp.wrap(this);
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, loc.getString(R.string.app_name),
                    NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(this, MainActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, flags);

        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        b.setContentTitle(loc.getString(R.string.notif_title))
                .setContentText(loc.getString(R.string.notif_text))
                .setSmallIcon(R.drawable.ic_cat)
                .setColor(getResources().getColor(R.color.accent))
                .setOngoing(true)
                .setContentIntent(pi)
                .addAction(new Notification.Action.Builder(null, loc.getString(R.string.notif_open), pi).build())
                .addAction(new Notification.Action.Builder(null, loc.getString(R.string.notif_stop),
                        PendingIntent.getService(this, 1, new Intent(this, CatService.class).setAction(ACTION_STOP), flags)).build());
        Notification n = b.build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, n);
        }
    }

    /** she has been stopped: say so, and keep a way back in */
    private void postStoppedNotification() {
        try {
            Context loc = CatApp.wrap(this);
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), flags);
            PendingIntent start = PendingIntent.getService(this, 2,
                    new Intent(this, CatService.class).setAction(ACTION_START), flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? new Notification.Builder(this, CHANNEL)
                    : new Notification.Builder(this);
            b.setContentTitle(loc.getString(R.string.notif_stopped_title))
                    .setContentText(loc.getString(R.string.notif_stopped_text))
                    .setSmallIcon(R.drawable.ic_cat)
                    .setColor(getResources().getColor(R.color.accent))
                    .setAutoCancel(true)
                    .setContentIntent(open)
                    .addAction(new Notification.Action.Builder(null, loc.getString(R.string.notif_start), start).build())
                    .addAction(new Notification.Action.Builder(null, loc.getString(R.string.notif_open), open).build());
            nm.notify(NOTIF_ID + 1, b.build());
        } catch (Throwable ignored) { }
    }

    private void buildView() {
        view = new CatView(this);
        view.setSkin(Prefs.skin(this));
        view.setScale(Prefs.scale(this));
        view.setListener(this);
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        if (Prefs.ghost(this)) flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                type, flags, PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        DisplayMetrics m = display();
        posX = Math.max(0, m.widthPixels - view.windowWidth() - dp(8));
        posY = Math.max(0, m.heightPixels - view.windowHeight() - dp(56));
        params.x = posX;
        params.y = posY;
    }

    private void add() {
        if (added || view == null) return;
        try {
            wm.addView(view, params);
            added = true;
        } catch (Throwable t) {
            Prefs.running(this, false);
            stopSelf();
        }
    }

    private void hide() {
        if (!added) return;
        try { wm.removeView(view); } catch (Throwable ignored) { }
        added = false;
    }

    private void show() { add(); }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String a = intent == null ? null : intent.getAction();
        if (ACTION_STOP.equals(a)) {
            Prefs.running(this, false);
            postStoppedNotification();
            stopSelf();
            return START_NOT_STICKY;
        }
        Prefs.running(this, true);
        if (view == null) buildView();
        view.setSkin(Prefs.skin(this));
        view.setScale(Prefs.scale(this));
        int f = params.flags;
        if (Prefs.ghost(this)) f |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        else f &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        params.flags = f;
        if (!added) add();
        else {
            params.width = view.windowWidth();
            params.height = view.windowHeight();
            try { wm.updateViewLayout(view, params); } catch (Throwable ignored) { }
        }
        // keeps the notification in the language picked in settings
        startForegroundCompat();
        return START_STICKY;
    }

    // ---------------------------------------------------------------- pacing

    /**
     * How long she naps. No clock in here: cats are half nocturnal, so she is as likely
     * to be up at three in the morning as at three in the afternoon.
     */
    private long sleepLengthMs() {
        return 90000L + rnd.nextInt(120000);   // 1.5 to 3.5 minutes
    }

    /** the state she settles into; always between STATE_MIN_MS and STATE_MAX_MS */
    private void enterBase(int s) {
        enterBase(s, slotMs(rnd));
    }

    private void enterBase(int s, long len) {
        state = s;
        frame = 0;
        stateStartedAt = System.currentTimeMillis();
        stateLengthMs = Math.max(STATE_MIN_MS, len);
        backState = s;
        backStartedAt = stateStartedAt;
        backLengthMs = stateLengthMs;
        reacting = false;
        asleep = CatRenderer.sleeping(s);
        if (asleep) asleepSince = stateStartedAt;
        moving = false;
        holding = false;
        if (s == CatRenderer.WALK) {
            roam(dp(26));
        } else if (s == CatRenderer.RUN || s == CatRenderer.CHASE
                || s == CatRenderer.ZOOMIES || s == CatRenderer.SPIN) {
            roam(dp(70));
        } else if (s == CatRenderer.BALL_PUSH) {
            roam(dp(18));      // pushing it along, so slower than a walk
        } else if (s == CatRenderer.BALL_CARRY) {
            roam(dp(24));
        }
    }

    /** a short reaction that plays once and then gives the screen back */
    private void react(int s, long ms) {
        if (!reacting) {
            backState = state;
            backStartedAt = stateStartedAt;
            backLengthMs = stateLengthMs;
        }
        state = s;
        frame = 0;
        stateStartedAt = System.currentTimeMillis();
        stateLengthMs = ms;
        reacting = true;
        moving = false;
    }

    private void endReaction() {
        if (!reacting) return;
        reacting = false;
        if (state == CatRenderer.SPRING) moving = false;
        state = backState;
        stateStartedAt = backStartedAt;
        stateLengthMs = backLengthMs;
    }

    /** how long one play-through of a one-shot animation takes */
    private long animMs(int s) {
        return Math.max(600L, CatRenderer.frames(s) * 1000L / CatRenderer.fps(s));
    }

    private void wakeUp() {
        lastInteraction = System.currentTimeMillis();
        lastReactionAt = lastInteraction;
        if (!asleep) return;
        asleep = false;
        newCycle();
        enterBase(takeNext());
        react(CatRenderer.SURPRISE, 1500);
    }

    /** frame for the current state; one-shot animations repeat with a short rest between */
    private int frameFor(int s, long elapsed) {
        int n = CatRenderer.frames(s);
        if (n <= 1) return 0;
        int fps = Math.max(1, CatRenderer.fps(s));
        long dur = Math.max(1L, n * 1000L / fps);
        if (CatRenderer.loops(s)) return (int) ((elapsed * fps / 1000L) % n);
        long rest = 5200L + (s % 4) * 1300L;
        long t = elapsed % (dur + rest);
        if (t >= dur) return 0;
        return (int) Math.min(n - 1, t * fps / 1000L);
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long now = System.currentTimeMillis();
            long dt = now - lastMoveAt;
            lastMoveAt = now;
            if (dt <= 0 || dt > 400) dt = 16;

            long idle = now - lastInteraction;
            checkMusic(now);
            checkApp(now);
            checkScroll(now);

            if (falling) {
                fall(dt);
            } else if (reacting) {
                if (now - stateStartedAt >= stateLengthMs) endReaction();
            } else if (asleep) {
                if (now - stateStartedAt > stateLengthMs) {
                    if (state != CatRenderer.DEEPSLEEP && rnd.nextInt(6) == 0) {
                        // very long nap: go deeper for a while
                        state = CatRenderer.DEEPSLEEP;
                        stateStartedAt = now;
                        stateLengthMs = 150000L + rnd.nextInt(150000);
                        backState = state;
                        backStartedAt = stateStartedAt;
                        backLengthMs = stateLengthMs;
                    } else {
                        // nap over: get up and start a fresh shuffled bag
                        asleep = false;
                        lastInteraction = now;
                        startCycleAfterSleep();
                    }
                }
            } else if (now - stateStartedAt > stateLengthMs) {
                // awake: the shuffled bag decides what is next, never the clock
                next();
            }

            if (!reacting && !falling && chainPos < chain.length) {
                int step = chain[chainPos++];
                if (step == CatRenderer.SPRING) pounce();
                react(step, animMs(step) + 380L);
            }

            if (!reacting && !falling && queuedState >= 0 && now >= queuedAt) {
                int s = queuedState;
                queuedState = -1;
                react(s, animMs(s) + 500L);
            }

            updateFace(now);
            frame = frameFor(state, now - stateStartedAt);
            if (moving) move(dt);
            maybeMeow(now);

            if (view != null) {
                view.setPose(state, frame, facing, blinkUntil > now ? 1 : 0, lookX, lookY, breath(now));
            }
            handler.postDelayed(this, 1000L / Math.max(1, CatRenderer.fps(state)));
        }
    };

    // ---------------------------------------------------------------- moving around

    private DisplayMetrics display() {
        DisplayMetrics m = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(m);
        return m;
    }

    private int maxX() {
        return Math.max(0, display().widthPixels - view.windowWidth());
    }

    private int maxY() {
        return Math.max(dp(24), display().heightPixels - view.windowHeight() - dp(8));
    }

    /** anywhere on the screen: left, right, top, bottom */
    private void roam(float pxPerSecond) {
        targetX = dp(4) + rnd.nextInt(Math.max(1, maxX() - dp(8)));
        targetY = dp(28) + rnd.nextInt(Math.max(1, maxY() - dp(28)));
        speed = pxPerSecond;
        moving = true;
        facing = targetX >= posX ? 1 : -1;
    }

    private void move(long dt) {
        float dx = targetX - posX, dy = targetY - posY;
        float dist = (float) Math.hypot(dx, dy);
        float step = speed * dt / 1000f;
        if (dist <= Math.max(dp(2), step)) {
            posX = targetX;
            posY = targetY;
            applyPos();
            if (state == CatRenderer.WALK || state == CatRenderer.RUN
                    || state == CatRenderer.CHASE || state == CatRenderer.ZOOMIES
                    || state == CatRenderer.SPIN || state == CatRenderer.BALL_PUSH
                    || state == CatRenderer.BALL_CARRY) {
                roam(speed);      // keep wandering for the rest of this state
            } else {
                moving = false;
            }
            return;
        }
        if (Math.abs(dx) > 1) facing = dx > 0 ? 1 : -1;
        posX += Math.round(dx / dist * step);
        posY += Math.round(dy / dist * step);
        applyPos();
    }

    private void applyPos() {
        DisplayMetrics m = display();
        posX = Math.min(Math.max(0, posX), Math.max(0, m.widthPixels - view.windowWidth()));
        posY = Math.min(Math.max(0, posY), Math.max(0, m.heightPixels - view.windowHeight()));
        params.x = posX;
        params.y = posY;
        try { wm.updateViewLayout(view, params); } catch (Throwable ignored) { }
    }

    /** let go in the air: she falls and lands instead of hanging there */
    private void fall(long dt) {
        fallSpeed += dp(2400) * dt / 1000f;
        fallSpeed = Math.min(fallSpeed, dp(1800));
        posY += Math.round(fallSpeed * dt / 1000f);
        int floor = maxY();
        if (posY >= floor) {
            posY = floor;
            falling = false;
            fallSpeed = 0f;
            applyPos();
            land();
        } else {
            applyPos();
        }
    }

    private void land() {
        lastInteraction = System.currentTimeMillis();
        enterBase(CatRenderer.SIT);
        react(CatRenderer.LAND, animMs(CatRenderer.LAND) + 300L);
        queuedState = CatRenderer.SHAKE;
        queuedAt = System.currentTimeMillis() + animMs(CatRenderer.LAND) + 450L;
    }

    // ---------------------------------------------------------------- context

    private void checkMusic(long now) {
        if (now - lastMusicCheck < 2500L) return;
        lastMusicCheck = now;
        boolean on;
        try {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            on = am != null && am.isMusicActive();
        } catch (Throwable t) {
            on = false;
        }
        if (on == musicOn) return;
        musicOn = on;
        // a video that starts and stops twice a second is not worth two reactions
        if (now - lastMusicChangeAt < 15000L) return;
        lastMusicChangeAt = now;
        if (on) {
            lastInteraction = now;
            lastReactionAt = now;
            if (asleep) wakeUp();
            else enterBase(CatRenderer.MUSIC_BOP);
        } else if (!asleep) {
            lastReactionAt = now;
            enterBase(CatRenderer.SIT);
            react(CatRenderer.MUSIC_OFF, 2600);
        }
    }

    private void checkApp(long now) {
        String p = Scene.pkg();
        if (p.equals(lastPkg)) return;
        lastPkg = p;
        lastInteraction = now;
        if (asleep) { wakeUp(); return; }
        if (reacting || falling || holding) return;
        if (now - lastAppCheck < 20000L) return;
        int kind = Scene.kind(this, p);
        if (kind == Scene.KIND_GAME) {
            lastAppCheck = now;
            lastReactionAt = now;
            enterBase(CatRenderer.GAME_STICK);
        } else if (kind == Scene.KIND_MUSIC) {
            lastAppCheck = now;
            lastReactionAt = now;
            enterBase(CatRenderer.MUSIC_BOP);
        } else if (kind == Scene.KIND_SOCIAL && now - lastWatchAt > 180000L) {
            // a quick glance at the phone, then back to what she was doing
            lastAppCheck = now;
            lastWatchAt = now;
            lastReactionAt = now;
            react(CatRenderer.WATCH, 2200);
        }
    }

    private void checkScroll(long now) {
        boolean scrolling = ScrollBus.active();
        boolean started = scrolling && !prevScrolling;
        prevScrolling = scrolling;
        if (!started) return;

        lastInteraction = now;
        if (asleep) { wakeUp(); return; }
        if (reacting || falling || holding) return;

        // a finger moving over the screen is still a finger: sometimes she goes for it
        maybeFingerPlay(now, 0);
        if (reacting) return;

        int kind = Scene.kind(this, Scene.pkg());
        if (kind != Scene.KIND_SOCIAL) return;

        // the scroll reaction is rare and short: at most once every few minutes
        if (now - lastScrollReactAt > 170000L) {
            lastScrollReactAt = now;
            lastReactionAt = now;
            int pick = rnd.nextInt(5) == 0 ? CatRenderer.SCROLL_LIE : CatRenderer.SCROLL;
            react(pick, animMs(pick) + 400L + rnd.nextInt(500));
        }

        // one sign, only after minutes of non-stop scrolling
        long streak = ScrollBus.streakMs();
        if (streak > 240000L && now - lastNagAt > 900000L) {
            lastNagAt = now;
            lastReactionAt = now;
            react(CatRenderer.STOP_SCROLL, 3200);
        }
    }

    /** what comes after the state that just ended */
    private void next() {
        long now = System.currentTimeMillis();
        int kind = Scene.kind(this, Scene.pkg());

        // something is going on around her: she reacts to that instead of the bag
        if (musicOn) { enterBase(pickFrom(MUSIC_POOL)); return; }
        if (kind == Scene.KIND_GAME) { enterBase(pickFrom(GAME_POOL)); return; }

        if (phase == PHASE_DOZE) {
            // she has been through everything she knows: a little doze, then the nap
            phase = PHASE_NAP;
            enterBase(SLEEP_POSES[rnd.nextInt(SLEEP_POSES.length)], sleepLengthMs());
            return;
        }
        if (phase == PHASE_NAP) return;      // the sleep branch in tick() ends it

        if (queuePos >= queue.length) {
            phase = PHASE_DOZE;
            enterBase(CatRenderer.DOZE, 40000L + rnd.nextInt(45000));   // 40-85s of dozing
            return;
        }
        enterBase(takeNext());
        if (state == CatRenderer.MEOW) meowIfAllowed(now);
    }

    private int pickFrom(int[] pool) {
        int pick = pool[rnd.nextInt(pool.length)];
        if (pick == state) pick = pool[rnd.nextInt(pool.length)];
        return pick;
    }

    /** the next state out of the bag, never the same one twice in a row */
    private int takeNext() {
        if (queuePos >= queue.length) return CatRenderer.SIT;
        int pick = queue[queuePos++];
        if (pick == state && queuePos < queue.length) pick = queue[queuePos++];
        return pick;
    }

    /** a new shuffled bag; the same order never comes up twice */
    private void newCycle() {
        int[] q = REPERTOIRE.clone();
        int n = q.length;
        for (int attempt = 0; attempt < 16; attempt++) {
            for (int i = n - 1; i > 0; i--) {
                int j = rnd.nextInt(i + 1);
                int t = q[i];
                q[i] = q[j];
                q[j] = t;
            }
            if (lastQueue == null) break;
            boolean same = q.length == lastQueue.length;
            if (same) {
                for (int i = 0; i < n && same; i++) if (q[i] != lastQueue[i]) same = false;
            }
            if (!same && q[0] != lastQueue[lastQueue.length - 1]) break;
        }
        lastQueue = q;
        queue = q;
        queuePos = 0;
        phase = PHASE_AWAKE;
    }

    /** the nap is over: wake up, then straight into a new bag */
    private void startCycleAfterSleep() {
        newCycle();
        enterBase(takeNext());
        react(CatRenderer.WAKE, 2200);
    }

    // ---------------------------------------------------------------- alive

    /** irregular blinking, the odd glance around, and eyes that let go of the finger */
    private void updateFace(long now) {
        if (blinkUntil != 0L && now >= blinkUntil) blinkUntil = 0L;
        boolean eyesClosed = asleep || CatRenderer.sleeping(state);
        if (!eyesClosed && blinkUntil == 0L && now >= nextBlinkAt) {
            blinkUntil = now + 90L + rnd.nextInt(90);
            nextBlinkAt = now + 1900L + rnd.nextInt(5600);
            if (rnd.nextInt(5) == 0) nextBlinkAt = now + 260L;      // a double blink
        }
        if (lookUntil != 0L && now > lookUntil) {
            lookX = 0;
            lookY = 0;
            lookUntil = 0L;
        }
        if (!eyesClosed && !reacting && lookUntil == 0L && now >= nextGlanceAt) {
            // nothing is happening, so she looks around on her own
            lookX = rnd.nextInt(3) - 1;
            lookY = rnd.nextInt(5) == 0 ? 1 : 0;
            lookUntil = now + 900L + rnd.nextInt(1700);
            nextGlanceAt = now + 5000L + rnd.nextInt(11000);
        }
    }

    /** 0, 1 or 2: empty, halfway, full. Slow while she sleeps. */
    private int breath(long now) {
        double period = asleep ? 5400.0 : 3000.0;
        return (int) Math.round(1 - Math.cos((now - startedAt) * 2 * Math.PI / period));
    }

    /** a meow every few minutes, unprompted */
    private void maybeMeow(long now) {
        if (asleep || reacting || holding || falling) return;
        if (now < nextMeowAt) return;
        nextMeowAt = now + 240000L + rnd.nextInt(420000);   // 4 to 11 minutes
        meowIfAllowed(now);
        react(CatRenderer.MEOW, animMs(CatRenderer.MEOW) + 600L);
    }

    /** the meow sound, at most once every 45 seconds */
    private void meowIfAllowed(long now) {
        if (now - lastComplainAt < 45000L) return;
        lastComplainAt = now;
        meow();
    }

    @Override
    public void onTap() {
        lastInteraction = System.currentTimeMillis();
        lastReactionAt = lastInteraction;
        if (asleep) {
            wakeUp();
            return;
        }
        meow();
        queuedState = -1;
        chain = new int[0];
        chainPos = 0;
        int pick = TAP_POOL[rnd.nextInt(TAP_POOL.length)];
        react(pick, animMs(pick) + 700L);
    }

    @Override
    public void onLook(int dx, int dy) {
        long now = System.currentTimeMillis();
        lookX = dx;
        lookY = dy;
        lookUntil = now + 2600L;
        nextGlanceAt = lookUntil + 4000L + rnd.nextInt(8000);
        lastInteraction = now;
    }

    @Override
    public void onTouch(int dx, int dy) {
        long now = System.currentTimeMillis();
        lastInteraction = now;
        maybeFingerPlay(now, dx);
    }

    /**
     * A finger is on her, or moving over the screen. Roughly a third of the time she
     * goes for it - crouch, wiggle, spring, land on nothing, look around. The rest of
     * the time she watches it, flicks her tail at it, or does not care at all. One
     * decision per touch, and never two chases close together, so it stays a thing
     * that happens rather than the only thing that happens.
     */
    private void maybeFingerPlay(long now, int dx) {
        if (asleep || holding || falling || reacting) return;
        if (now - lastFingerAt < 12000L) return;      // not a decision per finger move
        lastFingerAt = now;
        int roll = rnd.nextInt(100);
        if (roll < 35) {
            if (now - lastChaseAt < 45000L) return;   // not twice in a row
            lastChaseAt = now;
            chaseDir = dx == 0 ? (rnd.nextBoolean() ? 1 : -1) : dx;
            chain = CHASE;
            chainPos = 0;
            queuedState = -1;
        } else if (roll < 57) {
            // she just watches it go by
            react(CatRenderer.WATCH, 2400L);
        } else if (roll < 78) {
            // a flick of the tail, then back to what she was doing
            react(CatRenderer.TAILFLICK, animMs(CatRenderer.TAILFLICK) + 600L);
        }
        // the last quarter: she ignores him completely
    }

    /** the spring: a short hop towards where the finger was */
    private void pounce() {
        int dir = chaseDir == 0 ? 1 : chaseDir;
        facing = dir;
        int reach = dp(70) + rnd.nextInt(dp(50));
        targetX = Math.max(dp(2), Math.min(maxX() - dp(2), posX + dir * reach));
        targetY = Math.max(dp(24), Math.min(maxY() - dp(2), posY - dp(24)));
        speed = dp(1100);
        moving = true;
    }

    @Override
    public void onDragStart() {
        lastInteraction = System.currentTimeMillis();
        lastReactionAt = lastInteraction;
        if (asleep) {
            asleep = false;
            enterBase(CatRenderer.SIT);
        }
        holding = true;
        falling = false;
        moving = false;
        queuedState = -1;
        chain = new int[0];
        chainPos = 0;
        holdStartedAt = lastInteraction;
        react(CatRenderer.DANGLE, 600000L);
    }

    @Override
    public void onDragBy(int dx, int dy) {
        lastInteraction = System.currentTimeMillis();
        if (!holding) onDragStart();
        posX += dx;
        posY += dy;
        applyPos();
        // held for a moment: she gets a bit annoyed
        if (state != CatRenderer.ANNOY && lastInteraction - holdStartedAt > 1400L) {
            react(CatRenderer.ANNOY, 600000L);
        }
    }

    @Override
    public void onDrop() {
        lastInteraction = System.currentTimeMillis();
        holding = false;
        reacting = false;
        moving = false;
        queuedState = -1;
        state = CatRenderer.SURPRISE;
        stateStartedAt = lastInteraction;
        stateLengthMs = 600000L;
        falling = true;
        fallSpeed = 0f;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (screenReceiver != null) {
            try { unregisterReceiver(screenReceiver); } catch (Throwable ignored) { }
        }
        if (soundPool != null) {
            try { soundPool.release(); } catch (Throwable ignored) { }
            soundPool = null;
        }
        hide();
        boolean wanted = Prefs.running(this);
        Prefs.running(this, false);
        super.onDestroy();
        // killed by the system rather than stopped by him: come back, but not for ever
        if (wanted && Prefs.kills(this) < 6) {
            Prefs.noteKill(this);
            try {
                Intent again = new Intent(this, CatService.class);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(again);
                else startService(again);
            } catch (Throwable ignored) { }
        }
    }

    @Override
    public void onTaskRemoved(Intent root) {
        // swiping the app away should not take her off the screen
        if (Prefs.running(this)) {
            try {
                Intent again = new Intent(this, CatService.class);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(again);
                else startService(again);
            } catch (Throwable ignored) { }
        }
        super.onTaskRemoved(root);
    }

    @Override
    public IBinder onBind(Intent i) { return null; }
}

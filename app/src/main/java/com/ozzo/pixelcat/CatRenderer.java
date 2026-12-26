package com.ozzo.pixelcat;

/**
 * Draws the cat. All art is generated in code from ellipses, lines and curves,
 * so there are no image files and no third-party sprite sheets anywhere in this app.
 * Logical canvas is W x H "pixels"; the view scales it up with nearest-neighbour.
 */
final class CatRenderer {
    static final int W = 44;
    static final int H = 40;

    // ---- states (57 of them) ----
    static final int SIT = 0, LOOK = 1, WALK = 2, RUN = 3, SLEEP = 4, DOZE = 5,
            STRETCH = 6, YAWN = 7, HAPPY = 8, PURR = 9, SURPRISE = 10, EAT = 11,
            PLAY = 12, GROOM = 13, SCRATCH = 14, SCROLL = 15, CHASE = 16, PERCH = 17,
            WAVE = 18, MEOW = 19, SHY = 20, BORED = 21, LOVE = 22, DEEPSLEEP = 23,
            STRETCHUP = 24, TAILFLICK = 25,
            MUSIC_BOP = 26, MUSIC_SWAY = 27, MUSIC_PAW = 28, MUSIC_SING = 29, MUSIC_OFF = 30,
            GAME_STICK = 31, GAME_WIN = 32, GAME_LOSE = 33, GAME_LEAN = 34, GAME_FOCUS = 35,
            WATCH = 36, STOP_SCROLL = 37, DIZZY = 38, SCROLL_LIE = 39, PEEK = 40,
            PET_ROLL = 41, NUZZLE = 42, BISCUIT = 43, ZOOMIES = 44, BOX = 45,
            LOAF = 46, HAIRBALL = 47, BLEP = 48, HIGHFIVE = 49, SPIN = 50,
            SNIFF = 51, WAKE = 52,
            DANGLE = 53, ANNOY = 54, LAND = 55, SHAKE = 56,
            BALL_BAT = 57, BALL_PUSH = 58, BALL_CARRY = 59,
            CROUCH = 60, WIGGLE = 61, SPRING = 62, MISS = 63, LOOKAROUND = 64,
            GROOM_FACE = 65, GROOM_CHEST = 66, GROOM_TAIL = 67, LICK_PAW = 68,
            KNEAD_SOFT = 69, STRETCH_DOWN = 70, ROLL_OVER = 71, FLOP = 72,
            SLEEP_CURL = 73, SLEEP_SIDE = 74, SLEEP_BELLY = 75, SLEEP_TWITCH = 76,
            SIT_TALL = 77, PERCH_LOOK = 78, SCRATCH_POST = 79, CHASE_TAIL = 80,
            PLAY_PAW = 81, MEOW_SOFT = 82, MEOW_LOUD = 83, SLOW_BLINK = 84,
            HEAD_TILT = 85, TAIL_WRAP = 86, YAWN_BIG = 87;
    static final int STATE_COUNT = 88;

    static final String[] NAMES = {
            "قاعدة", "بتبص حوالين", "ماشية", "بتجري", "نايمة", "بتنعس",
            "بتتمطط", "بتتثاوب", "مبسوطة", "بتخرخر", "اتفزعت", "بتاكل",
            "بتلعب", "بتنضف نفسها", "بتتهرش", "بتسكرول معاك", "بتجري ورا حاجة", "قاعدة على الطرف",
            "بتحيّي", "بتقول مياو", "مستخبية", "زهقانة", "بتبعت حب", "نوم عميق",
            "بتتمطط لفوق", "بتلوي ديلها",
            "بتسمع مزيكا", "بتتمايل على المزيكا", "بتدق على النغمة", "بتغني مع الأغنية", "شالت الهيدفون",
            "بتلعب بالدراع", "كسبت اللعبة", "خسرت", "بتتمايل مع اللعبة", "مركزة في اللعبة",
            "بتبص على الموبايل", "بتقولك بطّلي سكرول", "دوخت من السكرول", "مستلقية بتتفرج", "بتخبص من الطرف",
            "اتقلبت على ضهرها", "بتخبط راسها فيك", "بتعجن", "بتجري زي المجنونة", "قاعدة في علبة",
            "قاعدة زي الرغيف", "بتحاول تطلّع كورة شعر", "بتطلّع لسانها", "بتعمل كف", "بتلف ورا ديلها",
            "بتشمشم", "بتصحى من النوم",
            "معلّقة في إيدك", "متنرفزة", "نزلت على الأرض", "بتنفض نفسها",
            "بتلعب بالكورة", "بتزق الكورة", "شايلة الكورة في بقها",
            "بتستعد تنطّ", "بتلوي وسطها قبل ما تنطّ", "نطّت على إيدك", "ما لقتش حاجة",
            "بتبص حوالين نفسها",
            "بتغسل وشها", "بتنضّف صدرها", "بتنضّف ديلها", "بتلحس إيديها",
            "بتعجن في الهوا", "بتتمطط لتحت", "بتتقلّب", "وقعت على جنبها",
            "نايمة متكوّرة", "نايمة على جنبها", "نايمة على ضهرها", "بتتحرك في نومها",
            "قاعدة قدامك", "قاعدة على الطرف وبتبص", "بتخربش", "بتجري ورا ديلها",
            "بتخبط في الهوا", "بتقول مياو هادية", "بتعيّط", "بتبصلك وبتغمز ببطء",
            "بتميّل راسها", "ملفوفة بديلها", "بتتثاوب بجامد"};

    // frames, fps, loops
    private static final int[][] SPEC = {
            {24, 8, 1},  // SIT
            {24, 8, 1},  // LOOK
            {8, 8, 1},   // WALK
            {8, 12, 1},  // RUN
            {16, 4, 1},  // SLEEP
            {8, 3, 1},   // DOZE
            {10, 6, 0},  // STRETCH
            {10, 6, 0},  // YAWN
            {12, 8, 0},  // HAPPY
            {16, 8, 0},  // PURR
            {8, 10, 0},  // SURPRISE
            {16, 6, 0},  // EAT
            {16, 10, 0}, // PLAY
            {12, 5, 0},  // GROOM
            {10, 8, 0},  // SCRATCH
            {8, 6, 1},   // SCROLL
            {8, 12, 0},  // CHASE
            {8, 3, 1},   // PERCH
            {12, 6, 0},  // WAVE
            {12, 6, 0},  // MEOW
            {8, 4, 1},   // SHY
            {12, 3, 1},  // BORED
            {16, 8, 0},  // LOVE
            {16, 3, 1},  // DEEPSLEEP
            {10, 5, 0},  // STRETCHUP
            {8, 4, 1},   // TAILFLICK

            // --- new interactions ---
            {16, 8, 0},  // MUSIC_BOP
            {16, 6, 1},  // MUSIC_SWAY
            {12, 8, 0},  // MUSIC_PAW
            {12, 6, 0},  // MUSIC_SING
            {10, 6, 0},  // MUSIC_OFF
            {16, 8, 1},  // GAME_STICK
            {14, 8, 0},  // GAME_WIN
            {12, 6, 0},  // GAME_LOSE
            {12, 6, 1},  // GAME_LEAN
            {10, 6, 1},  // GAME_FOCUS
            {8, 6, 1},   // WATCH
            {16, 5, 0},  // STOP_SCROLL
            {8, 6, 1},   // DIZZY
            {12, 4, 1},  // SCROLL_LIE
            {8, 4, 1},   // PEEK
            {16, 6, 0},  // PET_ROLL
            {14, 6, 0},  // NUZZLE
            {16, 8, 1},  // BISCUIT
            {8, 12, 0},  // ZOOMIES
            {8, 4, 1},   // BOX
            {8, 3, 1},   // LOAF
            {12, 6, 0},  // HAIRBALL
            {10, 4, 1},  // BLEP
            {12, 6, 0},  // HIGHFIVE
            {10, 10, 0}, // SPIN
            {12, 6, 0},  // SNIFF
            {10, 5, 0},  // WAKE

            // --- picked up and put down ---
            {8, 6, 1},   // DANGLE
            {8, 5, 1},   // ANNOY
            {8, 8, 0},   // LAND
            {8, 12, 0},  // SHAKE

            // --- the ball ---
            {16, 10, 0}, // BALL_BAT
            {8, 8, 1},   // BALL_PUSH
            {8, 8, 1},   // BALL_CARRY

            // --- chasing the finger ---
            {8, 6, 1},   // CROUCH
            {8, 10, 0},  // WIGGLE
            {6, 12, 0},  // SPRING
            {8, 8, 0},   // MISS
            {12, 5, 1},  // LOOKAROUND

            // --- grooming ---
            {12, 5, 0},  // GROOM_FACE
            {10, 5, 0},  // GROOM_CHEST
            {10, 5, 0},  // GROOM_TAIL
            {8, 6, 0},   // LICK_PAW
            {12, 8, 1},  // KNEAD_SOFT

            // --- stretching and flopping ---
            {10, 6, 0},  // STRETCH_DOWN
            {10, 8, 0},  // ROLL_OVER
            {6, 8, 0},   // FLOP

            // --- more ways to sleep ---
            {12, 4, 1},  // SLEEP_CURL
            {12, 4, 1},  // SLEEP_SIDE
            {12, 4, 1},  // SLEEP_BELLY
            {16, 5, 1},  // SLEEP_TWITCH

            // --- sitting and playing ---
            {12, 6, 1},  // SIT_TALL
            {10, 4, 1},  // PERCH_LOOK
            {12, 8, 0},  // SCRATCH_POST
            {10, 10, 0}, // CHASE_TAIL
            {12, 8, 0},  // PLAY_PAW

            // --- her voice ---
            {10, 6, 0},  // MEOW_SOFT
            {12, 6, 0},  // MEOW_LOUD
            {10, 3, 0},  // SLOW_BLINK
            {8, 4, 1},   // HEAD_TILT
            {10, 3, 1},  // TAIL_WRAP
            {12, 5, 0}   // YAWN_BIG
    };

    /** any pose where her eyes are shut */
    static boolean sleeping(int s) {
        return s == SLEEP || s == DEEPSLEEP || s == SLEEP_CURL || s == SLEEP_SIDE
                || s == SLEEP_BELLY || s == SLEEP_TWITCH;
    }

    static int frames(int s) { return SPEC[s][0]; }
    static int fps(int s) { return SPEC[s][1]; }
    static boolean loops(int s) { return SPEC[s][2] == 1; }

    private static final class Pose {
        float bx = 19, by = 27, brx = 9.5f, bry = 8;
        float hx = 27, hy = 13, hrx = 8, hry = 7;
        int ear, eye, mouth, tail, legs, tilt;
        boolean sitting = true;
    }

    private static void sit(Pose p) { }

    private static void stand(Pose p) {
        p.sitting = false;
        p.bx = 19; p.by = 25; p.brx = 12; p.bry = 6.5f;
        p.hx = 27; p.hy = 14; p.hrx = 7.5f; p.hry = 6.5f;
    }

    private static void lie(Pose p) {
        p.sitting = false;
        p.bx = 19; p.by = 30; p.brx = 13; p.bry = 6;
        p.hx = 29; p.hy = 26; p.hrx = 7; p.hry = 6;
        p.tail = 3;
    }

    static void draw(PixelCanvas c, int state, int frame, CatSkin skin, int facing) {
        draw(c, state, frame, skin, facing, 0, 0, 0, 0);
    }

    /**
     * @param blink 1 while her eyes are shut
     * @param lookX -1, 0 or 1: which way she is looking (and turning her head)
     * @param lookY 0 or 1: looking down a little
     * @param breath 0 (empty), 1 or 2 (full): the chest, and the head riding on it
     */
    static void draw(PixelCanvas c, int state, int frame, CatSkin skin, int facing,
                     int blink, int lookX, int lookY, int breath) {
        c.clear();
        Pose p = new Pose();
        int[] ex = new int[16];
        sit(p);
        poseFor(p, state, frame, ex);

        // breathing: the chest fills and empties, the head rides on it
        if (breath > 0) {
            p.bry += breath * 0.34f;
            p.hy -= breath * 0.22f;
            if (!p.sitting) p.by -= breath * 0.18f;
        }
        // she is never perfectly still while awake: a slow shift of weight, and an
        // ear that flicks now and then
        boolean awake = !sleeping(state) && state != DOZE;
        if (awake) {
            int sway = (frame / 9) % 3;
            if (sway == 1) p.hx += 1;
            else if (sway == 2) p.hx -= 1;
            if (frame % 23 == 7 && p.ear != 1) p.ear = (p.ear == 2) ? 0 : 2;
        }
        // her eyes and head follow the finger
        p.hx += lookX * 1.4f;
        p.hy += lookY * 0.9f;

        tail(c, p, skin);
        body(c, p, skin);
        legs(c, p, skin);
        head(c, p, skin);
        face(c, p, skin, frame, blink, lookX, lookY);
        props(c, p, skin, state, frame);
        c.outline(skin.rim);
        extras(c, ex, frame, skin, p);
        if (facing < 0) flip(c);
    }

    private static void flip(PixelCanvas c) {
        for (int y = 0; y < c.h; y++) {
            for (int x = 0; x < c.w / 2; x++) {
                int a = c.px[y * c.w + x];
                int b = c.px[y * c.w + (c.w - 1 - x)];
                c.px[y * c.w + x] = b;
                c.px[y * c.w + (c.w - 1 - x)] = a;
            }
        }
    }

    private static void tail(PixelCanvas c, Pose p, CatSkin s) {
        float x0 = p.bx - p.brx + 2, y0 = p.by - 1;
        float cx, cy, x1, y1;
        switch (p.tail) {
            case 1: cx = x0 - 7; cy = y0 - 11; x1 = x0 + 3; y1 = y0 - 17; break;
            case 2: cx = x0 - 6; cy = y0 + 7; x1 = x0 + 12; y1 = y0 + 10; break;
            case 3: cx = x0 - 4; cy = y0 + 13; x1 = x0 + 14; y1 = y0 + 8; break;
            case 4: cx = x0 - 9; cy = y0 - 5; x1 = x0 - 8; y1 = y0 - 11; break;
            default: cx = x0 - 7; cy = y0 + 9; x1 = x0 + 11; y1 = y0 + 9; break;
        }
        if (s.pattern == CatSkin.PATTERN_CALICO) {
            // her tail: warm grey-brown fur, thicker than the other coats', banded all
            // the way down with dark rings and a dark tip, the way it bands in her photos
            c.curve(x0, y0, cx, cy, x1, y1, s.tailFur);
            c.curve(x0, y0 + 1, cx, cy + 1, x1, y1 + 1, s.tailFur);
            c.curve(x0, y0 + 2, cx, cy + 2, x1, y1 + 2, s.shade);
            float[] rings = {0.24f, 0.44f, 0.63f, 0.8f, 0.95f};
            for (float t : rings) {
                float u = 1 - t;
                int rx = Math.round(u * u * x0 + 2 * u * t * cx + t * t * x1);
                int ry = Math.round(u * u * y0 + 2 * u * t * cy + t * t * y1);
                c.rect(rx - 1, ry, 2, 2, s.tailRing);
            }
        } else {
            c.curve(x0, y0, cx, cy, x1, y1, s.body);
            c.curve(x0, y0 + 1, cx, cy + 1, x1, y1 + 1, s.shade);
        }
    }

    private static void body(PixelCanvas c, Pose p, CatSkin s) {
        c.ellipse(p.bx, p.by, p.brx, p.bry, s.body);
        if (p.sitting) {
            c.ellipse(p.bx + 1, p.by + p.bry - 2.5f, p.brx - 2.5f, 3.2f, s.belly, true);
            c.ellipse(p.bx + p.brx - 1.5f, p.by + 1, 2.2f, 5.5f, s.light, true);
        } else {
            c.ellipse(p.bx, p.by + p.bry - 2, p.brx - 1.5f, 2.6f, s.belly, true);
            c.ellipse(p.bx - 3, p.by - p.bry + 2, 4.5f, 3, s.light, true);
        }
        if (s.pattern == CatSkin.PATTERN_CALICO) {
            // her back and flanks: a dark patch over the shoulders, striped through with
            // the warm bands of a tabby, and an orange patch lower down her side with
            // darker banding of its own. The patches are not flat blobs: the stripes
            // inside them are what makes her read as a tabby calico and not a patchwork.
            int px0 = Math.round(p.bx - 9), px1 = Math.round(p.bx + 4);
            int py0 = Math.round(p.by - p.bry), py1 = Math.round(p.by + p.bry);
            c.ellipse(p.bx - 2.5f, p.by - p.bry + 2.5f, 6.6f, 4.4f, s.cap, true);
            stripeV(c, s.cap, s.tabby, px0, py0, px1, py1, 3);
            c.ellipse(p.bx - 4.6f, p.by + 1.2f, 4.0f, 3.2f, s.patch, true);
            stripeH(c, s.patch, s.patchDark, px0, py0, px1, py1, 3);
            // a second, smaller orange patch up over her shoulder, lit on top
            c.ellipse(p.bx + 2.5f, p.by - p.bry + 3.2f, 2.6f, 2.2f, s.patch, true);
            // the light catches the top of that patch
            c.ellipse(p.bx + 2.5f, p.by - p.bry + 2.6f, 2.0f, 1.2f, s.patchLit, true);
            // and the white of her chest and belly back on top, so the patches stop
            // at her sides instead of running underneath
            if (p.sitting) {
                c.ellipse(p.bx + 1, p.by + p.bry - 2.5f, p.brx - 2.5f, 3.2f, s.belly, true);
            } else {
                c.ellipse(p.bx, p.by + p.bry - 2, p.brx - 1.5f, 2.6f, s.belly, true);
            }
        }
    }

    private static void legs(PixelCanvas c, Pose p, CatSkin s) {
        int g = Math.round(p.by + p.bry) - 1;
        // one of her front legs is orange, banded with the darker ginger; the rest are white
        boolean calico = s.pattern == CatSkin.PATTERN_CALICO;
        int front = calico ? s.patch : s.body;
        switch (p.legs) {
            case 0: // tucked
                c.rect(Math.round(p.bx + p.brx) - 6, g - 3, 3, 4, s.belly);
                c.rect(Math.round(p.bx + p.brx) - 2, g - 3, 3, 4, s.belly);
                break;
            case 1: // standing
                c.rect(Math.round(p.bx - p.brx) + 3, g - 2, 3, 4, s.body);
                c.rect(Math.round(p.bx + p.brx) - 6, g - 2, 3, 4, s.body);
                c.rect(Math.round(p.bx + p.brx) - 12, g - 2, 3, 4, s.body);
                frontLeg(c, Math.round(p.bx + p.brx) - 2, g - 2, 3, 4, s);
                break;
            case 2: // walk A
            case 3: // walk B
                c.rect(Math.round(p.bx - p.brx) + 3, g - 2, 3, 4, s.body);
                c.rect(Math.round(p.bx + p.brx) - 6, g - 3, 3, 5, s.body);
                c.rect(Math.round(p.bx + p.brx) - 12, g - 3, 3, 5, s.body);
                frontLeg(c, Math.round(p.bx + p.brx) - 2, g - 2, 3, 4, s);
                break;
            case 4: // run A
            case 5: // run B
                c.rect(Math.round(p.bx - p.brx) + 2, g - 3, 3, 5, s.body);
                c.rect(Math.round(p.bx + p.brx) - 5, g - 4, 3, 6, s.body);
                c.rect(Math.round(p.bx + p.brx) - 13, g - 4, 3, 6, s.body);
                frontLeg(c, Math.round(p.bx + p.brx) - 1, g - 3, 3, 5, s);
                break;
            case 6: // paw up (swiping / waving)
                c.rect(Math.round(p.bx + p.brx) - 6, g - 3, 3, 4, s.belly);
                c.rect(Math.round(p.bx + p.brx) - 2, g - 3, 3, 4, s.belly);
                frontLeg(c, Math.round(p.bx + p.brx) - 1, g - 9, 3, 6, s);
                break;
            case 8: // picked up: four legs hang, the paws limp
                c.rect(Math.round(p.bx - p.brx) + 3, g - 1, 2, 5, s.body);
                c.rect(Math.round(p.bx - p.brx) + 8, g - 1, 2, 8, s.body);
                c.rect(Math.round(p.bx + p.brx) - 5, g - 1, 2, 8, s.body);
                c.rect(Math.round(p.bx + p.brx) - 10, g - 1, 2, 5, s.body);
                c.rect(Math.round(p.bx - p.brx) + 3, g + 4, 2, 2, s.belly);
                c.rect(Math.round(p.bx - p.brx) + 8, g + 7, 2, 2, s.belly);
                c.rect(Math.round(p.bx + p.brx) - 5, g + 7, 2, 2, s.belly);
                c.rect(Math.round(p.bx + p.brx) - 10, g + 4, 2, 2, s.belly);
                break;
            case 7: // hind leg scratching ear
                c.rect(Math.round(p.bx + p.brx) - 6, g - 3, 3, 4, s.belly);
                c.rect(Math.round(p.bx + p.brx) - 2, g - 3, 3, 4, s.belly);
                frontLeg(c, Math.round(p.hx) - 3, Math.round(p.hy) + 4, 3, 5, s);
                break;
            default:
                break;
        }
    }

    private static void head(PixelCanvas c, Pose p, CatSkin s) {
        boolean calico = s.pattern == CatSkin.PATTERN_CALICO;
        c.ellipse(p.hx, p.hy, p.hrx, p.hry, s.body);
        int cx = Math.round(p.hx);
        int baseY = Math.round(p.hy - p.hry + 3.2f);
        int lcx = Math.round(p.hx - p.hrx + 3.0f);
        int rcx = Math.round(p.hx + p.hrx - 3.0f);
        if (calico) {
            // the dark tabby mask: the top of her head and the sides of her face down
            // past the eyes. The white only starts at the muzzle, the chin and the chest.
            c.ellipse(p.hx, p.hy - 2.9f, p.hrx + 0.2f, 4.3f, s.cap, true);
            // three short bands of the warm tabby brown down her forehead: striped fur,
            // not a solid black helmet
            for (int k : new int[]{-3, 0, 3}) {
                for (int y = Math.round(p.hy) - 7; y <= Math.round(p.hy) - 3; y++) {
                    if (c.get(cx + k, y) == s.cap) c.set(cx + k, y, s.tabby);
                }
            }
        }

        // her ears: big and pointed, standing wide on the corners of her skull the way
        // they stand in her photos. They belong to the cap, so they are dark, with the
        // pink of the inside showing and a band of tabby across them; they flatten back
        // when she is annoyed or scared.
        int earFur = calico ? s.cap : s.body;
        int earH = p.ear == 2 ? 4 : (p.ear == 1 ? 9 : 8);
        int earW = p.ear == 2 ? 7 : 6;
        // never let a tip run off the top of the canvas when she lifts her head
        if (baseY - (earH - 1) < 1) earH = Math.max(4, baseY);
        ear(c, lcx, baseY, earW, earH, earFur);
        ear(c, rcx, baseY, earW, earH, earFur);
        if (earH > 5) {
            // the pink inside, two sizes smaller and a row up, so a dark edge of fur
            // stays around it and the ear still reads as dark from a distance
            ear(c, lcx, baseY - 2, earW - 3, earH - 3, s.earInner);
            ear(c, rcx, baseY - 2, earW - 3, earH - 3, s.earInner);
        }
        if (calico) {
            // one band of tabby across the base of each ear
            for (int y = baseY - 3; y <= baseY - 2; y++) {
                for (int x = lcx - 2; x <= lcx + 2; x++) if (c.get(x, y) == s.cap) c.set(x, y, s.tabby);
                for (int x = rcx - 2; x <= rcx + 2; x++) if (c.get(x, y) == s.cap) c.set(x, y, s.tabby);
            }
            // the orange patch on one side of her head: the cheek beside and below that
            // eye, running up to the base of the ear, banded with the darker ginger
            c.ellipse(p.hx + 6.0f, p.hy + 2.4f, 2.4f, 2.8f, s.patch, true);
            for (int y = Math.round(p.hy) - 1; y <= Math.round(p.hy) + 4; y++) {
                if (Math.floorMod(y, 2) == 0) continue;
                for (int x = cx + 2; x <= cx + 8; x++) {
                    if (c.get(x, y) == s.patch) c.set(x, y, s.patchDark);
                }
            }
            // her muzzle: broad and white, with the chin under it. Everything above it
            // is the tabby mask, the way it is on her.
            c.ellipse(p.hx + 1, p.hy + 3.4f, 4.0f, 2.6f, s.belly, true);
            c.ellipse(p.hx + 1, p.hy + 5.2f, 2.6f, 1.2f, s.belly, true);
        } else {
            // muzzle
            c.ellipse(p.hx + 1, p.hy + 2.5f, 3.6f, 2.4f, s.belly, true);
        }
    }

    /** a pointed ear: `w` wide at the base, narrowing to one pixel at the tip */
    private static void ear(PixelCanvas c, int cx, int baseY, int w, int h, int color) {
        for (int i = 0; i < h; i++) {
            int ww = Math.max(1, Math.round(w - (w - 1) * (float) i / Math.max(1, h - 1)));
            c.rect(cx - ww / 2, baseY - i, ww, 1, color);
        }
    }

    /** 1px stripes inside a patch: vertical runs of `band` painted over pixels of `base` */
    private static void stripeV(PixelCanvas c, int base, int band,
                                int x0, int y0, int x1, int y1, int step) {
        for (int x = x0; x <= x1; x++) {
            if (Math.floorMod(x - x0, step) != 0) continue;
            for (int y = y0; y <= y1; y++) if (c.get(x, y) == base) c.set(x, y, band);
        }
    }

    /** 1px stripes inside a patch: horizontal runs of `band` painted over pixels of `base` */
    private static void stripeH(PixelCanvas c, int base, int band,
                                int x0, int y0, int x1, int y1, int step) {
        for (int y = y0; y <= y1; y++) {
            if (Math.floorMod(y - y0, step) != 0) continue;
            for (int x = x0; x <= x1; x++) if (c.get(x, y) == base) c.set(x, y, band);
        }
    }

    /** her one ginger front leg, with a band of the darker ginger across it */
    private static void frontLeg(PixelCanvas c, int x, int y, int w, int h, CatSkin s) {
        if (s.pattern == CatSkin.PATTERN_CALICO) {
            c.rect(x, y, w, h, s.patch);
            c.rect(x, y + Math.max(1, h / 2), w, 1, s.patchDark);
        } else {
            c.rect(x, y, w, h, s.body);
        }
    }

    private static void tri(PixelCanvas c, int x, int y, int w, int h, int color) {
        for (int i = 0; i < h; i++) {
            int half = Math.max(1, w - i);
            c.rect(x + (w - half) / 2, y + i, half, 1, color);
        }
    }

    private static void face(PixelCanvas c, Pose p, CatSkin s, int frame,
                             int blink, int lookX, int lookY) {
        int ey = Math.round(p.hy) - 1 + lookY;
        int lx = Math.round(p.hx) - 4 + lookX, rx = Math.round(p.hx) + 2 + lookX;
        int e = p.eye;
        if (blink > 0) {
            // eyes shut: one line where each eye was
            c.rect(lx, ey + 1, 3, 1, s.outline);
            c.rect(rx, ey + 1, 3, 1, s.outline);
        } else if (e == 0 || e == 4) {
            int w = e == 4 ? 3 : 2, h = e == 4 ? 3 : 2;
            c.rect(lx, ey, w, h, s.eye);
            c.rect(rx, ey, w, h, s.eye);
            c.set(lx, ey, 0xFFFFFFFF);
            c.set(rx, ey, 0xFFFFFFFF);
        } else if (e == 1 || e == 5) {
            c.rect(lx, ey + 1, 3, 1, s.eye);
            c.rect(rx, ey + 1, 3, 1, s.eye);
        } else if (e == 2) {
            c.rect(lx, ey + 1, 3, 1, s.outline);
            c.rect(rx, ey + 1, 3, 1, s.outline);
        } else if (e == 3) {
            c.set(lx, ey + 1, s.eye); c.set(lx + 1, ey, s.eye); c.set(lx + 2, ey + 1, s.eye);
            c.set(rx, ey + 1, s.eye); c.set(rx + 1, ey, s.eye); c.set(rx + 2, ey + 1, s.eye);
        } else if (e == 6) {
            for (int i = 0; i < 3; i++) {
                c.set(lx + i, ey + i, s.outline);
                c.set(lx + 2 - i, ey + i, s.outline);
                c.set(rx + i, ey + i, s.outline);
                c.set(rx + 2 - i, ey + i, s.outline);
            }
        }
        int nx = Math.round(p.hx), ny = ey + 3;
        c.rect(nx, ny, 2, 1, s.nose);
        if (p.mouth == 1) {
            c.rect(nx, ny + 1, 2, 1, s.outline);
            c.set(nx - 1, ny + 1, s.outline); c.set(nx + 2, ny + 1, s.outline);
        } else if (p.mouth == 2) {
            c.rect(nx, ny + 1, 2, 2, s.outline);
        } else if (p.mouth == 3) {
            c.ellipse(nx + 0.5f, ny + 2.5f, 2.2f, 2.2f, s.outline);
            c.rect(nx, ny + 4, 2, 1, s.tongue);
        } else if (p.mouth == 4) {
            c.rect(nx, ny + 1, 2, 2, s.tongue);
        }
        // whiskers
        c.line(lx - 3, ny, lx - 1, ny - 1, s.whisker);
        c.line(rx + 4, ny, rx + 2, ny - 1, s.whisker);
    }

    private static void extras(PixelCanvas c, int[] ex, int frame, CatSkin s, Pose p) {
        int f = frame;
        if (ex[0] > 0) {
            int n = ex[0] > 1 ? 3 : 2;
            for (int i = 0; i < n; i++) {
                int y = Math.round(p.hy) - 8 - ((f + i * 3) % 12) + i * 3;
                int x = Math.round(p.hx) + 5 + i * 3;
                z(c, x, y, ex[0] > 1 ? 0xFF9FD0FF : 0xFFBBD3FF);
            }
        }
        if (ex[1] > 0) {
            int n = ex[1] > 1 ? 3 : 2;
            for (int i = 0; i < n; i++) {
                int y = Math.round(p.hy) - 6 - ((f + i * 4) % 14) + i * 2;
                int x = Math.round(p.hx) + (i == 0 ? 6 : i == 1 ? -7 : 2);
                heart(c, x, y, ex[1] > 1 ? 0xFFFF4D6D : 0xFFFF8FA3);
            }
        }
        if (ex[2] > 0) {
            int gx = Math.round(p.bx) + 6, gy = Math.round(p.by + p.bry) - 1;
            c.ellipse(gx + 2, gy, 5, 2, 0xFF7A869A);
            c.rect(gx - 3, gy - 2, 10, 3, 0xFF9AA6B8);
            c.ellipse(gx + 2, gy - 2, 4, 1.6f, 0xFFC98A4B);
        }
        if (ex[3] > 0) {
            int by = 34 - Math.abs(6 - (f % 12));
            c.ellipse(Math.round(p.bx) + 9, by, 2.6f, 2.6f, 0xFFFFD166);
            c.set(Math.round(p.bx) + 8, by - 1, 0xFFFFFFFF);
        }
        if (ex[4] > 0) {
            int bx = Math.round(p.hx) + 6, by = Math.round(p.hy) - 12;
            c.rect(bx, by, 13, 10, s.outline);
            c.rect(bx + 1, by + 1, 11, 8, 0xFFFFFFFF);
            c.rect(bx + 3, by + 4, 2, 2, s.outline);
            c.rect(bx + 6, by + 4, 2, 2, s.outline);
            c.rect(bx + 9, by + 4, 2, 2, s.outline);
            c.rect(bx + 2, by + 10, 2, 2, 0xFFFFFFFF);
        }
        if (ex[5] > 0) {
            int bx = Math.round(p.hx) + 7, by = Math.round(p.hy) - 9;
            c.rect(bx, by, 2, 5, 0xFFFFD166);
            c.rect(bx, by + 6, 2, 2, 0xFFFFD166);
        }
        if (ex[6] > 0) {
            int dx = 8 + (f * 3) % 22, dy = 6 + (f % 4);
            c.rect(dx, dy, 2, 2, 0xFF9AE6B4);
        }
        if (ex[7] > 0) {
            int g = Math.round(p.by + p.bry) - 1;
            int px = Math.round(p.bx + p.brx) - 1;
            int py = g - 9 + (f % 4);
            c.rect(px, py, 3, 3, s.belly);
            c.rect(px + 3, py - 3, 3, 1, 0xFFBBD3FF);
            c.rect(px + 4, py - 1, 3, 1, 0xFFBBD3FF);
        }
        if (ex[8] > 0) {   // music notes
            for (int i = 0; i < 2; i++) {
                int y = Math.round(p.hy) - 7 - ((f + i * 5) % 14);
                int x = Math.round(p.hx) + 9 + i * 3;
                note(c, x, y, i == 0 ? 0xFF8CE0FF : 0xFFB9ECFF);
            }
        }
        if (ex[9] > 0) {   // win stars
            for (int i = 0; i < 3; i++) {
                int x = Math.round(p.hx) - 9 + i * 9;
                int y = Math.round(p.hy) - 11 - ((f + i * 3) % 6);
                star(c, x, y, 0xFFFFD166);
            }
        }
        if (ex[10] > 0) {
            if (ex[10] == 1) {  // sweat drop
                int x = Math.round(p.hx) + 8, y = Math.round(p.hy) - 5 + (f % 5);
                c.rect(x, y, 2, 3, 0xFF9FD0FF);
                c.set(x, y - 1, 0xFF9FD0FF);
            } else {            // dust behind running paws
                for (int i = 0; i < 3; i++) {
                    int x = Math.round(p.bx) - 8 - i * 4 - (f % 3);
                    int y = Math.round(p.by + p.bry) - 2 - i;
                    c.rect(x, y, 2, 2, 0xFFB9C2D6);
                }
            }
        }
        if (ex[12] > 0) {  // annoyed cross
            int x = Math.round(p.hx) + 7, y = Math.round(p.hy) - 11;
            c.rect(x + 1, y, 2, 6, 0xFFC0392B);
            c.rect(x - 1, y + 2, 6, 2, 0xFFC0392B);
        }
        if (ex[11] > 0) {  // question mark
            int x = Math.round(p.hx) + 9, y = Math.round(p.hy) - 12;
            c.rect(x, y, 3, 1, 0xFFD8E2FF);
            c.set(x + 3, y + 1, 0xFFD8E2FF);
            c.set(x + 2, y + 2, 0xFFD8E2FF);
            c.set(x + 2, y + 4, 0xFFD8E2FF);
        }
    }

    private static void note(PixelCanvas c, int x, int y, int col) {
        c.rect(x, y, 1, 4, col);
        c.rect(x + 1, y, 2, 1, col);
        c.rect(x - 1, y + 4, 2, 2, col);
    }

    private static void star(PixelCanvas c, int x, int y, int col) {
        c.rect(x, y - 1, 1, 3, col);
        c.rect(x - 1, y, 3, 1, col);
    }

    private static void z(PixelCanvas c, int x, int y, int col) {
        c.rect(x, y, 3, 1, col);
        c.set(x + 1, y + 1, col);
        c.rect(x, y + 2, 3, 1, col);
    }

    private static void heart(PixelCanvas c, int x, int y, int col) {
        c.rect(x, y, 1, 1, col); c.rect(x + 2, y, 1, 1, col);
        c.rect(x, y + 1, 3, 1, col);
        c.set(x + 1, y + 2, col);
    }


    private static final int GEAR = 0xFF2F3B52, GEAR_ACCENT = 0xFF6FD1E8,
            SIGN_RED = 0xFFD8433B, CARD = 0xFFC79A63, CARD_EDGE = 0xFFB0864F,
            PHONE_DARK = 0xFF2B3242, PHONE_SCREEN = 0xFF9FD0FF, STICK = 0xFF5A6884;

    /** Things the cat holds or wears. Drawn before the outline pass so they get an outline too. */
    private static void props(PixelCanvas c, Pose p, CatSkin s, int state, int f) {
        switch (state) {
            case MUSIC_BOP:
            case MUSIC_SWAY:
            case MUSIC_PAW:
            case MUSIC_SING:
                headphones(c, p, false);
                break;
            case MUSIC_OFF:
                headphones(c, p, true);
                break;
            case GAME_STICK:
            case GAME_FOCUS:
                joystick(c, p, (f % 4 < 2) ? -1 : 1);
                break;
            case GAME_LEAN:
                joystick(c, p, (f % 8 < 4) ? -2 : 2);
                break;
            case GAME_WIN:
                joystick(c, p, 0);
                break;
            case WATCH:
            case SCROLL_LIE:
                phone(c, p, f);
                break;
            case STOP_SCROLL:
                sign(c, p);
                break;
            case BOX:
                box(c, p);
                break;
            case BALL_BAT:
                ball(c, p, f, 0);
                break;
            case BALL_PUSH:
                ball(c, p, f, 1);
                break;
            case BALL_CARRY:
                ball(c, p, f, 2);
                break;
            default:
                break;
        }
    }

    private static final int BALL = 0xFFE2564B, BALL_LIGHT = 0xFFFF9184, BALL_DARK = 0xFFA9362E;

    /** the ball: at her paws, ahead of her, or in her mouth */
    private static void ball(PixelCanvas c, Pose p, int f, int mode) {
        int ground = Math.round(p.by + p.bry) - 1;
        float x, y;
        if (mode == 0) {                       // batted between her paws
            x = p.bx + p.brx - 2 - ((f % 8 < 4) ? 0 : 2);
            y = ground - 5 - ((f % 8 < 4) ? 0 : 2);
        } else if (mode == 1) {                // rolling along in front of her paw
            x = p.bx + p.brx + 1;
            y = ground - 4;
        } else {                               // held in her mouth
            x = p.hx + 3;
            y = p.hy + p.hry - 2;
        }
        int ix = Math.round(x), iy = Math.round(y);
        c.ellipse(ix, iy, 3.2f, 3.2f, BALL);
        c.ellipse(ix - 1, iy - 1, 1.3f, 1.1f, BALL_LIGHT, true);
        c.rect(ix - 1, iy + 1, 2, 1, BALL_DARK);
    }

    private static void headphones(PixelCanvas c, Pose p, boolean down) {
        int left = Math.round(p.hx - p.hrx) - 1;
        int right = Math.round(p.hx + p.hrx);
        int top = Math.round(p.hy - p.hry) - 2;
        if (!down) {
            c.rect(left + 2, top, right - left - 3, 2, GEAR);
            c.rect(left, top + 1, 2, 6, GEAR);
            c.rect(right - 1, top + 1, 2, 6, GEAR);
            c.rect(left, top + 2, 1, 3, GEAR_ACCENT);
            c.rect(right - 1, top + 2, 1, 3, GEAR_ACCENT);
        } else {
            int neck = Math.round(p.hy + p.hry) - 1;
            c.rect(left + 3, neck, right - left - 5, 2, GEAR);
            c.rect(left + 2, neck + 1, 2, 3, GEAR);
            c.rect(right - 3, neck + 1, 2, 3, GEAR);
        }
    }

    private static void joystick(PixelCanvas c, Pose p, int tilt) {
        int bx = Math.round(p.bx) + 5, by = Math.round(p.by + p.bry) - 1;
        c.ellipse(bx, by, 6, 2.6f, GEAR);
        c.ellipse(bx, by - 1, 4.5f, 1.8f, 0xFF3F4C68);
        int tipX = bx + tilt * 2, tipY = by - 9;
        c.line(bx, by - 2, tipX, tipY, STICK);
        c.ellipse(tipX, tipY, 2.6f, 2.6f, SIGN_RED);
        c.set(tipX - 1, tipY - 1, 0xFFFFFFFF);
    }

    private static void phone(PixelCanvas c, Pose p, int f) {
        int x = Math.min(Math.round(p.hx) + 6, c.w - 8);
        int y = Math.round(p.hy) - 1;
        c.rect(x, y, 7, 11, PHONE_DARK);
        c.rect(x + 1, y + 1, 5, 9, PHONE_SCREEN);
        int line = (f / 2) % 3;
        c.rect(x + 1, y + 2 + line, 5, 1, 0xFF7FB6E8);
        c.rect(x + 1, y + 5 + line, 4, 1, 0xFF7FB6E8);
    }

    private static void sign(PixelCanvas c, Pose p) {
        int x = Math.min(Math.round(p.hx) + 7, c.w - 12);
        int y = Math.max(1, Math.round(p.hy) - 12);
        c.rect(x + 4, y + 8, 2, 9, 0xFF8A6A46);
        c.rect(x, y, 11, 9, SIGN_RED);
        c.rect(x + 1, y + 1, 9, 1, 0xFFFFE3E0);
        c.rect(x + 2, y + 4, 7, 2, 0xFFFFFFFF);
    }

    private static void box(PixelCanvas c, Pose p) {
        int x = Math.round(p.bx - p.brx) - 1;
        int y = Math.round(p.by) + 1;
        int w = Math.round(p.brx * 2) + 2;
        c.rect(x, y, w, 9, CARD);
        c.rect(x, y, w, 1, CARD_EDGE);
        c.rect(x + w / 2 - 1, y, 2, 9, CARD_EDGE);
    }

    private static void poseFor(Pose p, int state, int frame, int[] ex) {
        int f = frame;
        switch (state) {
            case SIT:
                p.legs = 0; p.tail = 0;
                p.eye = (f % 20 == 18) ? 2 : 0;
                break;
            case LOOK:
                p.legs = 0; p.tail = 4;
                p.hx += (f % 16 < 8) ? -2 : 2;
                p.hy += (f % 16 < 8) ? -1 : 0;
                break;
            case WALK:
                stand(p); p.legs = 2 + (f % 2); p.tail = 4;
                p.by += (f % 2 == 0) ? 0 : -1;
                break;
            case RUN:
                stand(p); p.legs = 4 + (f % 2); p.tail = 1; p.by -= 1;
                break;
            case SLEEP:
                lie(p); p.eye = 2; p.mouth = 0; ex[0] = 1;
                break;
            case DOZE:
                p.legs = 0; p.eye = 5; p.hy += 1; p.tail = 0; ex[0] = 1;
                break;
            case STRETCH:
                stand(p); p.brx = 13.5f; p.by += 2; p.hx -= 3; p.hy += 3;
                p.legs = 1; p.eye = 2; p.tail = 2;
                break;
            case YAWN:
                p.legs = 0; p.eye = 2; p.mouth = 3; p.hy -= 1;
                p.tail = 4; p.hrx += (f % 4 < 2) ? 0.5f : 0;
                break;
            case HAPPY:
                p.legs = 0; p.eye = 3; p.mouth = 1; ex[1] = 1;
                p.by -= (f % 4 < 2) ? 1 : 0;
                break;
            case PURR:
                p.legs = 0; p.eye = 2; p.mouth = 1; ex[1] = 1;
                p.hx += (f % 4 < 2) ? 1 : 0;
                break;
            case SURPRISE:
                p.legs = 1; p.eye = 4; p.mouth = 2; ex[5] = 1;
                p.by -= 3; p.hy -= 2; p.tail = 1;
                break;
            case EAT:
                p.legs = 0; p.tail = 0; ex[2] = 1;
                p.hy += 5; p.hx -= 1; p.eye = 1;
                p.mouth = (f % 4 < 2) ? 2 : 0;
                break;
            case PLAY:
                stand(p); p.legs = 2 + (f % 2); p.tail = 1; ex[3] = 1;
                p.by -= (f % 8 < 4) ? 2 : 0;
                break;
            case GROOM:
                p.legs = 6; p.hx -= 2; p.hy += 3; p.eye = 2; p.mouth = 4;
                p.tail = 0;
                break;
            case SCRATCH:
                p.legs = 7; p.ear = 2; p.eye = 1;
                p.hx += (f % 2);
                break;
            case SCROLL:
                p.legs = 0; p.tail = 0; p.eye = 0; ex[7] = 1;
                p.hy += 1; p.hx += 1;
                break;
            case CHASE:
                stand(p); p.legs = 4 + (f % 2); p.tail = 1; ex[6] = 1; p.by -= 1;
                break;
            case PERCH:
                p.legs = 0; p.tail = 3; p.eye = 0; p.hy += 1;
                break;
            case WAVE:
                p.legs = (f % 6 < 3) ? 6 : 0; p.eye = 3; p.mouth = 1; p.tail = 4;
                break;
            case MEOW:
                p.legs = 0; p.mouth = 3; ex[4] = 1; p.tail = 4;
                p.hy -= (f % 4 < 2) ? 1 : 0;
                break;
            case SHY:
                lie(p); p.hx -= 3; p.hy += 2; p.eye = 5; p.hy += 1;
                break;
            case BORED:
                lie(p); p.eye = 5; p.tail = 2;
                break;
            case LOVE:
                p.legs = 0; p.eye = 3; p.mouth = 1; ex[1] = 2; p.tail = 4;
                p.by -= (f % 6 < 3) ? 1 : 0;
                break;
            case DEEPSLEEP:
                lie(p); p.eye = 2; ex[0] = 2; p.tail = 3;
                break;
            case STRETCHUP:
                stand(p); p.hy -= 2; p.brx = 13; p.bry = 7; p.legs = 1;
                p.eye = 2; p.tail = 1;
                break;
            case MUSIC_BOP:
                p.legs = 0; p.tail = 4; p.eye = 2; p.mouth = 1; ex[8] = 1;
                p.hy += (f % 4 < 2) ? 1 : 0;
                break;
            case MUSIC_SWAY:
                p.legs = 0; p.tail = 4; p.eye = 0; ex[8] = 1;
                p.hx += (f % 8 < 4) ? 1 : -1;
                p.hy += (f % 4 < 2) ? 0 : 1;
                break;
            case MUSIC_PAW:
                p.legs = (f % 4 < 2) ? 6 : 0; p.tail = 4; p.eye = 3; p.mouth = 1; ex[8] = 1;
                break;
            case MUSIC_SING:
                p.legs = 0; p.mouth = 3; p.eye = 2; p.tail = 4; ex[8] = 1;
                p.hy -= (f % 4 < 2) ? 1 : 0;
                break;
            case MUSIC_OFF:
                p.legs = 0; p.eye = 4; p.tail = 4; ex[11] = 1;
                break;
            case GAME_STICK:
                p.legs = 6; p.eye = 0; p.tail = 4; p.mouth = 1;
                p.by -= (f % 4 < 2) ? 0 : 1;
                break;
            case GAME_WIN:
                p.legs = 6; p.eye = 3; p.mouth = 1; p.tail = 1; ex[9] = 1;
                p.by -= (f % 4 < 2) ? 2 : 0;
                break;
            case GAME_LOSE:
                p.legs = 0; p.eye = 6; p.hy += 2; p.tail = 0; ex[10] = 1;
                break;
            case GAME_LEAN:
                p.legs = 6; p.eye = 0; p.tail = 4;
                p.hx += (f % 8 < 4) ? 2 : -2;
                break;
            case GAME_FOCUS:
                p.legs = 0; p.eye = 0; p.mouth = 4; p.by += 1; p.tail = 4;
                break;
            case WATCH:
                p.legs = 0; p.eye = 0; p.hy += 1; p.tail = 0;
                break;
            case STOP_SCROLL:
                p.legs = (f % 4 < 2) ? 6 : 0; p.eye = 1; p.mouth = 1; p.tail = 4;
                break;
            case DIZZY:
                p.legs = 0; p.eye = 6; p.tail = 4; ex[10] = 1;
                p.hx += (f % 6 < 3) ? 1 : -1;
                break;
            case SCROLL_LIE:
                lie(p); p.eye = 0; p.tail = 3;
                break;
            case PEEK:
                p.legs = 0; p.eye = 4; p.bx -= 5; p.hx -= 3; p.tail = 4;
                break;
            case PET_ROLL:
                lie(p); p.eye = 3; p.mouth = 1; p.tail = 2; ex[1] = 2;
                p.by -= (f % 6 < 3) ? 1 : 0;
                break;
            case NUZZLE:
                p.legs = 0; p.eye = 2; p.mouth = 1; ex[1] = 1; p.tail = 4;
                p.hx += (f % 6 < 3) ? 2 : 1;
                break;
            case BISCUIT:
                p.legs = (f % 4 < 2) ? 6 : 0; p.eye = 2; p.mouth = 1; p.tail = 4;
                p.by += (f % 4 < 2) ? 1 : 0;
                break;
            case ZOOMIES:
                stand(p); p.legs = 4 + (f % 2); p.tail = 1; ex[10] = 2; p.by -= 1;
                break;
            case BOX:
                p.legs = 0; p.eye = 0; p.tail = 4;
                break;
            case LOAF:
                p.legs = 0; p.brx = 11.5f; p.bry = 5.5f; p.by += 3; p.hx -= 3; p.hy += 4;
                p.eye = 2; p.tail = 3;
                break;
            case HAIRBALL:
                p.legs = 0; p.eye = 2; p.mouth = 3; p.tail = 4; p.hy += 2;
                p.hrx += (f % 4 < 2) ? 0.6f : 0;
                break;
            case BLEP:
                p.legs = 0; p.eye = 3; p.mouth = 4; p.tail = 4;
                break;
            case HIGHFIVE:
                p.legs = 6; p.eye = 3; p.mouth = 1; p.tail = 4;
                p.by -= (f % 4 < 2) ? 2 : 0;
                break;
            case SPIN:
                stand(p); p.legs = 2 + (f % 2); p.tail = 1; ex[6] = 1;
                p.bx += (f % 4 < 2) ? 1 : -1;
                break;
            case SNIFF:
                p.legs = 0; p.eye = 0; p.hy += 3; p.hx -= 2; p.tail = 4;
                break;
            case WAKE:
                stand(p); p.legs = 1; p.eye = 5; p.mouth = 3; p.tail = 1;
                p.brx = 13; p.hy -= 1;
                break;
            case DANGLE:
                // held up by the scruff: body long, legs hanging, eyes wide
                stand(p); p.brx = 7.6f; p.bry = 9.0f; p.by += 2;
                p.legs = 8; p.tail = 2; p.eye = 4; p.mouth = 2; p.ear = 1;
                p.hy -= 1; p.hx += (f % 4 < 2) ? 1 : 0;
                break;
            case ANNOY:
                // same hang, ears flat, eyes narrowed, an angry mark
                stand(p); p.brx = 7.6f; p.bry = 9.0f; p.by += 2;
                p.legs = 8; p.tail = 4; p.eye = 1; p.ear = 2; p.mouth = 1;
                p.hy -= 1; p.hx += (f % 4 < 2) ? 1 : 0; p.hy += (f % 6 < 3) ? 1 : 0;
                ex[12] = 1;
                break;
            case LAND:
                p.legs = 0; p.bry = 5.5f; p.brx = 12.5f; p.by += 3;
                p.eye = 2; p.tail = 2; p.hx -= 1; p.hy += 2;
                break;
            case SHAKE:
                p.legs = 0; p.eye = 2; p.ear = 2; p.tail = 1;
                p.hx += (f % 2 == 0) ? 2 : -2;
                p.hy += (f % 4 < 2) ? 1 : 0;
                break;
            case BALL_BAT:
                // sitting up, batting at a ball that keeps rolling back to her
                p.legs = (f % 4 < 2) ? 6 : 0; p.eye = 0; p.tail = 1; p.mouth = 1;
                p.hx += (f % 6 < 3) ? 1 : 0;
                p.by += (f % 4 < 2) ? 1 : 0;
                break;
            case BALL_PUSH:
                // walking behind it, nose down, pushing it along with a front paw
                stand(p); p.legs = 2 + (f % 2); p.tail = 1; p.eye = 0;
                p.hy += 1; p.by += (f % 2 == 0) ? 0 : -1;
                break;
            case BALL_CARRY:
                // it is in her mouth and she is walking off with it
                stand(p); p.legs = 2 + (f % 2); p.tail = 0; p.eye = 2; p.mouth = 2;
                p.by += (f % 2 == 0) ? 0 : -1;
                break;
            case CROUCH:
                // down low, back end up, eyes wide: the second before a pounce
                p.legs = 0; p.bry = 6; p.by += 2; p.hx -= 1; p.hy += 2;
                p.eye = 4; p.tail = 1;
                break;
            case WIGGLE:
                p.legs = 0; p.bry = 6; p.by += 2; p.hx -= 1; p.hy += 2;
                p.eye = 4; p.tail = 1;
                p.hx += (f % 2 == 0) ? 1 : -1;
                p.by += (f % 2 == 0) ? 1 : 0;
                break;
            case SPRING:
                // in the air, front paws out, ears back
                stand(p); p.legs = 4 + (f % 2); p.brx = 13; p.bry = 6;
                p.by -= 4; p.tail = 1; p.eye = 4; p.mouth = 3; p.ear = 2;
                break;
            case MISS:
                // landed on nothing, head down, a bit deflated
                p.legs = 0; p.bry = 5.5f; p.by += 3; p.hy += 3; p.hx -= 1;
                p.eye = 5; p.tail = 2;
                break;
            case LOOKAROUND:
                // where did it go: head turning one way, then the other
                p.legs = 0; p.tail = 4; p.eye = 0;
                p.hx += (f % 8 < 4) ? -3 : 3;
                break;
            case GROOM_FACE:
                // a wet paw, then the paw over her face
                p.legs = 6; p.hx -= 1; p.hy += 2; p.eye = 2; p.mouth = 4; p.tail = 0;
                p.hx += (f % 4 < 2) ? 1 : 0;
                break;
            case GROOM_CHEST:
                p.legs = 0; p.hy += 4; p.hx -= 2; p.eye = 2; p.mouth = 4; p.tail = 2;
                break;
            case GROOM_TAIL:
                p.legs = 0; p.hx -= 4; p.hy += 2; p.eye = 2; p.mouth = 4; p.tail = 3;
                break;
            case LICK_PAW:
                p.legs = 6; p.hy += 1; p.eye = 2; p.mouth = 4; p.tail = 4;
                p.hy += (f % 4 < 2) ? 1 : 0;
                break;
            case KNEAD_SOFT:
                p.legs = (f % 6 < 3) ? 6 : 0; p.eye = 2; p.mouth = 1; p.tail = 4;
                p.by += (f % 6 < 3) ? 1 : 0;
                break;
            case STRETCH_DOWN:
                // front down, back end up
                stand(p); p.hx -= 2; p.hy += 4; p.brx = 12; p.bry = 7;
                p.legs = 1; p.eye = 2; p.tail = 1;
                break;
            case ROLL_OVER:
                lie(p); p.eye = 3; p.tail = 2;
                p.by -= (f % 4 < 2) ? 1 : 0;
                p.hx += (f % 4 < 2) ? 1 : 0;
                break;
            case FLOP:
                lie(p); p.bry = 5; p.by += 2; p.eye = 5; p.tail = 2;
                break;
            case SLEEP_CURL:
                lie(p); p.eye = 2; p.tail = 3; p.hy += 1; p.bry = 5.5f; ex[0] = 1;
                break;
            case SLEEP_SIDE:
                lie(p); p.eye = 2; p.tail = 2; p.hx += 2; p.by -= 1; ex[0] = 1;
                break;
            case SLEEP_BELLY:
                lie(p); p.eye = 2; p.by += 2; p.hx += 1; p.tail = 3; ex[0] = 1;
                break;
            case SLEEP_TWITCH:
                // dreaming: a paw and an ear moving on their own
                lie(p); p.eye = 2; p.tail = 3; ex[0] = 2;
                p.hx += (f % 4 == 0) ? 1 : 0;
                p.hy += (f % 6 < 2) ? 1 : 0;
                break;
            case SIT_TALL:
                p.legs = 0; p.hy -= 3; p.brx = 8.5f; p.bry = 9; p.tail = 0; p.eye = 0;
                break;
            case PERCH_LOOK:
                p.legs = 0; p.hy += 2; p.tail = 3; p.eye = 0;
                break;
            case SCRATCH_POST:
                stand(p); p.hx -= 1; p.hy -= 2; p.legs = (f % 4 < 2) ? 6 : 0;
                p.tail = 1; p.eye = 2;
                break;
            case CHASE_TAIL:
                p.legs = 2 + (f % 2); p.tail = 3; p.eye = 0;
                p.bx += (f % 4 < 2) ? 1 : -1;
                break;
            case PLAY_PAW:
                p.legs = (f % 6 < 3) ? 6 : 0; p.eye = 4; p.hy -= 1; p.tail = 4;
                break;
            case MEOW_SOFT:
                p.legs = 0; p.mouth = 3; p.eye = 3; p.tail = 4;
                p.hy -= (f % 4 < 2) ? 1 : 0;
                break;
            case MEOW_LOUD:
                p.legs = 0; p.mouth = 3; p.eye = 2; p.hrx += 0.6f; p.tail = 4;
                p.hy -= 1;
                break;
            case SLOW_BLINK:
                // the slow blink: the friendliest thing a cat does
                p.legs = 0; p.eye = 5; p.tail = 0; p.hy += 1;
                break;
            case HEAD_TILT:
                p.legs = 0; p.eye = 0; p.tail = 4;
                p.hx += (f % 6 < 3) ? 2 : 0;
                p.hy += (f % 6 < 3) ? 1 : 0;
                break;
            case TAIL_WRAP:
                p.legs = 0; p.tail = 3; p.eye = 0; p.by += 1;
                break;
            case YAWN_BIG:
                p.legs = 0; p.mouth = 3; p.eye = 2; p.hrx += 0.8f; p.hy -= 2;
                p.tail = 4;
                break;
            case TAILFLICK:
            default:
                p.legs = 0; p.tail = 4; p.hy += (f % 2);
                break;
        }
    }
}

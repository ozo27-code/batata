package com.ozzo.pixelcat;

/** The four cat skins. All colours are original and picked by hand. */
final class CatSkin {
    static final int ORANGE = 0;
    static final int WHITE = 1;
    static final int PATCHWORK = 2;
    static final int BLACK = 3;
    static final int SKIN_COUNT = 4;

    /** a plain coat: one body colour, a lighter belly, maybe one patch */
    static final int PATTERN_PLAIN = 0;
    /**
     * Batata's coat: a white body, chest, front legs and paws; a dark tabby cap
     * over the top of the head and both ears, with the warm bands of a tabby
     * running down it; an orange patch on one side of the head and on one front
     * leg; black and orange patches over her back and flanks, both of them
     * striped; and a grey tail banded with dark rings.
     */
    static final int PATTERN_CALICO = 1;

    final int id;
    /** name shown in the picker, in the reader's language */
    final int nameRes;
    final int outline, body, shade, light, patch, belly, eye, nose, earInner, tongue;
    /**
     * The 1px line drawn around her whole silhouette. For the light coats it is the
     * same as the outline; the black cat gets a rim light here instead, so the shape
     * of her still reads on a dark wallpaper.
     */
    final int rim;
    /** the dark tabby cap: both ears, the top of her head, the patch over her back */
    final int cap;
    /** the warm brown of her tabby striping: the bands inside the dark patches */
    final int tabby;
    /** whiskers, dark enough to read against her white muzzle */
    final int whisker;
    /** PATTERN_PLAIN or PATTERN_CALICO */
    final int pattern;
    /** the lit and the shaded ends of her orange, and the stripes inside it */
    final int patchLit, patchDark;
    /** her tail: warm grey-brown fur, banded with darker rings */
    final int tailFur, tailRing;

    private CatSkin(int id, int nameRes, int outline, int body, int shade, int light,
                    int patch, int belly, int eye, int nose, int earInner, int tongue,
                    int rim, int cap, int tabby, int whisker, int pattern,
                    int patchLit, int patchDark, int tailFur, int tailRing) {
        this.id = id;
        this.nameRes = nameRes;
        this.outline = outline;
        this.body = body;
        this.shade = shade;
        this.light = light;
        this.patch = patch;
        this.belly = belly;
        this.eye = eye;
        this.nose = nose;
        this.earInner = earInner;
        this.tongue = tongue;
        this.rim = rim;
        this.cap = cap;
        this.tabby = tabby;
        this.whisker = whisker;
        this.pattern = pattern;
        this.patchLit = patchLit;
        this.patchDark = patchDark;
        this.tailFur = tailFur;
        this.tailRing = tailRing;
    }

    private CatSkin(int id, int nameRes, int outline, int body, int shade, int light,
                    int patch, int belly, int eye, int nose, int earInner, int tongue) {
        this(id, nameRes, outline, body, shade, light, patch, belly, eye, nose, earInner,
                tongue, outline, body, shade, shade, PATTERN_PLAIN,
                light, shade, shade, shade);
    }

    private CatSkin(int id, int nameRes, int outline, int body, int shade, int light,
                    int patch, int belly, int eye, int nose, int earInner, int tongue,
                    int rim) {
        this(id, nameRes, outline, body, shade, light, patch, belly, eye, nose, earInner,
                tongue, rim, body, shade, shade, PATTERN_PLAIN,
                light, shade, shade, shade);
    }

    static CatSkin get(int id) {
        switch (id) {
            case WHITE:
                // a plain white cat with cool grey shading
                return new CatSkin(WHITE, R.string.skin_white,
                        0xFF3C3F49, 0xFFF4F4F7, 0xFFD3D6DE, 0xFFFFFFFF,
                        0xFFE4E6EC, 0xFFFFFFFF, 0xFF3E7CB1, 0xFFF0A3AE, 0xFFF3BFC6, 0xFFE2868F);
            case PATCHWORK:
                // Batata. Every colour here is sampled from her own photos, not guessed:
                // tools/sample_palette.py crops her out of them, white-balances each photo
                // against the lit part of her white fur, and quantises what is left.
                //   white fur   #F4EEE2   (the lit chest, muzzle and belly)
                //   white shade #DCD1BE   (the same fur turned away from the light)
                //   ginger      #BE8F53   (the orange patches, the biggest orange cluster)
                //   ginger lit  #D4A966   (the part of a patch the light hits)
                //   ginger dark #8C5B31   (the stripes running through an orange patch)
                //   dark patch  #2A211A   (the near-black of her back and cap)
                //   tabby band  #7E6B57   (the warm bands inside those dark patches)
                //   tail        #8A7761   (the grey-brown of her tail)
                //   tail ring   #3A2E26   (the dark rings banding it)
                //   nose #C39A8E, inner ear #C7A19B, eye #B39B4F
                // Her coat is warm all the way through: even the darkest patch is a
                // brown-black, and the white is a cream, never a blue-white.
                return new CatSkin(PATCHWORK, R.string.skin_calico,
                        0xFF1C1512, 0xFFF4EEE2, 0xFFDCD1BE, 0xFFFFFCF4,
                        0xFFBE8F53, 0xFFFFFDF7, 0xFFB39B4F, 0xFFC39A8E, 0xFFC7A19B, 0xFFD08C8C,
                        0xFF1C1512, 0xFF2A211A, 0xFF7E6B57, 0xFF8E8172, PATTERN_CALICO,
                        0xFFD4A966, 0xFF8C5B31, 0xFF8A7761, 0xFF3A2E26);
            case BLACK:
                // a black cat: near-black fur, a cool rim light along her outline so she
                // does not sink into a dark wallpaper, and green eyes to catch the light
                return new CatSkin(BLACK, R.string.skin_black,
                        0xFF08080B, 0xFF1E1D24, 0xFF141319, 0xFF2E2C35,
                        0xFF1E1D24, 0xFF27262E, 0xFF8CC46B, 0xFF8E6B70, 0xFF6E5257, 0xFFC77F88,
                        0xFF6A6572);
            case ORANGE:
            default:
                return new CatSkin(ORANGE, R.string.skin_orange,
                        0xFF33200F, 0xFFE8933F, 0xFFC4702A, 0xFFF5B76B,
                        0xFFB35F1F, 0xFFFBE9CF, 0xFF4C7A34, 0xFFE8747C, 0xFFF2AEB4, 0xFFD9636E);
        }
    }
}

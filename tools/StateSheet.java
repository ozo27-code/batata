package com.ozzo.pixelcat;

/*
 * Renders out/states.png: every state of the cat, three frames each, using the app's own
 * drawing code. It is not part of the APK. To run it, compile it next to CatRenderer.java,
 * CatSkin.java and PixelCanvas.java and run:
 *
 *   javac -d classes CatRenderer.java CatSkin.java PixelCanvas.java StateSheet.java
 *   java -cp classes com.ozzo.pixelcat.Sheet out/states.png
 *
 * It needs a stub R class with R.string.skin_orange / skin_white / skin_calico.
 */

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Renders every cat state into one contact sheet, using the app's own drawing code. */
public final class Sheet {

    private static final int SCALE = 2;
    private static final int FRAMES = 3;
    private static final int COLS = 5;

    private static final Color BG = new Color(0x17, 0x12, 0x10);
    private static final Color CARD = new Color(0xEA, 0xDC, 0xC2);
    private static final Color TEXT = new Color(0xF7, 0xEF, 0xE3);
    private static final Color DIM = new Color(0xC2, 0xAF, 0x9B);
    private static final Color AMBER = new Color(0xE0, 0xA7, 0x2E);

    public static void main(String[] a) throws Exception {
        String out = a.length > 0 ? a[0] : "/tmp/sheet/states.png";
        Font font = arabicFont(16f);
        Font small = arabicFont(12f);
        Font title = arabicFont(26f);

        int cw = CatRenderer.W * SCALE;
        int ch = CatRenderer.H * SCALE;
        int cellW = cw * FRAMES + 24;
        int cellH = ch + 44;
        int pad = 24;
        int rows = (CatRenderer.STATE_COUNT + COLS - 1) / COLS;

        int w = pad * 2 + COLS * cellW;
        int h = pad * 2 + 120 + rows * cellH + 40;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setColor(BG);
        g.fillRect(0, 0, w, h);

        g.setFont(title);
        g.setColor(TEXT);
        draw(g, ar("بطاطا ٨٨ حالة"), pad, pad + 30);
        g.setFont(small);
        g.setColor(DIM);
        draw(g, ar("٨٨ حالة: الحالة بتتغير كل 20 إلى 30 ثانية، والتفاعلات قصيرة وبترجع للحالة اللي قبلها"), pad, pad + 58);
        draw(g, ar("كل حالة في 3 لقطات من أنيميشنها، والقطة كاليكو: جسم أبيض، طاقية غامقة، وبقع برتقالي"), pad, pad + 78);

        PixelCanvas canvas = new PixelCanvas(CatRenderer.W, CatRenderer.H);
        CatSkin skin = CatSkin.get(CatSkin.PATCHWORK);
        int top = pad + 110;

        for (int s = 0; s < CatRenderer.STATE_COUNT; s++) {
            int col = s % COLS, row = s / COLS;
            int x = pad + col * cellW;
            int y = top + row * cellH;

            // card
            g.setColor(CARD);
            g.fillRoundRect(x, y, cellW - 8, cellH - 8, 16, 16);

            int n = CatRenderer.frames(s);
            for (int k = 0; k < FRAMES; k++) {
                int frame = n <= 1 ? 0 : (int) Math.round((double) k * (n - 1) / (FRAMES - 1));
                CatRenderer.draw(canvas, s, frame, skin, 1);
                BufferedImage art = new BufferedImage(CatRenderer.W, CatRenderer.H, BufferedImage.TYPE_INT_ARGB);
                art.setRGB(0, 0, CatRenderer.W, CatRenderer.H, canvas.px, 0, CatRenderer.W);
                int ax = x + 8 + k * cw;
                g.drawImage(art, ax, y + 8, cw, ch, null);
            }

            g.setFont(font);
            g.setColor(new Color(0x2C, 0x26, 0x22));
            String label = ar(String.valueOf(s + 1)) + ". " + CatRenderer.NAMES[s];
            draw(g, label, x + 12, y + ch + 26);
            if (CatRenderer.loops(s)) {
                g.setFont(small);
                g.setColor(new Color(0x8A, 0x7A, 0x66));
                draw(g, "متكررة", x + cellW - 74, y + ch + 26);
            }
        }

        g.setFont(small);
        g.setColor(DIM);
        draw(g, ar("اللي اتضاف في 1.2: الكورة (58-60) ، الجري ورا الصباع (61-65) ، النضافة والتمطط والنوم واللعب والصوت (66-88)"), pad, h - 18);

        g.dispose();
        ImageIO.write(img, "png", new File(out));
        System.out.println("wrote " + out + " " + w + "x" + h);
    }

    private static final char[] AR_DIGITS = {'\u0660', '\u0661', '\u0662', '\u0663', '\u0664',
            '\u0665', '\u0666', '\u0667', '\u0668', '\u0669'};

    /** ascii digits to arabic-indic, because the arabic font has no latin digits */
    private static String ar(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            b.append(c >= '0' && c <= '9' ? AR_DIGITS[c - '0'] : c);
        }
        return b.toString();
    }

    /** drawString that keeps Arabic as Arabic */
    private static void draw(Graphics2D g, String s, int x, int y) {
        g.drawString(s, x, y);
    }

    private static Font arabicFont(float size) {
        String[] paths = {
                "/usr/share/fonts/truetype/noto/NotoSansArabic-Regular.ttf",
                "/usr/share/fonts/truetype/noto/NotoNaskhArabic-Regular.ttf",
                "/usr/share/fonts/truetype/noto/NotoKufiArabic-Regular.ttf"
        };
        for (String p : paths) {
            try {
                return Font.createFont(Font.TRUETYPE_FONT, new File(p)).deriveFont(size);
            } catch (Exception ignored) { }
        }
        return new Font("SansSerif", Font.PLAIN, (int) size);
    }
}

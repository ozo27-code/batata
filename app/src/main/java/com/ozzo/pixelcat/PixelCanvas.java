package com.ozzo.pixelcat;

/** Tiny ARGB pixel buffer with just the drawing ops the cat art needs. */
final class PixelCanvas {
    final int w, h;
    final int[] px;

    PixelCanvas(int w, int h) {
        this.w = w;
        this.h = h;
        this.px = new int[w * h];
    }

    void clear() {
        java.util.Arrays.fill(px, 0);
    }

    void set(int x, int y, int color) {
        if (x < 0 || y < 0 || x >= w || y >= h) return;
        px[y * w + x] = color;
    }

    int get(int x, int y) {
        if (x < 0 || y < 0 || x >= w || y >= h) return 0;
        return px[y * w + x];
    }

    void rect(int x, int y, int rw, int rh, int color) {
        for (int j = y; j < y + rh; j++) {
            for (int i = x; i < x + rw; i++) set(i, j, color);
        }
    }

    void ellipse(float cx, float cy, float rx, float ry, int color, boolean insideOnly) {
        int x0 = (int) Math.floor(cx - rx), x1 = (int) Math.ceil(cx + rx);
        int y0 = (int) Math.floor(cy - ry), y1 = (int) Math.ceil(cy + ry);
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                float dx = (x + 0.5f - cx) / rx;
                float dy = (y + 0.5f - cy) / ry;
                if (dx * dx + dy * dy <= 1.0f) {
                    if (insideOnly && get(x, y) == 0) continue;
                    set(x, y, color);
                }
            }
        }
    }

    void ellipse(float cx, float cy, float rx, float ry, int color) {
        ellipse(cx, cy, rx, ry, color, false);
    }

    /** 1px outline around every opaque cluster (4-neighbour). */
    void outline(int color) {
        int[] src = px.clone();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (src[y * w + x] != 0) continue;
                boolean near = (x > 0 && src[y * w + x - 1] != 0)
                        || (x < w - 1 && src[y * w + x + 1] != 0)
                        || (y > 0 && src[(y - 1) * w + x] != 0)
                        || (y < h - 1 && src[(y + 1) * w + x] != 0);
                if (near) px[y * w + x] = color;
            }
        }
    }

    void line(int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0), dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;
        while (true) {
            set(x0, y0, color);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; x0 += sx; }
            if (e2 < dx) { err += dx; y0 += sy; }
        }
    }

    /** Quadratic bezier, used for tails. */
    void curve(float x0, float y0, float cx, float cy, float x1, float y1, int color) {
        int steps = 48;
        float lx = x0, ly = y0;
        for (int i = 1; i <= steps; i++) {
            float t = i / (float) steps, u = 1 - t;
            float x = u * u * x0 + 2 * u * t * cx + t * t * x1;
            float y = u * u * y0 + 2 * u * t * cy + t * t * y1;
            line(Math.round(lx), Math.round(ly), Math.round(x), Math.round(y), color);
            lx = x;
            ly = y;
        }
    }
}

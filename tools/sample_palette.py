#!/usr/bin/env python3
"""Samples Batata's fur colours out of Omar's photos and prints the palette.

    python3 tools/sample_palette.py head.jpg coat.jpg

This is how the calico palette in CatSkin.java and in icon_gen.py was made: no
colour in the app was picked by eye. The two photos are the clearest ones he sent,
one of her head and one of her coat curled up. The boxes below were placed by hand
on those two photos; each one sits inside a single patch of fur, away from edges.

What it does:
  1. takes a white reference from the lit part of her white fur in each photo, and
     scales that photo so the reference lands on a warm off-white. That takes out
     the tungsten and the phone's own cast without inventing a colour;
  2. reads the median of every box, and splits the striped boxes into their two
     tones with a 2-means, so the tabby bands come out as a value and not a guess;
  3. prints the table, hex per entry.
"""
import sys
import numpy as np
from PIL import Image

TARGET = np.array([0.945, 0.930, 0.900])     # her white fur, in good light

# (name, box x0,y0,x1,y1) on the head photo and on the coat photo
HEAD = {
    "white_muzzle": (697, 592, 755, 632),
    "white_chest": (668, 652, 728, 712),
    "cap": (652, 497, 792, 524),
    "ginger_cheek": (608, 596, 638, 634),
    "nose": (734, 556, 752, 570),
    "inner_ear": (636, 470, 668, 515),
    "iris": (702, 534, 724, 554),
}
COAT = {
    "dark_patch": (542, 864, 629, 939),
    "tail": (275, 815, 368, 902),
    "tail_ring": (182, 864, 244, 926),
    "ginger": (430, 900, 505, 975),
    "white_paw": (225, 728, 269, 777),
}


def load(path):
    return np.asarray(Image.open(path).convert("RGB")).astype(np.float32) / 255.0


def hexs(c):
    c = np.clip(np.asarray(c), 0, 1)
    return "#%02X%02X%02X" % tuple(int(round(v * 255)) for v in c)


def box(img, b):
    x0, y0, x1, y1 = b
    return img[y0:y1, x0:x1].reshape(-1, 3)


def white_scale(img, b):
    px = box(img, b)
    v = px.max(1)
    lit = px[v >= np.percentile(v, 90)]
    return np.clip(TARGET / np.maximum(np.median(lit, 0), 1e-3), 0.75, 2.0)


def kmeans2(px, iters=40):
    a = np.argsort(px[:, 0])
    c = np.stack([px[a[len(px) // 4]], px[a[3 * len(px) // 4]]])
    for _ in range(iters):
        lab = ((px[:, None, :] - c[None, :, :]) ** 2).sum(2).argmin(1)
        for j in range(2):
            if (lab == j).any():
                c[j] = px[lab == j].mean(0)
    return c[np.argsort(c[:, 0])]


def main():
    if len(sys.argv) < 3:
        print(__doc__)
        return 1
    head, coat = load(sys.argv[1]), load(sys.argv[2])
    sh = white_scale(head, HEAD["white_chest"])
    sc = white_scale(coat, COAT["white_paw"])
    print("white reference scale: head %s  coat %s\n" % (np.round(sh, 2), np.round(sc, 2)))
    print("%-14s %-9s %-9s %-9s" % ("sample", "p30", "median", "p70"))
    for tag, img, boxes, scale in (("head", head, HEAD, sh), ("coat", coat, COAT, sc)):
        for name, b in boxes.items():
            px = np.clip(box(img, b) * scale, 0, 1)
            print("%-14s %-9s %-9s %-9s" % (tag + ":" + name, hexs(np.percentile(px, 30, 0)),
                                            hexs(np.median(px, 0)), hexs(np.percentile(px, 70, 0))))
    print("\ntwo-tone splits (the stripes inside a patch):")
    for tag, img, b, scale in (("cap", head, HEAD["cap"], sh), ("dark", coat, COAT["dark_patch"], sc),
                               ("tail", coat, COAT["tail"], sc)):
        c = kmeans2(np.clip(box(img, b) * scale, 0, 1))
        print("  %-5s dark %s   band %s" % (tag, hexs(c[0]), hexs(c[1])))
    return 0


if __name__ == "__main__":
    sys.exit(main())

#!/usr/bin/env python3
"""Draws the launcher icon: Batata's face, built to read at 48dp.

Run it from the project root:

    python3 tools/icon_gen.py .             # writes the icon for the chosen variant
    python3 tools/icon_gen.py . --variant a
    python3 tools/icon_gen.py . --preview   # only redraws out/icon-variants.png

Three variants, one constant to swap:

  a  her own fur fills the icon: deep brown-black behind her white face
  b  warm off-white paper behind her, a dark edge around the head: a sticker
  c  her face bleeding past all four edges, no background shape at all

The icon is drawn as shapes, not as a pixel grid, because the previous 24-cell
grid could not hold an eye or an ear: at 48dp a cell was 3px, so the eyes came
out as bars and the cap and ears fused into one triangular mask. Here every
shape is a polygon in dp on the 108dp adaptive canvas, so the same drawing
serves the vector drawable (real paths) and the proof sheets (rasterised at 8x
and downsampled).

What it draws, and why:

  * a round head: an ellipse whose width grows a little below the middle, so the
    cheeks are the widest part and the chin is small. The ears are separate
    triangles standing on top of it with a clear notch of background between
    them, so the skull stays a round skull.
  * ears sized to the head: 20dp of ear on a 46dp head, tips inside the 72dp
    mask circle and at the edge of the 66dp safe circle.
  * a tabby face: mid brown-grey agouti fur over the head, a warm tan cap across
    the top ending on a brow line that dips between the eyes, and dark brown
    bands striped through the cap and down the cheeks. Her coat is brown-grey
    agouti, not black, so nothing on the head is near-black except the edge.
  * white only where she is white: the lower muzzle and the chin, a rounded
    patch at the bottom of the face about a third of the head wide and a
    quarter of it tall, which is the share her photos show. The cheeks, the
    brow and the sides of the muzzle stay tabby.
  * eyes that look like eyes: an amber iris with a dark pupil inside it and one
    white highlight, 13dp across, which is nine pixels at 48dp.
  * a small pink nose, a mouth under it, and three thin short whiskers a side.
  * her ginger: one small patch at the temple on one side, the size it is on
    her, plus a speck low on the other jaw. Not a cheek block.

Her colours are sampled from the two photos Omar sent of her face; the boxes
and the medians they gave are listed with the palette below. The icon keeps its
own set: the calico skin in CatSkin.java is untouched, so the sprite's palette
and this one now differ on purpose.

Writes (relative to the project root):
  app/src/main/res/drawable/ic_launcher_foreground.xml
  app/src/main/res/drawable/ic_launcher_monochrome.xml
  app/src/main/res/drawable/ic_cat.xml            (notification icon, one colour)
  app/src/main/res/values/colors.xml
  app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml, ic_launcher_round.xml
  app/src/main/res/mipmap-*/ic_launcher.png, ic_launcher_round.png   (API 24-25)
  out/icon-variants.png                            (the three, side by side)
"""
import math
import os
import sys

C = 54.0                    # canvas centre, in dp
SAFE_R = 33.0               # 66dp safe circle
MASK_R = 36.0               # 72dp mask circle

# ---------------------------------------------------------------- palette
# Her colours, sampled from the two photos of her face (image-6a06d9c4.jpg, the
# flash shot of her on the fridge, and image-66a2e4fe.jpg, the frontal one).
# Each photo was scaled so her white fur landed on a warm off-white, then the
# median of a box sitting inside one patch of fur was read; the banded patches
# were split with a 2-means so the tabby bands came out as values, not guesses.
#
#   forehead (the tan bridge)   median #A7A28E, bands #BAB7A5 / #918974
#   cheek (brown-grey agouti)   median #81796C, bands #969085 / #585146
#   the dark stripes            #544D42 .. #4A453A
#   her white muzzle / chin     median #D6D3CF, lit #DFDCD7
#   her ginger flank            #8B6C49 in shadow, #B98553 in light
#   her nose                    #86574C in shadow, warm pink in light
INK      = (0x1C, 0x15, 0x12)   # the line around her, and her mouth
AGOUTI   = (0x9A, 0x8E, 0x76)   # mid brown-grey agouti: the face and the ears
AGOUTI_L = (0xB2, 0xA3, 0x87)   # the warm tan of the cap and the bridge of her nose
AGOUTI_D = (0x51, 0x47, 0x36)   # the dark brown tabby bands, nowhere near black
GINGER   = (0xBE, 0x89, 0x4E)   # the ginger patch at her temple
WHITE    = (0xEA, 0xE4, 0xD8)   # her muzzle and chin
AMBER    = (0xB3, 0x9B, 0x4F)   # her eyes: amber with green in it
PUPIL    = (0x0A, 0x07, 0x05)
NOSE     = (0xC3, 0x9A, 0x8E)   # her pink nose
EAR_IN   = (0xC7, 0xA1, 0x9B)
GLINT    = (0xFF, 0xFF, 0xFF)
PAPER    = (0xFA, 0xF4, 0xE8)   # variant b: warm off-white
DEEP     = (0x2E, 0x22, 0x1C)   # variant a: her own deep brown-black fur
RIM      = (0x4A, 0x38, 0x2C)   # variant a: a lit edge so the head reads
WHISK    = (0x7C, 0x6C, 0x59)   # her whiskers, dark enough to show on paper

# ---------------------------------------------------------------- the head
HEAD_CX, HEAD_CY = 54.0, 57.0
HEAD_RX, HEAD_RY = 24.0, 23.0      # y 34 .. 80, x 30 .. 78, cheeks a little wider
HEAD_WARP = 0.09                   # how much wider the lower half is

# ears: two pointed triangles standing on the skull, tips 20dp above the base
EAR_L = ((30.5, 50.0), (36.5, 26.0), (48.0, 40.0))    # outer base, tip, inner base
EAR_R = ((77.5, 50.0), (71.5, 26.0), (60.0, 40.0))
EAR_TIP_R = 1.4

OUTLINE = 1.1                      # the dark edge around her, in dp

BROW_BASE = 48.5                   # the cap ends here ...
BROW_DIP = 3.0                     # ... and dips this far between the eyes
BROW_W = 6.5

# where she is white: the lower muzzle and the chin. This ellipse is clipped to
# the head, so what shows is the bottom of her face between the cheeks: about
# 23dp of a 48dp head across at the chin, 12dp of a 46dp head tall, which is
# around a tenth of her face by area. Her photo measures nearer a quarter, but
# the white there runs on into her chest, which the icon does not show.
MUZZLE = (54.0, 77.0, 11.4, 9.4)    # cx, cy, rx, ry

EYE_L = (43.0, 61.5)
EYE_R = (65.0, 61.5)
IRIS_R = 6.6
PUPIL_RX, PUPIL_RY = 3.0, 4.3
GLINT_OFF = (-2.5, -2.7)
GLINT_R = 1.8

NOSE_TRI = ((50.8, 68.6), (57.2, 68.6), (54.0, 72.6))

MOUTH_STEM = ((54.0, 72.5), (54.0, 74.3))
MOUTH_LEFT = ((54.0, 74.3), (52.5, 76.4), (50.6, 75.6))
MOUTH_RIGHT = ((54.0, 74.3), (55.5, 76.4), (57.4, 75.6))

WHISKERS = (
    ((40.5, 68.8), (31.0, 66.3)),
    ((40.5, 72.2), (30.0, 71.6)),
    ((40.5, 75.6), (31.5, 77.8)),
    ((67.5, 68.8), (77.0, 66.3)),
    ((67.5, 72.2), (78.0, 71.6)),
    ((67.5, 75.6), (76.5, 77.8)),
)
WHISKER_W = 1.0

# ---------------------------------------------------------------- tabby bands
# Her banding, read off the photos: two long dark bands either side of the light
# bridge of her nose running up the cap, one short band at the crown between
# them, and two bands a side down the outer cheek. Centrelines in dp, with the
# width of the band.
# the light tan bridge of her nose, running from between her eyes up the middle
# of her forehead, and the dark bands that flank it: the tabby M she has
BRIDGE = [(49.2, 63.0), (48.6, 50.0), (51.0, 36.4), (57.0, 36.4), (59.4, 50.0), (58.8, 63.0)]
CAP_BANDS = (
    ([(47.4, 53.0), (45.2, 44.5), (42.6, 33.0)], 3.6),
    ([(60.6, 53.0), (62.8, 44.5), (65.4, 33.0)], 3.6),
)
CHEEK_BANDS = (
    ([(33.6, 64.4), (38.0, 67.2), (40.4, 68.8)], 2.8),
    ([(74.4, 64.4), (70.0, 67.2), (67.6, 68.8)], 2.8),
)

# her ginger: a small patch at the temple on one side, and a speck low on the
# other jaw. On her the ginger on the face is a patch about a fifth of the
# head's width, not the half-face block the earlier icon had.
GINGER_PATCH = (73.4, 49.4, 5.6, 5.0)     # cx, cy, rx, ry: right temple
GINGER_JAW = (37.0, 70.6, 3.6, 3.0)       # the speck on the left jaw

EYE_RIM = 1.0                      # a dark rim, so the amber holds on agouti


# ---------------------------------------------------------------- polygons
def ellipse(cx, cy, rx, ry, n=96, warp=0.0):
    """a closed ellipse; warp widens the lower half, which makes her cheeks"""
    pts = []
    for i in range(n):
        t = 2.0 * math.pi * i / n
        k = 1.0 + warp * max(0.0, math.sin(t))
        pts.append((cx + rx * k * math.cos(t), cy + ry * math.sin(t)))
    return pts


def ear(p_outer, tip, p_inner, tip_r=EAR_TIP_R):
    """the triangle with a small round at the point, so the tip is not a needle"""
    def toward(a, b, r):
        d = math.hypot(a[0] - b[0], a[1] - b[1])
        if d <= r:
            return a
        return (a[0] + (b[0] - a[0]) * r / d, a[1] + (b[1] - a[1]) * r / d)
    a0 = toward(p_outer, tip, tip_r)
    a1 = toward(p_inner, tip, tip_r)
    ang0 = math.atan2(a0[1] - tip[1], a0[0] - tip[0])
    ang1 = math.atan2(a1[1] - tip[1], a1[0] - tip[0])
    while ang1 - ang0 > math.pi:
        ang0 += 2 * math.pi
    while ang0 - ang1 > math.pi:
        ang1 += 2 * math.pi
    arc = []
    steps = 12
    for i in range(steps + 1):
        t = ang0 + (ang1 - ang0) * i / steps
        arc.append((tip[0] + tip_r * math.cos(t), tip[1] + tip_r * math.sin(t)))
    return [p_outer] + arc + [p_inner]


def inner_ear(ear_pts):
    """a smaller triangle inside the ear: her pale inner ear"""
    tri = (ear_pts[0], ear_pts[-1], ear_pts[len(ear_pts) // 2])
    cx = sum(p[0] for p in tri) / 3.0
    cy = sum(p[1] for p in tri) / 3.0
    k = 0.62
    return [(cx + (p[0] - cx) * k, cy + (p[1] - cy) * k + 0.6) for p in tri]


def quad(p0, p1, p2, n=16):
    out = []
    for i in range(n + 1):
        t = i / float(n)
        x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0]
        y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1]
        out.append((x, y))
    return out


def clip(subject, clipper):
    """Sutherland-Hodgman: clip a polygon by a convex polygon"""
    n = len(clipper)
    area = sum(clipper[i][0] * clipper[(i + 1) % n][1] -
               clipper[(i + 1) % n][0] * clipper[i][1] for i in range(n))
    sgn = -1.0 if area > 0 else 1.0     # which side of an edge is inside
    out = list(subject)
    for i in range(n):
        a, b = clipper[i], clipper[(i + 1) % n]

        def side(p):
            return sgn * ((b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0]))

        inp = out
        out = []
        if not inp:
            break
        for j in range(len(inp)):
            cur, nxt = inp[j], inp[(j + 1) % len(inp)]
            sc, sn = side(cur), side(nxt)
            if sc <= 0:
                out.append(cur)
            if (sc < 0 < sn) or (sn < 0 < sc):
                t = sc / (sc - sn)
                out.append((cur[0] + (nxt[0] - cur[0]) * t, cur[1] + (nxt[1] - cur[1]) * t))
    return out


def brow_y(x):
    return BROW_BASE + BROW_DIP * math.exp(-((x - HEAD_CX) / BROW_W) ** 2)


def cap_polygon(head_pts):
    """the part of the head above the brow line, closed along that line"""
    idx = [i for i, p in enumerate(head_pts) if p[1] <= brow_y(p[0])]
    if not idx:
        return []
    # the run of indices that holds the top of the head
    top = min(range(len(head_pts)), key=lambda i: head_pts[i][1])
    run = [top]
    i = top
    while True:
        i = (i - 1) % len(head_pts)
        if head_pts[i][1] <= brow_y(head_pts[i][0]) and i not in run:
            run.insert(0, i)
        else:
            break
    i = top
    while True:
        i = (i + 1) % len(head_pts)
        if head_pts[i][1] <= brow_y(head_pts[i][0]) and i not in run:
            run.append(i)
        else:
            break
    arc = [head_pts[i] for i in run]
    a, b = arc[0], arc[-1]
    # the brow line back from the right cut to the left cut
    n = 24
    line = []
    for k in range(1, n):
        t = k / float(n)
        x = b[0] + (a[0] - b[0]) * t
        line.append((x, brow_y(x)))
    return arc + line


# ---------------------------------------------------------------- the scene
def band(centre, width):
    """a thick curved stroke as a closed polygon, so it can be clipped"""
    def offsets(centre, width):
        pts = []
        n = len(centre)
        for i, (x, y) in enumerate(centre):
            if i == 0:
                dx, dy = centre[1][0] - x, centre[1][1] - y
            elif i == n - 1:
                dx, dy = x - centre[i - 1][0], y - centre[i - 1][1]
            else:
                dx, dy = centre[i + 1][0] - centre[i - 1][0], centre[i + 1][1] - centre[i - 1][1]
            d = math.hypot(dx, dy) or 1.0
            pts.append((-dy / d * width / 2.0, dx / d * width / 2.0))
        return pts
    off = offsets(centre, width)
    front = [(x + nx, y + ny) for (x, y), (nx, ny) in zip(centre, off)]
    back = [(x - nx, y - ny) for (x, y), (nx, ny) in zip(centre, off)]
    return front + list(reversed(back))


def add_clipped(ops, shape, by, colour):
    """fill `shape` inside `by`; if the clip leaves nothing, draw nothing"""
    pts = clip(shape, by)
    if len(pts) >= 3:
        ops.append(("poly", pts, colour, 0))


def scene():
    """every shape, in draw order, as (kind, points, colour, width)"""
    ops = []
    head = ellipse(HEAD_CX, HEAD_CY, HEAD_RX, HEAD_RY, 120, HEAD_WARP)
    ear_l = ear(*EAR_L)
    ear_r = ear(*EAR_R)
    cap = cap_polygon(head)
    # one outline for head and ears together: stroke the whole silhouette, then
    # cover its inner half with the fills that follow
    ops.append(("poly", head, INK, OUTLINE * 2.0))
    ops.append(("poly", ear_l, INK, OUTLINE * 2.0))
    ops.append(("poly", ear_r, INK, OUTLINE * 2.0))
    # she is a brown-grey agouti tabby: mid fur over the whole head, the warm tan
    # cap on top, and dark brown bands striped through both. Nothing here is
    # near-black; the only near-black on her is the line around her.
    ops.append(("poly", head, AGOUTI, 0))
    ops.append(("poly", ear_l, AGOUTI, 0))
    ops.append(("poly", ear_r, AGOUTI, 0))
    add_clipped(ops, BRIDGE, head, AGOUTI_L)
    for centre, w in CAP_BANDS:
        add_clipped(ops, band(centre, w), cap, AGOUTI_D)
    for centre, w in CHEEK_BANDS:
        add_clipped(ops, band(centre, w), head, AGOUTI_D)

    # her ginger, the size it is on her
    gx, gy, grx, gry = GINGER_PATCH
    add_clipped(ops, ellipse(gx, gy, grx, gry, 48), head, GINGER)
    ops.append(("poly", inner_ear(ear_l), EAR_IN, 0))
    ops.append(("poly", inner_ear(ear_r), EAR_IN, 0))

    # white only where she is white: the lower muzzle and the chin
    mx, my, mrx, mry = MUZZLE
    ops.append(("poly", clip(ellipse(mx, my, mrx, mry, 72), head), WHITE, 0))

    for cx, cy in (EYE_L, EYE_R):
        ops.append(("poly", ellipse(cx, cy, IRIS_R + EYE_RIM, IRIS_R + EYE_RIM, 40), INK, 0))
        ops.append(("poly", ellipse(cx, cy, IRIS_R, IRIS_R, 40), AMBER, 0))
        ops.append(("poly", ellipse(cx, cy, PUPIL_RX, PUPIL_RY, 32), PUPIL, 0))
        ops.append(("poly", ellipse(cx + GLINT_OFF[0], cy + GLINT_OFF[1],
                                    GLINT_R, GLINT_R, 20), GLINT, 0))

    ops.append(("poly", list(NOSE_TRI), NOSE, 0))
    ops.append(("stroke", [MOUTH_STEM[0], MOUTH_STEM[1]], INK, 1.4))
    ops.append(("stroke", quad(*MOUTH_LEFT), INK, 1.4))
    ops.append(("stroke", quad(*MOUTH_RIGHT), INK, 1.4))
    for a, b in WHISKERS:
        ops.append(("stroke", [a, b], WHISK, WHISKER_W))
    return ops


class Variant:
    def __init__(self, key, title, blurb, bg, zoom, center=(C, C)):
        self.key = key
        self.title = title
        self.blurb = blurb
        self.bg = bg              # colour behind her, None = nothing at all
        self.zoom = zoom          # 1.0 = the whole head inside the mask circle,
                                  # below 1 enlarges her, above 1 shrinks her
        self.center = center      # where the zoom is anchored


VARIANTS = {
    "a": Variant("a", "A  her own fur",
                 "her own dark brown fur behind her face", DEEP, 1.0),
    "b": Variant("b", "B  paper sticker",
                 "warm off-white behind her, dark edge around the head", PAPER, 1.0),
    "c": Variant("c", "C  face to the edges",
                 "no background at all, her face bleeds past all four edges",
                 None, 0.70, (C, C + 1.0)),
}

CHOSEN = "b"          # the variant that ships: one word to change


def render(v):
    """the shapes for one variant: zoomed about the variant's centre"""
    cx, cy = v.center
    out = []
    for kind, pts, col, w in scene():
        z = [(cx + (x - cx) / v.zoom, cy + (y - cy) / v.zoom) for x, y in pts]
        out.append((kind, z, col, w * (1.0 if kind == "stroke" else 1.0)))
    return out


# ---------------------------------------------------------------- output
def fmt(v):
    s = ("%.2f" % v).rstrip("0").rstrip(".")
    return s if s else "0"


def path_data(pts):
    d = "M%s,%s" % (fmt(pts[0][0]), fmt(pts[0][1]))
    for x, y in pts[1:]:
        d += " L%s,%s" % (fmt(x), fmt(y))
    return d + " Z"


def vector_xml(ops, width=108):
    parts = []
    for kind, pts, col, w in ops:
        hexc = "#%02X%02X%02X" % col
        if kind == "stroke":
            d = "M%s,%s" % (fmt(pts[0][0]), fmt(pts[0][1]))
            for x, y in pts[1:]:
                d += " L%s,%s" % (fmt(x), fmt(y))
            parts.append('    <path android:strokeColor="%s" android:strokeWidth="%s" '
                         'android:strokeLineCap="round" android:strokeLineJoin="round" '
                         'android:fillColor="#00000000" android:pathData="%s" />'
                         % (hexc, fmt(w), d))
        elif w > 0:
            # the edge first, then the fill over its inner half, exactly as the
            # proof sheets draw it: a vector path would otherwise stroke on top
            parts.append('    <path android:strokeColor="%s" android:strokeWidth="%s" '
                         'android:strokeLineJoin="round" android:fillColor="#00000000" '
                         'android:pathData="%s" />' % (hexc, fmt(w), path_data(pts)))
            parts.append('    <path android:fillColor="%s" android:pathData="%s" />'
                         % (hexc, path_data(pts)))
        else:
            parts.append('    <path android:fillColor="%s" android:pathData="%s" />'
                         % (hexc, path_data(pts)))
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            '<!-- generated by tools/icon_gen.py, do not hand edit -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    android:width="%ddp"\n    android:height="%ddp"\n'
            '    android:viewportWidth="108"\n    android:viewportHeight="108">\n%s\n</vector>\n'
            % (width, width, "\n".join(parts)))


def signed_area(pts):
    return 0.5 * sum(pts[i][0] * pts[(i + 1) % len(pts)][1] -
                     pts[(i + 1) % len(pts)][0] * pts[i][1] for i in range(len(pts)))


def wound(pts, positive=True):
    """the same polygon, wound one way, so overlapping pieces add instead of cut"""
    return pts if (signed_area(pts) > 0) == positive else list(reversed(pts))


def monochrome_xml(width=108):
    """one colour, eyes and nose cut out: the themed icon"""
    head = wound(ellipse(HEAD_CX, HEAD_CY, HEAD_RX, HEAD_RY, 120, HEAD_WARP))
    ear_l = wound(ear(*EAR_L))
    ear_r = wound(ear(*EAR_R))
    d = path_data(head) + " " + path_data(ear_l) + " " + path_data(ear_r)
    for cx, cy in (EYE_L, EYE_R):
        d += " " + path_data(wound(ellipse(cx, cy, IRIS_R + 0.4, IRIS_R + 0.4, 32), False))
    d += " " + path_data(wound(list(NOSE_TRI), False))
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            '<!-- generated by tools/icon_gen.py, do not hand edit -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    android:width="%ddp"\n    android:height="%ddp"\n'
            '    android:viewportWidth="108"\n    android:viewportHeight="108">\n'
            '    <path android:fillColor="#FF000000" android:fillType="nonZero"\n'
            '        android:pathData="%s" />\n</vector>\n' % (width, width, d))


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)


def layer_image(ops, size, bg, ss=8):
    """the 108dp adaptive layer at `size` px: drawn 8x, then averaged down"""
    from PIL import Image, ImageDraw
    big = size * ss
    img = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    k = big / 108.0
    for kind, pts, col, w in ops:
        xy = [(x * k, y * k) for x, y in pts]
        if kind == "poly":
            if w > 0:
                d.line(xy + [xy[0]], fill=col, width=max(1, int(round(w * k))), joint="curve")
            d.polygon(xy, fill=col)
        else:
            d.line(xy, fill=col, width=max(1, int(round(w * k))), joint="curve")
            r = max(1, int(round(w * k / 2.0)))
            for x, y in (xy[0], xy[-1]):
                d.ellipse((x - r, y - r, x + r, y + r), fill=col)
    small = img.resize((size, size), Image.LANCZOS)
    if bg is not None:
        plate = Image.new("RGBA", (size, size), bg)
        plate.paste(small, (0, 0), small)
        small = plate
    return small


def mask_of(kind, size):
    from PIL import Image, ImageDraw
    m = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(m)
    if kind == "circle":
        d.ellipse((0, 0, size - 1, size - 1), fill=255)
    elif kind == "squircle":
        r = size / 2.0
        for y in range(size):
            for x in range(size):
                nx = (x + 0.5 - r) / r
                ny = (y + 0.5 - r) / r
                if abs(nx) ** 4 + abs(ny) ** 4 <= 1.0:
                    m.putpixel((x, y), 255)
    elif kind == "rounded":
        d.rounded_rectangle((0, 0, size - 1, size - 1), radius=int(size * 0.22), fill=255)
    else:
        d.rectangle((0, 0, size - 1, size - 1), fill=255)
    return m


def icon_at(ops, px, kind="circle", bg=None, backdrop=None):
    """the icon as a launcher draws it: crop the 72dp area, then apply the mask"""
    from PIL import Image
    ss = 8 if px <= 200 else 4
    big = layer_image(ops, px * ss, None, ss=1)
    inner = big.crop((int(px * ss * 18 / 108), int(px * ss * 18 / 108),
                      int(px * ss * 90 / 108), int(px * ss * 90 / 108))).resize(
        (px, px), Image.LANCZOS)
    m = mask_of(kind, px)
    out = Image.new("RGBA", (px, px), (0, 0, 0, 0))
    out.paste(inner, (0, 0), m)
    plate = Image.new("RGBA", (px, px), backdrop if backdrop is not None else (0, 0, 0, 0))
    plate.paste(out, (0, 0), out)
    return plate


def _font(size, bold=False):
    from PIL import ImageFont
    paths = ("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold
             else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
             "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf")
    for p in paths:
        try:
            return ImageFont.truetype(p, size)
        except Exception:
            pass
    return ImageFont.load_default()


def bg_color(v):
    return v.bg if v.bg is not None else None


def write_pngs(ops, bg):
    for dpi, size in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
        icon_at(ops, size, "full", bg=bg).save(os.path.join(RES, "mipmap-" + dpi, "ic_launcher.png"))
        icon_at(ops, size, "circle", bg=bg).save(os.path.join(RES, "mipmap-" + dpi, "ic_launcher_round.png"))


def write_preview(renders):
    """one image: the three variants, every mask shape, and the real 48dp size"""
    from PIL import Image, ImageDraw

    W, H = 1500, 1010
    sheet = Image.new("RGB", (W, H), (247, 245, 241))
    d = ImageDraw.Draw(sheet)
    title, head, small, tiny = _font(30, True), _font(22, True), _font(17), _font(15)

    d.text((34, 26), "Batata launcher icon: three takes on her, pick one",
           fill=(32, 27, 24), font=title)
    d.text((34, 66), "all three: her head inside the 72dp mask circle, eyes inside the 66dp "
                     "safe zone, drawn to read at 48dp", fill=(126, 114, 102), font=small)

    colw = (W - 68) // 3
    for i, key in enumerate(("a", "b", "c")):
        v = VARIANTS[key]
        ops = renders[key]
        x0 = 34 + i * colw
        d.rectangle((x0, 108, x0 + colw - 24, H - 30), fill=(255, 255, 255), outline=(226, 220, 210))
        d.text((x0 + 20, 122), v.title, fill=(32, 27, 24), font=head)
        d.text((x0 + 20, 152), v.blurb, fill=(126, 114, 102), font=tiny)
        if key == CHOSEN:
            d.text((x0 + colw - 116, 124), "SHIPPED", fill=(28, 118, 72), font=head)

        big = icon_at(ops, 196, "circle", bg=bg_color(v), backdrop=(24, 22, 21, 255))
        sheet.paste(big.convert("RGB"), (x0 + 22, 190))
        big2 = icon_at(ops, 196, "circle", bg=bg_color(v), backdrop=(238, 236, 232, 255))
        sheet.paste(big2.convert("RGB"), (x0 + 22 + 208, 190))

        for j, (kind, label) in enumerate((("circle", "circle"), ("squircle", "squircle"),
                                           ("rounded", "rounded square"))):
            im = icon_at(ops, 116, kind, bg=bg_color(v), backdrop=(238, 236, 232, 255))
            px = x0 + 22 + j * 126
            sheet.paste(im.convert("RGB"), (px, 412))
            d.text((px, 534), label, fill=(126, 114, 102), font=tiny)

        real = icon_at(ops, 48, "circle", bg=bg_color(v), backdrop=(238, 236, 232, 255))
        sheet.paste(real.convert("RGB"), (x0 + 24, 578))
        d.text((x0 + 84, 590), "48dp, actual size", fill=(126, 114, 102), font=small)
        zoom = real.resize((48 * 5, 48 * 5), Image.NEAREST)
        sheet.paste(zoom.convert("RGB"), (x0 + 22, 636))
        d.text((x0 + 22, 636 + 48 * 5 + 8), "the same 48dp at 5x", fill=(126, 114, 102), font=tiny)

    sheet.save(os.path.join(OUT, "icon-variants.png"))
    icon_at(renders[CHOSEN], 432, "circle", bg=bg_color(VARIANTS[CHOSEN])).save(
        os.path.join(OUT, "icon-preview.png"))


# ---------------------------------------------------------------- main
RES = OUT = ""


def main():
    global RES, OUT
    args = sys.argv[1:]
    root = "."
    if args and not args[0].startswith("-"):
        root = args.pop(0)
    root = os.path.abspath(root)
    RES = os.path.join(root, "app", "src", "main", "res")
    OUT = os.path.join(root, "out")
    os.makedirs(OUT, exist_ok=True)

    variant = CHOSEN
    preview_only = False
    while args:
        a = args.pop(0)
        if a == "--variant":
            variant = args.pop(0)
        elif a.startswith("--variant="):
            variant = a.split("=", 1)[1]
        elif a == "--preview":
            preview_only = True
    if variant not in VARIANTS:
        print("unknown variant %r, use a, b or c" % variant)
        return 1

    renders = {k: render(v) for k, v in VARIANTS.items()}
    write_preview(renders)
    if preview_only:
        print("wrote out/icon-variants.png")
        return 0

    v = VARIANTS[variant]
    ops = renders[variant]
    write(os.path.join(RES, "drawable", "ic_launcher_foreground.xml"), vector_xml(ops))
    write(os.path.join(RES, "drawable", "ic_launcher_monochrome.xml"), monochrome_xml())
    write(os.path.join(RES, "drawable", "ic_cat.xml"), monochrome_xml(width=24))

    bg = "#%02X%02X%02X" % v.bg if v.bg is not None else "#00000000"
    write(os.path.join(RES, "values", "colors.xml"),
          '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n'
          '    <!-- warm, quiet palette: cocoa surfaces, cream text, amber from her eyes -->\n'
          '    <color name="bg">#FF171210</color>\n'
          '    <color name="card">#FF231B17</color>\n'
          '    <color name="card_edge">#FF3A2C24</color>\n'
          '    <color name="text">#FFF7EFE3</color>\n'
          '    <color name="text_dim">#FFC2AF9B</color>\n'
          '    <color name="accent">#FFE0A72E</color>\n'
          '    <color name="accent_text">#FF22190E</color>\n'
          '    <color name="ok">#FF9CC08A</color>\n'
          '    <color name="warn">#FFE08A72</color>\n'
          '    <color name="ic_launcher_background">#FF%s</color>\n'
          '</resources>\n' % bg.lstrip("#"))

    adaptive = ('<?xml version="1.0" encoding="utf-8"?>\n'
                '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
                '    <background android:drawable="@color/ic_launcher_background" />\n'
                '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
                '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n'
                '</adaptive-icon>\n')
    for name in ("ic_launcher.xml", "ic_launcher_round.xml"):
        write(os.path.join(RES, "mipmap-anydpi-v26", name), adaptive)
    write_pngs(ops, v.bg)

    # keep the mask claim honest: how far does she herself reach?
    far = 0.0
    for kind, pts, col, w in ops:
        for x, y in pts:
            far = max(far, math.hypot(x - C, y - C))
    print("variant %s (%s): furthest point %.1f dp from centre "
          "(66dp safe circle = %.0f, 72dp mask circle = %.0f)"
          % (variant, v.title, far, SAFE_R, MASK_R))
    print("wrote icons for variant %s and out/icon-variants.png" % variant)
    return 0


if __name__ == "__main__":
    sys.exit(main())

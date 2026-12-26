#!/usr/bin/env python3
"""Proves the launcher icon holds up: 48dp and 5x, every mask, light and dark.

Run it from the project root after tools/icon_gen.py:

    python3 tools/icon_proof.py .

Writes docs/icon-proof.png: the shipped variant as a launcher draws it, at the
real 48dp size and blown up 5x with no smoothing, under every mask shape a
phone uses (circle, squircle, rounded square, and the plain square of a legacy
launcher) on a light and on a dark wallpaper, plus the themed (monochrome)
icon, and a bottom row that puts the icon at 48dp next to the two photos of her
it was drawn from.

The photos are optional: pass them after the project root, or the row is left
out. Add the box to crop her face from as x0,y0,x1,y1 after a colon.

    python3 tools/icon_proof.py . "head.jpg:600,450,900,720" "front.jpg:490,380,710,600" The 48dp icon is drawn the way the launcher draws it: the 108dp adaptive
layer is cropped to its middle 72dp and then masked, so anything the mask cuts
off is cut off here too.
"""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__))))
import icon_gen as ig

LIGHT = (238, 236, 232, 255)
DARK = (24, 22, 21, 255)
MASKS = (("circle", "circle"), ("squircle", "squircle"),
         ("rounded", "rounded square"), ("full", "square (legacy)"))
DP = 48
ZOOM = 5


def mono_ops(hole=LIGHT[:3]):
    """the themed icon: her silhouette, with the eyes and nose cut out.

    In the drawable those are holes (the launcher shows the wallpaper through
    them); here they are painted in the wallpaper colour, which is the same
    picture."""
    head = ig.wound(ig.ellipse(ig.HEAD_CX, ig.HEAD_CY, ig.HEAD_RX, ig.HEAD_RY, 120, ig.HEAD_WARP))
    ear_l = ig.wound(ig.ear(*ig.EAR_L))
    ear_r = ig.wound(ig.ear(*ig.EAR_R))
    ops = [("poly", head, ig.INK, 0), ("poly", ear_l, ig.INK, 0),
           ("poly", ear_r, ig.INK, 0)]
    for cx, cy in (ig.EYE_L, ig.EYE_R):
        ops.append(("poly", ig.ellipse(cx, cy, ig.IRIS_R + 0.4, ig.IRIS_R + 0.4, 32), hole, 0))
    ops.append(("poly", list(ig.NOSE_TRI), hole, 0))
    return ops


def main():
    root = sys.argv[1] if len(sys.argv) > 1 else "."
    root = os.path.abspath(root)
    out_dir = os.path.join(root, "docs")
    os.makedirs(out_dir, exist_ok=True)

    from PIL import Image, ImageDraw
    ops = ig.render(ig.VARIANTS[ig.CHOSEN])
    bg = ig.bg_color(ig.VARIANTS[ig.CHOSEN])

    pad, gap = 30, 26
    cell_w = DP * ZOOM
    cell_h = DP * ZOOM + DP + 46
    W = pad * 2 + len(MASKS) * (cell_w + gap) + 8
    H = 132 + 2 * (cell_h + gap) + 306 + 236
    sheet = Image.new("RGB", (W, H), (247, 245, 241))
    d = ImageDraw.Draw(sheet)
    title = ig._font(24, True)
    head = ig._font(19, True)
    small = ig._font(15)
    tiny = ig._font(13)

    d.text((pad, 22), "Batata icon at 48dp: every mask, light and dark",
           fill=(32, 27, 24), font=title)
    d.text((pad, 56), "variant B, drawn as a launcher draws it: the 108dp layer cropped to the "
                      "72dp mask area, then masked", fill=(126, 114, 102), font=small)
    d.text((pad, 78), "top: 5x, no smoothing, so the pixels show.  under each: the real 48dp "
                      "size on the same wallpaper.", fill=(126, 114, 102), font=small)

    for r, (paper, label) in enumerate(((LIGHT, "light wallpaper"), (DARK, "dark wallpaper"))):
        y0 = 120 + r * (cell_h + gap)
        d.text((pad, y0 - 4), label, fill=(32, 27, 24), font=head)
        for c, (kind, name) in enumerate(MASKS):
            x0 = pad + c * (cell_w + gap)
            big = ig.icon_at(ops, DP, kind, bg=bg, backdrop=paper).resize(
                (DP * ZOOM, DP * ZOOM), Image.NEAREST)
            sheet.paste(big.convert("RGB"), (x0, y0 + 26))
            real = ig.icon_at(ops, DP, kind, bg=bg, backdrop=paper)
            sheet.paste(real.convert("RGB"), (x0, y0 + 26 + DP * ZOOM + 12))
            d.text((x0 + DP + 12, y0 + 26 + DP * ZOOM + 24), "48dp", fill=(126, 114, 102),
                   font=tiny)
            d.text((x0, y0 + 26 + DP * ZOOM + 12 + DP + 8), name, fill=(126, 114, 102),
                   font=tiny)

    # the themed icon, and the notification icon at the size a status bar draws it
    y0 = 120 + 2 * (cell_h + gap) + 6
    d.text((pad, y0 - 4), "themed icon (monochrome) and the notification icon",
           fill=(32, 27, 24), font=head)
    mon = mono_ops()
    for c, (kind, name) in enumerate(MASKS[:3]):
        x0 = pad + c * (cell_w + gap)
        big = ig.icon_at(mon, DP, kind, bg=None, backdrop=LIGHT).resize(
            (DP * ZOOM, DP * ZOOM), Image.NEAREST)
        sheet.paste(big.convert("RGB"), (x0, y0 + 26))
        d.text((x0, y0 + 26 + DP * ZOOM + 10), name + ", themed", fill=(126, 114, 102),
               font=tiny)
    x0 = pad + 3 * (cell_w + gap)
    for i, size in enumerate((24, 48)):
        real = ig.icon_at(mon, size, "full", bg=None, backdrop=LIGHT)
        sheet.paste(real.convert("RGB"), (x0 + i * 60, y0 + 26 + (48 - size)))
        d.text((x0 + i * 60, y0 + 26 + DP + 6), "%ddp" % size, fill=(126, 114, 102), font=tiny)

    photos = [a for a in sys.argv[2:] if os.path.exists(a.partition(":")[0])]
    if photos:
        y0 = y0 + 26 + DP * ZOOM + 40
        d.text((pad, y0 - 4), "next to her: the icon at 48dp, beside the photos it was drawn from",
               fill=(32, 27, 24), font=head)
        x = pad
        for spec in sys.argv[2:]:
            path, _, box = spec.partition(":")
            if not os.path.exists(path):
                continue
            from PIL import Image as _I
            im = _I.open(path).convert("RGB")
            w, h = im.size
            if box:
                bx0, by0, bx1, by1 = (int(v) for v in box.split(","))
                side = max(bx1 - bx0, by1 - by0)
                cx, cy = (bx0 + bx1) // 2, (by0 + by1) // 2
            else:
                side, cx, cy = int(h * 0.30), int(w * 0.55), int(h * 0.34)
            im = im.crop((cx - side // 2, cy - side // 2,
                          cx + side // 2, cy + side // 2)).resize((160, 160), _I.LANCZOS)
            sheet.paste(im, (x, y0 + 26))
            x += 172
        big = ig.icon_at(ops, DP, "circle", bg=bg, backdrop=LIGHT).resize(
            (DP * 3, DP * 3), Image.NEAREST)
        sheet.paste(big.convert("RGB"), (x, y0 + 26))
        real = ig.icon_at(ops, DP, "circle", bg=bg, backdrop=LIGHT)
        sheet.paste(real.convert("RGB"), (x + DP * 3 + 16, y0 + 26))
        d.text((x + DP * 3 + 16, y0 + 26 + DP + 8), "48dp", fill=(126, 114, 102), font=tiny)
        d.text((x, y0 + 26 + DP * 3 + 8), "icon 3x", fill=(126, 114, 102), font=tiny)

    sheet.save(os.path.join(out_dir, "icon-proof.png"))
    print("wrote docs/icon-proof.png %dx%d" % (W, H))

    # the big single icon, for the README
    ig.icon_at(ops, 432, "circle", bg=bg, backdrop=LIGHT).save(os.path.join(out_dir, "icon.png"))
    print("wrote docs/icon.png")
    return 0


if __name__ == "__main__":
    sys.exit(main())

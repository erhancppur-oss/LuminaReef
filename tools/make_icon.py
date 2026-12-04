# -*- coding: utf-8 -*-
"""Draws the Lumina Reef launcher icon (adaptive + legacy + 512 Play icon).

Run:  python tools/make_icon.py
"""
import math
import os
from PIL import Image, ImageDraw, ImageFilter, ImageChops

HERE = os.path.dirname(__file__)
RES = os.path.join(HERE, '..', 'app', 'src', 'main', 'res')
STORE = os.path.join(HERE, '..', 'store')
S = 1024  # working size == 108dp adaptive canvas


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def background():
    img = Image.new('RGBA', (S, S))
    px = img.load()
    top, mid, deep = (64, 196, 214), (14, 92, 140), (4, 22, 52)
    for y in range(S):
        for x in range(S):
            t = y / S
            c = lerp(top, mid, t / 0.45) if t < 0.45 else lerp(mid, deep, (t - 0.45) / 0.55)
            # radial glow from the upper centre
            d = math.hypot(x - S * 0.5, y - S * 0.18) / S
            g = max(0.0, 1 - d * 1.6) ** 2 * 0.35
            px[x, y] = tuple(min(255, int(c[i] + 255 * g)) for i in range(3)) + (255,)
    # god rays
    rays = Image.new('L', (S, S), 0)
    d = ImageDraw.Draw(rays)
    for i, (a, w) in enumerate([(-0.55, 60), (-0.25, 90), (0.05, 50), (0.3, 80), (0.6, 55)]):
        x0 = S * 0.5 + math.sin(a) * S * 0.1
        x1 = S * 0.5 + math.sin(a) * S * 1.3
        d.polygon([(x0 - w * 0.3, -10), (x0 + w * 0.3, -10), (x1 + w, S), (x1 - w, S)], fill=48)
    rays = rays.filter(ImageFilter.GaussianBlur(28))
    white = Image.new('RGBA', (S, S), (230, 255, 255, 255))
    img = Image.composite(white, img, rays)
    # sandy reef silhouette at the bottom
    dr = ImageDraw.Draw(img)
    dr.ellipse((-200, S * 0.86, S + 200, S * 1.5), fill=(8, 40, 70, 255))
    return img


def fish_layer():
    """A luminous fish: teal→violet body, flowing gold fins."""
    lay = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    cx, cy = S * 0.54, S * 0.5
    L = S * 0.36
    H = S * 0.105
    mask = Image.new('L', (S, S), 0)
    md = ImageDraw.Draw(mask)
    pts = []
    for i in range(121):
        t = i / 120 * 2 * math.pi
        x = math.cos(t)
        y = math.sin(t) * (0.9 - 0.3 * x) * 0.55
        pts.append((cx + x * L * 0.5, cy + y * H * 1.9))
    md.polygon(pts, fill=255)
    # tail
    tx = cx - L * 0.47
    md.polygon([(tx + 20, cy), (tx - L * 0.38, cy - H * 0.95), (tx - L * 0.26, cy), (tx - L * 0.38, cy + H * 0.95)], fill=255)
    # dorsal / ventral fins
    md.polygon([(cx - L * 0.15, cy - H * 0.6), (cx - L * 0.02, cy - H * 1.35), (cx + L * 0.2, cy - H * 0.75)], fill=255)
    md.polygon([(cx - L * 0.1, cy + H * 0.55), (cx + L * 0.0, cy + H * 1.15), (cx + L * 0.16, cy + H * 0.6)], fill=255)
    mask = mask.filter(ImageFilter.GaussianBlur(2))

    grad = Image.new('RGBA', (S, S))
    gp = grad.load()
    c1, c2, c3 = (120, 255, 236), (124, 196, 255), (190, 150, 255)
    for y in range(S):
        for x in range(S):
            t = (x - (cx - L)) / (L * 1.6)
            t = min(1, max(0, t))
            c = lerp(c3, c2, t / 0.5) if t < 0.5 else lerp(c2, c1, (t - 0.5) / 0.5)
            v = (y - cy) / (H * 2)
            k = 1.0 - max(0, v) * 0.5 + max(0, -v) * 0.25
            gp[x, y] = tuple(min(255, int(c[i] * k)) for i in range(3)) + (255,)
    body = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    body.paste(grad, (0, 0), mask)

    # outer glow
    glow = Image.new('RGBA', (S, S), (150, 255, 240, 0))
    glow.putalpha(mask.filter(ImageFilter.GaussianBlur(36)).point(lambda v: int(v * 0.75)))
    lay = Image.alpha_composite(lay, glow)
    lay = Image.alpha_composite(lay, body)

    d = ImageDraw.Draw(lay)
    # glowing stripes
    for k, off in enumerate([0.05, 0.2]):
        x = cx + L * off
        stripe = Image.new('L', (S, S), 0)
        ImageDraw.Draw(stripe).arc((x - H * 0.5, cy - H * 0.85, x + H * 0.5, cy + H * 0.85), 270 - 70, 270 + 70 + 180, fill=255, width=14)
    for k, off in enumerate([-0.02, 0.16]):
        x = cx + L * off
        d.line([(x, cy - H * 0.75), (x - 10, cy), (x, cy + H * 0.72)], fill=(255, 255, 255, 170), width=10, joint='curve')
    # eye
    ex, ey = cx + L * 0.33, cy - H * 0.12
    d.ellipse((ex - 26, ey - 26, ex + 26, ey + 26), fill=(255, 255, 255, 255))
    d.ellipse((ex - 14, ey - 14, ex + 14, ey + 14), fill=(10, 30, 60, 255))
    d.ellipse((ex - 6, ey - 12, ex + 2, ey - 4), fill=(255, 255, 255, 255))
    # gloss
    gl = Image.new('L', (S, S), 0)
    ImageDraw.Draw(gl).ellipse((cx - L * 0.2, cy - H * 0.75, cx + L * 0.35, cy - H * 0.25), fill=110)
    gl = ImageChops.multiply(gl.filter(ImageFilter.GaussianBlur(16)), mask)
    white = Image.new('RGBA', (S, S), (255, 255, 255, 0))
    white.putalpha(gl)
    lay = Image.alpha_composite(lay, white)

    # bubbles
    d = ImageDraw.Draw(lay)
    for bx, by, r in [(0.70, 0.36, 20), (0.74, 0.28, 14), (0.69, 0.22, 10), (0.77, 0.40, 8)]:
        x, y = S * bx, S * by
        d.ellipse((x - r, y - r, x + r, y + r), outline=(220, 255, 255, 230), width=5)
        d.ellipse((x - r * 0.45, y - r * 0.55, x - r * 0.05, y - r * 0.15), fill=(255, 255, 255, 220))
    return lay


def main():
    bg = background()
    fg = fish_layer()
    # adaptive layers: 108dp canvas, art kept in the 66dp safe zone (fish already sized for that)
    sizes = {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}
    full = Image.alpha_composite(bg, fg)
    # legacy icon: crop the central 72/108 and round the corners
    crop = int(S * 18 / 108)
    legacy = full.crop((crop, crop, S - crop, S - crop))
    for name, k in sizes.items():
        folder = os.path.join(RES, 'mipmap-' + name)
        os.makedirs(folder, exist_ok=True)
        a = int(108 * k)
        bg.convert('RGB').resize((a, a), Image.LANCZOS).save(os.path.join(folder, 'ic_launcher_background.png'))
        fg.resize((a, a), Image.LANCZOS).save(os.path.join(folder, 'ic_launcher_foreground.png'))
        n = int(48 * k)
        sq = legacy.resize((n, n), Image.LANCZOS)
        m = Image.new('L', (n * 4, n * 4), 0)
        ImageDraw.Draw(m).rounded_rectangle((0, 0, n * 4 - 1, n * 4 - 1), radius=n * 4 * 0.22, fill=255)
        sq.putalpha(m.resize((n, n), Image.LANCZOS))
        sq.save(os.path.join(folder, 'ic_launcher.png'))
        r = legacy.resize((n, n), Image.LANCZOS)
        m = Image.new('L', (n * 4, n * 4), 0)
        ImageDraw.Draw(m).ellipse((0, 0, n * 4 - 1, n * 4 - 1), fill=255)
        r.putalpha(m.resize((n, n), Image.LANCZOS))
        r.save(os.path.join(folder, 'ic_launcher_round.png'))
    any_dir = os.path.join(RES, 'mipmap-anydpi-v26')
    os.makedirs(any_dir, exist_ok=True)
    xml = ('<?xml version="1.0" encoding="utf-8"?>\n'
           '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
           '    <background android:drawable="@mipmap/ic_launcher_background" />\n'
           '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
           '    <monochrome android:drawable="@mipmap/ic_launcher_foreground" />\n'
           '</adaptive-icon>\n')
    for n in ('ic_launcher.xml', 'ic_launcher_round.xml'):
        open(os.path.join(any_dir, n), 'w').write(xml)
    os.makedirs(STORE, exist_ok=True)
    legacy.convert('RGB').resize((512, 512), Image.LANCZOS).save(os.path.join(STORE, 'icon_512.png'))
    print('icon done')


if __name__ == '__main__':
    main()

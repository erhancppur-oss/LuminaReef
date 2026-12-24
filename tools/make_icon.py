# -*- coding: utf-8 -*-
"""Builds the Lumina Reef launcher icon (adaptive + legacy + 512 Play icon) from renders of the app's own 3D models.

Cut-outs in store/icon_src come from the debug build:
  adb shell am start -n <pkg>.dev/com.maximasoft.luminareef.GalleryActivity --es shots clown@-30,anemone@0,sea_fan@0,coral_brain@-18
Run:  python tools/make_icon.py
"""
import os
import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageEnhance, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res')
STORE = os.path.join(ROOT, 'store')
SRC = os.path.join(STORE, 'icon_src')
S = 1080  # 108dp canvas at 10 px per dp; launchers show the central 72dp


def cut(name, width, angle=0.0, flip=False):
    im = Image.open(os.path.join(SRC, name + '.png')).convert('RGBA')
    im = im.crop(im.getchannel('A').point(lambda a: 255 if a > 8 else 0).getbbox())
    if flip:
        im = im.transpose(Image.FLIP_LEFT_RIGHT)
    im = im.resize((width, round(im.height * width / im.width)), Image.LANCZOS)
    return im.rotate(angle, Image.BICUBIC, expand=True) if angle else im


def grade(im, mul, blur=0.0):
    """Tints a cut-out towards the water colour so that it sits in the depth of the scene."""
    r, g, b, a = im.split()
    r, g, b = (c.point(lambda v, k=k: min(255, int(v * k))) for c, k in zip((r, g, b), mul))
    out = Image.merge('RGBA', (r, g, b, a))
    return out.filter(ImageFilter.GaussianBlur(blur)) if blur else out


def put(base, im, cx, cy):
    lay = Image.new('RGBA', base.size, (0, 0, 0, 0))
    lay.paste(im, (int(cx - im.width / 2), int(cy - im.height / 2)))
    return Image.alpha_composite(base, lay)


def background():
    y, x = np.mgrid[0:S, 0:S].astype(np.float32) / S
    top, mid, low = (np.array(c, np.float32) for c in ((70, 226, 236), (8, 128, 178), (4, 44, 96)))
    t = np.clip((y - 0.12) / 0.4, 0, 1)[..., None]
    u = np.clip((y - 0.5) / 0.42, 0, 1)[..., None]
    col = top * (1 - t) + mid * t
    col = col * (1 - u) + low * u
    # sun shafts from above, and a pool of light behind the fish
    ang = np.arctan2(x - 0.42, y + 0.35)
    rays = sum(a * np.maximum(0, np.cos(ang * f + p)) ** 6 for a, f, p in ((0.8, 23, 0.4), (0.6, 37, 1.9), (0.4, 61, 0.7)))
    col += (rays * np.clip(1.05 - y * 1.25, 0, 1) * 78)[..., None] * np.array([0.75, 1, 1], np.float32)
    glow = np.exp(-(((x - 0.5) / 0.30) ** 2 + ((y - 0.45) / 0.22) ** 2))
    col += (glow * 62)[..., None] * np.array([0.45, 1, 1], np.float32)
    bg = Image.fromarray(np.clip(col, 0, 255).astype(np.uint8)).convert('RGBA')
    bg = put(bg, grade(cut('sea_fan', 560), (0.62, 0.62, 0.95), 1.6), 330, 640)
    bg = put(bg, grade(cut('coral_brain', 430), (0.32, 0.62, 0.66), 2.2), 800, 850)
    bg = put(bg, grade(cut('coral_brain', 420, flip=True), (0.22, 0.5, 0.6), 2.2), 240, 930)
    bg = put(bg, grade(cut('anemone', 600), (1.0, 0.86, 1.0)), 560, 885)
    # bubbles
    d = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    q = ImageDraw.Draw(d)
    for bx, by, r in ((742, 300, 27), (790, 242, 17), (716, 232, 12), (772, 356, 10)):
        q.ellipse((bx - r, by - r, bx + r, by + r), fill=(200, 250, 255, 60), outline=(235, 255, 255, 235), width=4)
        q.ellipse((bx - r * .5, by - r * .6, bx - r * .05, by - r * .15), fill=(255, 255, 255, 240))
    return Image.alpha_composite(bg, d.filter(ImageFilter.GaussianBlur(0.8)))


def fish_layer():
    f = cut('clown', 612, 7)
    rgb = ImageEnhance.Color(f.convert('RGB')).enhance(1.12)
    f = Image.merge('RGBA', (*ImageEnhance.Contrast(rgb).enhance(1.06).split(), f.getchannel('A')))
    lay = put(Image.new('RGBA', (S, S), (0, 0, 0, 0)), f, 540, 520)
    # soft shadow keeps the fish clear of the reef at small sizes
    a = ImageChops.offset(lay.getchannel('A'), 0, 20).filter(ImageFilter.GaussianBlur(20)).point(lambda v: int(v * 0.42))
    sh = Image.merge('RGBA', (Image.new('L', (S, S), 0), Image.new('L', (S, S), 24), Image.new('L', (S, S), 56), a))
    return Image.alpha_composite(sh, lay), lay


def mono(fish):
    """Themed icon: launchers use only the alpha, so the white bands and the eye are cut out of the shape."""
    r, g, b, a = (np.asarray(c, np.float32) for c in fish.split())
    band = np.clip((b - 95) / 50, 0, 1)
    m = Image.fromarray((a * (1 - band)).astype(np.uint8)).filter(ImageFilter.MedianFilter(9))
    w = Image.new('L', (S, S), 255)
    return Image.merge('RGBA', (w, w, w, m))


def masked(im, n, shape):
    out = im.resize((n, n), Image.LANCZOS)
    m = Image.new('L', (n * 4, n * 4), 0)
    d = ImageDraw.Draw(m)
    box = (0, 0, n * 4 - 1, n * 4 - 1)
    d.ellipse(box, fill=255) if shape == 'round' else d.rounded_rectangle(box, radius=n * 4 * 0.22, fill=255)
    out.putalpha(m.resize((n, n), Image.LANCZOS))
    return out


def main():
    bg = background()
    fg, fish = fish_layer()
    mo = mono(fish)
    crop = S * 18 // 108
    legacy = Image.alpha_composite(bg, fg).crop((crop, crop, S - crop, S - crop))
    for name, k in {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}.items():
        folder = os.path.join(RES, 'mipmap-' + name)
        os.makedirs(folder, exist_ok=True)
        a, n = int(108 * k), int(48 * k)
        for im, f in ((bg.convert('RGB'), 'background'), (fg, 'foreground'), (mo, 'monochrome')):
            im.resize((a, a), Image.LANCZOS).save(os.path.join(folder, 'ic_launcher_%s.png' % f), optimize=True)
        masked(legacy, n, 'square').save(os.path.join(folder, 'ic_launcher.png'), optimize=True)
        masked(legacy, n, 'round').save(os.path.join(folder, 'ic_launcher_round.png'), optimize=True)
    xml = ('<?xml version="1.0" encoding="utf-8"?>\n'
           '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
           '    <background android:drawable="@mipmap/ic_launcher_background" />\n'
           '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
           '    <monochrome android:drawable="@mipmap/ic_launcher_monochrome" />\n'
           '</adaptive-icon>\n')
    any_dir = os.path.join(RES, 'mipmap-anydpi-v26')
    os.makedirs(any_dir, exist_ok=True)
    for n in ('ic_launcher.xml', 'ic_launcher_round.xml'):
        open(os.path.join(any_dir, n), 'w', newline='\n').write(xml)
    legacy.convert('RGB').resize((512, 512), Image.LANCZOS).save(os.path.join(STORE, 'icon-512.png'), optimize=True)
    print('icon done')


if __name__ == '__main__':
    main()

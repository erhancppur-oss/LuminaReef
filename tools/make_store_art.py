# -*- coding: utf-8 -*-
"""Builds the Google Play art in store/: feature-1024x500.png and screenshots/ (16:9 landscape, captioned).

Run:  sh tools/capture.sh   (emulator, debug build)  then  python tools/make_store_art.py
"""
import os
import shutil
from PIL import Image, ImageDraw, ImageFont, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
STORE = os.path.join(HERE, '..', 'store')
RAW = os.path.join(STORE, 'raw')
LIGHT = 'C:/Windows/Fonts/segoeuil.ttf'
SEMI = 'C:/Windows/Fonts/seguisb.ttf'

SHOTS = [
    ('1_home', 'A living reef that glows', 'Soft shadows, sun rays & depth-true colour'),
    ('10_fishcard', 'Meet every fish', 'Hold a fish: facts, mood & a name you choose'),
    ('3_edit', 'Design your own aquarium', '22 fish · 28 decorations · 14 waters & grounds'),
    ('4_sounds', 'Mix your sleep sounds', 'Rain, ocean, whale song, chimes & calm music'),
    ('7_night_rain', 'Glowing fish at night', 'Fish rest under real moon-phase light'),
    ('6_breathe', 'Breathe with the jellyfish', 'Guided 4-6, 4-7-8 and box breathing'),
    ('5_focus', 'Focus with the reef', 'Pomodoro timer, no ads while you work'),
    ('9_sunset', 'Snap your reef', 'Photo mode · live wallpaper · offline · 14 languages'),
]


def crop21(im):
    w, h = im.size
    tw = min(w, h * 2)
    x = (w - tw) // 2
    return im.crop((x, 0, x + tw, h))


def crop169(im):
    w, h = im.size
    tw = min(w, h * 16 // 9)
    x = (w - tw) // 2
    return im.crop((x, 0, x + tw, h))


def caption(im, title, sub):
    im = im.convert('RGBA')
    w, h = im.size
    shade = Image.new('L', (w, h), 0)
    d = ImageDraw.Draw(shade)
    for y in range(int(h * 0.34)):
        d.line([(0, y), (w, y)], fill=int(170 * (1 - y / (h * 0.34)) ** 1.6))
    dark = Image.new('RGBA', (w, h), (2, 14, 30, 255))
    im = Image.composite(dark, im, shade)
    d = ImageDraw.Draw(im)
    ft = ImageFont.truetype(SEMI, int(h * 0.075))
    fs = ImageFont.truetype(LIGHT, int(h * 0.042))
    tw = d.textlength(title, font=ft)
    d.text(((w - tw) / 2, h * 0.035), title, font=ft, fill=(240, 252, 255))
    sw = d.textlength(sub, font=fs)
    d.text(((w - sw) / 2, h * 0.125), sub, font=fs, fill=(120, 236, 224))
    return im.convert('RGB')


def feature():
    src = crop21(Image.open(os.path.join(RAW, '1_home.png')).convert('RGB'))
    w, h = src.size
    # 1024x500 = 2.048:1, take the full height
    tw = int(h * 1024 / 500)
    x = (w - tw) // 2
    img = src.crop((x, 0, x + tw, h)).resize((1024, 500), Image.LANCZOS).convert('RGBA')
    glow = Image.new('L', (1024, 500), 0)
    ImageDraw.Draw(glow).ellipse((262, 120, 762, 330), fill=150)
    glow = glow.filter(ImageFilter.GaussianBlur(60))
    img = Image.composite(Image.new('RGBA', (1024, 500), (2, 18, 40, 255)), img, glow)
    d = ImageDraw.Draw(img)
    ft = ImageFont.truetype(LIGHT, 84)
    fs = ImageFont.truetype(SEMI, 28)
    fm = ImageFont.truetype(SEMI, 16)
    t = 'Lumina Reef'
    d.text(((1024 - d.textlength(t, font=ft)) / 2, 150), t, font=ft, fill=(240, 252, 255))
    s = 'CALM AQUARIUM  ·  SLEEP SOUNDS'
    d.text(((1024 - d.textlength(s, font=fs)) / 2, 262), s, font=fs, fill=(120, 236, 224))
    m = 'MAXIMASOFT'
    d.text(((1024 - d.textlength(m, font=fm)) / 2, 312), m, font=fm, fill=(200, 220, 235))
    img.convert('RGB').save(os.path.join(STORE, 'feature-1024x500.png'))


def framed(im, title, sub):
    """Caption in its own band; the screenshot sits below it, framed on a blurred copy of itself."""
    W, H = 1920, 1080
    src = im.convert('RGB')
    bg = crop169(src).resize((W, H), Image.LANCZOS).filter(ImageFilter.GaussianBlur(40))
    bg = Image.blend(bg, Image.new('RGB', (W, H), (2, 14, 30)), 0.55).convert('RGBA')
    band = 230
    asp = src.width / src.height
    sh = H - band - 40
    sw = int(sh * asp)
    if sw > W - 120:
        sw = W - 120
        sh = int(sw / asp)
    shot = src.resize((sw, sh), Image.LANCZOS)
    x = (W - sw) // 2
    y = band
    r = 28
    mask = Image.new('L', (sw, sh), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, sw - 1, sh - 1), r, fill=255)
    shadow = Image.new('L', (W, H), 0)
    ImageDraw.Draw(shadow).rounded_rectangle((x - 6, y + 10, x + sw + 6, y + sh + 22), r, fill=170)
    shadow = shadow.filter(ImageFilter.GaussianBlur(22))
    bg = Image.composite(Image.new('RGBA', (W, H), (0, 0, 0, 255)), bg, shadow)
    bg.paste(shot, (x, y), mask)
    ring = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(ring).rounded_rectangle((x, y, x + sw - 1, y + sh - 1), r, outline=(120, 236, 224, 110), width=3)
    bg = Image.alpha_composite(bg, ring)
    d = ImageDraw.Draw(bg)
    ft = ImageFont.truetype(SEMI, 78)
    fs = ImageFont.truetype(LIGHT, 44)
    d.text(((W - d.textlength(title, font=ft)) / 2, 42), title, font=ft, fill=(240, 252, 255))
    d.text(((W - d.textlength(sub, font=fs)) / 2, 145), sub, font=fs, fill=(120, 236, 224))
    return bg.convert('RGB')


def main():
    out = os.path.join(STORE, 'screenshots')
    os.makedirs(out, exist_ok=True)
    for i, (name, t, s) in enumerate(SHOTS, 1):
        im = Image.open(os.path.join(RAW, name + '.png')).convert('RGB')
        framed(im, t, s).save(os.path.join(out, '%02d_%s.png' % (i, name.split('_', 1)[1])))
    feature()
    print('store art done')


if __name__ == '__main__':
    main()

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
    ('1_home', 'A living reef that glows', 'Hand-crafted fish, plants & light'),
    ('3_edit', 'Design your own aquarium', '22 fish · 28 decorations · drag & drop'),
    ('4_sounds', 'Mix your sleep sounds', 'Rain, ocean, fire, noise & calm music'),
    ('7_night_rain', 'Glowing fish at night', 'Rain, storm, snow & sunset moods'),
    ('6_breathe', 'Breathe with the jellyfish', 'Guided 4-6, 4-7-8 and box breathing'),
    ('5_focus', 'Focus with the reef', 'Pomodoro timer, no ads while you work'),
    ('2_hud', 'Feed, collect & level up', 'Daily pearls and rare unlocks'),
    ('9_sunset', 'Works fully offline', 'Live wallpaper · 14 languages'),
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


def main():
    out = os.path.join(STORE, 'screenshots')
    os.makedirs(out, exist_ok=True)
    for i, (name, t, s) in enumerate(SHOTS, 1):
        im = crop169(Image.open(os.path.join(RAW, name + '.png')).convert('RGB'))
        caption(im, t, s).save(os.path.join(out, '%02d_%s.png' % (i, name.split('_', 1)[1])))
    feature()
    print('store art done')


if __name__ == '__main__':
    main()

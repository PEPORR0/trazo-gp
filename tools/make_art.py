#!/usr/bin/env python3
"""Genera el arte raster de Trazo GP (todo procedural y original): texturas de suelo y camino que se repiten y sprites
(arboles, arbustos, rocas, cactus...). Salida: app/src/main/assets/art/.   Uso: python3 tools/make_art.py [tex|spr|all]"""
import math, os, subprocess, sys
import numpy as np
from numpy.fft import fft2, ifft2, fftfreq
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'app', 'src', 'main', 'assets', 'art')
os.makedirs(OUT, exist_ok=True)


# ------------------------------------------------------------------ utilidades de texturas

def fnoise(n, beta, seed, lo=0.0, hi=0.5):
    """Ruido periodico 1/f^beta (se repite sin costuras), normalizado a 0..1."""
    rng = np.random.default_rng(seed)
    F = fft2(rng.standard_normal((n, n)))
    fx = fftfreq(n)[None, :]
    fy = fftfreq(n)[:, None]
    f = np.sqrt(fx * fx + fy * fy)
    f[0, 0] = 1.0
    filt = f ** (-beta)
    filt[(f > hi) | (f < lo)] = 0.0
    filt[0, 0] = 0.0
    a = np.real(ifft2(F * filt))
    p1, p2 = np.percentile(a, [1, 99])
    return np.clip((a - p1) / (p2 - p1), 0, 1).astype(np.float32)


def ramp(t, stops):
    pos = np.array([s[0] for s in stops], np.float32)
    cols = np.array([s[1] for s in stops], np.float32)
    out = np.empty(t.shape + (3,), np.float32)
    for c in range(3):
        out[..., c] = np.interp(t, pos, cols[:, c])
    return out


class Layer:
    """Capa RGBA al doble de resolucion con dibujo que se repite por los bordes (para texturas sin costuras)."""

    def __init__(self, n):
        self.n = n
        self.m = n * 2
        self.im = Image.new('RGBA', (self.m, self.m), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.im, 'RGBA')

    def _offs(self, x0, y0, x1, y1):
        m = self.m
        for ox in (-m, 0, m):
            for oy in (-m, 0, m):
                if x1 + ox < 0 or x0 + ox > m or y1 + oy < 0 or y0 + oy > m:
                    continue
                yield ox, oy

    def ellipse(self, x, y, rx, ry, fill):
        for ox, oy in self._offs(x - rx, y - ry, x + rx, y + ry):
            self.d.ellipse([x - rx + ox, y - ry + oy, x + rx + ox, y + ry + oy], fill=fill)

    def line(self, pts, fill, width=2):
        xs = [p[0] for p in pts]
        ys = [p[1] for p in pts]
        for ox, oy in self._offs(min(xs) - width, min(ys) - width, max(xs) + width, max(ys) + width):
            self.d.line([(px + ox, py + oy) for px, py in pts], fill=fill, width=width)

    def poly(self, pts, fill):
        xs = [p[0] for p in pts]
        ys = [p[1] for p in pts]
        for ox, oy in self._offs(min(xs), min(ys), max(xs), max(ys)):
            self.d.polygon([(px + ox, py + oy) for px, py in pts], fill=fill)

    def small(self):
        return self.im.resize((self.n, self.n), Image.LANCZOS)


def compose(base, layers):
    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), 'RGB').convert('RGBA')
    for l in layers:
        img = Image.alpha_composite(img, l.small() if isinstance(l, Layer) else l)
    return img.convert('RGB')


def save_jpg(img, name, q=86):
    p = os.path.join(OUT, name)
    img.save(p, quality=q, optimize=True, subsampling=0)
    print(name, os.path.getsize(p) // 1024, 'KB')


def pebbles(L, rng, count, rmin, rmax, palette, shadow=110, hl=90):
    m = L.m
    for _ in range(count):
        x, y = rng.uniform(0, m), rng.uniform(0, m)
        r = rng.uniform(rmin, rmax)
        ar = rng.uniform(0.7, 1.0)
        col = palette[rng.integers(len(palette))]
        L.ellipse(x + r * 0.35, y + r * 0.45, r, r * ar, (0, 0, 0, shadow))
        L.ellipse(x, y, r, r * ar, col + (255,))
        L.ellipse(x - r * 0.25, y - r * 0.3, r * 0.55, r * 0.45 * ar, (255, 255, 255, hl))


def cracks(L, rng, count, color, length=(30, 90), width=2):
    m = L.m
    for _ in range(count):
        x, y = rng.uniform(0, m), rng.uniform(0, m)
        a = rng.uniform(0, 6.283)
        pts = [(x, y)]
        for _ in range(int(rng.uniform(*length) / 8)):
            a += rng.normal(0, 0.45)
            x += math.cos(a) * 8
            y += math.sin(a) * 8
            pts.append((x, y))
        L.line(pts, color, width)


# ------------------------------------------------------------------ texturas

def tex_grass(n=1024):
    rng = np.random.default_rng(11)
    low = fnoise(n, 2.4, 1, hi=0.012)
    mid = fnoise(n, 1.8, 2, lo=0.006, hi=0.05)
    fine = fnoise(n, 0.7, 3, lo=0.08)
    t = np.clip(0.55 * low + 0.35 * mid + 0.10 * fine, 0, 1)
    t = np.clip((t - 0.5) * 1.5 + 0.5, 0, 1)
    base = ramp(t, [(0.0, (52, 98, 36)), (0.30, (74, 124, 42)), (0.62, (102, 150, 52)), (0.85, (130, 170, 62)), (1.0, (162, 190, 84))])
    base *= (0.88 + 0.24 * fine)[..., None]
    yellow = np.clip((fnoise(n, 2.2, 4, hi=0.02) - 0.62) * 3.0, 0, 1)[..., None]      # manchas de hierba seca
    base = base * (1 - 0.35 * yellow) + np.array([168, 170, 70], np.float32) * 0.35 * yellow
    L = Layer(n)
    dark, mids, light = [(24, 66, 28), (36, 84, 34)], [(66, 134, 44), (84, 150, 52)], [(132, 190, 76), (164, 208, 96)]
    for _ in range(52000):
        x, y = rng.uniform(0, L.m), rng.uniform(0, L.m)
        a = rng.uniform(0, 6.283)
        ln = rng.uniform(5, 13)
        pal = [dark, mids, light][int(rng.choice(3, p=[0.35, 0.40, 0.25]))]
        c = pal[int(rng.integers(2))]
        L.line([(x, y), (x + math.cos(a) * ln, y + math.sin(a) * ln)], c + (int(rng.uniform(120, 215)),), 2)
    F = Layer(n)                                                                    # florecillas
    for _ in range(420):
        x, y = rng.uniform(0, F.m), rng.uniform(0, F.m)
        c = [(246, 246, 236), (244, 214, 74), (236, 140, 176), (240, 150, 60)][int(rng.integers(4))]
        r = rng.uniform(2.4, 4.0)
        F.ellipse(x + 1, y + 1.4, r, r, (20, 50, 20, 110))
        F.ellipse(x, y, r, r, c + (255,))
        F.ellipse(x, y, r * 0.38, r * 0.38, (250, 220, 90, 255))
    return compose(base, [L, F])


def tex_dirt_road(n=512):
    rng = np.random.default_rng(21)
    low = fnoise(n, 2.2, 5, hi=0.02)
    mid = fnoise(n, 1.7, 6, lo=0.01, hi=0.07)
    fine = fnoise(n, 0.6, 7, lo=0.1)
    t = np.clip(0.5 * low + 0.35 * mid + 0.15 * fine, 0, 1)
    t = np.clip((t - 0.5) * 1.4 + 0.5, 0, 1)
    base = ramp(t, [(0.0, (96, 64, 38)), (0.35, (132, 90, 54)), (0.70, (168, 120, 74)), (1.0, (200, 154, 100))])
    base *= (0.90 + 0.20 * fine)[..., None]
    L = Layer(n)
    pebbles(L, rng, 1500, 1.4, 4.2, [(116, 98, 80), (150, 128, 104), (98, 88, 78), (176, 150, 118), (132, 112, 96)])
    cracks(L, rng, 60, (50, 30, 18, 120), (24, 70))
    speck = Layer(n)
    for _ in range(2600):
        x, y = rng.uniform(0, speck.m), rng.uniform(0, speck.m)
        speck.ellipse(x, y, 1.2, 1.2, (40, 24, 14, int(rng.uniform(60, 130))))
    return compose(base, [L, speck])


def tex_sand(n=1024):
    rng = np.random.default_rng(31)
    low = fnoise(n, 2.2, 8, hi=0.015)
    warp = fnoise(n, 2.0, 9, hi=0.02)
    yy, xx = np.mgrid[0:n, 0:n].astype(np.float32)
    k1, k2 = 38, 22
    ph = 2 * math.pi * (k1 * xx / n + k2 * yy / n) + warp * 16.0
    rip = (0.5 + 0.5 * np.sin(ph)) ** 1.6
    ph2 = 2 * math.pi * (-17 * xx / n + 31 * yy / n) + warp[::-1, :] * 12.0
    rip = 0.7 * rip + 0.3 * (0.5 + 0.5 * np.sin(ph2)) ** 1.6
    mid = fnoise(n, 1.8, 29, lo=0.01, hi=0.06)
    fine = fnoise(n, 0.6, 10, lo=0.1)
    t = np.clip(0.50 * low + 0.20 * mid + 0.24 * (1 - rip) + 0.06 * fine, 0, 1)
    t = np.clip((t - 0.5) * 1.5 + 0.5, 0, 1)
    base = ramp(t, [(0.0, (196, 154, 98)), (0.4, (218, 182, 122)), (0.75, (234, 202, 144)), (1.0, (246, 222, 170))])
    base *= (0.94 + 0.12 * fine)[..., None]
    L = Layer(n)
    pebbles(L, rng, 900, 1.2, 3.6, [(176, 140, 96), (206, 176, 128), (150, 120, 84), (226, 200, 160)], 90, 70)
    speck = Layer(n)
    for _ in range(9000):
        x, y = rng.uniform(0, speck.m), rng.uniform(0, speck.m)
        c = (150, 112, 70, 110) if rng.random() < 0.6 else (255, 240, 200, 120)
        speck.ellipse(x, y, 1.0, 1.0, c)
    return compose(base, [L, speck])


def tex_sand_road(n=512):
    rng = np.random.default_rng(41)
    low = fnoise(n, 2.2, 12, hi=0.02)
    mid = fnoise(n, 1.6, 13, lo=0.01, hi=0.08)
    fine = fnoise(n, 0.6, 14, lo=0.1)
    t = np.clip(0.5 * low + 0.35 * mid + 0.15 * fine, 0, 1)
    t = np.clip((t - 0.5) * 1.4 + 0.5, 0, 1)
    base = ramp(t, [(0.0, (152, 108, 66)), (0.4, (180, 134, 84)), (0.75, (204, 160, 106)), (1.0, (224, 184, 130))])
    base *= (0.92 + 0.16 * fine)[..., None]
    L = Layer(n)
    pebbles(L, rng, 1300, 1.3, 4.0, [(140, 108, 76), (190, 156, 112), (120, 94, 68), (214, 182, 140)])
    cracks(L, rng, 40, (90, 56, 30, 110), (24, 60))
    return compose(base, [L])


def tex_snow(n=1024):
    rng = np.random.default_rng(51)
    low = fnoise(n, 2.6, 15, hi=0.012)
    mid = fnoise(n, 2.0, 16, lo=0.006, hi=0.04)
    fine = fnoise(n, 0.7, 17, lo=0.1)
    t = np.clip(0.6 * low + 0.35 * mid + 0.05 * fine, 0, 1)
    t = np.clip((t - 0.5) * 1.4 + 0.5, 0, 1)
    base = ramp(t, [(0.0, (196, 214, 234)), (0.4, (222, 234, 246)), (0.8, (240, 246, 253)), (1.0, (252, 254, 255))])
    h = fnoise(n, 3.0, 18, lo=0.002, hi=0.02)
    gy, gx = np.gradient(h)
    shade = 0.5 + 0.5 * np.tanh((-gx * 1.0 - gy * 1.5) * n * 0.10)
    base *= (0.94 + 0.10 * shade)[..., None]
    base *= (0.97 + 0.06 * fine)[..., None]
    L = Layer(n)
    for _ in range(1500):
        x, y = rng.uniform(0, L.m), rng.uniform(0, L.m)
        c = (255, 255, 255, 230) if rng.random() < 0.7 else (200, 228, 255, 200)
        L.ellipse(x, y, rng.uniform(1.0, 2.0), rng.uniform(1.0, 2.0), c)
    pebbles(L, rng, 90, 1.5, 3.0, [(190, 206, 222), (170, 188, 208)], 70, 120)
    return compose(base, [L])


def tex_snow_road(n=512):
    rng = np.random.default_rng(61)
    low = fnoise(n, 2.2, 19, hi=0.02)
    mid = fnoise(n, 1.6, 20, lo=0.01, hi=0.08)
    fine = fnoise(n, 0.6, 21, lo=0.1)
    t = np.clip(0.5 * low + 0.35 * mid + 0.15 * fine, 0, 1)
    t = np.clip((t - 0.5) * 1.5 + 0.5, 0, 1)
    base = ramp(t, [(0.0, (118, 130, 144)), (0.35, (154, 168, 184)), (0.7, (188, 202, 216)), (1.0, (214, 224, 234))])
    base *= (0.92 + 0.16 * fine)[..., None]
    slush = np.clip((fnoise(n, 2.0, 22, lo=0.01, hi=0.06) - 0.6) * 3, 0, 1)[..., None]
    base = base * (1 - 0.35 * slush) + np.array([96, 100, 108], np.float32) * 0.35 * slush
    L = Layer(n)
    pebbles(L, rng, 600, 1.3, 3.4, [(120, 130, 142), (205, 216, 228), (96, 104, 116)], 90, 110)
    sp = Layer(n)
    for _ in range(1400):
        x, y = rng.uniform(0, sp.m), rng.uniform(0, sp.m)
        sp.ellipse(x, y, 1.1, 1.1, (255, 255, 255, 200))
    return compose(base, [L, sp])


def tex_city(n=1024):
    rng = np.random.default_rng(71)
    fine = fnoise(n, 0.6, 23, lo=0.1)
    low = fnoise(n, 2.2, 24, hi=0.02)
    base = np.empty((n, n, 3), np.float32)
    base[:] = np.array([40, 44, 54], np.float32)
    tile = 128
    for ty in range(n // tile):
        for tx in range(n // tile):
            k = 1.0 + rng.uniform(-0.07, 0.07)
            base[ty * tile:(ty + 1) * tile, tx * tile:(tx + 1) * tile] *= k
    base *= (0.90 + 0.22 * low)[..., None] * (0.94 + 0.12 * fine)[..., None]
    for k in range(0, n, tile):                                                      # juntas
        base[k:k + 3, :] *= 0.55
        base[:, k:k + 3] *= 0.55
        base[k + 3:k + 5, :] *= 1.10
        base[:, k + 3:k + 5] *= 1.10
    wet = np.clip((fnoise(n, 2.4, 25, hi=0.015) - 0.66) * 4, 0, 1)[..., None]       # charcos
    base = base * (1 - 0.5 * wet) + np.array([34, 52, 78], np.float32) * 0.5 * wet * (0.9 + 0.3 * fine[..., None])
    L = Layer(n)
    cracks(L, rng, 70, (14, 16, 22, 150), (30, 90))
    sp = Layer(n)
    for _ in range(3000):
        x, y = rng.uniform(0, sp.m), rng.uniform(0, sp.m)
        sp.ellipse(x, y, 1.1, 1.1, (120, 128, 144, int(rng.uniform(50, 110))))
    return compose(base, [L, sp])


def tex_asphalt(n=512):
    rng = np.random.default_rng(81)
    low = fnoise(n, 2.2, 26, hi=0.02)
    mid = fnoise(n, 1.6, 27, lo=0.01, hi=0.08)
    fine = fnoise(n, 0.5, 28, lo=0.12)
    t = np.clip(0.45 * low + 0.35 * mid + 0.2 * fine, 0, 1)
    base = ramp(t, [(0.0, (44, 47, 55)), (0.5, (62, 66, 75)), (1.0, (84, 88, 98))])
    base *= (0.90 + 0.20 * fine)[..., None]
    L = Layer(n)
    for _ in range(5200):
        x, y = rng.uniform(0, L.m), rng.uniform(0, L.m)
        v = int(rng.uniform(88, 150))
        L.ellipse(x, y, rng.uniform(0.9, 1.8), rng.uniform(0.9, 1.8), (v, v, v + 6, int(rng.uniform(70, 160))))
    for _ in range(1500):
        x, y = rng.uniform(0, L.m), rng.uniform(0, L.m)
        L.ellipse(x, y, rng.uniform(0.9, 1.6), rng.uniform(0.9, 1.6), (18, 19, 24, 150))
    cracks(L, rng, 26, (20, 21, 27, 190), (30, 100), 2)
    return compose(base, [L])


def make_textures():
    save_jpg(tex_grass(), 'ground0.jpg', 85)
    save_jpg(tex_sand(), 'ground1.jpg', 85)
    save_jpg(tex_snow(), 'ground2.jpg', 85)
    save_jpg(tex_city(), 'ground3.jpg', 85)
    save_jpg(tex_dirt_road(), 'road0.jpg', 86)
    save_jpg(tex_sand_road(), 'road1.jpg', 86)
    save_jpg(tex_snow_road(), 'road2.jpg', 86)
    save_jpg(tex_asphalt(), 'road3.jpg', 86)



# ------------------------------------------------------------------ sprites (SVG -> PNG con rsvg-convert)

import random

SIZE = 192
LIGHT = (-0.62, -0.78)                      # la luz viene de arriba a la izquierda


def render(inner, name, defs=''):
    svg = ('<svg xmlns="http://www.w3.org/2000/svg" width="%d" height="%d" viewBox="0 0 256 256"><defs>%s</defs>%s</svg>'
           % (SIZE, SIZE, SHADOW + defs, inner))
    p = os.path.join(OUT, name)
    subprocess.run(['rsvg-convert', '-w', str(SIZE), '-h', str(SIZE), '-o', p], input=svg.encode(), check=True)
    print(name, os.path.getsize(p) // 1024, 'KB')


SHADOW = ('<filter id="sh" x="-25%" y="-25%" width="150%" height="150%">'
          '<feGaussianBlur in="SourceAlpha" stdDeviation="3.2" result="bl"/>'
          '<feOffset in="bl" dx="3.5" dy="4.5" result="of"/>'
          '<feComponentTransfer in="of" result="dk"><feFuncA type="linear" slope="0.55"/></feComponentTransfer>'
          '<feMerge><feMergeNode in="dk"/><feMergeNode in="SourceGraphic"/></feMerge></filter>')


def rg(i, light, mid, dark, cx=0.34, cy=0.30, r=0.85):
    return ('<radialGradient id="%s" cx="%.2f" cy="%.2f" r="%.2f" fx="%.2f" fy="%.2f">'
            '<stop offset="0" stop-color="%s"/><stop offset="0.5" stop-color="%s"/><stop offset="1" stop-color="%s"/></radialGradient>'
            % (i, cx, cy, r, cx, cy, light, mid, dark))


def mixc(a, b, t):
    pa = [int(a[i:i + 2], 16) for i in (1, 3, 5)]
    pb = [int(b[i:i + 2], 16) for i in (1, 3, 5)]
    return '#%02x%02x%02x' % tuple(int(round(pa[k] * (1 - t) + pb[k] * t)) for k in range(3))


def pts(p):
    return ' '.join('%.1f,%.1f' % q for q in p)


def star(cx, cy, R, ratio, n, rot, rng, jit=0.06):
    out = []
    for i in range(2 * n):
        a = rot + i * math.pi / n
        rad = R if i % 2 == 0 else R * ratio
        rad *= 1 + rng.uniform(-jit, jit)
        out.append((cx + rad * math.cos(a), cy + rad * math.sin(a)))
    return out


def frond_layer(rng, uid, N, Ln, wmax, bend, ser, rot, dark, light, snow, M=16):
    """Una corona de ramas (hojas largas y estrechas) vista desde arriba; devuelve (cuerpo, defs)."""
    fr = []
    for i in range(N):
        a = rot + 2 * math.pi * i / N + rng.uniform(-0.07, 0.07)
        fr.append((a, Ln * rng.uniform(0.94, 1.05), rng.uniform(-bend, bend)))
    fr.sort(key=lambda f: math.cos(f[0]) * LIGHT[0] + math.sin(f[0]) * LIGHT[1])
    body, defs = '', ''
    for k, (a, L_, bd) in enumerate(fr):
        dx, dy = math.cos(a), math.sin(a)
        c0 = (128.0, 128.0)
        cc = (128 + dx * L_ * 0.55 - dy * bd * L_, 128 + dy * L_ * 0.55 + dx * bd * L_)
        tp = (128 + dx * L_, 128 + dy * L_)

        def pos(t):
            return ((1 - t) ** 2 * c0[0] + 2 * (1 - t) * t * cc[0] + t * t * tp[0], (1 - t) ** 2 * c0[1] + 2 * (1 - t) * t * cc[1] + t * t * tp[1])
        left, right, mid = [], [], []
        for j in range(M + 1):
            t = j / M
            p, p2, p1 = pos(t), pos(min(1, t + 0.03)), pos(max(0, t - 0.03))
            tl = math.hypot(p2[0] - p1[0], p2[1] - p1[1]) or 1
            nx_, ny_ = -(p2[1] - p1[1]) / tl, (p2[0] - p1[0]) / tl
            w = wmax * (math.sin(math.pi * min(1, t ** 0.7))) ** 0.85 + 0.8
            sr = 1.0 + (ser if j % 2 == 0 else -ser * 0.3) * (1 if 0.12 < t < 0.96 else 0)
            left.append((p[0] + nx_ * w * sr, p[1] + ny_ * w * sr))
            right.append((p[0] - nx_ * w * sr, p[1] - ny_ * w * sr))
            mid.append(p)
        lit = 0.5 + 0.5 * (math.cos(a) * LIGHT[0] + math.sin(a) * LIGHT[1])
        defs += ('<linearGradient id="%s%d" gradientUnits="userSpaceOnUse" x1="128" y1="128" x2="%.1f" y2="%.1f">'
                 '<stop offset="0" stop-color="%s"/><stop offset="1" stop-color="%s"/></linearGradient>'
                 % (uid, k, tp[0], tp[1], mixc(dark, mixc(dark, light, 0.5), lit), mixc(mixc(dark, light, 0.35), light, 0.35 + 0.65 * lit)))
        body += '<polygon points="%s" fill="url(#%s%d)" stroke="#0c3a1b" stroke-opacity="0.5" stroke-width="1" stroke-linejoin="round" filter="url(#sh)"/>' % (pts(left + right[::-1]), uid, k)
        body += '<polyline points="%s" fill="none" stroke="#000" stroke-opacity="0.22" stroke-width="1.6" stroke-linecap="round"/>' % pts(mid)
        if snow:
            half = [((l[0] + m[0]) / 2 - 0.0, (l[1] + m[1]) / 2) for l, m in zip(left, mid)]
            sp = half + [((r[0] + m[0]) / 2, (r[1] + m[1]) / 2) for r, m in zip(right[::-1], mid[::-1])]
            sp = [(x - 1.5 * 0.62 * 2, y - 1.5 * 0.78 * 2) for x, y in sp]
            body += '<polygon points="%s" fill="#f6fbff" opacity="%.2f"/>' % (pts(sp), 0.42 + 0.55 * lit)
    return body, defs


def pine(seed, snow=False):
    rng = random.Random(seed)
    body, defs = '<circle cx="130" cy="131" r="30" fill="#000" opacity="0.3"/>', ''
    layers = [(14, 102, 15, 0.10, 0.20), (12, 80, 14, 0.10, 0.20), (10, 58, 12, 0.08, 0.15), (8, 36, 10, 0.06, 0.1)]
    cols = [('#12452a', '#2f8f4a'), ('#165a30', '#3da055'), ('#1d6e38', '#52b665'), ('#2a8442', '#7acf78')]
    for li, (N, Ln, w, bend, ser) in enumerate(layers):
        b, d = frond_layer(rng, 'pf%d_' % li, N, Ln, w, bend, ser, rng.uniform(0, 6.28), cols[li][0], cols[li][1], snow)
        body += b
        defs += d
    body += '<circle cx="126" cy="125" r="9" fill="%s" opacity="0.8"/><circle cx="124" cy="123" r="4" fill="#fff" opacity="0.6"/>' % ('#ffffff' if snow else '#c8f0b4')
    return body, defs


def lumps(seed, n, dmin, dmax, rmin, rmax, cr):
    rng = random.Random(seed)
    L = []
    for i in range(n):
        a = 2 * math.pi * i / n + rng.uniform(-0.3, 0.3)
        d = rng.uniform(dmin, dmax)
        L.append((128 + d * math.cos(a), 128 + d * math.sin(a), rng.uniform(rmin, rmax)))
    L.append((128 + rng.uniform(-8, 8), 128 + rng.uniform(-8, 8), cr))
    L.sort(key=lambda l: -(l[0] + l[1]))
    return L, rng


def leafy(seed, n, dmin, dmax, rmin, rmax, cr, cols, flowers=0, dots=16, spec=None):
    L, rng = lumps(seed, n, dmin, dmax, rmin, rmax, cr)
    defs, body = '', ''
    for i, (x, y, r) in enumerate(L):
        defs += rg('lg%d' % i, *cols, cx=0.32, cy=0.28)
        body += '<circle cx="%.1f" cy="%.1f" r="%.1f" fill="url(#lg%d)" filter="url(#sh)"/>' % (x, y, r, i)
        for _ in range(dots):
            a, d = rng.uniform(0, 6.283), rng.uniform(0, r * 0.82)
            px, py = x + d * math.cos(a), y + d * math.sin(a)
            lit = 0.5 + 0.5 * (math.cos(a) * LIGHT[0] + math.sin(a) * LIGHT[1])
            if lit > 0.5:
                body += '<circle cx="%.1f" cy="%.1f" r="%.1f" fill="%s" opacity="0.50"/>' % (px, py, rng.uniform(2.5, 5.5), mixc(cols[0], '#ffffff', 0.4))
            else:
                body += '<circle cx="%.1f" cy="%.1f" r="%.1f" fill="%s" opacity="0.38"/>' % (px, py, rng.uniform(2.5, 5.5), cols[2])
    for _ in range(flowers):
        x, y, r = L[rng.randrange(len(L))]
        a, d = rng.uniform(0, 6.283), rng.uniform(0, r * 0.75)
        px, py = x + d * math.cos(a), y + d * math.sin(a)
        c = rng.choice(['#fff7ee', '#ffd94a', '#ff8fb8', '#ffb060'])
        body += '<circle cx="%.1f" cy="%.1f" r="5.2" fill="#000" opacity="0.25"/><circle cx="%.1f" cy="%.1f" r="4.6" fill="%s"/><circle cx="%.1f" cy="%.1f" r="1.8" fill="#f2b21c"/>' % (
            px + 1, py + 1.4, px, py, c, px, py)
    return body, defs


def palm(seed):
    rng = random.Random(seed)
    N = 11
    fr = []
    for i in range(N):
        a = 2 * math.pi * i / N + rng.uniform(-0.18, 0.18)
        fr.append((a, rng.uniform(94, 106), rng.uniform(-0.22, 0.22)))
    fr.sort(key=lambda f: -(math.cos(f[0]) * 0.62 + math.sin(f[0]) * 0.78))      # primero las del lado oscuro
    body, defs = '<circle cx="132" cy="134" r="20" fill="#000" opacity="0.28"/>', ''
    for k, (a, Ln, bend) in enumerate(fr):
        dx, dy = math.cos(a), math.sin(a)
        px_, py_ = -dy, dx
        c0 = (128, 128)
        cc = (128 + dx * Ln * 0.55 + px_ * bend * Ln, 128 + dy * Ln * 0.55 + py_ * bend * Ln)
        tp = (128 + dx * Ln, 128 + dy * Ln)

        def pos(t):
            return ((1 - t) ** 2 * c0[0] + 2 * (1 - t) * t * cc[0] + t * t * tp[0], (1 - t) ** 2 * c0[1] + 2 * (1 - t) * t * cc[1] + t * t * tp[1])
        left, right, mid = [], [], []
        M = 22
        for j in range(M + 1):
            t = j / M
            p = pos(t)
            p2 = pos(min(1, t + 0.02))
            p1 = pos(max(0, t - 0.02))
            tx_, ty_ = p2[0] - p1[0], p2[1] - p1[1]
            tl = math.hypot(tx_, ty_) or 1
            nx_, ny_ = -ty_ / tl, tx_ / tl
            w = 17 * (math.sin(math.pi * min(1, t ** 0.75))) ** 0.8 + 1.0
            ser = 1.0 + (0.38 if j % 2 == 0 else -0.10) * (1 if 0.15 < t < 0.95 else 0)
            left.append((p[0] + nx_ * w * ser, p[1] + ny_ * w * ser))
            right.append((p[0] - nx_ * w * ser, p[1] - ny_ * w * ser))
            mid.append(p)
        lit = 0.5 + 0.5 * (math.cos(a) * LIGHT[0] + math.sin(a) * LIGHT[1])
        defs += ('<linearGradient id="fg%d" gradientUnits="userSpaceOnUse" x1="128" y1="128" x2="%.1f" y2="%.1f">'
                 '<stop offset="0" stop-color="#1c5a2c"/><stop offset="0.55" stop-color="%s"/><stop offset="1" stop-color="%s"/></linearGradient>'
                 % (k, tp[0], tp[1], mixc('#2f8a3c', '#74c455', lit), mixc('#4aa944', '#a8e070', lit)))
        poly = left + right[::-1]
        body += '<polygon points="%s" fill="url(#fg%d)" stroke="#12441f" stroke-opacity="0.55" stroke-width="1.1" stroke-linejoin="round" filter="url(#sh)"/>' % (pts(poly), k)
        body += '<polyline points="%s" fill="none" stroke="#0f3a1b" stroke-opacity="0.6" stroke-width="2.2" stroke-linecap="round"/>' % pts(mid)
        body += '<polyline points="%s" fill="none" stroke="#fff" stroke-opacity="%.2f" stroke-width="1.2" stroke-linecap="round"/>' % (
            pts([(m[0] - 1, m[1] - 1) for m in mid]), 0.28 * lit)
    for dx_, dy_, r in ((-6, -4, 12), (7, -2, 11), (1, 8, 11)):
        body += '<circle cx="%d" cy="%d" r="%d" fill="#7a5530"/><circle cx="%d" cy="%d" r="%d" fill="#a67c4a" opacity="0.8"/>' % (
            128 + dx_, 128 + dy_, r, 128 + dx_ - 3, 128 + dy_ - 3, r * 0.45)
    return body, defs


def cactus(seed):
    rng = random.Random(seed)
    N = 14
    R = 92
    p = []
    for k in range(240):
        a = 2 * math.pi * k / 240
        p.append((128 + R * (0.90 + 0.10 * math.cos(N * a)) * math.cos(a), 128 + R * (0.90 + 0.10 * math.cos(N * a)) * math.sin(a)))
    defs = rg('cg', '#b4e69a', '#58a352', '#256a38')
    body = '<polygon points="%s" fill="url(#cg)" stroke="#1d5a30" stroke-width="1.6" filter="url(#sh)"/>' % pts(p)
    for i in range(N):
        a = 2 * math.pi * i / N
        lit = 0.5 + 0.5 * (math.cos(a) * LIGHT[0] + math.sin(a) * LIGHT[1])
        body += '<line x1="%.1f" y1="%.1f" x2="%.1f" y2="%.1f" stroke="#12401f" stroke-opacity="%.2f" stroke-width="2.4" stroke-linecap="round"/>' % (
            128 + 26 * math.cos(a), 128 + 26 * math.sin(a), 128 + R * 0.93 * math.cos(a), 128 + R * 0.93 * math.sin(a), 0.55 - 0.3 * lit)
        for d in (0.45, 0.62, 0.78, 0.9):
            x, y = 128 + R * d * math.cos(a), 128 + R * d * math.sin(a)
            for s in (-0.28, 0.0, 0.28):
                body += '<line x1="%.1f" y1="%.1f" x2="%.1f" y2="%.1f" stroke="#fff4c8" stroke-width="1.3" stroke-linecap="round" opacity="0.9"/>' % (
                    x, y, x + 5 * math.cos(a + s), y + 5 * math.sin(a + s))
    body += '<circle cx="128" cy="128" r="26" fill="#f5c0d2"/>'
    for i in range(9):
        a = 2 * math.pi * i / 9
        body += '<ellipse cx="%.1f" cy="%.1f" rx="12" ry="6" fill="%s" transform="rotate(%.1f %.1f %.1f)"/>' % (
            128 + 14 * math.cos(a), 128 + 14 * math.sin(a), '#ef5f93' if i % 2 else '#f8789f', math.degrees(a), 128 + 14 * math.cos(a), 128 + 14 * math.sin(a))
    body += '<circle cx="128" cy="128" r="8" fill="#f9d548"/><circle cx="125" cy="125" r="3" fill="#fff6c0"/>'
    return body, defs


def rock(seed, light, dark, snow=False, stretch=1.0):
    rng = random.Random(seed)
    n = 11
    v = []
    for i in range(n):
        a = 2 * math.pi * i / n + rng.uniform(-0.18, 0.18)
        r = 98 * rng.uniform(0.80, 1.0)
        v.append((128 + r * math.cos(a) * stretch, 128 + r * math.sin(a) * (0.9 if stretch > 1 else 1.0)))
    c0 = (118, 112)
    body = '<g filter="url(#sh)">'
    body += '<polygon points="%s" fill="%s"/>' % (pts(v), dark)
    for i in range(n):
        a, b = v[i], v[(i + 1) % n]
        mx, my = (a[0] + b[0]) / 2 - c0[0], (a[1] + b[1]) / 2 - c0[1]
        th = math.atan2(my, mx)
        lit = 0.5 + 0.5 * (math.cos(th) * LIGHT[0] + math.sin(th) * LIGHT[1])
        lit = min(1, max(0, lit * rng.uniform(0.9, 1.1)))
        col = mixc(dark, light, lit ** 1.1)
        if snow and lit > 0.52:
            col = mixc(col, '#ffffff', 0.78)
        body += '<polygon points="%s" fill="%s" stroke="%s" stroke-width="0.8" stroke-opacity="0.5"/>' % (pts([c0, a, b]), col, dark)
    for _ in range(3):                                                       # grietas
        a = rng.uniform(0, 6.28)
        x0, y0 = c0[0] + 20 * math.cos(a), c0[1] + 20 * math.sin(a)
        body += '<polyline points="%s" fill="none" stroke="#000" stroke-opacity="0.35" stroke-width="1.6" stroke-linecap="round"/>' % pts(
            [(x0, y0), (x0 + 18 * math.cos(a + 0.4), y0 + 18 * math.sin(a + 0.4)), (x0 + 30 * math.cos(a - 0.1), y0 + 30 * math.sin(a - 0.1))])
    body += '<polygon points="%s" fill="none" stroke="#000" stroke-opacity="0.45" stroke-width="2" stroke-linejoin="round"/>' % pts(v)
    body += '</g>'
    body += '<ellipse cx="102" cy="96" rx="22" ry="11" fill="#fff" opacity="0.22" transform="rotate(-30 102 96)"/>'
    return body, ''


def make_sprites():
    def out(name, bd):
        render(bd[0], name, bd[1])
    out('pine0.png', pine(1))
    out('pine1.png', pine(2))
    out('pinesnow0.png', pine(3, True))
    out('pinesnow1.png', pine(4, True))
    out('oak0.png', leafy(5, 9, 46, 58, 34, 46, 50, ('#b9ea72', '#60b345', '#2b7733'), dots=18))
    out('oak1.png', leafy(6, 8, 48, 60, 36, 48, 52, ('#c4ee80', '#74bc3e', '#2f7a2c'), dots=18))
    out('bush0.png', leafy(7, 5, 34, 48, 36, 46, 50, ('#a8e07a', '#4fa845', '#276c33'), flowers=7, dots=10))
    out('bush1.png', leafy(8, 5, 34, 48, 34, 44, 50, ('#c6e87a', '#7ab43c', '#3f7a2a'), flowers=5, dots=10))
    out('scrub0.png', leafy(9, 5, 34, 48, 34, 44, 48, ('#e2dc8c', '#a6a852', '#656f34'), flowers=6, dots=10))
    out('mound0.png', leafy(10, 5, 34, 46, 38, 48, 52, ('#ffffff', '#e6f0f8', '#aec6da'), dots=6))
    out('palm0.png', palm(11))
    out('palm1.png', palm(12))
    out('cactus0.png', cactus(13))
    out('rock0a.png', rock(21, '#d4d8dc', '#6a7076'))
    out('rock0b.png', rock(22, '#cfd3d6', '#62686e', stretch=1.12))
    out('rock1a.png', rock(23, '#e6c294', '#8a6040'))
    out('rock1b.png', rock(24, '#e0ba8a', '#84593a', stretch=1.12))
    out('rock2a.png', rock(25, '#c7ced6', '#5e6874', snow=True))
    out('rock2b.png', rock(26, '#c0c8d0', '#566170', snow=True, stretch=1.12))

if __name__ == '__main__':
    what = sys.argv[1] if len(sys.argv) > 1 else 'all'
    if what in ('tex', 'all'):
        make_textures()
    if what in ('spr', 'all'):
        make_sprites()

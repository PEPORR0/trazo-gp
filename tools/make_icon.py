#!/usr/bin/env python3
"""Genera el icono de Trazo GP: casco de carreras 3D brillante (diseno original) sobre fibra de carbono con marco dorado."""
import math, os, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageChops

W = 1024
SS = 2
K = W * SS / 1000.0


def catmull(points, samples=20):
    pts = np.array(points, float)
    n = len(pts)
    out = []
    for i in range(n):
        p0, p1, p2, p3 = pts[(i - 1) % n], pts[i], pts[(i + 1) % n], pts[(i + 2) % n]
        for t in np.linspace(0, 1, samples, endpoint=False):
            t2, t3 = t * t, t * t * t
            out.append(0.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3))
    return np.array(out)


def smooth_open(points, samples=20):
    pts = np.array(points, float)
    pts = np.vstack([pts[0] * 2 - pts[1], pts, pts[-1] * 2 - pts[-2]])
    out = []
    for i in range(1, len(pts) - 2):
        p0, p1, p2, p3 = pts[i - 1], pts[i], pts[i + 1], pts[i + 2]
        for t in np.linspace(0, 1, samples, endpoint=False):
            t2, t3 = t * t, t * t * t
            out.append(0.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3))
    out.append(pts[-2])
    return np.array(out)


def mask_poly(pts):
    img = Image.new('L', (W * SS, W * SS), 0)
    ImageDraw.Draw(img).polygon([(float(x) * K, float(y) * K) for x, y in pts], fill=255)
    return np.asarray(img.resize((W, W), Image.LANCZOS), np.float32) / 255.0


def mask_line(pts, width):
    img = Image.new('L', (W * SS, W * SS), 0)
    d = ImageDraw.Draw(img)
    p = [(float(x) * K, float(y) * K) for x, y in pts]
    d.line(p, fill=255, width=int(width * K), joint='curve')
    r = width * K / 2
    for q in (p[0], p[-1]):
        d.ellipse([q[0] - r, q[1] - r, q[0] + r, q[1] + r], fill=255)
    return np.asarray(img.resize((W, W), Image.LANCZOS), np.float32) / 255.0


def blur(a, sigma):
    fx = np.fft.fftfreq(a.shape[1])[None, :]
    fy = np.fft.fftfreq(a.shape[0])[:, None]
    g = np.exp(-2 * (math.pi ** 2) * sigma * sigma * (fx * fx + fy * fy))
    return np.real(np.fft.ifft2(np.fft.fft2(a) * g)).astype(np.float32)


def shift(a, dx, dy):
    out = np.zeros_like(a)
    h, w = a.shape[:2]
    xs, xd = (slice(0, w - dx), slice(dx, w)) if dx >= 0 else (slice(-dx, w), slice(0, w + dx))
    ys, yd = (slice(0, h - dy), slice(dy, h)) if dy >= 0 else (slice(-dy, h), slice(0, h + dy))
    out[yd, xd] = a[ys, xs]
    return out


def col(hexv):
    return np.array([(hexv >> 16) & 255, (hexv >> 8) & 255, hexv & 255], np.float32) / 255.0


def mix(a, b, t):
    return a * (1 - t) + b * t


def helmet():
    yy, xx = np.mgrid[0:W, 0:W].astype(np.float32)
    shell = catmull([(120, 600), (105, 480), (140, 360), (220, 245), (340, 160), (480, 122), (620, 130), (740, 185), (835, 275),
                     (890, 380), (905, 480), (895, 575), (880, 650), (850, 715), (790, 760), (690, 775), (560, 770), (430, 752),
                     (300, 725), (200, 680)])
    M = mask_poly(shell)
    visor = catmull([(548, 345), (640, 305), (760, 300), (850, 332), (897, 398), (907, 455), (884, 500), (800, 516), (700, 522),
                     (612, 516), (556, 474), (534, 410)])
    V = mask_poly(visor)
    Vseal = np.clip(blur(V, 7) * 3.0, 0, 1)                         # junta de goma alrededor de la visera
    Vseal = np.maximum(Vseal, V)

    # ---------------- librea: blanco perla, casquete azul, franja naranja
    swoosh = smooth_open([(110, 640), (200, 520), (310, 390), (450, 285), (590, 232), (730, 212), (870, 238), (930, 275)], 16)
    above = np.vstack([swoosh, [(930, 60), (60, 60), (60, 640)]])
    blue = mask_poly(above) * M
    orange = mask_line(swoosh + np.array([14, 22]), 30) * M
    thin = mask_line(swoosh + np.array([30, 50]), 10) * M
    white_gap = mask_line(swoosh + np.array([14, 22]), 52) * M
    base = np.zeros((W, W, 3), np.float32)
    base[:] = col(0xF1F4F9)
    base = mix(base, col(0x143FC8), blue[..., None])
    base = mix(base, col(0xFFFFFF), (white_gap * (1 - blue))[..., None])
    base = mix(base, col(0xFF6A0D), orange[..., None])
    base = mix(base, col(0x143FC8), thin[..., None])
    # franja negra inferior (cubrenucas)
    trim = np.clip(M - shift(M, 0, -30), 0, 1)
    base = mix(base, col(0x101216), np.clip(trim * 1.2, 0, 1)[..., None])
    # rayo naranja con borde oscuro sobre la zona blanca
    bolt = [(300, 470), (385, 470), (345, 560), (420, 560), (265, 720), (300, 600), (235, 600)]
    bolt = [(x * 0.82 + 85, y * 0.82 + 95) for x, y in bolt]
    Bm = mask_poly(bolt) * M
    Bo = np.clip(blur(Bm, 5) * 2.4, 0, 1) * M
    base = mix(base, col(0x14161C), Bo[..., None])
    base = mix(base, col(0xFFB020), Bm[..., None])

    # ---------------- relieve: altura por desenfoques de la silueta
    h = 0.50 * blur(M, 26) + 0.30 * blur(M, 70) + 0.20 * blur(M, 150)
    h = h / h.max()
    gy, gx = np.gradient(h * 330.0)
    n = np.stack([-gx, -gy, np.ones_like(gx)], -1)
    n /= np.linalg.norm(n, axis=-1, keepdims=True)
    L = np.array([-0.52, -0.62, 0.58], np.float32); L /= np.linalg.norm(L)
    Hv = L + np.array([0, 0, 1], np.float32); Hv /= np.linalg.norm(Hv)
    ndl = np.clip((n * L).sum(-1), 0, 1)
    ndh = np.clip((n * Hv).sum(-1), 0, 1)
    spec = (ndh ** 70) * 0.95 + (ndh ** 14) * 0.22
    fres = (1 - n[..., 2]) ** 2.2
    env = np.clip((yy / W - 0.15) / 0.7, 0, 1)[..., None]
    envc = mix(np.array([0.45, 0.70, 1.0], np.float32), np.array([1.0, 0.55, 0.20], np.float32), env)
    ao = 0.58 + 0.42 * np.clip(h / 0.30, 0, 1) ** 0.8
    shaded = base * (0.28 + 0.86 * ndl[..., None]) * ao[..., None]
    shaded += spec[..., None] * np.array([1, 1, 1], np.float32) * (0.55 + 0.45 * (1 - blue[..., None] * 0.5))
    shaded += (fres[..., None] * 0.55) * envc * 0.55
    # reflejo suave en la parte superior (luz de estudio)
    glint = np.clip(blur(mask_line([(300, 230), (430, 175), (560, 155)], 34), 10) * 1.0, 0, 1) * M
    shaded += glint[..., None] * 0.35

    # ---------------- ventilaciones superiores
    for i in range(3):
        vx = 470 + i * 52
        vm = mask_poly([(vx, 168 + i * -4), (vx + 30, 160 + i * -4), (vx + 44, 214 - i * 4), (vx + 12, 222 - i * 4)]) * M
        shaded = mix(shaded, np.array([0.05, 0.06, 0.08], np.float32), (vm * 0.9)[..., None])
        hl = mask_line([(vx + 2, 170 + i * -4), (vx + 32, 162 + i * -4)], 3) * M
        shaded += hl[..., None] * 0.45
    # toma de aire en la barbilla
    cm = mask_poly([(765, 690), (835, 655), (850, 700), (790, 735)]) * M
    shaded = mix(shaded, np.array([0.04, 0.05, 0.07], np.float32), (cm * 0.9)[..., None])
    for k in range(3):
        sl = mask_line([(782 + k * 10, 700 + k * -12), (806 + k * 10, 724 + k * -14)], 3)
        shaded += sl[..., None] * cm[..., None] * 0.35

    # ---------------- visera ahumada
    seal = np.clip(Vseal - V, 0, 1)
    shaded = mix(shaded, np.array([0.03, 0.035, 0.045], np.float32) + 0.05 * ndl[..., None], np.clip(Vseal, 0, 1)[..., None] * 0.95)
    vh = blur(V, 18)
    vh = vh / max(vh.max(), 1e-3)
    vt = np.clip((yy - 300) / 230.0, 0, 1)[..., None]
    glass = mix(np.array([0.10, 0.17, 0.27], np.float32), np.array([0.015, 0.025, 0.04], np.float32), vt)
    # reflejo del cielo y del horizonte (franja diagonal)
    hz = np.clip(0.5 + ((yy - 300) * 0.9 - (xx - 560) * 0.30 - 95) / 55.0, 0, 1)[..., None]
    sky = np.array([0.30, 0.55, 0.95], np.float32)
    sun = np.array([1.0, 0.55, 0.15], np.float32)
    refl = mix(sky * 0.55, sun * 0.40, hz)
    refl = refl * (0.35 + 0.65 * (1 - vt))
    glass = glass + refl * 0.55
    glass = glass * (0.45 + 0.75 * np.clip(vh * 1.6, 0, 1)[..., None])
    shaded = mix(shaded, glass, (V * 0.98)[..., None])
    streak = blur(mask_poly([(585, 330), (700, 312), (655, 345), (575, 372)]), 3) * V
    streak2 = blur(mask_poly([(730, 318), (800, 318), (770, 336), (715, 338)]), 2.5) * V
    shaded += (streak[..., None] * 0.78 + streak2[..., None] * 0.45) * 1.0
    edge = np.clip(blur(V, 3) - blur(V, 11), 0, 1)
    shaded += edge[..., None] * 0.20 * np.array([0.8, 0.9, 1.0], np.float32)
    # aro cromado del borde inferior de la visera
    rim = mask_line(catmull(visor)[len(catmull(visor)) // 2:].tolist(), 5) * M
    shaded += rim[..., None] * 0.10

    rgb = np.clip(shaded, 0, 1)
    alpha = M
    out = np.dstack([rgb, alpha])
    return out, M


def save_rgba(a, path):
    Image.fromarray((np.clip(a, 0, 1) * 255 + 0.5).astype(np.uint8), 'RGBA').save(path)


def rrect_mask(inset, radius):
    img = Image.new('L', (W * SS, W * SS), 0)
    i = inset * SS
    ImageDraw.Draw(img).rounded_rectangle([i, i, W * SS - 1 - i, W * SS - 1 - i], radius=radius * SS, fill=255)
    return np.asarray(img.resize((W, W), Image.LANCZOS), np.float32) / 255.0


def disk_mask(r):
    img = Image.new('L', (W * SS, W * SS), 0)
    c = W * SS / 2
    ImageDraw.Draw(img).ellipse([c - r * SS, c - r * SS, c + r * SS, c + r * SS], fill=255)
    return np.asarray(img.resize((W, W), Image.LANCZOS), np.float32) / 255.0


def carbon():
    yy, xx = np.mgrid[0:W, 0:W].astype(np.float32)
    cell = ((xx // 12 + yy // 12) % 2)
    v = np.where(cell == 0, (xx % 12) / 12.0, (yy % 12) / 12.0)
    base = 0.050 + 0.080 * v + 0.016 * (0.5 + 0.5 * np.sin((xx + yy) / W * 7.0))
    img = np.dstack([base * 0.95, base * 1.0, base * 1.12]).astype(np.float32)
    d = np.sqrt((xx - W * 0.5) ** 2 + (yy - W * 0.52) ** 2) / (W * 0.5)
    glow = np.clip(1 - d / 0.95, 0, 1) ** 1.8
    img += glow[..., None] * np.array([0.95, 0.46, 0.10], np.float32) * 0.62
    img *= (1 - 0.35 * np.clip(d - 0.7, 0, 1))[..., None]
    return np.clip(img, 0, 1)


def gold(shape_mask, strong=1.0):
    yy, xx = np.mgrid[0:W, 0:W].astype(np.float32)
    t = (xx * 0.62 + yy * 0.78) / W
    v = 0.5 + 0.5 * np.cos(2 * math.pi * (t * 1.05 + 0.12))
    v = v ** 1.2
    c = mix(col(0x6E4308)[None, None, :], col(0xFFEAA8)[None, None, :], v[..., None])
    c = mix(c, col(0xD6A02C)[None, None, :], (0.35 * (1 - np.abs(v - 0.5) * 2))[..., None])
    return c


def place(helm, scale, cx, cy):
    img = Image.fromarray((np.clip(helm, 0, 1) * 255 + 0.5).astype(np.uint8), 'RGBA')
    w = int(round(W * scale))
    sm = img.resize((w, w), Image.LANCZOS)
    canvas = Image.new('RGBA', (W, W), (0, 0, 0, 0))
    canvas.paste(sm, (int(cx - w * 0.505), int(cy - w * 0.45)), sm)
    return np.asarray(canvas, np.float32) / 255.0


def over(dst_rgb, src_rgba):
    a = src_rgba[..., 3:4]
    return dst_rgb * (1 - a) + src_rgba[..., :3] * a


def with_shadow(rgb, placed, dy=34, dx=14, sigma=26, k=0.62):
    sh = blur(shift(placed[..., 3], dx, dy), sigma) * k
    return rgb * (1 - sh[..., None])


def square_icon(helm):
    bg = carbon()
    placed = place(helm, 0.86, W * 0.5, W * 0.53)
    rgb = with_shadow(bg, placed)
    rgb = over(rgb, placed)
    outer = rrect_mask(0, 215)
    ring = np.clip(outer - rrect_mask(46, 172), 0, 1)
    g = gold(ring)
    rgb = mix(rgb, g, ring[..., None])
    inner_dark = np.clip(rrect_mask(46, 172) - rrect_mask(60, 160), 0, 1)
    rgb = mix(rgb, col(0x1A1004)[None, None, :], (inner_dark * 0.85)[..., None])
    hl = np.clip(rrect_mask(60, 160) - rrect_mask(66, 154), 0, 1)
    rgb = rgb + hl[..., None] * np.array([1.0, 0.8, 0.35], np.float32) * 0.28
    # bisel exterior: luz arriba-izquierda, sombra abajo-derecha
    edge = np.clip(outer - rrect_mask(8, 207), 0, 1)
    yy, xx = np.mgrid[0:W, 0:W].astype(np.float32)
    lt = ((W - xx - yy) / W)[..., None] * 0.5
    rgb = rgb + edge[..., None] * lt * 0.6
    # brillo de cristal arriba
    gl = np.clip(1 - (yy / (W * 0.40)), 0, 1) * rrect_mask(66, 154)
    rgb = rgb + (gl ** 2)[..., None] * 0.07
    return np.dstack([np.clip(rgb, 0, 1), outer])


def adaptive(helm):
    bg = carbon()
    placed = place(helm, 0.60, W * 0.5, W * 0.525)
    fg_rgb = np.zeros((W, W, 3), np.float32)
    ro = 318
    ring = np.clip(disk_mask(ro) - disk_mask(ro - 36), 0, 1)
    g = gold(ring)
    inner = disk_mask(ro - 36)
    dark_in = np.clip(inner - disk_mask(ro - 48), 0, 1)
    hl = np.clip(disk_mask(ro - 48) - disk_mask(ro - 54), 0, 1)
    glow_disk = inner * 0.0
    fg = np.zeros((W, W, 4), np.float32)
    # sombra del casco
    sh = blur(shift(placed[..., 3], 12, 30), 22) * 0.6
    fg[..., :3] = 0
    fg[..., 3] = sh * inner
    # casco
    a = placed[..., 3:4]
    fg_rgb = fg[..., :3] * (1 - a) + placed[..., :3] * a
    fg_a = np.clip(fg[..., 3] * (1 - placed[..., 3]) + placed[..., 3], 0, 1)
    # aro dorado y bordes
    fg_rgb = mix(fg_rgb, g, ring[..., None])
    fg_a = np.maximum(fg_a, ring)
    fg_rgb = mix(fg_rgb, col(0x1A1004)[None, None, :], (dark_in * 0.9)[..., None])
    fg_a = np.maximum(fg_a, dark_in * 0.9)
    fg_rgb = fg_rgb + hl[..., None] * np.array([1.0, 0.8, 0.35], np.float32) * 0.3
    fg_a = np.maximum(fg_a, hl)
    return bg, np.dstack([np.clip(fg_rgb, 0, 1), fg_a])


def to_img(a, mode):
    return Image.fromarray((np.clip(a, 0, 1) * 255 + 0.5).astype(np.uint8), mode)


if __name__ == '__main__':
    outdir = sys.argv[1] if len(sys.argv) > 1 else '.'
    os.makedirs(outdir, exist_ok=True)
    helm, M = helmet()
    save_rgba(helm, os.path.join(outdir, 'helmet.png'))
    sq = square_icon(helm)
    bg, fg = adaptive(helm)
    to_img(sq, 'RGBA').save(os.path.join(outdir, 'square_1024.png'))
    to_img(bg, 'RGB').save(os.path.join(outdir, 'adaptive_bg_1024.png'))
    to_img(fg, 'RGBA').save(os.path.join(outdir, 'adaptive_fg_1024.png'))
    print('ok')

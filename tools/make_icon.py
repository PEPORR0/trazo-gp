#!/usr/bin/env python3
"""Genera el icono de Trazo GP (v1.4): coche de carreras con ojos saliendo de un fondo de rayos.
Diseno ORIGINAL (no copia ningun personaje ni icono existente). Dibujo vectorial (SVG) -> PNG con rsvg-convert.

Uso: python3 tools/make_icon.py [carpeta_app_src_main]   (por defecto app/src/main junto a este script)
Escribe: res/drawable-nodpi/ic_launcher_{bg,fg}.png, res/mipmap-*/ic_launcher.png, assets/art/logo_car.png
"""
import math, os, subprocess, sys, tempfile
from PIL import Image, ImageDraw

NAVY = '#0B1F4D'

# ----------------------------------------------------------------------------------------------- fondo de rayos

def burst_svg(cx=512, cy=500, rays=22, c0='#1760DC', c1='#3E9FFF', glow=('#FFFFFF', '#E4F6FF', '#9ED8FF'), vig='#04134A'):
    out = []
    step = 360.0 / rays
    R = 1800
    for i in range(rays):
        a0 = math.radians(i * step - 90)
        a1 = math.radians(i * step - 90 + step * 0.5)
        pts = [(cx, cy), (cx + R * math.cos(a0), cy + R * math.sin(a0)), (cx + R * math.cos(a1), cy + R * math.sin(a1))]
        out.append('<polygon points="%s" fill="%s"/>' % (' '.join('%.1f,%.1f' % p for p in pts), c1))
    return (
        '<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 1024 1024">'
        '<defs>'
        '<radialGradient id="glow" cx="%d" cy="%d" r="620" gradientUnits="userSpaceOnUse">'
        '<stop offset="0" stop-color="%s" stop-opacity="1"/>'
        '<stop offset="0.2" stop-color="%s" stop-opacity="0.92"/>'
        '<stop offset="0.5" stop-color="%s" stop-opacity="0.38"/>'
        '<stop offset="1" stop-color="%s" stop-opacity="0"/></radialGradient>'
        '<radialGradient id="vig" cx="512" cy="512" r="780" gradientUnits="userSpaceOnUse">'
        '<stop offset="0.5" stop-color="%s" stop-opacity="0"/>'
        '<stop offset="1" stop-color="%s" stop-opacity="0.70"/></radialGradient>'
        '</defs>'
        '<rect width="1024" height="1024" fill="%s"/>%s'
        '<rect width="1024" height="1024" fill="url(#vig)"/>'
        '<rect width="1024" height="1024" fill="url(#glow)"/>'
        '</svg>' % (cx, cy, glow[0], glow[1], glow[2], glow[2], vig, vig, c0, ''.join(out)))

# ----------------------------------------------------------------------------------------------- el coche (vista frontal)

def sparkle(x, y, r, fill='#FFFFFF'):
    k = r * 0.22
    d = 'M%.1f %.1f Q%.1f %.1f %.1f %.1f Q%.1f %.1f %.1f %.1f Q%.1f %.1f %.1f %.1f Q%.1f %.1f %.1f %.1fZ' % (
        x, y - r, x + k, y - k, x + r, y, x + k, y + k, x, y + r, x - k, y + k, x - r, y, x - k, y - k, x, y - r)
    return '<path d="%s" fill="%s"/>' % (d, fill)


def car_defs():
    return (
        '<linearGradient id="body" x1="0" y1="340" x2="0" y2="800" gradientUnits="userSpaceOnUse">'
        '<stop offset="0" stop-color="#FF7A5C"/><stop offset="0.35" stop-color="#F63A32"/>'
        '<stop offset="1" stop-color="#B3162B"/></linearGradient>'
        '<linearGradient id="wing" x1="0" y1="0" x2="0" y2="1">'
        '<stop offset="0" stop-color="#FFE678"/><stop offset="1" stop-color="#FFB000"/></linearGradient>'
        '<linearGradient id="tire" x1="0" y1="0" x2="1" y2="0">'
        '<stop offset="0" stop-color="#3A4678"/><stop offset="0.35" stop-color="#1B2142"/>'
        '<stop offset="1" stop-color="#0D1230"/></linearGradient>'
        '<radialGradient id="lamp" cx="0.38" cy="0.35" r="0.75">'
        '<stop offset="0" stop-color="#FFFFFF"/><stop offset="0.35" stop-color="#FFF08A"/>'
        '<stop offset="1" stop-color="#FFB300"/></radialGradient>'
        '<radialGradient id="eye" cx="0.4" cy="0.34" r="0.8">'
        '<stop offset="0" stop-color="#FFFFFF"/><stop offset="0.7" stop-color="#F4F7FF"/>'
        '<stop offset="1" stop-color="#C9D6F2"/></radialGradient>'
        '<linearGradient id="gloss" x1="0" y1="0" x2="0" y2="1">'
        '<stop offset="0" stop-color="#FFFFFF" stop-opacity="0.75"/><stop offset="1" stop-color="#FFFFFF" stop-opacity="0"/></linearGradient>'
        '<filter id="blur" x="-20%" y="-50%" width="140%" height="200%"><feGaussianBlur stdDeviation="16"/></filter>'
        '<path id="bodyp" d="M 340 410 C 340 372 372 352 420 352 L 604 352 C 652 352 684 372 684 410 '
        'C 690 490 742 566 772 640 C 786 678 782 730 752 762 C 732 782 702 792 662 792 '
        'L 362 792 C 322 792 292 782 272 762 C 242 730 238 678 252 640 C 282 566 334 490 340 410 Z"/>'
        '<path id="mouthp" d="M 350 590 Q 512 650 674 590 Q 650 770 512 772 Q 374 770 350 590 Z"/>'
        '<clipPath id="bodyclip"><use href="#bodyp"/></clipPath>'
        '<clipPath id="mouthclip"><use href="#mouthp"/></clipPath>'
        '<clipPath id="eyeL"><circle cx="412" cy="418" r="98"/></clipPath>'
        '<clipPath id="eyeR"><circle cx="612" cy="418" r="98"/></clipPath>')


def wheel(x, flip=False):
    # neumatico visto de frente: rectangulo alto con surcos
    y0, h, w = 528, 282, 132
    g = ['<rect x="%d" y="%d" width="%d" height="%d" rx="44" fill="url(#tire)" stroke="%s" stroke-width="20" stroke-linejoin="round"/>' % (x, y0, w, h, NAVY)]
    for k in range(1, 5):
        yy = y0 + h * k / 5.0
        g.append('<path d="M %d %.1f H %d" stroke="#4B5890" stroke-width="7" stroke-linecap="round" opacity="0.8"/>' % (x + 22, yy, x + w - 22))
    g.append('<path d="M %d %d Q %d %d %d %d" stroke="#FFFFFF" stroke-opacity="0.35" stroke-width="10" fill="none" stroke-linecap="round"/>' % (
        x + 26, y0 + 70, x + 26, y0 + 34, x + 52, y0 + 28))
    return ''.join(g)


def car_group():
    g = []
    # sombra en el suelo
    g.append('<ellipse cx="512" cy="846" rx="372" ry="34" fill="#031035" opacity="0.5" filter="url(#blur)"/>')
    # alerón trasero (detras de todo)
    g.append('<rect x="432" y="262" width="28" height="140" fill="#2A3F7A" stroke="%s" stroke-width="16"/>' % NAVY)
    g.append('<rect x="564" y="262" width="28" height="140" fill="#2A3F7A" stroke="%s" stroke-width="16"/>' % NAVY)
    g.append('<rect x="246" y="206" width="532" height="64" rx="30" fill="url(#wing)" stroke="%s" stroke-width="20" stroke-linejoin="round"/>' % NAVY)
    for x in (236, 766):
        g.append('<rect x="%d" y="176" width="34" height="132" rx="16" fill="#F63A32" stroke="%s" stroke-width="16"/>' % (x, NAVY))
    g.append('<path d="M 282 226 H 742" stroke="#FFFFFF" stroke-opacity="0.65" stroke-width="9" stroke-linecap="round"/>')
    # ruedas
    g.append(wheel(122))
    g.append(wheel(770))
    # carroceria
    g.append('<use href="#bodyp" fill="url(#body)" stroke="%s" stroke-width="24" stroke-linejoin="round"/>' % NAVY)
    # sombreado y brillos dentro de la carroceria
    g.append('<g clip-path="url(#bodyclip)">'
             '<ellipse cx="512" cy="860" rx="420" ry="120" fill="#6A0F2A" opacity="0.40"/>'
             '<path d="M 300 800 C 280 700 290 600 330 520" stroke="#FFFFFF" stroke-opacity="0.22" stroke-width="22" fill="none" stroke-linecap="round"/>'
             '<path d="M 724 800 C 744 700 734 600 694 520" stroke="#6A0F2A" stroke-opacity="0.35" stroke-width="26" fill="none" stroke-linecap="round"/>'
             '<rect x="480" y="500" width="64" height="100" fill="#FFFFFF" opacity="0.0"/>'
             '</g>')
    # franjas blancas de carrera en la frente (entre los ojos y el cap)
    g.append('<g clip-path="url(#bodyclip)">'
             '<path d="M 486 500 L 486 596" stroke="#FFFFFF" stroke-width="16" opacity="0.95"/>'
             '<path d="M 538 500 L 538 596" stroke="#FFFFFF" stroke-width="16" opacity="0.95"/>'
             '</g>')
    # faros
    for x in (290, 734):
        g.append('<circle cx="%d" cy="648" r="42" fill="#FFFFFF" opacity="0.25"/>' % x)
        g.append('<circle cx="%d" cy="648" r="34" fill="url(#lamp)" stroke="%s" stroke-width="14"/>' % (x, NAVY))
        g.append('<circle cx="%d" cy="640" r="9" fill="#FFFFFF" opacity="0.95"/>' % (x - 8))
    # boca: sonrisa enorme con dientes (parrilla cromada) y lengua
    g.append('<use href="#mouthp" fill="%s"/>' % NAVY)
    g.append('<g clip-path="url(#mouthclip)">'
             '<path d="M 330 560 Q 512 628 694 560 L 694 640 Q 512 700 330 640 Z" fill="#FFFFFF"/>'
             '<path d="M 330 640 Q 512 700 694 640 L 694 656 Q 512 716 330 656 Z" fill="#B7C6E6"/>'
             '<ellipse cx="512" cy="760" rx="92" ry="44" fill="#FF6F86"/>'
             '<ellipse cx="512" cy="748" rx="60" ry="14" fill="#FFFFFF" opacity="0.25"/>'
             '</g>')
    for k in range(-3, 4):
        x = 512 + k * 50
        ytop = 560 + 70 * (1 - ((x - 512) / 162.0) ** 2) * 0.0
        g.append('<path d="M %d 588 V 662" stroke="%s" stroke-width="9" clip-path="url(#mouthclip)"/>' % (x + 25, NAVY))
    g.append('<use href="#mouthp" fill="none" stroke="%s" stroke-width="20" stroke-linejoin="round"/>' % NAVY)
    # ojos
    for cx, clip in ((412, 'eyeL'), (612, 'eyeR')):
        g.append('<circle cx="%d" cy="418" r="98" fill="url(#eye)" stroke="%s" stroke-width="20"/>' % (cx, NAVY))
        px = cx + (22 if cx < 512 else -22)
        g.append('<g clip-path="url(#%s)">' % clip)
        g.append('<circle cx="%d" cy="444" r="50" fill="%s"/>' % (px, NAVY))
        g.append('<circle cx="%d" cy="444" r="34" fill="#16306E"/>' % px)
        g.append('<circle cx="%d" cy="424" r="17" fill="#FFFFFF"/>' % (px - 14))
        g.append('<circle cx="%d" cy="466" r="8" fill="#FFFFFF" opacity="0.9"/>' % (px + 16))
        # parpado decidido (color de carroceria) en diagonal hacia el centro
        if cx < 512:
            lid = 'M 300 300 L 540 300 L 540 376 L 300 346 Z'
            ln = 'M 312 346 L 524 376'
        else:
            lid = 'M 724 300 L 484 300 L 484 376 L 724 346 Z'
            ln = 'M 712 346 L 500 376'
        g.append('<path d="%s" fill="#F63A32"/>' % lid)
        g.append('<path d="%s" stroke="%s" stroke-width="20" stroke-linecap="round"/>' % (ln, NAVY))
        g.append('</g>')
        g.append('<circle cx="%d" cy="418" r="98" fill="none" stroke="%s" stroke-width="20"/>' % (cx, NAVY))
    # alerón delantero
    g.append('<rect x="206" y="776" width="612" height="58" rx="28" fill="url(#wing)" stroke="%s" stroke-width="20" stroke-linejoin="round"/>' % NAVY)
    for x in (190, 800):
        g.append('<rect x="%d" y="742" width="34" height="108" rx="16" fill="#F63A32" stroke="%s" stroke-width="16"/>' % (x, NAVY))
    g.append('<path d="M 246 796 H 770" stroke="#FFFFFF" stroke-opacity="0.7" stroke-width="9" stroke-linecap="round"/>')
    # brillo de la carroceria (arriba a la izquierda)
    g.append('<path d="M 362 372 C 388 358 430 356 466 358" stroke="#FFFFFF" stroke-opacity="0.0" stroke-width="12" fill="none"/>')
    # destellos
    g.append(sparkle(196, 360, 40))
    g.append(sparkle(840, 330, 30))
    g.append(sparkle(880, 600, 26))
    return ''.join(g)


def car_svg(scale=1.0, dx=0, dy=0, viewbox='0 0 1024 1024', size=1024):
    w = h = size
    vb = viewbox.split()
    if viewbox != '0 0 1024 1024':
        w = int(size)
        h = int(round(size * float(vb[3]) / float(vb[2])))
    tf = 'translate(%.2f %.2f) scale(%.4f) translate(-512 -520)' % (512 + dx, 512 + dy, scale)
    return ('<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="%d" height="%d" viewBox="%s">'
            '<defs>%s</defs><g transform="%s">%s</g></svg>' % (w, h, viewbox, car_defs(), tf, car_group()))


def car_only_svg(size=1024):
    """El coche sin transformar (para el logo del menu), con viewBox ajustado al dibujo."""
    return ('<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="%d" height="%d" viewBox="90 140 844 740">'
            '<defs>%s</defs>%s</svg>' % (size, int(size * 740 / 844), car_defs(), car_group()))


# ----------------------------------------------------------------------------------------------- utilidades

def render(svg, path, w=None, h=None):
    with tempfile.NamedTemporaryFile('w', suffix='.svg', delete=False) as f:
        f.write(svg)
        tmp = f.name
    cmd = ['rsvg-convert', tmp, '-o', path]
    if w:
        cmd += ['-w', str(w)]
    if h:
        cmd += ['-h', str(h)]
    subprocess.check_call(cmd)
    os.unlink(tmp)


def rounded_mask(size, radius_frac=0.225):
    m = Image.new('L', (size * 4, size * 4), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size * 4 - 1, size * 4 - 1], radius=int(size * 4 * radius_frac), fill=255)
    return m.resize((size, size), Image.LANCZOS)


def build(main):
    res = os.path.join(main, 'res')
    art = os.path.join(main, 'assets', 'art')
    os.makedirs(os.path.join(res, 'drawable-nodpi'), exist_ok=True)
    os.makedirs(art, exist_ok=True)
    tmpd = tempfile.mkdtemp(prefix='icon_')
    bg_p, fg_p, sq_p = [os.path.join(tmpd, n) for n in ('bg.png', 'fg.png', 'sq.png')]
    render(burst_svg(), bg_p, 1024, 1024)
    # capa frontal del icono adaptable: el coche dentro de la zona segura (66/108 del lienzo)
    render(car_svg(scale=0.66, dy=10), fg_p, 1024, 1024)
    bg = Image.open(bg_p).convert('RGB')
    fg = Image.open(fg_p).convert('RGBA')
    bg.resize((648, 648), Image.LANCZOS).save(os.path.join(res, 'drawable-nodpi', 'ic_launcher_bg.png'), optimize=True)
    fg.resize((648, 648), Image.LANCZOS).save(os.path.join(res, 'drawable-nodpi', 'ic_launcher_fg.png'), optimize=True)
    # icono clasico (API 24-25): cuadrado redondeado con el coche mas grande
    render(car_svg(scale=0.98, dy=0), sq_p, 1024, 1024)
    car_big = Image.open(sq_p).convert('RGBA')
    sq = bg.convert('RGBA')
    sq.alpha_composite(car_big)
    m = rounded_mask(1024)
    ring = Image.new('RGBA', (1024, 1024), (0, 0, 0, 0))
    edge = rounded_mask(1024)
    inner = Image.new('L', (4096, 4096), 0)
    ImageDraw.Draw(inner).rounded_rectangle([40, 40, 4096 - 41, 4096 - 41], radius=int(4096 * 0.225) - 30, fill=255)
    inner = inner.resize((1024, 1024), Image.LANCZOS)
    border = Image.new('RGBA', (1024, 1024), (11, 31, 77, 255))
    ring = Image.composite(Image.new('RGBA', (1024, 1024), (0, 0, 0, 0)), border, inner)
    sq.alpha_composite(ring)
    sq.putalpha(m)
    sq.save(os.path.join(tmpd, 'square_1024.png'))
    for folder, px in (('mdpi', 48), ('hdpi', 72), ('xhdpi', 96), ('xxhdpi', 144), ('xxxhdpi', 192)):
        d = os.path.join(res, 'mipmap-' + folder)
        os.makedirs(d, exist_ok=True)
        sq.resize((px, px), Image.LANCZOS).save(os.path.join(d, 'ic_launcher.png'), optimize=True)
    # mascota para el menu
    render(car_only_svg(640), os.path.join(art, 'logo_car.png'), 640)
    return tmpd, bg, fg, sq


if __name__ == '__main__':
    here = os.path.dirname(os.path.abspath(__file__))
    main = sys.argv[1] if len(sys.argv) > 1 else os.path.join(here, '..', 'app', 'src', 'main')
    tmpd, bg, fg, sq = build(os.path.abspath(main))
    sq.save(os.path.join(tmpd, 'preview_square.png'))
    print(tmpd)

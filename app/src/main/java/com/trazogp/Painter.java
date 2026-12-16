package com.trazogp;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

/** Utilidades de dibujo (circuitos, coches, iconos y texto). Reutiliza objetos para no generar basura. */
final class Painter {
    static Typeface FONT;                                  // tipografia gruesa de assets/fonts (null: la del sistema)
    static final int INK = 0xFF0B1B2E, PANEL = 0xFF17456B, PANEL_HI = 0xFF1F5A8A, PANEL_DK = 0xFF0F2F4D;
    final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ttl = new Paint(Paint.ANTI_ALIAS_FLAG);   // titulos: condensada cursiva
    final RectF rf = new RectF();
    float pen = 1f;                 // multiplicador del grosor de los trazos (se ajusta al zoom)
    private final Path tmp = new Path();
    private final Path[] sp = {new Path(), new Path(), new Path(), new Path()};
    private final Path[] miniPaths = new Path[Tracks.COUNT];

    Painter() {
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        txt.setTypeface(FONT != null ? FONT : Typeface.DEFAULT_BOLD);
        ttl.setTypeface(FONT != null ? FONT : Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC));
    }

    // ------------------------------------------------------------------ primitivas

    void rect(Canvas c, float l, float t, float r, float b, int color) {
        fill.setColor(color);
        c.drawRect(l, t, r, b, fill);
    }

    void round(Canvas c, float l, float t, float r, float b, float rad, int color) {
        fill.setColor(color);
        rf.set(l, t, r, b);
        c.drawRoundRect(rf, rad, rad, fill);
    }

    void roundLine(Canvas c, float l, float t, float r, float b, float rad, float w, int color) {
        stroke.setColor(color);
        stroke.setStrokeWidth(w);
        rf.set(l, t, r, b);
        c.drawRoundRect(rf, rad, rad, stroke);
    }

    void circle(Canvas c, float x, float y, float r, int color) {
        fill.setColor(color);
        c.drawCircle(x, y, r, fill);
    }

    void ring(Canvas c, float x, float y, float r, float w, int color) {
        stroke.setColor(color);
        stroke.setStrokeWidth(w);
        c.drawCircle(x, y, r, stroke);
    }

    void line(Canvas c, float x1, float y1, float x2, float y2, float w, int color) {
        stroke.setColor(color);
        stroke.setStrokeWidth(w);
        c.drawLine(x1, y1, x2, y2, stroke);
    }

    float textW(String s, float size) {
        txt.setTextSize(size);
        return txt.measureText(s);
    }

    /** Texto centrado verticalmente en y. */
    void text(Canvas c, String s, float x, float y, float size, int color, Paint.Align a) {
        txt.setTextSize(size);
        txt.setColor(color);
        txt.setTextAlign(a);
        c.drawText(s, x, y + size * 0.35f, txt);
    }

    void textFit(Canvas c, String s, float x, float y, float size, float maxW, int color, Paint.Align a) {
        txt.setTextSize(size);
        while (size > 8f && txt.measureText(s) > maxW) {
            size -= 1f;
            txt.setTextSize(size);
        }
        text(c, s, x, y, size, color, a);
    }

    /** Texto de titulo (condensada cursiva, con sombra), centrado verticalmente en y. */
    void title(Canvas c, String s, float x, float y, float size, int color, Paint.Align a) {
        ttl.setTextSize(size);
        ttl.setTextAlign(a);
        float o = Math.max(2f, size * 0.07f), by = y + size * 0.35f;
        ttl.setColor(((color >>> 24) << 24) | (INK & 0xFFFFFF));
        for (int i = 0; i < 8; i++) c.drawText(s, x + OX[i] * o, by + OY[i] * o, ttl);
        c.drawText(s, x, by + o * 1.6f, ttl);
        ttl.setColor(color);
        c.drawText(s, x, by, ttl);
    }

    float titleW(String s, float size) {
        ttl.setTextSize(size);
        return ttl.measureText(s);
    }

    void shadowText(Canvas c, String s, float x, float y, float size, int color, Paint.Align a) {
        outText(c, s, x, y, size, color, a);
    }

    void star(Canvas c, float x, float y, float r, int color) {
        tmp.reset();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = (i % 2 == 0) ? r : r * 0.45f;
            float px = x + (float) Math.cos(a) * rr, py = y + (float) Math.sin(a) * rr;
            if (i == 0) tmp.moveTo(px, py); else tmp.lineTo(px, py);
        }
        tmp.close();
        fill.setColor(color);
        c.drawPath(tmp, fill);
    }

    /** Rayo (insignia de circuito muy rapido). */
    void bolt(Canvas c, float x, float y, float s, int color) {
        tmp.reset();
        tmp.moveTo(x + 0.15f * s, y - 0.5f * s);
        tmp.lineTo(x - 0.30f * s, y + 0.08f * s);
        tmp.lineTo(x - 0.02f * s, y + 0.08f * s);
        tmp.lineTo(x - 0.15f * s, y + 0.5f * s);
        tmp.lineTo(x + 0.32f * s, y - 0.12f * s);
        tmp.lineTo(x + 0.04f * s, y - 0.12f * s);
        tmp.close();
        fill.setColor(color);
        c.drawPath(tmp, fill);
    }

    void coin(Canvas c, float x, float y, float r) {
        circle(c, x, y, r + Math.max(1.4f, r * 0.12f), INK);
        circle(c, x, y, r, 0xFFB8860B);
        circle(c, x, y, r * 0.86f, 0xFFFFC107);
        ring(c, x, y, r * 0.55f, Math.max(1f, r * 0.14f), 0xFFE0A100);
    }

    void lock(Canvas c, float x, float y, float s, int color) {
        ring(c, x, y - s * 0.15f, s * 0.28f, s * 0.12f, color);
        round(c, x - s * 0.4f, y - s * 0.05f, x + s * 0.4f, y + s * 0.5f, s * 0.1f, color);
    }

    void arrow(Canvas c, float x, float y, float s, boolean right, int color) {
        tmp.reset();
        float d = right ? 1f : -1f;
        tmp.moveTo(x - d * s * 0.35f, y - s * 0.5f);
        tmp.lineTo(x + d * s * 0.4f, y);
        tmp.lineTo(x - d * s * 0.35f, y + s * 0.5f);
        stroke.setColor(color);
        stroke.setStrokeWidth(s * 0.22f);
        c.drawPath(tmp, stroke);
    }


    // ------------------------------------------------------------------ estilo dibujo animado

    private static final float[] OX = {-1f, 1f, 0f, 0f, -0.72f, 0.72f, -0.72f, 0.72f};
    private static final float[] OY = {0f, 0f, -1f, 1f, -0.72f, -0.72f, 0.72f, 0.72f};
    private final Path tp = new Path();

    /** Texto con contorno oscuro grueso y sombra (centrado verticalmente en y). */
    void outText(Canvas c, String s, float x, float y, float size, int color, Paint.Align a) {
        outText(c, s, x, y, size, color, INK, a);
    }

    void outText(Canvas c, String s, float x, float y, float size, int color, int ink, Paint.Align a) {
        float o = Math.max(1.6f, size * 0.075f);
        int from = size < 24f ? 4 : 0;
        for (int i = from; i < from + (size < 24f ? 4 : 8); i++) text(c, s, x + OX[i] * o, y + OY[i] * o, size, ink, a);
        text(c, s, x, y + o * 1.6f, size, ink, a);
        text(c, s, x, y, size, color, a);
    }

    void outFit(Canvas c, String s, float x, float y, float size, float maxW, int color, Paint.Align a) {
        txt.setTextSize(size);
        while (size > 9f && txt.measureText(s) > maxW) {
            size -= 1f;
            txt.setTextSize(size);
        }
        outText(c, s, x, y, size, color, a);
    }

    /** Boton redondeado "de gominola": contorno, base oscura, relleno y brillo. */
    void jelly(Canvas c, float l, float t, float r, float b, float rad, int color, boolean pressed) {
        float d = pressed ? 3f : 0f;
        round(c, l, t + 7f, r, b + 7f, rad, 0x66000000);
        round(c, l - 3f, t - 3f + d, r + 3f, b + 3f + d, rad + 3f, INK);
        round(c, l, t + d, r, b + d, rad, shade(color, 0.62f));
        round(c, l + 2f, t + d + 2f, r - 2f, b + d - 6f, Math.max(3f, rad - 2f), pressed ? shade(color, 0.88f) : color);
        round(c, l + 7f, t + d + 6f, r - 7f, t + d + Math.max(12f, (b - t) * 0.40f), Math.max(4f, rad - 6f), 0x3CFFFFFF);
    }

    /** Panel con contorno oscuro y sombra. */
    void card(Canvas c, float l, float t, float r, float b, float rad, int color) {
        round(c, l, t + 5f, r, b + 5f, rad, 0x55000000);
        round(c, l - 2.5f, t - 2.5f, r + 2.5f, b + 2.5f, rad + 2.5f, INK);
        round(c, l, t, r, b, rad, color);
        round(c, l + 6f, t + 4f, r - 6f, t + 7f, 1.5f, 0x26FFFFFF);
    }

    private void slice(Path p, float l, float t, float r, float b, float sk, float f1, float f2, float inset) {
        float h = b - t, y1 = t + h * f1, y2 = t + h * f2;
        p.reset();
        p.moveTo(l + sk * (1f - f1) + inset, y1);
        p.lineTo(r - sk * f1 - inset, y1);
        p.lineTo(r - sk * f2 - inset, y2);
        p.lineTo(l + sk * (1f - f2) + inset, y2);
        p.close();
    }

    /** Baldosa inclinada con contorno grueso, borde claro, degradado y brillo (el "boton grande" del menu). */
    void tile(Canvas c, float l, float t, float r, float b, float sk, int color, boolean pressed) {
        float d = pressed ? 3f : 0f, h = b - t;
        c.save();
        c.translate(0f, d);
        slice(tp, l, t + 8f, r, b + 8f, sk, 0f, 1f, 0f);
        fill.setColor(0x66000000);
        c.drawPath(tp, fill);
        slice(tp, l, t, r, b, sk, 0f, 1f, 0f);
        fill.setColor(INK);
        c.drawPath(tp, fill);
        stroke.setColor(INK);
        stroke.setStrokeWidth(9f);
        c.drawPath(tp, stroke);
        fill.setColor(CarArt.lighten(color, 0.5f));
        c.drawPath(tp, fill);
        slice(tp, l, t, r, b, sk, 5f / h, 1f - 5f / h, 5f);
        fill.setColor(pressed ? shade(color, 0.9f) : color);
        c.drawPath(tp, fill);
        slice(tp, l, t, r, b, sk, 0.56f, 1f - 5f / h, 5f);
        fill.setColor(0x2E000000);
        c.drawPath(tp, fill);
        slice(tp, l, t, r, b, sk, 9f / h, 0.40f, 12f);
        fill.setColor(0x40FFFFFF);
        c.drawPath(tp, fill);
        c.restore();
    }

    private void tri(Canvas c, int color, float x1, float y1, float x2, float y2, float x3, float y3) {
        tmp.reset();
        tmp.moveTo(x1, y1); tmp.lineTo(x2, y2); tmp.lineTo(x3, y3);
        tmp.close();
        fill.setColor(color);
        c.drawPath(tmp, fill);
    }

    private void quad(Canvas c, int color, float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4) {
        tmp.reset();
        tmp.moveTo(x1, y1); tmp.lineTo(x2, y2); tmp.lineTo(x3, y3); tmp.lineTo(x4, y4);
        tmp.close();
        fill.setColor(color);
        c.drawPath(tmp, fill);
    }

    /** Gema facetada (insignia de rango). */
    void gem(Canvas c, float x, float y, float r, int color) {
        float o = Math.max(1.6f, r * 0.2f), rr = r + o;
        tmp.reset();
        tmp.moveTo(x - 0.62f * rr, y - 0.6f * rr); tmp.lineTo(x + 0.62f * rr, y - 0.6f * rr); tmp.lineTo(x + rr, y - 0.12f * rr);
        tmp.lineTo(x, y + rr * 1.02f); tmp.lineTo(x - rr, y - 0.12f * rr);
        tmp.close();
        fill.setColor(INK);
        c.drawPath(tmp, fill);
        stroke.setColor(INK);
        stroke.setStrokeWidth(o);
        c.drawPath(tmp, stroke);
        float a = 0.35f * r, ty = y - 0.12f * r;
        quad(c, color, x - 0.62f * r, y - 0.6f * r, x + 0.62f * r, y - 0.6f * r, x + r, ty, x - r, ty);                // cuerpo
        quad(c, CarArt.lighten(color, 0.55f), x - 0.62f * r, y - 0.6f * r, x + 0.62f * r, y - 0.6f * r, x + a, ty, x - a, ty);   // mesa
        tri(c, CarArt.lighten(color, 0.25f), x + 0.62f * r, y - 0.6f * r, x + r, ty, x + a, ty);
        tri(c, shade(color, 0.7f), x - r, ty, x - a, ty, x, y + r);
        tri(c, shade(color, 0.86f), x + r, ty, x + a, ty, x, y + r);
        tri(c, color, x - a, ty, x + a, ty, x, y + r);
    }

    /** Etiqueta hexagonal alargada (ej. "NUEVO") centrada en cx, cy. */
    void ribbon(Canvas c, float cx, float cy, float w, float h, int color, String label, float size) {
        float l = cx - w / 2f, r = cx + w / 2f, t = cy - h / 2f, b = cy + h / 2f, k = h * 0.5f;
        for (int pass = 0; pass < 3; pass++) {
            float e = pass == 0 ? 3.5f : (pass == 1 ? 0f : -3f);
            int col = pass == 0 ? INK : (pass == 1 ? shade(color, 0.7f) : color);
            tmp.reset();
            tmp.moveTo(l - e, cy); tmp.lineTo(l + k, t - e); tmp.lineTo(r - k, t - e); tmp.lineTo(r + e, cy); tmp.lineTo(r - k, b + e); tmp.lineTo(l + k, b + e);
            tmp.close();
            fill.setColor(col);
            c.drawPath(tmp, fill);
            if (pass == 0) { stroke.setColor(INK); stroke.setStrokeWidth(3f); c.drawPath(tmp, stroke); }
        }
        outFit(c, label, cx, cy + 0.5f, size, w - h, 0xFFFFFFFF, Paint.Align.CENTER);
    }

    /** Globo rojo de notificacion con un numero. */
    void badge(Canvas c, float x, float y, float r, String s) {
        circle(c, x, y, r + 2.6f, INK);
        circle(c, x, y, r, 0xFFE53935);
        circle(c, x - r * 0.25f, y - r * 0.32f, r * 0.45f, 0x40FFFFFF);
        outText(c, s, x, y + 0.5f, r * 1.3f, 0xFFFFFFFF, Paint.Align.CENTER);
    }

    /** Flecha con contorno oscuro. */
    void arrowOut(Canvas c, float x, float y, float s, boolean right) {
        tmp.reset();
        float d = right ? 1f : -1f;
        tmp.moveTo(x - d * s * 0.35f, y - s * 0.5f);
        tmp.lineTo(x + d * s * 0.4f, y);
        tmp.lineTo(x - d * s * 0.35f, y + s * 0.5f);
        stroke.setColor(INK);
        stroke.setStrokeWidth(s * 0.22f + 7f);
        c.drawPath(tmp, stroke);
        stroke.setColor(0xFFFFFFFF);
        stroke.setStrokeWidth(s * 0.22f);
        c.drawPath(tmp, stroke);
    }

    // ------------------------------------------------------------------ coche (en coordenadas de mundo)

    /** Dibuja un coche de unos 40 x 22 unidades (modelo 0..11, ver CarArt). */
    void car(Canvas c, float x, float y, float heading, int color, int model, boolean ghost) {
        CarArt.draw(this, c, x, y, heading, color, model, ghost);
    }

    /** Poligono con puntas alternas (abetos, rocas). */
    void spiky(Canvas c, float x, float y, float r, int pts, float rot, float inner, int color) {
        tmp.reset();
        for (int i = 0; i < pts * 2; i++) {
            double a = rot + i * Math.PI / pts;
            float rr = (i % 2 == 0) ? r : r * inner;
            float px = x + (float) Math.cos(a) * rr, py = y + (float) Math.sin(a) * rr;
            if (i == 0) tmp.moveTo(px, py); else tmp.lineTo(px, py);
        }
        tmp.close();
        fill.setColor(color);
        c.drawPath(tmp, fill);
    }

    static int shade(int color, float k) {
        int r = (int) (((color >> 16) & 0xFF) * k), g = (int) (((color >> 8) & 0xFF) * k), b = (int) ((color & 0xFF) * k);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    // ------------------------------------------------------------------ trazos (en coordenadas de mundo)

    /** Trazo en curso del jugador, con brillo. */
    void drawingLine(Canvas c, Drawing d, int color) {
        if (d.n < 2) return;
        tmp.reset();
        tmp.moveTo(d.x[0], d.y[0]);
        for (int i = 1; i < d.n; i++) tmp.lineTo(d.x[i], d.y[i]);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setColor((color & 0x00FFFFFF) | 0x38000000);
        stroke.setStrokeWidth(15f * pen);
        c.drawPath(tmp, stroke);
        stroke.setColor(color);
        stroke.setStrokeWidth(5f * pen);
        c.drawPath(tmp, stroke);
    }

    /** Linea de un coche coloreada segun su velocidad (verde rapido ... rojo lento). */
    void speedLine(Canvas c, Line L, int alpha) {
        for (Path p : sp) p.reset();
        float vm = L.car.vmax;
        for (int i = 0; i < L.n; i++) {
            int j = (i + 1) % L.n;
            float r = 0.5f * (L.v[i] + L.v[j]) / vm;
            int b = r >= 0.82f ? 0 : r >= 0.6f ? 1 : r >= 0.4f ? 2 : 3;
            sp[b].moveTo(L.x[i], L.y[i]);
            sp[b].lineTo(L.x[j], L.y[j]);
        }
        int[] col = {0xFF4CAF50, 0xFFCDDC39, 0xFFFFA726, 0xFFEF5350};
        stroke.setStrokeCap(Paint.Cap.ROUND);
        for (int b = 0; b < 4; b++) {
            stroke.setColor((col[b] & 0x00FFFFFF) | ((alpha / 3) << 24));
            stroke.setStrokeWidth(13f * pen);
            c.drawPath(sp[b], stroke);
            stroke.setColor((col[b] & 0x00FFFFFF) | (alpha << 24));
            stroke.setStrokeWidth(4.6f * pen);
            c.drawPath(sp[b], stroke);
        }
    }

    /** Linea ideal sugerida (puntos). */
    void ghostLine(Canvas c, Track t, float[] off, int color) {
        tmp.reset();
        for (int i = 0; i < t.n; i++) {
            float x = t.cx[i] + t.nx[i] * off[i], y = t.cy[i] + t.ny[i] * off[i];
            if (i == 0) tmp.moveTo(x, y); else tmp.lineTo(x, y);
        }
        tmp.close();
        stroke.setColor(color);
        stroke.setStrokeWidth(3f * pen);
        stroke.setStrokeCap(Paint.Cap.BUTT);
        stroke.setPathEffect(new DashPathEffect(new float[] {7f, 13f}, 0f));
        c.drawPath(tmp, stroke);
        stroke.setPathEffect(null);
        stroke.setStrokeCap(Paint.Cap.ROUND);
    }

    // ------------------------------------------------------------------ miniatura de circuito

    /** Dibuja el circuito escalado dentro del rectangulo dado (para tarjetas). */
    void mini(Canvas c, Track t, float l, float tp, float r, float b, int color, float width) {
        int id = Math.max(0, Math.min(Tracks.COUNT - 1, t.tier));
        if (miniPaths[id] == null) {
            Path p = new Path();
            p.moveTo(t.cx[0], t.cy[0]);
            for (int i = 3; i < t.n; i += 3) p.lineTo(t.cx[i], t.cy[i]);
            p.close();
            miniPaths[id] = p;
        }
        float bw = t.maxX - t.minX, bh = t.maxY - t.minY;
        float k = Math.min((r - l) / bw, (b - tp) / bh);
        c.save();
        c.translate((l + r) / 2f, (tp + b) / 2f);
        c.scale(k, k);
        c.translate(-(t.minX + t.maxX) / 2f, -(t.minY + t.maxY) / 2f);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setColor(color);
        stroke.setStrokeWidth(width / k);
        c.drawPath(miniPaths[id], stroke);
        c.restore();
    }
}

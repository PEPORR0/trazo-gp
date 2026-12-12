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
    // paletas por tema: fondo, franja, hierba interior, muro, banderines del muro, arbol exterior, arbol interior, asfalto
    private static final int[][] THEME = {
        {0xFF2B6A33, 0xFF2F7337, 0xFF3A8841, 0xFFEDEDED, 0xFFD32F2F, 0xFF1B5E20, 0xFF2E7D32, 0xFF3D4048},
        {0xFFCDA96C, 0xFFC6A062, 0xFFD9B97F, 0xFFF5F0E6, 0xFFB4532A, 0xFF7A5B35, 0xFF9C7A4B, 0xFF4A464A},
        {0xFFD7E3EC, 0xFFCFDDE8, 0xFFE9F1F7, 0xFF90A4AE, 0xFF1976D2, 0xFF1B4D3E, 0xFF2E6B57, 0xFF454B55},
        {0xFF16201C, 0xFF1A2621, 0xFF22362D, 0xFFB0BEC5, 0xFFFFA000, 0xFF0B1A12, 0xFF15301F, 0xFF2C2F36}
    };

    final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF rf = new RectF();
    float pen = 1f;                 // multiplicador del grosor de los trazos (se ajusta al zoom)
    private final Path tmp = new Path();
    private final Path[] sp = {new Path(), new Path(), new Path(), new Path()};
    private final Path[] miniPaths = new Path[Tracks.COUNT];

    Painter() {
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        txt.setTypeface(Typeface.DEFAULT_BOLD);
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

    void shadowText(Canvas c, String s, float x, float y, float size, int color, Paint.Align a) {
        text(c, s, x + size * 0.05f, y + size * 0.07f, size, 0x88000000, a);
        text(c, s, x, y, size, color, a);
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

    void coin(Canvas c, float x, float y, float r) {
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

    // ------------------------------------------------------------------ coche (en coordenadas de mundo)

    /** Dibuja un coche de unos 38 x 20 unidades. */
    void car(Canvas c, float x, float y, float heading, int color, boolean ghost) {
        int a = ghost ? 0x66000000 : 0xFF000000;
        c.save();
        c.translate(x, y);
        c.rotate((float) Math.toDegrees(heading));
        fill.setColor(0x40000000);
        rf.set(-18f, -9f, 20f, 11f);
        c.drawRoundRect(rf, 7f, 7f, fill);                         // sombra
        fill.setColor((a & 0xFF000000) | 0x00181818);
        rf.set(-13f, -11.5f, -5.5f, -6.5f); c.drawRect(rf, fill);   // ruedas
        rf.set(-13f, 6.5f, -5.5f, 11.5f); c.drawRect(rf, fill);
        rf.set(8f, -11f, 15f, -6.5f); c.drawRect(rf, fill);
        rf.set(8f, 6.5f, 15f, 11f); c.drawRect(rf, fill);
        int dark = shade(color, 0.62f);
        fill.setColor((a & 0xFF000000) | (dark & 0x00FFFFFF));
        rf.set(-20f, -10f, -16f, 10f); c.drawRect(rf, fill);        // alerón trasero
        rf.set(15f, -10f, 19f, 10f); c.drawRect(rf, fill);          // alerón delantero
        tmp.reset();
        tmp.moveTo(19f, 0f); tmp.lineTo(14f, -4f); tmp.lineTo(5f, -6f); tmp.lineTo(-3f, -8f);
        tmp.lineTo(-17f, -7.5f); tmp.lineTo(-17f, 7.5f); tmp.lineTo(-3f, 8f); tmp.lineTo(5f, 6f); tmp.lineTo(14f, 4f);
        tmp.close();
        fill.setColor((a & 0xFF000000) | (color & 0x00FFFFFF));
        c.drawPath(tmp, fill);                                      // carroceria
        fill.setColor((a & 0xFF000000) | 0x00F2F2F2);
        rf.set(-16f, -1.4f, 4f, 1.4f); c.drawRect(rf, fill);        // franja
        fill.setColor((a & 0xFF000000) | 0x00202020);
        rf.set(-4f, -3.6f, 4.5f, 3.6f); c.drawOval(rf, fill);       // cabina
        fill.setColor((a & 0xFF000000) | 0x00FFEB3B);
        c.drawCircle(-0.3f, 0f, 2.3f, fill);                        // casco
        c.restore();
    }

    static int shade(int color, float k) {
        int r = (int) (((color >> 16) & 0xFF) * k), g = (int) (((color >> 8) & 0xFF) * k), b = (int) ((color & 0xFF) * k);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    // ------------------------------------------------------------------ circuito

    private Path centerPath(Track t) {
        Path p = new Path();
        p.moveTo(t.cx[0], t.cy[0]);
        for (int i = 1; i < t.n; i++) p.lineTo(t.cx[i], t.cy[i]);
        p.close();
        return p;
    }

    /** Pinta el circuito completo (fondo, decoracion, vallas, hierba, pianos, asfalto, meta) en un bitmap. */
    Bitmap trackBitmap(Track t, Cam cam, int w, int h) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        int[] th = THEME[t.theme];
        c.drawColor(th[0]);
        float band = Math.max(36f, cam.s * 64f);
        fill.setColor(th[1]);
        for (float y = 0; y < h; y += band * 2f) c.drawRect(0, y, w, y + band, fill);

        c.save();
        cam.apply(c);
        for (int i = 0; i < t.decX.length; i++) {                      // arboles / rocas
            float x = t.decX[i], y = t.decY[i], r = t.decR[i];
            circle(c, x + r * 0.22f, y + r * 0.28f, r, 0x30000000);
            circle(c, x, y, r, th[5]);
            circle(c, x - r * 0.14f, y - r * 0.14f, r * 0.64f, th[6]);
        }
        Path path = centerPath(t);
        Paint s = stroke;
        s.setStrokeCap(Paint.Cap.BUTT);
        s.setColor(th[3]);                                              // valla
        s.setStrokeWidth(2f * t.limit + 30f);
        c.drawPath(path, s);
        s.setColor(th[4]);
        s.setPathEffect(new DashPathEffect(new float[] {24f, 24f}, 0f));
        c.drawPath(path, s);
        s.setPathEffect(null);
        s.setColor(th[2]);                                              // hierba entre asfalto y valla
        s.setStrokeWidth(2f * t.limit + 14f);
        c.drawPath(path, s);
        s.setColor(0xFFF2F2F2);                                         // pianos
        s.setStrokeWidth(2f * t.halfW + 18f);
        c.drawPath(path, s);
        s.setColor(0xFFD32F2F);
        s.setPathEffect(new DashPathEffect(new float[] {18f, 18f}, 0f));
        c.drawPath(path, s);
        s.setPathEffect(null);
        s.setColor(th[7]);                                              // asfalto
        s.setStrokeWidth(2f * t.halfW);
        c.drawPath(path, s);
        s.setColor(0x14FFFFFF);                                         // banda central algo mas clara
        s.setStrokeWidth(t.halfW * 0.9f);
        c.drawPath(path, s);
        s.setColor(0x40FFFFFF);                                         // linea central discontinua
        s.setStrokeWidth(2.2f);
        s.setPathEffect(new DashPathEffect(new float[] {16f, 26f}, 0f));
        c.drawPath(path, s);
        s.setPathEffect(null);
        s.setStrokeCap(Paint.Cap.ROUND);

        // meta (damero) y casillas de parrilla
        int si = t.startIdx;
        c.save();
        c.translate(t.cx[si], t.cy[si]);
        c.rotate((float) Math.toDegrees(Math.atan2(t.ty[si], t.tx[si])));
        float cell = t.halfW * 2f / 8f;
        for (int row = 0; row < 2; row++) {
            for (int k = 0; k < 8; k++) {
                boolean dark = ((row + k) & 1) == 0;
                rect(c, -cell + row * cell, -t.halfW + k * cell, row * cell, -t.halfW + (k + 1) * cell, dark ? 0xFF111111 : 0xFFFAFAFA);
            }
        }
        c.restore();
        for (int k = 0; k < Track.SLOTS; k++) {
            c.save();
            c.translate(t.slotX(k), t.slotY(k));
            c.rotate((float) Math.toDegrees(t.slotHeading(k)));
            roundLine(c, -20f, -12f, 21f, 12f, 3f, 1.6f, 0x99FFFFFF);
            c.restore();
        }
        c.restore();
        return bmp;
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

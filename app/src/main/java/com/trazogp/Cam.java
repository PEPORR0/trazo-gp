package com.trazogp;

import android.graphics.Canvas;

/**
 * Camara cenital 2D con zoom: encaja los limites de un circuito en un rectangulo de pantalla (girandolo 90 grados
 * si conviene) y permite acercarse y seguir un punto (como la camara de las carreras de DrawRace).
 */
final class Cam {
    static final float ZMAX = 2.6f;

    float s = 1f;          // pixeles por unidad de mundo (actual = sFit * zoom)
    float sFit = 1f;       // escala con el circuito entero
    float zoom = 1f;
    float ox, oy;          // pixel donde cae el foco (cx, cy)
    float cx, cy;          // punto del mundo que esta en (ox, oy)
    float bx, by, bw, bh;  // centro y tamano del circuito
    float aw, ah;          // tamano del area (pixeles)
    int rot;               // 0 o 1 (gira 90 grados en sentido horario)

    /** b = {minX, minY, maxX, maxY} del mundo; area en pixeles. Deja el circuito entero (zoom 1). */
    void fit(float[] b, float left, float top, float right, float bottom) {
        bw = b[2] - b[0];
        bh = b[3] - b[1];
        aw = right - left;
        ah = bottom - top;
        float s0 = Math.min(aw / bw, ah / bh);
        float s1 = Math.min(aw / bh, ah / bw);
        if (s1 > s0 * 1.08f) { rot = 1; sFit = s1; } else { rot = 0; sFit = s0; }
        bx = (b[0] + b[2]) / 2f;
        by = (b[1] + b[3]) / 2f;
        ox = (left + right) / 2f;
        oy = (top + bottom) / 2f;
        zoom = 1f;
        s = sFit;
        cx = bx;
        cy = by;
    }

    /** Foco y zoom (>= 1). La vista no sale de los limites del circuito. */
    void look(float fx, float fy, float z) {
        zoom = Math.max(1f, Math.min(ZMAX, z));
        s = sFit * zoom;
        float hw = aw / (2f * s), hh = ah / (2f * s);
        float hx = rot == 0 ? hw : hh, hy = rot == 0 ? hh : hw;     // semiancho visible en ejes del mundo
        float mx = Math.max(0f, bw / 2f - hx * 0.55f), my = Math.max(0f, bh / 2f - hy * 0.55f);   // puede asomar un 45% fuera del circuito
        cx = Math.max(bx - mx, Math.min(bx + mx, fx));
        cy = Math.max(by - my, Math.min(by + my, fy));
    }

    /** Zoom necesario para que quepan 'dx' x 'dy' unidades de mundo (ejes del mundo). */
    float zoomFor(float dx, float dy) {
        float vx = (rot == 0 ? aw : ah) / sFit, vy = (rot == 0 ? ah : aw) / sFit;
        return Math.min(vx / Math.max(1f, dx), vy / Math.max(1f, dy));
    }

    float sx(float wx, float wy) {
        float dx = wx - cx, dy = wy - cy;
        return rot == 0 ? ox + s * dx : ox - s * dy;
    }

    float sy(float wx, float wy) {
        float dx = wx - cx, dy = wy - cy;
        return rot == 0 ? oy + s * dy : oy + s * dx;
    }

    float wx(float px, float py) {
        return rot == 0 ? cx + (px - ox) / s : cx + (py - oy) / s;
    }

    float wy(float px, float py) {
        return rot == 0 ? cy + (py - oy) / s : cy - (px - ox) / s;
    }

    /** Rectangulo del mundo que cubre un lienzo de w x h pixeles: {minX, minY, maxX, maxY}. */
    void visible(int w, int h, float[] out) {
        float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, y1 = -Float.MAX_VALUE;
        for (int k = 0; k < 4; k++) {
            float px = (k & 1) == 0 ? 0f : w, py = (k & 2) == 0 ? 0f : h;
            float wx = wx(px, py), wy = wy(px, py);
            x0 = Math.min(x0, wx); x1 = Math.max(x1, wx);
            y0 = Math.min(y0, wy); y1 = Math.max(y1, wy);
        }
        out[0] = x0; out[1] = y0; out[2] = x1; out[3] = y1;
    }

    /** Deja el lienzo en coordenadas de mundo (llamar entre save() y restore()). */
    void apply(Canvas c) {
        c.translate(ox, oy);
        if (rot == 1) c.rotate(90f);
        c.scale(s, s);
        c.translate(-cx, -cy);
    }

    /** Angulo (grados) en pantalla de un rumbo del mundo (radianes). */
    float screenDeg(float headingRad) {
        return (float) Math.toDegrees(headingRad) + (rot == 1 ? 90f : 0f);
    }
}

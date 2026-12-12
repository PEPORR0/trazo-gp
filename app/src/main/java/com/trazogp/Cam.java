package com.trazogp;

import android.graphics.Canvas;

/** Camara 2D: ajusta los limites de un circuito a un rectangulo de pantalla (girandolo 90 grados si conviene). */
final class Cam {
    float s = 1f;          // pixeles por unidad de mundo
    float ox, oy;          // pixel donde cae el centro (cx, cy) del mundo
    float cx, cy;
    int rot;               // 0 o 1 (gira 90 grados en sentido horario)

    /** b = {minX, minY, maxX, maxY} del mundo; area en pixeles. */
    void fit(float[] b, float left, float top, float right, float bottom) {
        float bw = b[2] - b[0], bh = b[3] - b[1];
        float aw = right - left, ah = bottom - top;
        float s0 = Math.min(aw / bw, ah / bh);
        float s1 = Math.min(aw / bh, ah / bw);
        if (s1 > s0 * 1.08f) { rot = 1; s = s1; } else { rot = 0; s = s0; }
        cx = (b[0] + b[2]) / 2f;
        cy = (b[1] + b[3]) / 2f;
        ox = (left + right) / 2f;
        oy = (top + bottom) / 2f;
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

package com.trazogp;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Piezas de interfaz reutilizables (cabecera, monedas, interruptores, iconos). Todo en unidades de diseno. */
final class Widgets {
    static final int ICON_PLAY = 0, ICON_PEOPLE = 1, ICON_CAR = 2, ICON_GEAR = 3, ICON_FLAG = 4;

    private final Game g;
    private final Painter P;

    Widgets(Game g) {
        this.g = g;
        this.P = g.P;
    }

    void panel(Canvas c, float l, float t, float r, float b, int color) {
        P.card(c, l, t, r, b, 20f, color);
    }

    /** Cabecera: boton atras, titulo y monedas. */
    void header(Canvas c, String title, boolean showCoins) {
        boolean pr = g.ui.pressed == Game.B_BACK;
        P.jelly(c, 12f, 10f, 64f, 62f, 14f, 0xFF35A7E8, pr);
        P.arrowOut(c, 38f, 36f, 26f, false);
        g.ui.add(Game.B_BACK, 4f, 4f, 74f, 72f);
        P.outText(c, title, 84f, 36f, 46f, 0xFFFFFFFF, Paint.Align.LEFT);
        if (showCoins) coins(c, 706f, 38f, false);
    }

    void coins(Canvas c, float xRight, float y) {
        coins(c, xRight, y, false);
    }

    /** Pildora de monedas alineada a la derecha en xRight (con boton "+" verde que lleva al garaje). */
    void coins(Canvas c, float xRight, float y, boolean plus) {
        String s = String.valueOf(g.prog.coins);
        float w = P.textW(s, 30f) + 72f + (plus ? 40f : 0f);
        P.round(c, xRight - w - 3f, y - 23f, xRight + 3f, y + 23f, 26f, Painter.INK);
        P.round(c, xRight - w, y - 20f, xRight, y + 20f, 23f, 0xFF0A2236);
        P.round(c, xRight - w + 22f, y - 17f, xRight - 8f, y - 5f, 8f, 0x14FFFFFF);
        P.coin(c, xRight - w + 14f, y, 17f);
        P.outText(c, s, xRight - (plus ? 54f : 14f), y, 30f, 0xFFFFE082, Paint.Align.RIGHT);
        if (plus) {
            float px = xRight - 26f;
            P.jelly(c, px - 17f, y - 16f, px + 17f, y + 16f, 9f, 0xFF3FD02E, g.ui.pressed == Game.B_GARAGE);
            P.line(c, px - 8f, y, px + 8f, y, 5.5f, 0xFFFFFFFF);
            P.line(c, px, y - 8f, px, y + 8f, 5.5f, 0xFFFFFFFF);
            g.ui.add(Game.B_GARAGE, xRight - 52f, y - 24f, xRight + 4f, y + 24f);
        }
    }

    void stars(Canvas c, float cx, float cy, float r, float gap, int have, int total) {
        float x0 = cx - (total - 1) * (2f * r + gap) / 2f;
        for (int i = 0; i < total; i++) {
            P.star(c, x0 + i * (2f * r + gap), cy, r, i < have ? 0xFFFFC107 : 0xFF3B4558);
        }
    }

    /** Fila con interruptor. */
    void toggle(Canvas c, int id, float l, float t, float r, float b, String label, String sub, boolean on) {
        boolean pr = g.ui.pressed == id;
        P.card(c, l, t, r, b, 16f, pr ? Painter.PANEL_HI : Painter.PANEL);
        P.outFit(c, label, l + 22f, sub == null ? (t + b) / 2f : t + (b - t) * 0.36f, 30f, r - l - 150f, 0xFFFFFFFF, Paint.Align.LEFT);
        if (sub != null) P.textFit(c, sub, l + 22f, t + (b - t) * 0.72f, 21f, r - l - 170f, 0xFFA9CCE3, Paint.Align.LEFT);
        float tw = 92f, th = 48f, tx = r - tw - 18f, ty = (t + b) / 2f - th / 2f;
        P.round(c, tx - 3f, ty - 3f, tx + tw + 3f, ty + th + 3f, th / 2f + 3f, Painter.INK);
        P.round(c, tx, ty, tx + tw, ty + th, th / 2f, on ? 0xFF3FD02E : 0xFF5C7C99);
        float kx = on ? tx + tw - th / 2f : tx + th / 2f;
        P.circle(c, kx, ty + th / 2f, th / 2f - 2f, Painter.INK);
        P.circle(c, kx, ty + th / 2f, th / 2f - 5f, 0xFFFFFFFF);
        g.ui.add(id, l, t, r, b);
    }

    void icon(Canvas c, int kind, float cx, float cy, float s, int color) {
        switch (kind) {
            case ICON_PLAY: {
                P.roundLine(c, cx - s * 0.42f, cy - s * 0.42f, cx + s * 0.42f, cy + s * 0.42f, s * 0.2f, s * 0.12f, color);
                P.arrow(c, cx + s * 0.04f, cy, s * 0.5f, true, color);
                break;
            }
            case ICON_PEOPLE: {
                int[] cols = {0xFFE53935, 0xFF1E88E5, 0xFF43A047, 0xFFFDD835};
                for (int i = 0; i < 4; i++) {
                    float x = cx + (i % 2 == 0 ? -1f : 1f) * s * 0.26f, y = cy + (i < 2 ? -1f : 1f) * s * 0.26f;
                    P.circle(c, x, y, s * 0.2f, cols[i]);
                    P.ring(c, x, y, s * 0.2f, s * 0.05f, 0xFFFFFFFF);
                }
                break;
            }
            case ICON_CAR: {
                c.save();
                c.translate(cx, cy);
                c.scale(s / 44f, s / 44f);
                P.car(c, 0f, 0f, 0f, color, 0, false);
                c.restore();
                break;
            }
            case ICON_GEAR: {
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4.0;
                    P.line(c, cx + (float) Math.cos(a) * s * 0.3f, cy + (float) Math.sin(a) * s * 0.3f,
                           cx + (float) Math.cos(a) * s * 0.48f, cy + (float) Math.sin(a) * s * 0.48f, s * 0.16f, color);
                }
                P.ring(c, cx, cy, s * 0.26f, s * 0.14f, color);
                break;
            }
            default: {                                  // bandera de cuadros
                float w = s * 0.8f, h = s * 0.55f, x0 = cx - w / 2f, y0 = cy - h / 2f;
                for (int r = 0; r < 3; r++) for (int k = 0; k < 4; k++) {
                    P.rect(c, x0 + k * w / 4f, y0 + r * h / 3f, x0 + (k + 1) * w / 4f, y0 + (r + 1) * h / 3f, ((r + k) & 1) == 0 ? 0xFFFFFFFF : 0xFF111111);
                }
                P.line(c, x0, y0, x0, y0 + h * 1.5f, s * 0.07f, 0xFFB0BEC5);
            }
        }
    }

    /** Tira de cuadros. */
    void checker(Canvas c, float x, float y, float w, float h, int cols) {
        float cw = w / cols;
        for (int r = 0; r < 2; r++) for (int k = 0; k < cols; k++) {
            P.rect(c, x + k * cw, y + r * h / 2f, x + (k + 1) * cw, y + (r + 1) * h / 2f, ((r + k) & 1) == 0 ? 0xFFF5F5F5 : 0xFF161B26);
        }
    }

    /** Escribe texto con saltos de linea automaticos. Devuelve el numero de lineas. */
    int wrap(Canvas c, String text, float x, float y, float maxW, float size, float lineH, int color, Paint.Align al) {
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int n = 0;
        for (int i = 0; i < words.length; i++) {
            String trial = line.length() == 0 ? words[i] : line + " " + words[i];
            if (line.length() > 0 && P.textW(trial, size) > maxW) {
                P.text(c, line.toString(), x, y + n * lineH, size, color, al);
                n++;
                line.setLength(0);
                line.append(words[i]);
            } else {
                line.setLength(0);
                line.append(trial);
            }
        }
        if (line.length() > 0) { P.text(c, line.toString(), x, y + n * lineH, size, color, al); n++; }
        return n;
    }

    /** Coloca el lienzo en el cuadrado de diseno de 720 x 720 centrado en el area segura. */
    void begin(Canvas c) {
        float x = Math.max(0f, (g.SW - 720f) / 2f), y = Math.max(0f, (g.SH - 720f) / 2f);
        c.save();
        c.translate(x, y);
        g.ui.ox = x;
        g.ui.oy = y;
    }

    void end(Canvas c) {
        c.restore();
        g.ui.ox = 0f;
        g.ui.oy = 0f;
    }

    static String ordinal(int pos) { return pos + "º"; }
}

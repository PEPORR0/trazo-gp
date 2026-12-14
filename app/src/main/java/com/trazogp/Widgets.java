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
        P.round(c, l, t + 5f, r, b + 5f, 18f, 0x55000000);
        P.round(c, l, t, r, b, 18f, color);
        P.roundLine(c, l + 1f, t + 1f, r - 1f, b - 1f, 17f, 2f, 0x26FFFFFF);
        P.round(c, l + 14f, t + 3f, r - 14f, t + 5f, 1f, 0x1CFFFFFF);
    }

    /** Cabecera: boton atras, titulo y monedas. */
    void header(Canvas c, String title, boolean showCoins) {
        boolean pr = g.ui.pressed == Game.B_BACK;
        P.round(c, 10f, 10f, 66f, 66f, 14f, pr ? 0xFF455A64 : 0xFF263238);
        P.arrow(c, 38f, 38f, 28f, false, 0xFFFFFFFF);
        g.ui.add(Game.B_BACK, 4f, 4f, 74f, 72f);
        P.title(c, title, 84f, 38f, 52f, 0xFFFFFFFF, Paint.Align.LEFT);
        if (showCoins) coins(c, 710f, 38f);
    }

    /** Monedas alineadas a la derecha en xRight. */
    void coins(Canvas c, float xRight, float y) {
        String s = String.valueOf(g.prog.coins);
        float w = P.textW(s, 30f) + 58f;
        P.round(c, xRight - w, y - 22f, xRight, y + 22f, 22f, 0xB40B1220);
        P.coin(c, xRight - w + 24f, y, 14f);
        P.text(c, s, xRight - 12f, y, 30f, 0xFFFFE082, Paint.Align.RIGHT);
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
        P.round(c, l, t + 3f, r, b + 3f, 16f, 0x44000000);
        P.round(c, l, t, r, b, 16f, pr ? 0xFF2B3A55 : 0xFF1E2A3F);
        P.roundLine(c, l + 1f, t + 1f, r - 1f, b - 1f, 15f, 1.6f, 0x22FFFFFF);
        P.text(c, label, l + 22f, sub == null ? (t + b) / 2f : t + (b - t) * 0.36f, 30f, 0xFFFFFFFF, Paint.Align.LEFT);
        if (sub != null) P.textFit(c, sub, l + 22f, t + (b - t) * 0.72f, 21f, r - l - 170f, 0xFF90A4AE, Paint.Align.LEFT);
        float tw = 92f, th = 48f, tx = r - tw - 18f, ty = (t + b) / 2f - th / 2f;
        P.round(c, tx, ty, tx + tw, ty + th, th / 2f, on ? 0xFF2E9E4A : 0xFF4A5568);
        float kx = on ? tx + tw - th / 2f : tx + th / 2f;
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

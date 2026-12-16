package com.trazogp;

import android.graphics.Canvas;
import android.graphics.Path;

/** Coches vistos desde arriba: 3 familias (monoplaza, GT, prototipo) con 12 modelos, sombreado y detalles. */
final class CarArt {
    private CarArt() {}

    // familia: 0 monoplaza, 1 GT, 2 prototipo
    private static final int[] FAM = {0, 1, 0, 0, 2, 1, 0, 1, 0, 2, 2, 2};
    private static final float[] LEN = {1.00f, 0.97f, 0.90f, 1.10f, 1.03f, 1.01f, 1.12f, 0.92f, 1.00f, 1.02f, 1.07f, 1.12f};
    private static final float[] WID = {1.00f, 1.12f, 0.95f, 0.88f, 0.98f, 1.02f, 0.94f, 0.98f, 1.10f, 1.03f, 1.06f, 1.00f};
    // franjas: 0 ninguna, 1 central, 2 doble, 3 morro/capo, 4 pareja ancha, 5 laterales
    private static final int[] STR = {1, 2, 0, 3, 1, 4, 5, 2, 2, 3, 2, 1};
    private static final int TIRE = 0xFF14161A, TREAD = 0xFF2A2F37, GLASS = 0xFF121821;

    private static final float[] OPEN = {19f, 0f, 16.4f, -1.9f, 11f, -2.9f, 7f, -5.4f, -1.5f, -7.4f, -11.5f, -6.6f, -17.2f, -4.4f,
        -17.2f, 4.4f, -11.5f, 6.6f, -1.5f, 7.4f, 7f, 5.4f, 11f, 2.9f, 16.4f, 1.9f};
    private static final float[] PROTO = {20.2f, 0f, 17f, -3f, 8f, -7f, -3f, -8.8f, -12f, -8.2f, -18.6f, -5.6f,
        -18.6f, 5.6f, -12f, 8.2f, -3f, 8.8f, 8f, 7f, 17f, 3f};

    private static final Path path = new Path();
    private static float ga = 1f;
    private static boolean outl;                              // pasada del contorno oscuro (dibujo animado)
    private static final float GROW = 1.7f;
    // ceno de cada coche: 0 neutro, + enfadado, - tranquilo
    private static final float[] BROW = {0.2f, 0.9f, 0f, 0.7f, -0.2f, 0.9f, 0.8f, 0.4f, 0.6f, 0.3f, 1.0f, 0.5f};

    static int lighten(int c, float t) {
        int r = (int) (((c >> 16) & 0xFF) + (255 - ((c >> 16) & 0xFF)) * t);
        int g = (int) (((c >> 8) & 0xFF) + (255 - ((c >> 8) & 0xFF)) * t);
        int b = (int) ((c & 0xFF) + (255 - (c & 0xFF)) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int a(int c) {
        if (ga >= 1f) return c;
        return ((int) ((c >>> 24) * ga) << 24) | (c & 0xFFFFFF);
    }

    private static void rr(Painter P, Canvas c, float l, float t, float r, float b, float rad, int color) {
        if (outl) {
            if (Math.min(r - l, b - t) < 3f) return;
            P.fill.setColor(a(Painter.INK));
            P.rf.set(l - GROW, t - GROW, r + GROW, b + GROW);
            c.drawRoundRect(P.rf, rad + GROW, rad + GROW, P.fill);
            return;
        }
        P.fill.setColor(a(color));
        P.rf.set(l, t, r, b);
        c.drawRoundRect(P.rf, rad, rad, P.fill);
    }

    private static void poly(Painter P, Canvas c, float[] pts, float sc, float dx, float dy, int color) {
        path.reset();
        for (int i = 0; i < pts.length; i += 2) {
            float x = pts[i] * sc + dx, y = pts[i + 1] * sc + dy;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
        if (outl) {
            if (sc < 0.9f) return;
            P.fill.setColor(a(Painter.INK));
            c.drawPath(path, P.fill);
            P.stroke.setColor(a(Painter.INK));
            P.stroke.setStrokeWidth(GROW * 2f);
            c.drawPath(path, P.stroke);
            return;
        }
        P.fill.setColor(a(color));
        c.drawPath(path, P.fill);
    }

    /** Sombra proyectada (se dibuja antes que todos los coches). */
    static void shadow(Painter P, Canvas c, float x, float y, float heading, int model) {
        model = Math.max(0, Math.min(Car.COUNT - 1, model));
        c.save();
        c.translate(x + 4.2f, y + 6.2f);
        c.rotate((float) Math.toDegrees(heading));
        c.scale(LEN[model], WID[model]);
        P.fill.setColor(0x16000000);
        P.rf.set(-23.5f, -14.6f, 23.5f, 14.6f);
        c.drawRoundRect(P.rf, 11f, 11f, P.fill);
        P.fill.setColor(0x24000000);
        P.rf.set(-21f, -12.4f, 21f, 12.4f);
        c.drawRoundRect(P.rf, 9f, 9f, P.fill);
        P.fill.setColor(0x30000000);
        P.rf.set(-19f, -10.2f, 19.5f, 10.2f);
        c.drawRoundRect(P.rf, 8f, 8f, P.fill);
        c.restore();
    }

    static void draw(Painter P, Canvas c, float x, float y, float heading, int color, int model, boolean ghost) {
        model = Math.max(0, Math.min(Car.COUNT - 1, model));
        ga = ghost ? 0.4f : 1f;
        c.save();
        c.translate(x, y);
        c.rotate((float) Math.toDegrees(heading));
        c.scale(LEN[model], WID[model]);
        for (int pass = 0; pass < 2; pass++) {
            outl = pass == 0;
            switch (FAM[model]) {
                case 0: open(P, c, color, STR[model]); break;
                case 1: gt(P, c, color, STR[model]); break;
                default: proto(P, c, color, STR[model]); break;
            }
        }
        outl = false;
        eyes(P, c, model);
        // brillo especular: la luz llega de arriba a la izquierda y no gira con el coche
        float ch = (float) Math.cos(heading), sh = (float) Math.sin(heading);
        float lx = -2.4f * ch - 3.6f * sh, ly = 2.4f * sh - 3.6f * ch;
        rr(P, c, -8.5f + lx, ly - 1.1f, 8.5f + lx, ly + 1.1f, 1.1f, 0x34FFFFFF);
        rr(P, c, -3f + lx * 1.15f, ly * 1.15f - 0.5f, 9f + lx * 1.15f, ly * 1.15f + 0.5f, 0.5f, 0x4CFFFFFF);
        c.restore();
        ga = 1f;
    }

    /** Ojos grandes y cejas: cada coche tiene su caracter. */
    private static void eyes(Painter P, Canvas c, int model) {
        int fam = FAM[model];
        float ex = fam == 0 ? 6.4f : (fam == 1 ? 5.6f : 10.6f);
        float ey = fam == 0 ? 3.1f : (fam == 1 ? 3.6f : 3.5f);
        float r = fam == 0 ? 3f : (fam == 1 ? 3.3f : 3f);
        float b = BROW[model];
        for (int s = -1; s <= 1; s += 2) {
            float y = s * ey;
            P.fill.setColor(a(Painter.INK));
            c.drawCircle(ex, y, r + 0.9f, P.fill);
            P.fill.setColor(a(0xFFFFFFFF));
            c.drawCircle(ex, y, r, P.fill);
            P.fill.setColor(a(0xFF1B2733));
            c.drawCircle(ex + r * 0.36f, y - s * r * 0.12f, r * 0.55f, P.fill);
            P.fill.setColor(a(0xFFFFFFFF));
            c.drawCircle(ex + r * 0.52f, y - s * r * 0.32f, r * 0.2f, P.fill);
            float bx = ex + r * 1.3f;
            P.stroke.setColor(a(Painter.INK));
            P.stroke.setStrokeWidth(1.5f);
            c.drawLine(bx - b * r * 0.5f, y - s * r * 0.85f, bx + b * r * 0.5f, y + s * r * 0.85f, P.stroke);
        }
    }

    private static void open(Painter P, Canvas c, int col, int stripe) {
        int dark = Painter.shade(col, 0.5f), mid = Painter.shade(col, 0.84f), hi = lighten(col, 0.30f);
        // ruedas
        rr(P, c, -15f, -12.9f, -6.2f, -7.1f, 1.9f, TIRE); rr(P, c, -15f, 7.1f, -6.2f, 12.9f, 1.9f, TIRE);
        rr(P, c, 6.8f, -11.9f, 14.6f, -6.7f, 1.8f, TIRE); rr(P, c, 6.8f, 6.7f, 14.6f, 11.9f, 1.8f, TIRE);
        rr(P, c, -13.6f, -11.3f, -7.6f, -8.7f, 1f, TREAD); rr(P, c, -13.6f, 8.7f, -7.6f, 11.3f, 1f, TREAD);
        rr(P, c, 8.2f, -10.4f, 13.2f, -8.2f, 1f, TREAD); rr(P, c, 8.2f, 8.2f, 13.2f, 10.4f, 1f, TREAD);
        // alerones
        rr(P, c, -22.2f, -10.6f, -17.4f, 10.6f, 1.2f, dark);
        rr(P, c, -21.6f, -10f, -18.6f, 10f, 1f, mid);
        rr(P, c, -22.8f, -11.3f, -16.6f, -9.7f, 0.8f, dark); rr(P, c, -22.8f, 9.7f, -16.6f, 11.3f, 0.8f, dark);
        rr(P, c, 16.2f, -10.8f, 20.8f, 10.8f, 1.2f, dark);
        rr(P, c, 17f, -10.2f, 19.8f, 10.2f, 1f, mid);
        rr(P, c, 15.6f, -11.5f, 21.4f, -9.9f, 0.8f, dark); rr(P, c, 15.6f, 9.9f, 21.4f, 11.5f, 0.8f, dark);
        // carroceria
        poly(P, c, OPEN, 1.05f, 0f, 0.5f, dark);
        poly(P, c, OPEN, 1f, 0f, 0f, mid);
        poly(P, c, OPEN, 0.66f, 0.9f, -1.6f, (hi & 0xFFFFFF) | 0xA0000000);
        rr(P, c, 2.5f, -6.4f, 6f, -4.7f, 0.8f, 0xFF15181D); rr(P, c, 2.5f, 4.7f, 6f, 6.4f, 0.8f, 0xFF15181D);
        switch (stripe) {
            case 1: rr(P, c, -17f, -1.1f, 17.6f, 1.1f, 0.6f, 0xFFF4F4F4); break;
            case 2: rr(P, c, -17f, -2.4f, 17f, -1.4f, 0.4f, 0xFFF4F4F4); rr(P, c, -17f, 1.4f, 17f, 2.4f, 0.4f, 0xFFF4F4F4); break;
            case 3: rr(P, c, 11.2f, -2.6f, 14.8f, 2.6f, 0.6f, 0xFFF4F4F4); rr(P, c, 7.8f, -4.3f, 9.2f, 4.3f, 0.5f, 0xFFF4F4F4); break;
            case 4: rr(P, c, -16f, -1.9f, 16f, -0.7f, 0.4f, 0xFFF4F4F4); rr(P, c, -16f, 0.7f, 16f, 1.9f, 0.4f, 0xFFF4F4F4); break;
            case 5: rr(P, c, -12f, -6.3f, 4f, -5.4f, 0.4f, 0xFFF4F4F4); rr(P, c, -12f, 5.4f, 4f, 6.3f, 0.4f, 0xFFF4F4F4);
                    rr(P, c, -17f, -0.7f, 17.6f, 0.7f, 0.4f, 0xFFF4F4F4); break;
            default: break;
        }
        rr(P, c, -10.6f, -2.5f, -2.2f, 2.5f, 1.8f, Painter.shade(col, 0.6f));
        rr(P, c, -10f, -1.8f, -3f, -0.5f, 0.8f, 0x44FFFFFF);
        rr(P, c, -3.4f, -3.5f, 4.8f, 3.5f, 3.3f, 0xFF0F1216);
        P.fill.setColor(a(0xFFF5F5F5));
        c.drawCircle(0.6f, 0f, 2.5f, P.fill);
        rr(P, c, -1.5f, -0.5f, 2.6f, 0.5f, 0.3f, col);
        rr(P, c, 1.9f, -1.5f, 3.2f, 1.5f, 0.6f, 0xFF1B2733);
    }

    private static void gt(Painter P, Canvas c, int col, int stripe) {
        int dark = Painter.shade(col, 0.5f), mid = Painter.shade(col, 0.84f), hi = lighten(col, 0.22f);
        rr(P, c, -15f, -11f, -6.8f, 11f, 2f, TIRE);                         // ruedas asomando
        rr(P, c, 7.2f, -10.8f, 15f, 10.8f, 2f, TIRE);
        rr(P, c, -20.8f, -9.4f, -17.6f, 9.4f, 0.9f, dark);                  // alerón
        rr(P, c, -20.2f, -10.1f, 20.4f, 10.1f, 8.4f, dark);
        rr(P, c, -19.6f, -9.5f, 19.8f, 9.5f, 8f, mid);
        rr(P, c, 5.6f, -7.8f, 18.6f, 7.8f, 5.8f, (hi & 0xFFFFFF) | 0xA0000000);        // capó
        rr(P, c, -18.6f, -7.4f, -8.6f, 7.4f, 4.4f, (hi & 0xFFFFFF) | 0x80000000);       // maletero
        switch (stripe) {
            case 1: rr(P, c, -19.6f, -1f, 19.8f, 1f, 0.5f, 0xFFF4F4F4); break;
            case 2: rr(P, c, -19.6f, -2.5f, 19.8f, -1.4f, 0.3f, 0xFFF4F4F4); rr(P, c, -19.6f, 1.4f, 19.8f, 2.5f, 0.3f, 0xFFF4F4F4); break;
            case 3: rr(P, c, 5f, -2.6f, 19.6f, -1.4f, 0.3f, 0xFFF4F4F4); rr(P, c, 5f, 1.4f, 19.6f, 2.6f, 0.3f, 0xFFF4F4F4); break;
            case 4: rr(P, c, -19.6f, -3.3f, 19.8f, -1.2f, 0.4f, 0xFFF4F4F4); rr(P, c, -19.6f, 1.2f, 19.8f, 3.3f, 0.4f, 0xFFF4F4F4); break;
            case 5: rr(P, c, -15f, -9f, 12f, -7.9f, 0.3f, 0xFFF4F4F4); rr(P, c, -15f, 7.9f, 12f, 9f, 0.3f, 0xFFF4F4F4); break;
            default: break;
        }
        rr(P, c, -9.8f, -6.6f, 8.4f, 6.6f, 4.4f, GLASS);                    // cristales
        rr(P, c, -6.9f, -5.3f, 3.4f, 5.3f, 3.2f, Painter.shade(col, 0.95f));     // techo
        rr(P, c, -5.9f, -4.5f, -0.6f, -1.3f, 2f, 0x30FFFFFF);
        if (stripe == 1) rr(P, c, -6.9f, -1f, 3.4f, 1f, 0.5f, 0xFFF4F4F4);
        if (stripe == 2) { rr(P, c, -6.9f, -2.5f, 3.4f, -1.4f, 0.3f, 0xFFF4F4F4); rr(P, c, -6.9f, 1.4f, 3.4f, 2.5f, 0.3f, 0xFFF4F4F4); }
        if (stripe == 4) { rr(P, c, -6.9f, -3.3f, 3.4f, -1.2f, 0.4f, 0xFFF4F4F4); rr(P, c, -6.9f, 1.2f, 3.4f, 3.3f, 0.4f, 0xFFF4F4F4); }
        rr(P, c, 4.4f, -5.6f, 6.9f, -2.2f, 1f, 0x30FFFFFF);                  // reflejo del parabrisas
        rr(P, c, 17.4f, -7.8f, 19.6f, -4.9f, 1f, 0xFFFFF4B0); rr(P, c, 17.4f, 4.9f, 19.6f, 7.8f, 1f, 0xFFFFF4B0);
        rr(P, c, -19.9f, -7.9f, -18.3f, -4.6f, 0.6f, 0xFFFF1744); rr(P, c, -19.9f, 4.6f, -18.3f, 7.9f, 0.6f, 0xFFFF1744);
        rr(P, c, 5.4f, -11.2f, 7.6f, -9.4f, 0.7f, dark); rr(P, c, 5.4f, 9.4f, 7.6f, 11.2f, 0.7f, dark);   // retrovisores
    }

    private static void proto(Painter P, Canvas c, int col, int stripe) {
        int dark = Painter.shade(col, 0.5f), mid = Painter.shade(col, 0.84f), hi = lighten(col, 0.30f);
        rr(P, c, -15f, -11.6f, -6.4f, 11.6f, 2.2f, TIRE);
        rr(P, c, 7.4f, -10.6f, 14.8f, 10.6f, 2.2f, TIRE);
        rr(P, c, -22.2f, -10.2f, -18.2f, 10.2f, 1.1f, dark);                // alerón con pilón
        rr(P, c, -21.6f, -9.6f, -18.8f, 9.6f, 0.9f, mid);
        rr(P, c, -19f, -1.3f, -13.6f, 1.3f, 0.6f, dark);
        rr(P, c, 17.8f, -7.6f, 21.4f, 7.6f, 1.2f, dark);                    // splitter
        poly(P, c, PROTO, 1.04f, 0f, 0.5f, dark);
        poly(P, c, PROTO, 1f, 0f, 0f, mid);
        poly(P, c, PROTO, 0.66f, 0.9f, -1.8f, (hi & 0xFFFFFF) | 0xA0000000);
        rr(P, c, -8.4f, -8.4f, -2.6f, -6.4f, 0.9f, 0xFF12151A); rr(P, c, -8.4f, 6.4f, -2.6f, 8.4f, 0.9f, 0xFF12151A);
        switch (stripe) {
            case 1: rr(P, c, -18.6f, -1.2f, 20f, 1.2f, 0.6f, 0xFFF4F4F4); break;
            case 2: rr(P, c, -18.6f, -2.6f, 20f, -1.5f, 0.4f, 0xFFF4F4F4); rr(P, c, -18.6f, 1.5f, 20f, 2.6f, 0.4f, 0xFFF4F4F4); break;
            case 3: rr(P, c, 8f, -3.2f, 20f, -2f, 0.4f, 0xFFF4F4F4); rr(P, c, 8f, 2f, 20f, 3.2f, 0.4f, 0xFFF4F4F4); break;
            default: break;
        }
        rr(P, c, -6.8f, -3.9f, 7f, 3.9f, 3.9f, GLASS);                      // cupula
        rr(P, c, -4.8f, -3.1f, 2.6f, -0.9f, 2f, 0x38FFFFFF);
        rr(P, c, 14.4f, -4.6f, 16.6f, -2.6f, 0.8f, 0xFFFFF4B0); rr(P, c, 14.4f, 2.6f, 16.6f, 4.6f, 0.8f, 0xFFFFF4B0);
        rr(P, c, -19f, -4.9f, -17.9f, 4.9f, 0.5f, 0xFFFF1744);
    }
}

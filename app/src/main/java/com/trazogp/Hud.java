package com.trazogp;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Elementos sobre la pista: tubos de turbo, marcadores, cuenta atras y barras de la fase de dibujo. */
final class Hud {
    static final int PANEL = 0xB40B1220;
    static final int[] POS_COLOR = {0xFFFFC107, 0xFFCFD8DC, 0xFFFF8A50, 0xFF90A4AE};

    private final Game g;
    private final Painter P;

    Hud(Game g) {
        this.g = g;
        this.P = g.P;
    }

    // ------------------------------------------------------------------ piezas

    /** Tubo de nitro (cristal con liquido). level 0..1. */
    void tube(Canvas c, float x, float y, float w, float h, float level, boolean active, boolean skid, int accent, boolean dim) {
        float rad = w / 2f;
        if (active) P.round(c, x - 7f, y - 7f, x + w + 7f, y + h + 7f, rad + 7f, skid ? 0x55EF5350 : 0x55FFB300);
        P.round(c, x, y, x + w, y + h, rad, 0xCC0B1220);
        float pad = 5f;
        float lh = (h - 2f * pad) * Math.max(0f, Math.min(1f, level));
        if (lh > 1f) {
            int col;
            if (skid) col = 0xFFEF5350;
            else if (active) col = 0xFFFFB300;
            else if (level >= 0.985f) col = 0xFF00E5FF;
            else col = 0xFF29B6F6;
            if (dim) col = 0xFF607D8B;
            P.round(c, x + pad, y + h - pad - lh, x + w - pad, y + h - pad, Math.min(rad - pad, lh / 2f), col);
            P.round(c, x + pad + 4f, y + h - pad - lh + 3f, x + pad + 9f, y + h - pad - 3f, 2.5f, 0x44FFFFFF);
        }
        for (int i = 1; i <= 3; i++) {                                       // marcas 25 / 50 / 75 %
            float ty = y + h - pad - (h - 2f * pad) * (i / 4f);
            P.line(c, x + w - pad - 9f, ty, x + w - pad - 1f, ty, 2f, 0x99FFFFFF);
        }
        P.roundLine(c, x, y, x + w, y + h, rad, 3f, accent);
    }

    /** Insignia redonda con una letra (tecla). */
    void badge(Canvas c, float cx, float cy, float r, int accent, String s) {
        P.circle(c, cx, cy, r, 0xFF0B1220);
        P.ring(c, cx, cy, r - 1.5f, 3f, accent);
        P.text(c, s, cx, cy, r * 1.15f, 0xFFFFFFFF, Paint.Align.CENTER);
    }

    void pauseButton(Canvas c, float cx, float cy, float r) {
        boolean pr = g.ui.pressed == Game.B_PAUSE;
        P.circle(c, cx, cy, r, pr ? 0xFF37474F : 0xCC0B1220);
        P.ring(c, cx, cy, r - 1.5f, 2.5f, 0xFFB0BEC5);
        P.round(c, cx - r * 0.34f, cy - r * 0.38f, cx - r * 0.1f, cy + r * 0.38f, 2f, 0xFFFFFFFF);
        P.round(c, cx + r * 0.1f, cy - r * 0.38f, cx + r * 0.34f, cy + r * 0.38f, 2f, 0xFFFFFFFF);
        g.ui.add(Game.B_PAUSE, cx - r - 6f, cy - r - 6f, cx + r + 6f, cy + r + 6f);
    }

    // ------------------------------------------------------------------ carrera: un jugador

    void race1(Canvas c, Race r) {
        float sw = g.SW, sh = g.SH;
        Race.Racer pl = r.racers[Race.PLAYER];
        int pos = r.positionOf(Race.PLAYER);
        P.round(c, 8f, 8f, sw - 8f, 66f, 16f, PANEL);
        P.text(c, pos + "º", 24f, 37f, 44f, POS_COLOR[Math.min(3, pos - 1)], Paint.Align.LEFT);
        float pw = P.textW(pos + "º", 44f);
        P.text(c, "de " + r.racers.length, 24f + pw + 8f, 41f, 22f, 0xFFB0BEC5, Paint.Align.LEFT);
        P.text(c, "VUELTA " + r.lapOf(Race.PLAYER) + "/" + r.laps, sw * 0.5f - 20f, 37f, 28f, 0xFFFFFFFF, Paint.Align.CENTER);
        P.text(c, g.fmtTime(pl.finish >= 0f ? pl.finish : r.time), sw - 92f, 37f, 28f, 0xFFFFFFFF, Paint.Align.RIGHT);
        pauseButton(c, sw - 42f, 37f, 24f);

        float th = 190f, tw = 44f;
        float tx = sw - tw - 24f, ty = sh * 0.5f - th * 0.5f + 20f;
        tube(c, tx, ty, tw, th, pl.tank, pl.active, pl.skid, pl.color, pl.finish >= 0f);
        P.shadowText(c, "TURBO", tx + tw * 0.5f, ty - 14f, 19f, 0xFFFFFFFF, Paint.Align.CENTER);
        if (pl.auto) P.shadowText(c, "AUTO", tx + tw * 0.5f, ty + th + 16f, 19f, 0xFF80DEEA, Paint.Align.CENTER);
        else if (pl.tank >= 0.985f && !pl.active && r.time > 0.5f) P.shadowText(c, "¡LLENO!", tx + tw * 0.5f, ty + th + 16f, 19f, 0xFF00E5FF, Paint.Align.CENTER);
        if (pl.skid) P.shadowText(c, "¡DERRAPE!", sw * 0.5f - 20f, 98f, 30f, 0xFFFF7043, Paint.Align.CENTER);
        if (g.hintT < 7f && pl.finish < 0f && !pl.auto) {
            int a = (int) (255f * Math.min(1f, (7f - g.hintT)));
            P.shadowText(c, "Mantén pulsado para el TURBO", sw * 0.5f - 30f, sh - 24f, 24f, (a << 24) | 0xFFFFFF, Paint.Align.CENTER);
        }
        if (pl.finish >= 0f) {
            P.shadowText(c, "¡META!", sw * 0.5f - 20f, sh * 0.5f, 84f, 0xFFFFFFFF, Paint.Align.CENTER);
        }
    }

    // ------------------------------------------------------------------ carrera: local

    void raceMP(Canvas c, Race r, Match m) {
        float sw = g.SW, sh = g.SH;
        float tw = 44f, th = 112f;
        for (int p = 0; p < m.players; p++) {
            Race.Racer k = r.racers[p];
            boolean left = (p % 2 == 0), top = p < 2;
            float py0 = top ? 4f : sh - 4f - (th + 12f);
            if (left) P.round(c, 4f, py0, 4f + 168f, py0 + th + 12f, 16f, PANEL);
            else P.round(c, sw - 4f - 168f, py0, sw - 4f, py0 + th + 12f, 16f, PANEL);
            float tx = left ? 12f : sw - 12f - tw;
            float ty = top ? 10f : sh - 10f - th;
            tube(c, tx, ty, tw, th, k.tank, k.active, k.skid, k.color, k.finish >= 0f);
            float ix = left ? tx + tw + 10f : tx - 10f;
            Paint.Align al = left ? Paint.Align.LEFT : Paint.Align.RIGHT;
            float bx = left ? ix + 17f : ix - 17f;
            badge(c, bx, ty + 19f, 17f, k.color, String.valueOf(Match.KEYS[p]));
            P.text(c, m.name(p), ix, ty + 54f, 22f, k.color, al);
            if (k.finish >= 0f) P.text(c, r.positionOf(p) + "º", ix, ty + 84f, 32f, POS_COLOR[Math.min(3, r.positionOf(p) - 1)], al);
            else if (k.skid) P.text(c, "¡DERRAPE!", ix, ty + 84f, 20f, 0xFFFF7043, al);
            else P.text(c, "V" + r.lapOf(p) + "/" + r.laps, ix, ty + 84f, 22f, 0xFFB0BEC5, al);
        }
        // marcador central: vuelta, tiempo y orden
        float cx = sw * 0.5f;
        P.round(c, cx - 150f, 6f, cx + 150f, 104f, 18f, PANEL);
        int lead = r.order()[0];
        P.text(c, "VUELTA " + r.lapOf(lead) + "/" + r.laps + "   " + g.fmtTime(r.time), cx, 26f, 26f, 0xFFFFFFFF, Paint.Align.CENTER);
        int n = m.players;
        float cw = 54f, gap = 8f, total = n * cw + (n - 1) * gap;
        float x0 = cx - total / 2f;
        for (int i = 0; i < n; i++) {
            int p = r.order()[i];
            Race.Racer k = r.racers[p];
            float l = x0 + i * (cw + gap);
            P.round(c, l, 50f, l + cw, 96f, 12f, k.color);
            P.roundLine(c, l, 50f, l + cw, 96f, 12f, 2f, 0xCC0B1220);
            P.text(c, String.valueOf(i + 1), l + cw / 2f, 74f, 30f, (k.color == 0xFFFDD835) ? 0xFF222222 : 0xFFFFFFFF, Paint.Align.CENTER);
        }
        pauseButton(c, cx, sh - 38f, 25f);
        if (g.hintT < 6f) {
            int a = (int) (255f * Math.min(1f, (6f - g.hintT)));
            P.shadowText(c, "Cada uno: su tubo o su tecla", cx, sh - 78f, 22f, (a << 24) | 0xFFFFFF, Paint.Align.CENTER);
        }
    }

    // ------------------------------------------------------------------ cuenta atras

    void countdown(Canvas c, float t) {
        float cx = g.SW * 0.5f, cy = g.SH * 0.5f;
        int step = (int) Math.floor(t);
        float f = t - step;
        // semaforo
        float lx = cx - 70f, ly = cy - 150f;
        if (g.state == Game.S_COUNT) {
            P.round(c, cx - 112f, ly - 32f, cx + 112f, ly + 32f, 20f, PANEL);
            for (int i = 0; i < 3; i++) {
                int col = t >= 3f ? 0xFF43A047 : (step >= i ? 0xFFE53935 : 0xFF37474F);
                P.circle(c, lx + i * 70f, ly, 22f, col);
            }
        }
        String s = t >= 3f ? "¡YA!" : String.valueOf(3 - step);
        float size = 150f * (1f + 0.35f * (1f - f));
        int a = (int) (255f * Math.max(0f, Math.min(1f, 1.4f - f)));
        int col = t >= 3f ? 0x69F0AE : 0xFFFFFF;
        P.shadowText(c, s, cx, cy, t >= 3f ? 130f : size, (a << 24) | col, Paint.Align.CENTER);
    }

    // ------------------------------------------------------------------ fase de dibujo

    void drawUi(Canvas c) {
        float sw = g.SW, sh = g.SH;
        Drawing d = g.drawing;
        P.rect(c, 0f, 0f, sw, 70f, 0xC80B1220);
        P.rect(c, 0f, sh - 112f, sw, sh, 0xC80B1220);

        // arriba: volver, titulo y borrar
        boolean prb = g.ui.pressed == Game.B_BACK;
        P.round(c, 10f, 9f, 66f, 61f, 14f, prb ? 0xFF455A64 : 0xFF263238);
        P.arrow(c, 38f, 35f, 26f, false, 0xFFFFFFFF);
        g.ui.add(Game.B_BACK, 6f, 4f, 72f, 66f);

        if (g.mp) {
            int p = g.match.current;
            P.circle(c, 96f, 26f, 11f, Match.COLORS[p]);
            P.text(c, "Jugador " + (p + 1) + " · " + Match.NAMES[p], 116f, 26f, 28f, 0xFFFFFFFF, Paint.Align.LEFT);
            P.text(c, "Sales en la casilla " + (g.match.slotOf(p) + 1) + " de " + g.match.players, 84f, 53f, 21f, 0xFFB0BEC5, Paint.Align.LEFT);
        } else {
            P.text(c, g.track.name, 84f, 26f, 30f, 0xFFFFFFFF, Paint.Align.LEFT);
            String sub = g.line != null ? "Vuelta ideal: " + g.fmtLap(g.line.lapTime) : "Dibuja una vuelta completa";
            P.text(c, sub, 84f, 53f, 22f, g.line != null ? 0xFF69F0AE : 0xFFB0BEC5, Paint.Align.LEFT);
        }
        boolean hasStroke = d != null && d.n > 1;
        button(c, Game.B_CLEAR, sw - 168f, 10f, sw - 10f, 60f, "BORRAR", hasStroke ? 0xFFEF6C00 : 0xFF37474F, 24f);

        // abajo: avance y boton principal
        float fr = d == null ? 0f : (g.line != null ? 1f : d.fraction());
        P.round(c, 20f, sh - 104f, sw - 20f, sh - 96f, 4f, 0x55FFFFFF);
        if (fr > 0.01f) P.round(c, 20f, sh - 104f, 20f + (sw - 40f) * fr, sh - 96f, 4f, g.line != null ? 0xFF69F0AE : 0xFFFFCA28);
        String go = g.mp ? (g.match.current + 1 < g.match.players ? "CONFIRMAR" : "CONFIRMAR Y CORRER") : "¡CORRER!";
        boolean ok = g.line != null;
        float bw = Math.min(sw - 60f, 420f);
        button(c, Game.B_GO, sw * 0.5f - bw * 0.5f, sh - 88f, sw * 0.5f + bw * 0.5f, sh - 14f,
               ok ? go : (hasStroke ? "Cierra la vuelta" : "Dibuja la vuelta"), ok ? 0xFF2E9E4A : 0xFF455A64, 32f);

        // ayuda inicial: anillo en el coche
        if (d != null && d.n <= 1 && !g.stroking) {
            float scx = g.dx(g.scene.screenX(d.startX(), d.startY())), scy = g.dy(g.scene.screenY(d.startX(), d.startY()));
            float pulse = 0.5f + 0.5f * (float) Math.sin(g.clock * 5f);
            P.ring(c, scx, scy, 34f + 10f * pulse, 4f, ((int) (200f * (1f - pulse * 0.4f)) << 24) | 0xFFFFFF);
            P.shadowText(c, "Toca tu coche y arrastra", sw * 0.5f, sh - 132f, 28f, 0xFFFFFFFF, Paint.Align.CENTER);
        }
        if (g.msgT > 0f && g.msg != null) {
            float a = Math.min(1f, g.msgT * 2f);
            float mw = Math.min(sw - 40f, P.textW(g.msg, 26f) + 44f);
            P.round(c, sw * 0.5f - mw * 0.5f, sh * 0.5f - 34f, sw * 0.5f + mw * 0.5f, sh * 0.5f + 34f, 18f, ((int) (230f * a) << 24) | 0x1A2438);
            P.textFit(c, g.msg, sw * 0.5f, sh * 0.5f, 26f, mw - 24f, ((int) (255f * a) << 24) | 0xFFFFFF, Paint.Align.CENTER);
        }
    }

    // ------------------------------------------------------------------ boton generico

    void button(Canvas c, int id, float l, float t, float r, float b, String label, int color, float size) {
        boolean pr = g.ui.pressed == id;
        float d = pr ? 2f : 0f;
        P.round(c, l, t + 4f, r, b + 4f, 14f, 0x55000000);
        P.round(c, l, t + d, r, b + d, 14f, pr ? Painter.shade(color, 0.8f) : color);
        P.round(c, l + 3f, t + d + 3f, r - 3f, t + d + (b - t) * 0.45f, 11f, 0x22FFFFFF);
        P.textFit(c, label, (l + r) / 2f, (t + b) / 2f + d, size, (r - l) - 20f, 0xFFFFFFFF, Paint.Align.CENTER);
        g.ui.add(id, l, t, r, b);
    }
}

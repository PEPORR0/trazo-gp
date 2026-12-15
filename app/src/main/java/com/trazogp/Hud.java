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

    /** Tubo de nitro: cristal con marco metalico, liquido con brillo, burbujas, llamas al usarlo y pulso al estar lleno. */
    void tube(Canvas c, float x, float y, float w, float h, float level, boolean active, boolean skid, int accent, boolean dim) {
        float rad = w / 2f, clk = g.clock;
        level = Math.max(0f, Math.min(1f, level));
        boolean full = level >= 0.985f && !active && !dim;
        if (active || full) {                                                    // halo exterior
            float pulse = 0.55f + 0.45f * (float) Math.sin(clk * (active ? 18f : 5f));
            int gc = skid ? 0xEF5350 : (active ? 0xFFB300 : 0x00E5FF);
            for (int i = 3; i >= 1; i--) {
                int al = (int) ((active ? 78f : 52f) * (0.45f + 0.55f * pulse) / i);
                P.round(c, x - 3f - i * 4f, y - 3f - i * 4f, x + w + 3f + i * 4f, y + h + 3f + i * 4f, rad + 3f + i * 4f, (al << 24) | gc);
            }
        }
        P.round(c, x - 4f, y - 4f, x + w + 4f, y + h + 4f, rad + 4f, 0xFF2E3644);         // marco metalico
        P.roundLine(c, x - 4f, y - 4f, x + w + 4f, y + h + 4f, rad + 4f, 3f, accent);
        P.roundLine(c, x - 1.5f, y - 1.5f, x + w + 1.5f, y + h + 1.5f, rad + 1.5f, 1.4f, 0xFF6E7B90);
        P.round(c, x, y, x + w, y + h, rad, 0xFF070C15);                                 // cristal
        float pad = 5f, inner = h - 2f * pad, lh = inner * level;
        if (lh > 1f) {
            float lx0 = x + pad, lx1 = x + w - pad, ly1 = y + h - pad, ly0 = ly1 - lh;
            int base = dim ? 0xFF607D8B : skid ? 0xFFE53935 : active ? 0xFFFF9800 : full ? 0xFF00BCD4 : 0xFF1E88E5;
            float r2 = Math.min(rad - pad, lh / 2f);
            P.round(c, lx0, ly0, lx1, ly1, r2, Painter.shade(base, 0.62f));
            P.round(c, lx0 + 2.5f, ly0 + 1.5f, lx1 - 5f, ly1 - 2f, Math.max(1f, r2 - 2.5f), base);
            P.round(c, lx0 + 4.5f, ly0 + 3f, lx0 + 9.5f, ly1 - 5f, 2.5f, 0x55FFFFFF);
            P.round(c, lx0 + 0.5f, ly0, lx1 - 0.5f, ly0 + Math.min(5f, lh), 2.5f, CarArt.lighten(base, 0.5f));
            for (int i = 0; i < 3; i++) {                                                // burbujas
                float tt = (clk * (0.30f + 0.11f * i) + i * 0.37f) % 1f;
                float by = ly1 - 4f - tt * (lh - 6f);
                if (by > ly0 + 4f) P.circle(c, lx0 + (lx1 - lx0) * (0.28f + 0.22f * i), by, 1.3f + 0.5f * i, 0x66FFFFFF);
            }
            if (active) {                                                                // llamas sobre el liquido
                for (int i = 0; i < 3; i++) {
                    float fx = lx0 + (lx1 - lx0) * (0.2f + 0.3f * i);
                    float fh = 6f + 7f * (0.5f + 0.5f * (float) Math.sin(clk * 21f + i * 2.1f));
                    P.round(c, fx - 2.6f, Math.max(y + 2f, ly0 - fh), fx + 2.6f, ly0 + 2f, 2.6f, 0xCCFFEB3B);
                }
            }
        }
        P.bolt(c, x + w / 2f, y + h / 2f, w * 0.78f, full ? 0x66FFFFFF : 0x16FFFFFF);
        for (int i = 1; i <= 3; i++) {                                                   // marcas 25 / 50 / 75 %
            float ty = y + h - pad - inner * (i / 4f);
            P.line(c, x + w - pad - 9f, ty, x + w - pad - 1f, ty, 2f, 0xAAFFFFFF);
        }
        P.round(c, x + 3.5f, y + rad * 0.7f, x + 6.5f, y + h - rad * 0.7f, 1.5f, 0x22FFFFFF);   // reflejo del cristal
        P.round(c, x - 6f, y - 3f, x + w + 6f, y + 4f, 3f, 0xFF4A5568);                   // tapas
        P.round(c, x - 6f, y + h - 4f, x + w + 6f, y + h + 3f, 3f, 0xFF4A5568);
        P.round(c, x - 5f, y - 2.5f, x + w + 5f, y - 0.5f, 1f, 0x44FFFFFF);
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

    private static String tagText(int tag, boolean shortForm) {
        switch (tag) {
            case Race.TAG_PERFECT: return shortForm ? "¡PERFECTA!" : "¡SALIDA PERFECTA!";
            case Race.TAG_FALSE: return shortForm ? "¡EN FALSO!" : "¡SALIDA EN FALSO!";
            case Race.TAG_PAD: return shortForm ? "¡FRANJA!" : "¡FRANJA TURBO!";
            case Race.TAG_OIL: return "¡ACEITE!";
            case Race.TAG_DRAFT: return "REBUFO";
            default: return null;
        }
    }

    private static int tagColor(int tag) {
        switch (tag) {
            case Race.TAG_PERFECT: case Race.TAG_PAD: return 0xFF69F0AE;
            case Race.TAG_FALSE: return 0xFFFF5252;
            case Race.TAG_OIL: return 0xFFB0BEC5;
            default: return 0xFF80DEEA;
        }
    }

    // ------------------------------------------------------------------ carrera: un jugador

    void race1(Canvas c, Race r) {
        float sw = g.SW, sh = g.SH;
        Race.Racer pl = r.racers[Race.PLAYER];
        int pos = r.positionOf(Race.PLAYER);
        P.round(c, 8f, 8f, sw - 8f, 66f, 16f, PANEL);
        P.title(c, pos + "º", 24f, 37f, 58f, POS_COLOR[Math.min(3, pos - 1)], Paint.Align.LEFT);
        float pw = P.titleW(pos + "º", 58f);
        P.text(c, "de " + r.racers.length, 24f + pw + 8f, 42f, 22f, 0xFFB0BEC5, Paint.Align.LEFT);
        P.text(c, "VUELTA " + r.lapOf(Race.PLAYER) + "/" + r.laps, sw * 0.5f - 20f, 37f, 28f, 0xFFFFFFFF, Paint.Align.CENTER);
        P.text(c, g.fmtTime(pl.finish >= 0f ? pl.finish : r.time), sw - 92f, 37f, 28f, 0xFFFFFFFF, Paint.Align.RIGHT);
        pauseButton(c, sw - 42f, 37f, 24f);

        float th = 190f, tw = 46f;
        float tx = sw - tw - 36f, ty = sh * 0.5f - th * 0.5f + 20f;
        tube(c, tx, ty, tw, th, pl.tank, pl.active, pl.skid, pl.color, pl.finish >= 0f);
        P.title(c, "TURBO", tx + tw * 0.5f, ty - 18f, 28f, 0xFFFFFFFF, Paint.Align.CENTER);
        if (pl.auto) P.shadowText(c, "AUTO", tx + tw * 0.5f, ty + th + 16f, 19f, 0xFF80DEEA, Paint.Align.CENTER);
        else if (pl.tank >= 0.985f && !pl.active && r.time > 0.5f) P.shadowText(c, "¡LLENO!", tx + tw * 0.5f, ty + th + 16f, 19f, 0xFF00E5FF, Paint.Align.CENTER);
        if (pl.skid) P.shadowText(c, "¡DERRAPE!", sw * 0.5f - 20f, 98f, 30f, 0xFFFF7043, Paint.Align.CENTER);
        String tg = pl.tagT > 0f ? tagText(pl.tag, false) : null;
        if (tg != null) {
            int a = (int) (255f * Math.min(1f, pl.tagT * 3f));
            P.shadowText(c, tg, sw * 0.5f - 20f, pl.skid ? 134f : 98f, 30f, (a << 24) | (tagColor(pl.tag) & 0xFFFFFF), Paint.Align.CENTER);
        }
        if (g.hintT < 7f && pl.finish < 0f && !pl.auto) {
            int a = (int) (255f * Math.min(1f, (7f - g.hintT)));
            P.shadowText(c, "Mantén pulsado para el TURBO", sw * 0.5f - 30f, sh - 24f, 24f, (a << 24) | 0xFFFFFF, Paint.Align.CENTER);
        }
        if (pl.finish >= 0f) {
            P.title(c, "¡META!", sw * 0.5f - 20f, sh * 0.5f, 120f, 0xFFFFFFFF, Paint.Align.CENTER);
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
            else if (k.tagT > 0f && tagText(k.tag, true) != null) P.textFit(c, tagText(k.tag, true), ix, ty + 84f, 20f, 92f, tagColor(k.tag), al);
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
        if (g.state == Game.S_COUNT && t < 3f && Rules.on(g.prog.rules, Rules.LAUNCH)) {
            P.shadowText(c, "¡Turbo justo al ponerse en VERDE!", cx, cy + 120f, 28f, 0xFFFFE082, Paint.Align.CENTER);
            P.shadowText(c, "Si pulsas antes, calas", cx, cy + 154f, 22f, 0xFFFFFFFF, Paint.Align.CENTER);
        }
        String s = t >= 3f ? "¡YA!" : String.valueOf(3 - step);
        float size = 190f * (1f + 0.35f * (1f - f));
        int a = (int) (255f * Math.max(0f, Math.min(1f, 1.4f - f)));
        int col = t >= 3f ? 0x69F0AE : 0xFFFFFF;
        P.title(c, s, cx, cy, t >= 3f ? 170f : size, (a << 24) | col, Paint.Align.CENTER);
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

        boolean timed = g.mp && g.drawLimit > 0f;
        float pillL = sw - 168f - 8f - 108f;
        if (g.mp) {
            int p = g.match.current;
            P.circle(c, 96f, 26f, 11f, Match.COLORS[p]);
            P.textFit(c, "Jugador " + (p + 1) + " · " + g.match.name(p), 116f, 26f, 28f, (timed ? pillL : sw - 176f) - 124f, 0xFFFFFFFF, Paint.Align.LEFT);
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

        if (timed) drawClock(c, sw, pillL);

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

    /** Reloj de dibujo del modo local: pastilla con los segundos y barra que se acorta bajo la cabecera. */
    private void drawClock(Canvas c, float sw, float pillL) {
        float frac = Math.max(0f, Math.min(1f, g.drawT / g.drawLimit));
        boolean up = g.timeUpT > 0f;
        boolean urgent = !up && g.drawT <= 5f;
        int col = frac > 0.5f ? 0xFF69F0AE : (frac > 0.25f ? 0xFFFFCA28 : 0xFFFF5252);
        boolean blink = urgent && ((int) (g.clock * 5f) & 1) == 0;
        P.round(c, pillL, 10f, pillL + 108f, 60f, 15f, blink ? 0xFF7F1D1D : 0xFF263238);
        P.roundLine(c, pillL, 10f, pillL + 108f, 60f, 15f, 2.5f, col);
        float ix = pillL + 25f, iy = 35f;
        P.ring(c, ix, iy, 12f, 3f, col);
        P.line(c, ix, iy, ix, iy - 8f, 2.6f, col);
        P.line(c, ix, iy, ix + 6f, iy + 3f, 2.6f, col);
        P.rect(c, ix - 3f, 18f, ix + 3f, 21f, col);
        int secs = up ? 0 : (int) Math.ceil(g.drawT);
        P.text(c, secs + " s", pillL + 70f, 36f, 30f, 0xFFFFFFFF, Paint.Align.CENTER);
        P.rect(c, 0f, 70f, sw, 77f, 0x77000000);
        P.rect(c, 0f, 70f, sw * frac, 77f, col);
        if (up) {
            float cy = g.SH * 0.5f;
            P.rect(c, 0f, cy - 92f, sw, cy + 76f, 0xC4000000);
            float size = Math.min(58f, 58f * (sw - 40f) / Math.max(1f, P.titleW("¡SE ACABÓ EL TIEMPO!", 58f)));
            P.title(c, "¡SE ACABÓ EL TIEMPO!", sw * 0.5f, cy - 36f, size, 0xFFFF5252, Paint.Align.CENTER);
            P.textFit(c, g.timeUpAuto ? "El piloto automático termina tu vuelta" : "Se queda tu vuelta tal como la dibujaste",
                      sw * 0.5f, cy + 24f, 26f, sw - 40f, 0xFFFFFFFF, Paint.Align.CENTER);
            if (g.timeUpAuto) P.textFit(c, "(va un poco más lento)", sw * 0.5f, cy + 54f, 20f, sw - 40f, 0xFFB0BEC5, Paint.Align.CENTER);
        }
    }

    // ------------------------------------------------------------------ boton generico

    void button(Canvas c, int id, float l, float t, float r, float b, String label, int color, float size) {
        boolean pr = g.ui.pressed == id;
        float d = pr ? 2f : 0f;
        P.round(c, l, t + 6f, r, b + 6f, 15f, 0x66000000);
        P.round(c, l, t + d, r, b + d, 15f, Painter.shade(color, 0.6f));
        P.round(c, l + 2.5f, t + d + 2.5f, r - 2.5f, b + d - 3.5f, 13f, pr ? Painter.shade(color, 0.86f) : color);
        P.round(c, l + 6f, t + d + 5f, r - 6f, t + d + (b - t) * 0.46f, 10f, 0x2EFFFFFF);
        P.round(c, l + 6f, t + d + (b - t) * 0.76f, r - 6f, b + d - 7f, 8f, 0x14000000);
        P.textFit(c, label, (l + r) / 2f + 1.5f, (t + b) / 2f + d + 1.5f, size, (r - l) - 20f, 0x66000000, Paint.Align.CENTER);
        P.textFit(c, label, (l + r) / 2f, (t + b) / 2f + d - 1f, size, (r - l) - 20f, 0xFFFFFFFF, Paint.Align.CENTER);
        g.ui.add(id, l, t, r, b);
    }
}

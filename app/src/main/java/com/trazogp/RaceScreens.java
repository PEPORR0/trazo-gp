package com.trazogp;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Pantallas del modo local y de resultados (lienzo de diseno 720 x 720). */
final class RaceScreens {
    private static final int[] THEME_LINE = {0xFF81C784, 0xFFFFCC80, 0xFFB3E5FC, 0xFFB0BEC5};

    private final Game g;
    private final Painter P;
    private final Widgets W;
    private final Hud hud;

    RaceScreens(Game g, Widgets w, Hud hud) {
        this.g = g;
        this.P = g.P;
        this.W = w;
        this.hud = hud;
    }

    // ------------------------------------------------------------------ preparacion del modo local

    private void choice(Canvas c, int id, float l, float t, float r, float b, String label, boolean sel) {
        choice(c, id, l, t, r, b, label, sel, 40f);
    }

    private void choice(Canvas c, int id, float l, float t, float r, float b, String label, boolean sel, float size) {
        boolean pr = g.ui.pressed == id;
        P.round(c, l, t + 3f, r, b + 3f, 16f, 0x40000000);
        P.round(c, l, t, r, b, 16f, sel ? 0xFF1E88E5 : (pr ? 0xFF3A4A66 : Painter.PANEL_DK));
        if (sel) P.roundLine(c, l, t, r, b, 16f, 3f, 0xFF90CAF9);
        P.textFit(c, label, (l + r) / 2f, (t + b) / 2f, size, r - l - 16f, 0xFFFFFFFF, Paint.Align.CENTER);
        g.ui.add(id, l, t, r, b);
    }

    void mpSetup(Canvas c) {
        W.begin(c);
        W.header(c, "MODO LOCAL", false);
        Match m = g.match;
        P.text(c, "Jugadores", 24f, 98f, 25f, 0xFFB0BEC5, Paint.Align.LEFT);
        for (int i = 0; i < 3; i++) {
            float l = 20f + i * 232f;
            choice(c, Game.B_PLAYERS + i, l, 114f, l + 220f, 172f, String.valueOf(i + 2), m.players == i + 2);
        }
        float cell = 680f / m.players;
        for (int p = 0; p < m.players; p++) {                       // nombres: toca para cambiarlos
            float x0 = 20f + p * cell;
            boolean prn = g.ui.pressed == Game.B_NAME + p;
            P.round(c, x0, 182f, x0 + cell - 8f, 240f, 14f, prn ? Painter.PANEL_HI : Painter.PANEL);
            P.roundLine(c, x0, 182f, x0 + cell - 8f, 240f, 14f, 2f, (Match.COLORS[p] & 0xFFFFFF) | 0x99000000);
            P.circle(c, x0 + 22f, 211f, 11f, Match.COLORS[p]);
            P.textFit(c, m.name(p), x0 + 42f, 202f, 25f, cell - 62f, 0xFFFFFFFF, Paint.Align.LEFT);
            P.textFit(c, "tecla " + Match.KEYS[p] + (cell > 200f ? " · toca para cambiar" : " · cambiar"), x0 + 42f, 226f, 16f, cell - 56f, 0xFF90A4AE, Paint.Align.LEFT);
            g.ui.add(Game.B_NAME + p, x0, 182f, x0 + cell - 8f, 240f);
        }

        P.text(c, "Vueltas", 24f, 262f, 25f, 0xFFB0BEC5, Paint.Align.LEFT);
        for (int i = 0; i < Match.LAPS.length; i++) {
            float l = 20f + i * 171f;
            choice(c, Game.B_LAPS + i, l, 276f, l + 160f, 330f, String.valueOf(Match.LAPS[i]), m.lapsIdx == i);
        }

        P.text(c, "Tiempo para dibujar la vuelta", 24f, 356f, 25f, 0xFFB0BEC5, Paint.Align.LEFT);
        for (int i = 0; i < Progress.DRAW_TIMES.length; i++) {
            float l = 20f + i * 171f;
            int tv = Progress.DRAW_TIMES[i];
            choice(c, Game.B_TIME + i, l, 370f, l + 160f, 420f, tv == 0 ? "Sin límite" : tv + " s", g.prog.drawTime == tv, 34f);
        }

        P.text(c, "Circuito", 24f, 446f, 25f, 0xFFB0BEC5, Paint.Align.LEFT);
        Track t = Tracks.get(m.trackIdx);
        boolean prp = g.ui.pressed == Game.B_PICK;
        W.panel(c, 104f, 460f, 616f, 570f, prp ? Painter.PANEL_HI : Painter.PANEL);
        g.ui.add(Game.B_PICK, 104f, 460f, 616f, 570f);
        P.mini(c, t, 118f, 468f, 238f, 562f, THEME_LINE[t.theme], 6f);
        P.textFit(c, t.name, 252f, 500f, 32f, t.fast ? 310f : 350f, 0xFFFFFFFF, Paint.Align.LEFT);
        if (t.fast) P.bolt(c, 590f, 500f, 24f, 0xFFFFD54F);
        P.text(c, "Toca para elegir · " + (m.trackIdx + 1) + " / " + Tracks.COUNT, 252f, 542f, 19f, 0xFF78909C, Paint.Align.LEFT);
        arrow(c, Game.B_TR_PREV, 20f, 470f, 92f, 560f, false);
        arrow(c, Game.B_TR_NEXT, 628f, 470f, 700f, 560f, true);

        hud.button(c, Game.B_START, 20f, 592f, 700f, 664f, "SIGUIENTE: COCHES Y REGLAS", 0xFF2E9E4A, 34f);
        P.text(c, "Todo desbloqueado. Se dibuja por turnos, en secreto.", 360f, 696f, 21f, 0xFF90A4AE, Paint.Align.CENTER);
        W.end(c);
    }

    // ------------------------------------------------------------------ coches y reglas del modo local

    private static final String[] STAT_TAG = {"VELOC.", "ACELER.", "FRENOS", "AGARRE"};
    private static final int[] STAT_COL = {0xFFEF5350, 0xFFFFA726, 0xFF42A5F5, 0xFF66BB6A};
    private static final float[][] STAT_MAX = new float[2][4];       // [equilibrado?][estadistica]

    static {
        for (int bal = 0; bal < 2; bal++) {
            for (int car = 0; car < Car.COUNT; car++) {
                Car.Stats s = Car.local(car, bal == 1);
                STAT_MAX[bal][0] = Math.max(STAT_MAX[bal][0], s.vmax);
                STAT_MAX[bal][1] = Math.max(STAT_MAX[bal][1], s.accel);
                STAT_MAX[bal][2] = Math.max(STAT_MAX[bal][2], s.brake);
                STAT_MAX[bal][3] = Math.max(STAT_MAX[bal][3], s.grip);
            }
        }
    }

    private void miniToggle(Canvas c, int id, float l, float t, float r, float b, String label, boolean on) {
        boolean pr = g.ui.pressed == id;
        P.round(c, l, t, r, b, 14f, pr ? Painter.PANEL_HI : Painter.PANEL);
        P.textFit(c, label, l + 16f, (t + b) / 2f, 22f, r - l - 96f, 0xFFFFFFFF, Paint.Align.LEFT);
        float tw = 58f, th = 32f, tx = r - tw - 12f, ty = (t + b) / 2f - th / 2f;
        P.round(c, tx, ty, tx + tw, ty + th, th / 2f, on ? 0xFF2E9E4A : 0xFF4A5568);
        P.circle(c, on ? tx + tw - th / 2f : tx + th / 2f, ty + th / 2f, th / 2f - 4f, 0xFFFFFFFF);
        g.ui.add(id, l, t, r, b);
    }

    void mpCars(Canvas c) {
        W.begin(c);
        W.header(c, "COCHES Y REGLAS", false);
        Match m = g.match;
        Progress pr = g.prog;
        int bal = pr.balanced ? 1 : 0;
        for (int k = 0; k < 4; k++) P.text(c, STAT_TAG[k], 236f + k * 98f, 86f, 16f, STAT_COL[k], Paint.Align.LEFT);
        for (int p = 0; p < m.players; p++) {
            float t = 96f + p * 82f, b = t + 76f, mid = (t + b) / 2f;
            int car = pr.localCar[p];
            P.card(c, 14f, t, 706f, b, 16f, Painter.PANEL);
            P.circle(c, 42f, mid, 17f, Match.COLORS[p]);
            P.text(c, String.valueOf(p + 1), 42f, mid, 22f, p == 3 ? 0xFF222222 : 0xFFFFFFFF, Paint.Align.CENTER);
            arrow(c, Game.B_MPCAR + p * 2, 70f, t + 8f, 128f, b - 8f, false);
            arrow(c, Game.B_MPCAR + p * 2 + 1, 642f, t + 8f, 700f, b - 8f, true);
            c.save();
            c.translate(184f, mid);
            c.scale(1.7f, 1.7f);
            P.car(c, 0f, 0f, 0f, Match.COLORS[p], g.prog.localCar[p], false);
            c.restore();
            int tc = Tier.color(Tier.of(car), g.clock);
            P.gem(c, 242f, t + 21f, 8f, tc);
            P.outFit(c, Car.NAMES[car], 258f, t + 20f, 27f, 122f, 0xFFFFFFFF, Paint.Align.LEFT);
            if (pr.balanced) P.textFit(c, Car.TAG[car], 392f, t + 21f, 17f, 250f, 0xFFB0D4EC, Paint.Align.LEFT);
            else P.outFit(c, "Habilidad: " + Tier.PERK[car], 392f, t + 21f, 18f, 250f, tc, Paint.Align.LEFT);
            Car.Stats s = Car.local(car, pr.balanced);
            float[] val = {s.vmax, s.accel, s.brake, s.grip};
            for (int k = 0; k < 4; k++) {
                float bx = 236f + k * 98f, by = t + 54f;
                P.round(c, bx, by - 6f, bx + 88f, by + 6f, 6f, Painter.PANEL_DK);
                float f = Math.max(0.05f, Math.min(1f, val[k] / STAT_MAX[bal][k]));
                P.round(c, bx, by - 6f, bx + 88f * f, by + 6f, 6f, STAT_COL[k]);
            }
        }
        W.toggle(c, Game.B_BAL, 14f, 424f, 706f, 490f, "Coches equilibrados",
                 pr.balanced ? "Misma potencia, cada coche con su carácter" : "Cada coche con todas las mejoras: gana el mejor", pr.balanced);
        for (int i = 0; i < Rules.COUNT; i++) {
            float l = i % 2 == 0 ? 14f : 364f, t = 498f + (i / 2) * 60f;
            miniToggle(c, Game.B_RULE + i, l, t, l + 342f, t + 54f, Rules.SHORT[i], Rules.on(pr.rules, 1 << i));
        }
        hud.button(c, Game.B_MPGO, 14f, 626f, 706f, 696f, "¡A CORRER!", 0xFF2E9E4A, 38f);
        P.text(c, "Teclas 1 a " + m.players + ": cambiar coche · Enter: correr", 360f, 710f, 18f, 0xFF78909C, Paint.Align.CENTER);
        W.end(c);
    }

    private void arrow(Canvas c, int id, float l, float t, float r, float b, boolean right) {
        boolean pr = g.ui.pressed == id;
        P.round(c, l, t, r, b, 18f, pr ? 0xFF455A64 : Painter.PANEL_DK);
        P.arrow(c, (l + r) / 2f, (t + b) / 2f, 40f, right, 0xFFFFFFFF);
        g.ui.add(id, l - 6f, t - 10f, r + 6f, b + 10f);
    }

    // ------------------------------------------------------------------ cortina (pasar el movil)

    void curtain(Canvas c) {
        Match m = g.match;
        int p = m.current;
        int col = Match.COLORS[p];
        c.drawColor(Painter.shade(col, 0.26f));
        W.begin(c);
        float pulse = 0.5f + 0.5f * (float) Math.sin(g.clock * 3f);
        P.ring(c, 360f, 250f, 190f + 10f * pulse, 14f, (col & 0x00FFFFFF) | 0x44000000);
        P.ring(c, 360f, 250f, 160f, 8f, (col & 0x00FFFFFF) | 0xAA000000);
        P.text(c, "TURNO DE", 360f, 120f, 30f, 0xFFD0D8E0, Paint.Align.CENTER);
        if (m.hasCustom(p)) {
            String nm = m.name(p).toUpperCase();
            float sz = 84f;
            while (sz > 30f && P.textW(nm, sz) > 620f) sz -= 2f;
            P.shadowText(c, nm, 360f, 200f, sz, 0xFFFFFFFF, Paint.Align.CENTER);
            P.shadowText(c, "JUGADOR " + (p + 1) + " · " + Match.NAMES[p].toUpperCase(), 360f, 290f, 40f, col, Paint.Align.CENTER);
        } else {
            P.shadowText(c, "JUGADOR " + (p + 1), 360f, 200f, 78f, 0xFFFFFFFF, Paint.Align.CENTER);
            P.shadowText(c, Match.NAMES[p].toUpperCase(), 360f, 290f, 60f, col, Paint.Align.CENTER);
        }
        W.wrap(c, "Pasa el móvil a este jugador. ¡Los demás, sin mirar!", 360f, 400f, 560f, 28f, 36f, 0xFFFFFFFF, Paint.Align.CENTER);
        P.textFit(c, "Casilla " + (m.slotOf(p) + 1) + " de " + m.players + " · " + Car.NAMES[g.prog.localCar[p]], 360f, 486f, 26f, 640f, 0xFFB0BEC5, Paint.Align.CENTER);
        float dx0 = 360f - (m.players - 1) * 22f;
        for (int i = 0; i < m.players; i++) {
            boolean done = m.lines[i] != null;
            P.circle(c, dx0 + i * 44f, 530f, 13f, done ? Match.COLORS[i] : 0x55FFFFFF);
            if (i == p) P.ring(c, dx0 + i * 44f, 530f, 18f, 3f, 0xFFFFFFFF);
        }
        hud.button(c, Game.B_READY, 120f, 566f, 600f, 666f, "LISTO, DIBUJAR", col, 40f);
        P.text(c, g.prog.drawTime > 0 ? "Tendrás " + g.prog.drawTime + " s para dibujar · Enter o Espacio" : "Enter o Espacio", 360f, 694f, 20f, 0xFF90A4AE, Paint.Align.CENTER);
        W.end(c);
    }

    // ------------------------------------------------------------------ resultados de la campana

    private static final int[] POS_COLOR = Hud.POS_COLOR;

    void result(Canvas c) {
        W.begin(c);
        c.drawColor(0x99000000);
        Race r = g.race;
        int pos = g.resPos;
        float a = Math.min(1f, g.resT * 3f);
        c.save();
        c.translate(0f, (1f - a) * 40f);
        W.panel(c, 40f, 14f, 680f, 706f, 0xF0175079);
        String head = pos == 1 ? "¡VICTORIA!" : (pos == 2 ? "¡SEGUNDO!" : (pos == 3 ? "¡TERCERO!" : "CUARTO"));
        P.shadowText(c, head, 360f, 70f, 52f, POS_COLOR[Math.min(3, pos - 1)], Paint.Align.CENTER);
        int earned = Progress.starsFor(pos);
        for (int i = 0; i < 3; i++) {
            float sx = 360f + (i - 1) * 84f;
            boolean on = i < earned && g.resT > 0.5f + 0.3f * i;
            float pop = on ? 1f + 0.35f * Math.max(0f, 1f - (g.resT - 0.5f - 0.3f * i) * 4f) : 1f;
            P.star(c, sx, 142f, 36f * pop, on ? 0xFFFFC107 : 0xFF2E5F8C);
        }
        P.text(c, "Tiempo  " + g.fmtTime(g.resTime), 360f, 210f, 30f, 0xFFFFFFFF, Paint.Align.CENTER);
        if (g.resRecord) P.text(c, "¡NUEVO RÉCORD!", 360f, 244f, 24f, 0xFFFFD54F, Paint.Align.CENTER);
        else if (g.prog.best[g.trackIdx] > 0f && g.prog.best[g.trackIdx] < g.resTime - 0.05f) P.text(c, "Mejor: " + g.fmtTime(g.prog.best[g.trackIdx]), 360f, 244f, 22f, 0xFF90A4AE, Paint.Align.CENTER);
        float cw = P.textW("+" + g.resCoins, 36f);
        P.coin(c, 360f - cw / 2f - 24f, 290f, 17f);
        P.text(c, "+" + g.resCoins, 360f - cw / 2f + 2f, 290f, 36f, 0xFFFFE082, Paint.Align.LEFT);
        if (g.resNewStars > 0) P.text(c, "(incluye " + (60 * g.resNewStars) + " por estrella nueva)", 360f, 326f, 20f, 0xFF90A4AE, Paint.Align.CENTER);

        int[] ord = r.order();
        for (int i = 0; i < ord.length; i++) {
            Race.Racer k = r.racers[ord[i]];
            float y = 366f + i * 34f;
            if (k.human) P.round(c, 90f, y - 16f, 630f, y + 16f, 10f, 0x33FFFFFF);
            P.text(c, String.valueOf(i + 1), 112f, y, 24f, POS_COLOR[Math.min(3, i)], Paint.Align.CENTER);
            P.circle(c, 152f, y, 10f, k.color);
            P.text(c, k.name, 176f, y, 24f, 0xFFFFFFFF, Paint.Align.LEFT);
            P.text(c, k.finish >= 0f ? g.fmtTime(k.finish) : "—", 612f, y, 24f, 0xFFB0BEC5, Paint.Align.RIGHT);
        }

        boolean next = g.hasNext();
        hud.button(c, next ? Game.B_NEXT : Game.B_PLAY, 70f, 520f, 350f, 592f, next ? "SIGUIENTE" : "CIRCUITOS", next ? 0xFF2E9E4A : 0xFF1E88E5, 30f);
        hud.button(c, Game.B_AGAIN, 370f, 520f, 650f, 592f, "REPETIR", 0xFF1E88E5, 30f);
        hud.button(c, Game.B_REDRAW, 70f, 606f, 350f, 678f, "REDIBUJAR", 0xFFEF6C00, 30f);
        hud.button(c, Game.B_MENU, 370f, 606f, 650f, 678f, "MENÚ", 0xFF546E7A, 30f);
        c.restore();
        W.end(c);
    }

    // ------------------------------------------------------------------ resultados del modo local

    void mpResult(Canvas c) {
        W.begin(c);
        c.drawColor(0x99000000);
        Race r = g.race;
        Match m = g.match;
        float a = Math.min(1f, g.resT * 3f);
        c.save();
        c.translate(0f, (1f - a) * 40f);
        W.panel(c, 20f, 14f, 700f, 706f, 0xF0175079);
        P.shadowText(c, "CARRERA " + m.raceNo + " · " + g.track.name, 360f, 54f, 32f, 0xFFFFFFFF, Paint.Align.CENTER);
        P.text(c, "pos.", 74f, 100f, 18f, 0xFF78909C, Paint.Align.CENTER);
        P.text(c, "tiempo", 400f, 100f, 18f, 0xFF78909C, Paint.Align.RIGHT);
        P.text(c, "carrera", 472f, 100f, 18f, 0xFF78909C, Paint.Align.CENTER);
        P.text(c, "total", 560f, 100f, 18f, 0xFF78909C, Paint.Align.CENTER);
        P.text(c, "victorias", 650f, 100f, 18f, 0xFF78909C, Paint.Align.CENTER);
        int[] ord = r.order();
        for (int i = 0; i < ord.length; i++) {
            int p = ord[i];
            Race.Racer k = r.racers[p];
            float y = 146f + i * 62f;
            P.round(c, 36f, y - 28f, 684f, y + 28f, 14f, i == 0 ? 0x33FFC107 : 0x22FFFFFF);
            P.text(c, String.valueOf(i + 1), 74f, y, 34f, POS_COLOR[Math.min(3, i)], Paint.Align.CENTER);
            P.circle(c, 124f, y, 14f, k.color);
            P.text(c, m.name(p), 148f, y, 28f, 0xFFFFFFFF, Paint.Align.LEFT);
            P.text(c, k.finish >= 0f ? g.fmtTime(k.finish) : "—", 400f, y, 26f, 0xFFB0BEC5, Paint.Align.RIGHT);
            P.text(c, "+" + m.lastPts[p], 472f, y, 28f, 0xFF69F0AE, Paint.Align.CENTER);
            P.text(c, String.valueOf(m.points[p]), 560f, y, 32f, 0xFFFFFFFF, Paint.Align.CENTER);
            P.text(c, String.valueOf(m.wins[p]), 650f, y, 28f, 0xFFFFD54F, Paint.Align.CENTER);
        }
        int lead = m.leader();
        float ly = 146f + m.players * 62f + 8f;
        if (lead >= 0) {
            P.circle(c, 200f, ly + 14f, 12f, Match.COLORS[lead]);
            P.text(c, "Líder: " + m.name(lead) + " con " + m.points[lead] + " puntos", 224f, ly + 14f, 26f, 0xFFFFFFFF, Paint.Align.LEFT);
        }
        float by = Math.max(ly + 56f, 470f);
        hud.button(c, Game.B_REMATCH, 40f, by, 680f, by + 76f, "REVANCHA", 0xFF2E9E4A, 36f);
        hud.button(c, Game.B_OTHER, 40f, by + 92f, 350f, by + 164f, "OTRO CIRCUITO", 0xFF1E88E5, 26f);
        hud.button(c, Game.B_MENU, 370f, by + 92f, 680f, by + 164f, "SALIR", 0xFF546E7A, 30f);
        c.restore();
        W.end(c);
    }

    // ------------------------------------------------------------------ pausa

    void pause(Canvas c) {
        c.drawColor(0xB0000000);
        g.ui.clear();
        W.begin(c);
        W.panel(c, 110f, 150f, 610f, 570f, 0xFF175079);
        P.shadowText(c, "PAUSA", 360f, 206f, 58f, 0xFFFFFFFF, Paint.Align.CENTER);
        hud.button(c, Game.B_RESUME, 150f, 250f, 570f, 330f, "CONTINUAR", 0xFF2E9E4A, 36f);
        if (g.mp) {
            hud.button(c, Game.B_SKIP, 150f, 350f, 570f, 420f, "TERMINAR CARRERA", 0xFFEF6C00, 27f);
            hud.button(c, Game.B_QUIT, 150f, 440f, 570f, 510f, "SALIR AL MENÚ", 0xFF546E7A, 27f);
        } else {
            hud.button(c, Game.B_AGAIN, 150f, 350f, 570f, 420f, "REINICIAR", 0xFF1E88E5, 27f);
            hud.button(c, Game.B_QUIT, 150f, 440f, 570f, 510f, "ABANDONAR", 0xFF8E2A2A, 27f);
        }
        W.end(c);
    }
}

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
        boolean pr = g.ui.pressed == id;
        P.round(c, l, t + 3f, r, b + 3f, 16f, 0x40000000);
        P.round(c, l, t, r, b, 16f, sel ? 0xFF1E88E5 : (pr ? 0xFF3A4A66 : 0xFF2A3447));
        if (sel) P.roundLine(c, l, t, r, b, 16f, 3f, 0xFF90CAF9);
        P.text(c, label, (l + r) / 2f, (t + b) / 2f, 40f, 0xFFFFFFFF, Paint.Align.CENTER);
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
        for (int p = 0; p < m.players; p++) {
            float x0 = 20f + p * cell;
            P.circle(c, x0 + 18f, 206f, 13f, Match.COLORS[p]);
            P.textFit(c, Match.NAMES[p] + " · tecla " + Match.KEYS[p], x0 + 38f, 206f, 21f, cell - 44f, 0xFFFFFFFF, Paint.Align.LEFT);
        }

        P.text(c, "Vueltas", 24f, 252f, 25f, 0xFFB0BEC5, Paint.Align.LEFT);
        for (int i = 0; i < Match.LAPS.length; i++) {
            float l = 20f + i * 171f;
            choice(c, Game.B_LAPS + i, l, 268f, l + 160f, 326f, String.valueOf(Match.LAPS[i]), m.lapsIdx == i);
        }

        P.text(c, "Circuito", 24f, 360f, 25f, 0xFFB0BEC5, Paint.Align.LEFT);
        Track t = Tracks.get(m.trackIdx);
        W.panel(c, 104f, 374f, 616f, 566f, 0xFF1E2A3F);
        P.mini(c, t, 140f, 388f, 580f, 500f, THEME_LINE[t.theme], 8f);
        P.textFit(c, t.name, 360f, 532f, 34f, 470f, 0xFFFFFFFF, Paint.Align.CENTER);
        P.text(c, (m.trackIdx + 1) + " / " + Tracks.COUNT, 596f, 394f, 18f, 0xFF78909C, Paint.Align.RIGHT);
        arrow(c, Game.B_TR_PREV, 20f, 420f, 92f, 520f, false);
        arrow(c, Game.B_TR_NEXT, 628f, 420f, 700f, 520f, true);

        hud.button(c, Game.B_START, 20f, 590f, 700f, 664f, "¡A CORRER!", 0xFF2E9E4A, 38f);
        P.text(c, "Se dibuja por turnos, en secreto. La parrilla rota en cada carrera.", 360f, 696f, 21f, 0xFF90A4AE, Paint.Align.CENTER);
        W.end(c);
    }

    private void arrow(Canvas c, int id, float l, float t, float r, float b, boolean right) {
        boolean pr = g.ui.pressed == id;
        P.round(c, l, t, r, b, 18f, pr ? 0xFF455A64 : 0xFF2A3447);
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
        P.shadowText(c, "JUGADOR " + (p + 1), 360f, 200f, 78f, 0xFFFFFFFF, Paint.Align.CENTER);
        P.shadowText(c, Match.NAMES[p].toUpperCase(), 360f, 290f, 60f, col, Paint.Align.CENTER);
        W.wrap(c, "Pasa el móvil a este jugador. ¡Los demás, sin mirar!", 360f, 400f, 560f, 28f, 36f, 0xFFFFFFFF, Paint.Align.CENTER);
        P.text(c, "Sales en la casilla " + (m.slotOf(p) + 1) + " de " + m.players, 360f, 486f, 26f, 0xFFB0BEC5, Paint.Align.CENTER);
        float dx0 = 360f - (m.players - 1) * 22f;
        for (int i = 0; i < m.players; i++) {
            boolean done = m.lines[i] != null;
            P.circle(c, dx0 + i * 44f, 530f, 13f, done ? Match.COLORS[i] : 0x55FFFFFF);
            if (i == p) P.ring(c, dx0 + i * 44f, 530f, 18f, 3f, 0xFFFFFFFF);
        }
        hud.button(c, Game.B_READY, 120f, 566f, 600f, 666f, "LISTO, DIBUJAR", col, 40f);
        P.text(c, "Enter o Espacio", 360f, 694f, 20f, 0xFF90A4AE, Paint.Align.CENTER);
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
        W.panel(c, 40f, 14f, 680f, 706f, 0xF01A2336);
        String head = pos == 1 ? "¡VICTORIA!" : (pos == 2 ? "¡SEGUNDO!" : (pos == 3 ? "¡TERCERO!" : "CUARTO"));
        P.shadowText(c, head, 360f, 70f, 52f, POS_COLOR[Math.min(3, pos - 1)], Paint.Align.CENTER);
        int earned = Progress.starsFor(pos);
        for (int i = 0; i < 3; i++) {
            float sx = 360f + (i - 1) * 84f;
            boolean on = i < earned && g.resT > 0.5f + 0.3f * i;
            float pop = on ? 1f + 0.35f * Math.max(0f, 1f - (g.resT - 0.5f - 0.3f * i) * 4f) : 1f;
            P.star(c, sx, 142f, 36f * pop, on ? 0xFFFFC107 : 0xFF3B4558);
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
        W.panel(c, 20f, 14f, 700f, 706f, 0xF01A2336);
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
        W.panel(c, 110f, 150f, 610f, 570f, 0xFF1A2336);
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

package com.trazogp;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Pantallas de menu: principal, circuitos, garaje, ajustes y ayuda (lienzo de diseno 720 x 720). */
final class MenuScreens {
    private static final int[] THEME_LINE = {0xFF81C784, 0xFFFFCC80, 0xFFB3E5FC, 0xFFB0BEC5};
    private static final float[] STAT_MAX = new float[4];
    private static final String[] STAT_NAMES = {"VELOCIDAD", "ACELERACIÓN", "FRENOS", "AGARRE"};

    static {
        for (int c = 0; c < Car.COUNT; c++) {
            Car.Stats s = Car.effective(c, Car.MAX_LEVEL, Car.MAX_LEVEL, Car.MAX_LEVEL);
            STAT_MAX[0] = Math.max(STAT_MAX[0], s.vmax);
            STAT_MAX[1] = Math.max(STAT_MAX[1], s.accel);
            STAT_MAX[2] = Math.max(STAT_MAX[2], s.brake);
            STAT_MAX[3] = Math.max(STAT_MAX[3], s.grip);
        }
    }

    private final Game g;
    private final Painter P;
    private final Widgets W;
    private final Hud hud;

    MenuScreens(Game g, Widgets w, Hud hud) {
        this.g = g;
        this.P = g.P;
        this.W = w;
        this.hud = hud;
    }

    // ------------------------------------------------------------------ principal

    private void big(Canvas c, int id, float l, float t, float r, float b, String label, String sub, int color, int icon) {
        boolean pr = g.ui.pressed == id;
        float d = pr ? 3f : 0f;
        P.round(c, l, t + 6f, r, b + 6f, 24f, 0x66000000);
        P.round(c, l, t + d, r, b + d, 24f, pr ? Painter.shade(color, 0.8f) : color);
        P.round(c, l + 4f, t + d + 4f, r - 4f, t + d + (b - t) * 0.42f, 20f, 0x22FFFFFF);
        W.icon(c, icon, l + 62f, (t + b) / 2f + d, 74f, 0xFFFFFFFF);
        P.textFit(c, label, l + 116f, (t + b) / 2f - 14f + d, 42f, r - l - 128f, 0xFFFFFFFF, Paint.Align.LEFT);
        P.textFit(c, sub, l + 116f, (t + b) / 2f + 30f + d, 22f, r - l - 128f, 0xCCFFFFFF, Paint.Align.LEFT);
        g.ui.add(id, l, t, r, b);
    }

    void menu(Canvas c) {
        W.begin(c);
        float cx = 360f;
        P.shadowText(c, "TRAZO GP", cx, 106f, 98f, 0xFFFFFFFF, Paint.Align.CENTER);
        W.checker(c, cx - 156f, 166f, 312f, 16f, 16);
        P.text(c, "Dibuja la trazada. Gana la carrera.", cx, 212f, 27f, 0xFFB0BEC5, Paint.Align.CENTER);

        boolean pr = g.ui.pressed == Game.B_HELP;
        P.circle(c, 46f, 42f, 28f, pr ? 0xFF455A64 : 0xB40B1220);
        P.ring(c, 46f, 42f, 27f, 2.5f, 0xFFB0BEC5);
        P.text(c, "?", 46f, 42f, 34f, 0xFFFFFFFF, Paint.Align.CENTER);
        g.ui.add(Game.B_HELP, 12f, 8f, 80f, 76f);
        W.coins(c, 710f, 42f);

        big(c, Game.B_PLAY, 40f, 256f, 350f, 416f, "JUGAR", "Campaña · 12 circuitos", 0xFF2E9E4A, Widgets.ICON_PLAY);
        big(c, Game.B_LOCAL, 370f, 256f, 680f, 416f, "LOCAL", "De 2 a 4 jugadores", 0xFF1E88E5, Widgets.ICON_PEOPLE);
        big(c, Game.B_GARAGE, 40f, 436f, 350f, 596f, "GARAJE", "Coches y mejoras", 0xFFEF6C00, Widgets.ICON_CAR);
        big(c, Game.B_SETTINGS, 370f, 436f, 680f, 596f, "AJUSTES", "Sonido y ayudas", 0xFF546E7A, Widgets.ICON_GEAR);
        P.text(c, "Teclado: 1 Jugar · 2 Local · 3 Garaje · 4 Ajustes", cx, 648f, 22f, 0xFF90A4AE, Paint.Align.CENTER);
        P.text(c, "Un juego original inspirado en las carreras de dibujar la trazada", cx, 688f, 19f, 0xFF607D8B, Paint.Align.CENTER);
        W.end(c);
    }

    // ------------------------------------------------------------------ circuitos

    int recommended() {
        for (int i = 0; i < Tracks.COUNT; i++) if (g.prog.unlocked(i) && g.prog.stars[i] == 0) return i;
        return -1;
    }

    void tracks(Canvas c) {
        W.begin(c);
        W.header(c, "CIRCUITOS", true);
        int rec = recommended();
        float cw = 226f, ch = 144f, gx = 10f, gy = 10f, x0 = 11f, y0 = 80f;
        for (int i = 0; i < Tracks.COUNT; i++) {
            Track t = Tracks.get(i);
            float l = x0 + (i % 3) * (cw + gx), tp = y0 + (i / 3) * (ch + gy), r = l + cw, b = tp + ch;
            boolean lock = !g.prog.unlocked(i);
            boolean pr = g.ui.pressed == Game.B_TRACK + i;
            P.round(c, l, tp + 4f, r, b + 4f, 18f, 0x40000000);
            P.round(c, l, tp, r, b, 18f, lock ? 0xFF151B27 : (pr ? 0xFF2B3A55 : 0xFF1E2A3F));
            if (i == rec) {
                int a = 140 + (int) (100f * Math.sin(g.clock * 4f));
                P.roundLine(c, l, tp, r, b, 18f, 3.5f, (a << 24) | 0xFFA726);
            }
            P.mini(c, t, l + 18f, tp + 30f, r - 18f, b - 44f, lock ? 0xFF3C4658 : THEME_LINE[t.theme], 7f);
            P.text(c, String.valueOf(i + 1), l + 16f, tp + 20f, 22f, 0x99FFFFFF, Paint.Align.LEFT);
            if (lock) {
                P.lock(c, (l + r) / 2f, tp + 66f, 44f, 0xFFB0BEC5);
            } else {
                W.stars(c, r - 38f, tp + 20f, 9f, 3f, g.prog.stars[i], 3);
            }
            P.textFit(c, t.name, (l + r) / 2f, b - 22f, 24f, cw - 20f, lock ? 0xFF78909C : 0xFFFFFFFF, Paint.Align.CENTER);
            g.ui.add(Game.B_TRACK + i, l, tp, r, b);
        }
        P.text(c, "Una ★ en un circuito desbloquea el siguiente", 360f, 704f, 21f, 0xFF78909C, Paint.Align.CENTER);
        W.end(c);
    }

    // ------------------------------------------------------------------ garaje

    void garage(Canvas c) {
        W.begin(c);
        W.header(c, "GARAJE", true);
        Progress p = g.prog;
        int car = g.garageCar;
        boolean owned = p.has(car);

        W.panel(c, 14f, 78f, 706f, 300f, 0xFF1E2A3F);
        arrowBtn(c, Game.B_CAR_PREV, 24f, 130f, 92f, 220f, false);
        arrowBtn(c, Game.B_CAR_NEXT, 628f, 130f, 696f, 220f, true);
        c.save();
        c.translate(360f, 156f);
        c.scale(3.8f, 3.8f);
        P.car(c, 0f, 0f, -0.2f + 0.03f * (float) Math.sin(g.clock * 1.6f), Car.COLORS[car], false);
        c.restore();
        P.text(c, Car.NAMES[car], 360f, 236f, 40f, 0xFFFFFFFF, Paint.Align.CENTER);
        P.text(c, Car.BLURB[car], 360f, 272f, 23f, 0xFFB0BEC5, Paint.Align.CENTER);
        if (owned) {
            boolean sel = p.selected == car;
            P.round(c, 560f, 88f, 696f, 118f, 15f, sel ? 0xFF2E9E4A : 0xFF37474F);
            P.text(c, sel ? "EN USO" : "TUYO", 628f, 103f, 21f, 0xFFFFFFFF, Paint.Align.CENTER);
        }
        P.text(c, (car + 1) + " / " + Car.COUNT, 56f, 98f, 22f, 0xFF78909C, Paint.Align.LEFT);

        Car.Stats s = p.stats(car);
        float[] val = {s.vmax, s.accel, s.brake, s.grip};
        for (int k = 0; k < 4; k++) {
            float y = 322f + k * 25f;
            P.text(c, STAT_NAMES[k], 40f, y, 20f, 0xFFB0BEC5, Paint.Align.LEFT);
            P.round(c, 250f, y - 7f, 690f, y + 7f, 7f, 0xFF2A3447);
            float f = Math.max(0.04f, Math.min(1f, val[k] / STAT_MAX[k]));
            P.round(c, 250f, y - 7f, 250f + 440f * f, y + 7f, 7f, k == 0 ? 0xFFEF5350 : (k == 1 ? 0xFFFFA726 : (k == 2 ? 0xFF42A5F5 : 0xFF66BB6A)));
        }

        // accion principal
        String label;
        int color;
        boolean can = true;
        if (!owned) {
            can = p.coins >= Car.PRICE[car];
            label = can ? "COMPRAR  ·  " + Car.PRICE[car] : "Te faltan " + (Car.PRICE[car] - p.coins) + " monedas";
            color = can ? 0xFF2E9E4A : 0xFF455A64;
        } else if (p.selected != car) {
            label = "ELEGIR ESTE COCHE";
            color = 0xFF1E88E5;
        } else {
            label = "COCHE EN USO";
            color = 0xFF455A64;
            can = false;
        }
        hud.button(c, Game.B_BUY, 14f, 428f, 706f, 482f, label, color, 28f);

        if (owned) {
            for (int k = 0; k < 3; k++) {
                float t = 494f + k * 62f, b = t + 54f;
                int lv = p.up[car][k];
                P.round(c, 14f, t, 706f, b, 14f, 0xFF1E2A3F);
                P.text(c, Car.UPGRADE_NAMES[k], 34f, (t + b) / 2f, 27f, 0xFFFFFFFF, Paint.Align.LEFT);
                for (int d = 0; d < Car.MAX_LEVEL; d++) {
                    float dx = 232f + d * 40f;
                    P.circle(c, dx, (t + b) / 2f, 13f, d < lv ? 0xFFFFA726 : 0xFF3B4558);
                    if (d < lv) P.circle(c, dx - 3f, (t + b) / 2f - 3f, 4f, 0x55FFFFFF);
                }
                if (lv >= Car.MAX_LEVEL) {
                    P.round(c, 468f, t + 6f, 696f, b - 6f, 12f, 0xFF37474F);
                    P.text(c, "MÁXIMO", 582f, (t + b) / 2f, 24f, 0xFFB0BEC5, Paint.Align.CENTER);
                } else {
                    int cost = Car.upgradeCost(lv);
                    boolean ok = p.coins >= cost;
                    boolean pr = g.ui.pressed == Game.B_UP0 + k;
                    P.round(c, 468f, t + 6f, 696f, b - 6f, 12f, ok ? (pr ? 0xFF1B7A38 : 0xFF2E9E4A) : 0xFF455A64);
                    P.coin(c, 498f, (t + b) / 2f, 13f);
                    P.text(c, "Mejorar  " + cost, 520f, (t + b) / 2f, 24f, 0xFFFFFFFF, Paint.Align.LEFT);
                    g.ui.add(Game.B_UP0 + k, 468f, t, 700f, b);
                }
            }
        } else {
            P.text(c, "Compra este coche para poder mejorarlo", 360f, 560f, 25f, 0xFF90A4AE, Paint.Align.CENTER);
            P.text(c, "Cada carrera te da monedas según tu posición", 360f, 600f, 22f, 0xFF78909C, Paint.Align.CENTER);
        }
        W.end(c);
    }

    private void arrowBtn(Canvas c, int id, float l, float t, float r, float b, boolean right) {
        boolean pr = g.ui.pressed == id;
        P.round(c, l, t, r, b, 18f, pr ? 0xFF455A64 : 0xFF2A3447);
        P.arrow(c, (l + r) / 2f, (t + b) / 2f, 40f, right, 0xFFFFFFFF);
        g.ui.add(id, l - 6f, t - 10f, r + 6f, b + 10f);
    }

    // ------------------------------------------------------------------ ajustes y ayuda

    void settings(Canvas c) {
        W.begin(c);
        W.header(c, "AJUSTES", false);
        Progress p = g.prog;
        W.toggle(c, Game.B_SND, 20f, 96f, 700f, 176f, "Sonido", null, p.sound);
        W.toggle(c, Game.B_VIB, 20f, 190f, 700f, 270f, "Vibración", null, p.vibration);
        W.toggle(c, Game.B_AUTO, 20f, 284f, 700f, 384f, "Turbo automático", "Ayuda: el coche gasta el turbo solo en las rectas", p.assist);
        hud.button(c, Game.B_HELP, 20f, 408f, 700f, 478f, "CÓMO SE JUEGA", 0xFF1E88E5, 28f);
        hud.button(c, Game.B_RESET, 20f, 502f, 700f, 572f, "BORRAR PROGRESO", 0xFF8E2A2A, 26f);
        P.text(c, "Trazo GP · versión 1.0", 360f, 622f, 21f, 0xFF607D8B, Paint.Align.CENTER);
        P.text(c, "Tus monedas, coches y estrellas se guardan en este teléfono", 360f, 656f, 20f, 0xFF607D8B, Paint.Align.CENTER);
        W.end(c);
        if (g.confirmReset) confirm(c);
    }

    private void confirm(Canvas c) {
        c.drawColor(0xCC000000);
        g.ui.clear();
        W.begin(c);
        W.panel(c, 70f, 190f, 650f, 520f, 0xFF1E2A3F);
        P.text(c, "¿Borrar todo el progreso?", 360f, 240f, 34f, 0xFFFFFFFF, Paint.Align.CENTER);
        W.wrap(c, "Se perderán monedas, coches, mejoras y estrellas. No se puede deshacer.", 360f, 296f, 500f, 25f, 34f, 0xFFB0BEC5, Paint.Align.CENTER);
        hud.button(c, Game.B_RESET_NO, 96f, 400f, 350f, 490f, "CANCELAR", 0xFF455A64, 28f);
        hud.button(c, Game.B_RESET_YES, 370f, 400f, 624f, 490f, "SÍ, BORRAR", 0xFFC62828, 28f);
        W.end(c);
    }

    void help(Canvas c) {
        W.begin(c);
        W.header(c, "CÓMO SE JUEGA", false);
        W.panel(c, 14f, 84f, 706f, 640f, 0xFF1E2A3F);
        String[] t = {
            "1. Toca tu coche y dibuja con el dedo UNA vuelta completa por el asfalto.",
            "2. Cuanto más suave la trazada, más rápido irás. Verde = rápido, rojo = lento.",
            "3. En carrera mantén pulsado para el TURBO. Úsalo en las rectas: en curva derrapas y pierdes tiempo.",
            "4. LOCAL: cada jugador dibuja en secreto y se pasa el móvil. Luego corréis todos a la vez, cada uno con su tubo de turbo.",
            "Teclado: Espacio o Enter = turbo · Q P Z M = turbo de los jugadores 1 a 4 · Retroceso = borrar."
        };
        float y = 126f;
        for (int i = 0; i < t.length; i++) {
            int n = W.wrap(c, t[i], 44f, y, 632f, 25f, 33f, i == t.length - 1 ? 0xFF80DEEA : 0xFFFFFFFF, Paint.Align.LEFT);
            y += n * 33f + 22f;
        }
        hud.button(c, Game.B_MENU, 200f, 654f, 520f, 712f, "ENTENDIDO", 0xFF2E9E4A, 28f);
        W.end(c);
    }
}

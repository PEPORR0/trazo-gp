package com.trazogp;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

/** Pantallas de menu: principal, circuitos, garaje, ajustes y ayuda (lienzo de diseno 720 x 720). */
final class MenuScreens {
    private static final int[] THEME_LINE = {0xFF81C784, 0xFFFFCC80, 0xFFB3E5FC, 0xFFB0BEC5};
    static final int PAGE_SIZE = 12, PAGES = (Tracks.COUNT + PAGE_SIZE - 1) / PAGE_SIZE;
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

    private int newCars() {                           // coches que ya puedes comprar
        int n = 0;
        for (int i = 0; i < Car.COUNT; i++) if (!g.prog.has(i) && Car.PRICE[i] <= g.prog.coins) n++;
        return n;
    }

    private int totalStars() {
        int n = 0;
        for (int i = 0; i < Tracks.COUNT; i++) n += g.prog.stars[i];
        return n;
    }

    private void iconOut(Canvas c, int icon, float x, float y, float s, int color) {
        W.icon(c, icon, x, y + 4f, s + 8f, Painter.INK);
        W.icon(c, icon, x, y, s, color);
    }

    /** Boton redondo pequeno de la barra superior. */
    private void roundBtn(Canvas c, int id, float x, float y, float rad, int color) {
        boolean pr = g.ui.pressed == id;
        float d = pr ? 2f : 0f;
        P.circle(c, x, y + 5f, rad + 3f, 0x55000000);
        P.circle(c, x, y + d, rad + 3f, Painter.INK);
        P.circle(c, x, y + d, rad, Painter.shade(color, 0.62f));
        P.circle(c, x, y + d - 2f, rad - 2.5f, pr ? Painter.shade(color, 0.88f) : color);
        P.circle(c, x - rad * 0.22f, y + d - rad * 0.38f, rad * 0.42f, 0x38FFFFFF);
        g.ui.add(id, x - rad - 8f, y - rad - 8f, x + rad + 8f, y + rad + 8f);
    }

    /** Baldosa grande del menu principal: texto a la izquierda, icono a la derecha. */
    private void bigTile(Canvas c, int id, float l, float t, float r, float b, float sk, String label, String sub, int color, int icon) {
        boolean pr = g.ui.pressed == id;
        P.tile(c, l, t, r, b, sk, color, pr);
        float d = pr ? 3f : 0f, mid = (t + b) / 2f + d, tx = l + sk * 0.5f + 26f;
        P.outFit(c, label, tx, mid - 14f, 52f, r - tx - 130f, 0xFFFFFFFF, Paint.Align.LEFT);
        P.outFit(c, sub, tx, mid + 28f, 22f, r - tx - 120f, 0xFFEAF6FF, Paint.Align.LEFT);
        iconOut(c, icon, r - sk * 0.5f - 62f, mid - 2f, 78f, 0xFFFFFFFF);
        g.ui.add(id, l, t, r, b);
    }

    void menu(Canvas c) {
        W.begin(c);
        float cx = 360f;
        roundBtn(c, Game.B_HELP, 44f, 42f, 26f, 0xFF35A7E8);
        P.outText(c, "?", 44f, 41f, 36f, 0xFFFFFFFF, Paint.Align.CENTER);
        roundBtn(c, Game.B_SETTINGS, 110f, 42f, 26f, 0xFF8E7CC3);
        iconOut(c, Widgets.ICON_GEAR, 110f, 42f, 30f, 0xFFFFFFFF);
        W.coins(c, 708f, 42f, true);

        Bitmap mascot = Sprites.get("logo_car");                    // el coche-personaje del icono, junto al titulo
        float w1 = P.textW("TRAZO ", 108f), w2 = P.textW("GP", 108f), lx = cx - (w1 + w2) / 2f;
        if (mascot != null) {
            float mw = 126f, gap = 6f, b0 = cx - (mw + gap + w1 + w2) / 2f;
            Sprites.drawCentered(c, mascot, b0 + mw / 2f, 126f + 2.5f * (float) Math.sin(g.clock * 2.2f), mw, -4f + 3f * (float) Math.sin(g.clock * 1.5f));
            lx = b0 + mw + gap;
        }
        P.outText(c, "TRAZO ", lx, 138f, 108f, 0xFFE67E00, Paint.Align.LEFT);
        P.outText(c, "GP", lx + w1, 138f, 108f, 0xFFB35A00, Paint.Align.LEFT);
        P.outText(c, "TRAZO ", lx, 128f, 108f, 0xFFFFFFFF, Paint.Align.LEFT);
        P.outText(c, "GP", lx + w1, 128f, 108f, 0xFFFFD83A, Paint.Align.LEFT);
        W.checker(c, cx - 156f, 188f, 312f, 14f, 16);
        P.ribbon(c, cx, 224f, 440f, 30f, 0xFFE53935, "Dibuja la trazada. Gana la carrera.", 22f);

        int st = totalStars();
        bigTile(c, Game.B_PLAY, 26f, 252f, 694f, 364f, 28f, "CAMPAÑA", Tracks.COUNT + " circuitos  ·  " + st + " / " + 3 * Tracks.COUNT + " estrellas", 0xFF2FC21F, Widgets.ICON_PLAY);
        bigTile(c, Game.B_LOCAL, 26f, 378f, 352f, 486f, 22f, "LOCAL", "De 2 a 4 jugadores", 0xFF9C34C9, Widgets.ICON_PEOPLE);
        bigTile(c, Game.B_GARAGE, 368f, 378f, 694f, 486f, 22f, "GARAJE", "Coches y mejoras", 0xFFF57C00, Widgets.ICON_CAR);
        int nw = newCars();
        if (nw > 0) {
            P.ribbon(c, 540f, 380f, 112f, 28f, 0xFFE91E63, "¡NUEVO!", 20f);
            P.badge(c, 672f, 392f, 15f, String.valueOf(nw));
        }

        int qt = recommended();
        if (qt < 0) qt = Math.max(0, Math.min(Tracks.COUNT - 1, g.trackIdx));
        boolean pr = g.ui.pressed == Game.B_TRACK + qt;
        P.tile(c, 26f, 502f, 694f, 640f, 30f, 0xFFFFC400, pr);
        float d = pr ? 3f : 0f;
        P.outFit(c, "¡A CORRER!", 76f, 554f + d, 66f, 360f, 0xFFFFFFFF, Paint.Align.LEFT);
        P.outFit(c, "Circuito " + (qt + 1) + "  ·  " + Tracks.get(qt).name, 76f, 604f + d, 24f, 380f, 0xFFFFFFFF, Paint.Align.LEFT);
        c.save();
        c.translate(574f, 566f + d);
        c.scale(3.1f, 3.1f);
        P.car(c, 0f, 0f, -0.3f + 0.04f * (float) Math.sin(g.clock * 2f), Car.COLORS[g.prog.selected], g.prog.selected, false);
        c.restore();
        g.ui.add(Game.B_TRACK + qt, 26f, 502f, 694f, 640f);

        P.text(c, "Teclado: 1 Campaña · 2 Local · 3 Garaje · 4 Ajustes", cx, 672f, 21f, 0xFFD6ECFA, Paint.Align.CENTER);
        P.text(c, "Un juego original inspirado en las carreras de dibujar la trazada", cx, 702f, 18f, 0xFF9CCBE6, Paint.Align.CENTER);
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
        grid(c, false);
        W.end(c);
    }

    /** Elegir circuito en el modo local: todos desbloqueados. */
    void pick(Canvas c) {
        W.begin(c);
        W.header(c, "ELEGIR CIRCUITO", false);
        grid(c, true);
        W.end(c);
    }

    private int activeRules() {
        int n = 0;
        for (int i = 0; i < Rules.COUNT; i++) if (Rules.on(g.prog.rules, 1 << i)) n++;
        return n;
    }

    private void grid(Canvas c, boolean pick) {
        int rec = pick ? -1 : recommended();
        int page = Math.max(0, Math.min(PAGES - 1, g.trackPage));
        float cw = 226f, ch = 124f, gx = 10f, gy = 8f, x0 = 11f, y0 = 76f;
        int first = page * PAGE_SIZE, last = Math.min(Tracks.COUNT, first + PAGE_SIZE);
        for (int i = first; i < last; i++) {
            int j = i - first;
            Track t = Tracks.get(i);
            float l = x0 + (j % 3) * (cw + gx), tp = y0 + (j / 3) * (ch + gy), r = l + cw, b = tp + ch;
            boolean lock = !pick && !g.prog.unlocked(i);
            boolean pr = g.ui.pressed == Game.B_TRACK + i;
            boolean sel = pick && g.match.trackIdx == i;
            P.card(c, l, tp, r, b, 18f, lock ? 0xFF0E2A45 : (pr ? Painter.PANEL_HI : Painter.PANEL));
            if (sel) P.roundLine(c, l, tp, r, b, 18f, 4f, 0xFF42A5F5);
            if (i == rec) {
                int a = 140 + (int) (100f * Math.sin(g.clock * 4f));
                P.roundLine(c, l, tp, r, b, 18f, 3.5f, (a << 24) | 0xFFA726);
            }
            P.mini(c, t, l + 18f, tp + 28f, r - 18f, b - 36f, lock ? 0xFF3C4658 : THEME_LINE[t.theme], 7f);
            P.text(c, String.valueOf(i + 1), l + 16f, tp + 18f, 22f, 0x99FFFFFF, Paint.Align.LEFT);
            if (t.fast) P.bolt(c, l + 64f, tp + 18f, 22f, lock ? 0xFF8D7B3A : 0xFFFFD54F);
            if (lock) {
                P.lock(c, (l + r) / 2f, tp + 58f, 40f, 0xFFB0BEC5);
            } else if (!pick) {
                W.stars(c, r - 38f, tp + 18f, 9f, 3f, g.prog.stars[i], 3);
            }
            P.textFit(c, t.name, (l + r) / 2f, b - 17f, 22f, cw - 20f, lock ? 0xFF78909C : 0xFFFFFFFF, Paint.Align.CENTER);
            g.ui.add(Game.B_TRACK + i, l, tp, r, b);
        }
        float ty = y0 + 4 * (ch + gy) + 2f;
        for (int p = 0; p < PAGES; p++) {
            float l = 11f + p * 154f, r = l + 146f;
            boolean on = p == page, pr = g.ui.pressed == Game.B_PAGE + p;
            P.round(c, l, ty, r, ty + 50f, 14f, on ? 0xFF1E88E5 : (pr ? 0xFF3A4A66 : Painter.PANEL_DK));
            int a = p * PAGE_SIZE + 1, z = Math.min(Tracks.COUNT, a + PAGE_SIZE - 1);
            P.text(c, a + "–" + z, (l + r) / 2f, ty + 25f, 26f, 0xFFFFFFFF, Paint.Align.CENTER);
            g.ui.add(Game.B_PAGE + p, l, ty, r, ty + 50f);
        }
        if (!pick) {
            int n = activeRules();
            hud.button(c, Game.B_RULES, 480f, ty, 709f, ty + 50f, n > 0 ? "REGLAS EXTRA (" + n + ")" : "REGLAS EXTRA", 0xFF6A1B9A, 22f);
        }
        P.text(c, pick ? "Todos desbloqueados en el modo local" : "Una estrella desbloquea el siguiente circuito", 24f, 692f, 20f, 0xFF78909C, Paint.Align.LEFT);
        P.bolt(c, 552f, 692f, 22f, 0xFFFFD54F);
        P.text(c, "= muy rápido", 570f, 692f, 20f, 0xFF90A4AE, Paint.Align.LEFT);
    }

    // ------------------------------------------------------------------ reglas extra

    private void ruleRow(Canvas c, int bit, float t, float b) {
        int id = Game.B_RULE + bit;
        boolean on = Rules.on(g.prog.rules, 1 << bit), pr = g.ui.pressed == id;
        P.card(c, 20f, t, 700f, b, 16f, pr ? Painter.PANEL_HI : Painter.PANEL);
        P.outText(c, Rules.NAME[bit], 42f, t + 30f, 30f, 0xFFFFFFFF, Paint.Align.LEFT);
        W.wrap(c, Rules.INFO[bit], 42f, t + 64f, 520f, 21f, 26f, 0xFFBFD8EC, Paint.Align.LEFT);
        float tw = 92f, th = 48f, tx = 700f - tw - 18f, ty = (t + b) / 2f - th / 2f;
        P.round(c, tx - 3f, ty - 3f, tx + tw + 3f, ty + th + 3f, th / 2f + 3f, Painter.INK);
        P.round(c, tx, ty, tx + tw, ty + th, th / 2f, on ? 0xFF3FD02E : 0xFF5C7C99);
        float kx = on ? tx + tw - th / 2f : tx + th / 2f;
        P.circle(c, kx, ty + th / 2f, th / 2f - 2f, Painter.INK);
        P.circle(c, kx, ty + th / 2f, th / 2f - 5f, 0xFFFFFFFF);
        g.ui.add(id, 20f, t, 700f, b);
    }

    void rules(Canvas c) {
        W.begin(c);
        W.header(c, "REGLAS EXTRA", false);
        for (int i = 0; i < Rules.COUNT; i++) ruleRow(c, i, 88f + i * 120f, 88f + i * 120f + 112f);
        P.text(c, "Valen para la campaña y para el modo local", 360f, 586f, 22f, 0xFF90A4AE, Paint.Align.CENTER);
        hud.button(c, Game.B_BACK, 120f, 614f, 600f, 686f, "LISTO", 0xFF2E9E4A, 32f);
        W.end(c);
    }

    // ------------------------------------------------------------------ garaje

    /** Carta de la coleccion: marco del color del rango, coche, gema y estado. */
    private void carCard(Canvas c, int i, float l, float t, float r, float b, boolean sel) {
        Progress p = g.prog;
        boolean owned = p.has(i), pr = g.ui.pressed == Game.B_GCAR + i;
        int tier = Tier.of(i), tc = Tier.color(tier, g.clock);
        float d = pr ? 2f : 0f, cx = (l + r) / 2f;
        P.card(c, l, t + d, r, b + d, 14f, owned ? tc : Painter.shade(tc, 0.5f));
        P.round(c, l + 4f, t + d + 4f, r - 4f, b + d - 4f, 11f, Painter.shade(tc, owned ? 0.30f : 0.22f));
        c.save();
        c.translate(cx, (t + b) / 2f + d - 3f);
        c.scale(1.4f, 1.4f);
        P.car(c, 0f, 0f, -0.35f, Car.COLORS[i], i, false);
        c.restore();
        if (!owned) {
            P.round(c, l + 4f, t + d + 4f, r - 4f, b + d - 4f, 11f, 0x70061320);
            P.lock(c, r - 17f, t + d + 17f, 20f, 0xFFE0E8F0);
            P.coin(c, cx - 22f, b + d - 13f, 8f);
            P.outText(c, String.valueOf(Car.PRICE[i]), cx - 10f, b + d - 13f, 17f, 0xFFFFE082, Paint.Align.LEFT);
        } else if (p.selected == i) {
            P.circle(c, r - 15f, t + d + 15f, 11.5f, Painter.INK);
            P.circle(c, r - 15f, t + d + 15f, 9f, 0xFF3FD02E);
            P.line(c, r - 20f, t + d + 15f, r - 16.5f, t + d + 19f, 3f, 0xFFFFFFFF);
            P.line(c, r - 16.5f, t + d + 19f, r - 9.5f, t + d + 11f, 3f, 0xFFFFFFFF);
        }
        P.gem(c, l + 16f, t + d + 16f, 8.5f, tc);
        if (sel) {
            int a = 170 + (int) (80f * Math.sin(g.clock * 6f));
            P.roundLine(c, l - 3.5f, t + d - 3.5f, r + 3.5f, b + d + 3.5f, 17f, 4f, (a << 24) | 0xFFFFFF);
        }
        g.ui.add(Game.B_GCAR + i, l, t, r, b);
    }

    void garage(Canvas c) {
        W.begin(c);
        W.header(c, "GARAJE", true);
        Progress p = g.prog;
        int car = g.garageCar;
        boolean owned = p.has(car);
        int tier = Tier.of(car), tc = Tier.color(tier, g.clock);

        // coleccion: 12 cartas
        for (int i = 0; i < Car.COUNT; i++) {
            float l = 21f + (i % 6) * 114f, t = 82f + (i / 6) * 86f;
            carCard(c, i, l, t, l + 108f, t + 80f, i == car);
        }

        // ficha del coche elegido
        float dt = 262f, db = 454f;
        P.card(c, 14f, dt, 706f, db, 20f, tc);
        P.round(c, 20f, dt + 6f, 700f, db - 6f, 15f, Painter.shade(tc, 0.26f));
        P.round(c, 26f, dt + 12f, 256f, db - 12f, 12f, Painter.shade(tc, 0.42f));
        c.save();
        c.translate(141f, dt + 62f);
        c.scale(2.9f, 2.9f);
        P.car(c, 0f, 0f, -0.2f + 0.03f * (float) Math.sin(g.clock * 1.6f), Car.COLORS[car], car, false);
        c.restore();
        Car.Stats s = p.stats(car);
        float[] val = {s.vmax, s.accel, s.brake, s.grip};
        String[] sn = {"VEL", "ACE", "FRE", "AGA"};
        int[] sc = {0xFFEF5350, 0xFFFFA726, 0xFF42A5F5, 0xFF66BB6A};
        for (int k = 0; k < 4; k++) {
            float y = 372f + k * 18f;
            P.text(c, sn[k], 34f, y, 15f, 0xFFE6F2FF, Paint.Align.LEFT);
            P.round(c, 76f, y - 5f, 246f, y + 5f, 5f, Painter.INK);
            float f = Math.max(0.04f, Math.min(1f, val[k] / STAT_MAX[k]));
            P.round(c, 77.5f, y - 3.5f, 77.5f + 167f * f, y + 3.5f, 3.5f, sc[k]);
        }
        P.outFit(c, Car.NAMES[car], 276f, 292f, 44f, 250f, 0xFFFFFFFF, Paint.Align.LEFT);
        if (owned) {
            boolean sel = p.selected == car;
            P.ribbon(c, 634f, 292f, 114f, 30f, sel ? 0xFF2FC21F : 0xFF5C7C99, sel ? "EN USO" : "TUYO", 20f);
        }
        P.gem(c, 292f, 326f, 11f, tc);
        P.outText(c, Tier.NAME[tier], 312f, 326f, 25f, tc, Paint.Align.LEFT);
        P.text(c, Tier.BONUS[tier] > 0f ? "Bono de rango: +" + Tier.pct(Tier.BONUS[tier]) + " velocidad" : "Sin bono de rango", 692f, 326f, 19f, 0xFFD6E6F5, Paint.Align.RIGHT);
        P.textFit(c, Car.BLURB[car], 276f, 357f, 21f, 414f, 0xFFE3F0FB, Paint.Align.LEFT);
        P.outFit(c, "Habilidad: " + Tier.PERK[car], 276f, 387f, 25f, 414f, 0xFFFFD54F, Paint.Align.LEFT);
        W.wrap(c, Tier.INFO[car], 276f, 413f, 414f, 20f, 23f, 0xFFC9E0F2, Paint.Align.LEFT);

        // accion principal
        String label;
        int color;
        if (!owned) {
            boolean can = p.coins >= Car.PRICE[car];
            label = can ? "COMPRAR  ·  " + Car.PRICE[car] : "Te faltan " + (Car.PRICE[car] - p.coins) + " monedas";
            color = can ? 0xFF2FC21F : 0xFF5C7C99;
        } else if (p.selected != car) {
            label = "ELEGIR ESTE COCHE";
            color = 0xFF1E96E8;
        } else {
            label = "COCHE EN USO";
            color = 0xFF5C7C99;
        }
        hud.button(c, Game.B_BUY, 14f, 464f, 706f, 512f, label, color, 28f);

        {
            for (int k = 0; k < 3; k++) {
                float t = 524f + k * 56f, b = t + 48f, my = (t + b) / 2f;
                int lv = owned ? p.up[car][k] : 0;
                P.card(c, 14f, t, 706f, b, 14f, Painter.PANEL);
                P.outFit(c, Car.UPGRADE_NAMES[k], 34f, my, 26f, 190f, 0xFFFFFFFF, Paint.Align.LEFT);
                for (int d = 0; d < Car.MAX_LEVEL; d++) {
                    float dx = 232f + d * 40f;
                    P.circle(c, dx, my, 14.5f, Painter.INK);
                    P.circle(c, dx, my, 12f, d < lv ? 0xFFFFA726 : 0xFF2E5F8C);
                    if (d < lv) P.circle(c, dx - 3f, my - 3f, 4f, 0x66FFFFFF);
                }
                if (lv >= Car.MAX_LEVEL) {
                    P.ribbon(c, 582f, my, 200f, 32f, 0xFF5C7C99, "MÁXIMO", 22f);
                } else if (owned) {
                    int cost = Car.upgradeCost(lv);
                    boolean ok = p.coins >= cost;
                    boolean pr = g.ui.pressed == Game.B_UP0 + k;
                    P.jelly(c, 468f, t + 5f, 694f, b - 5f, 11f, ok ? 0xFF2FC21F : 0xFF5C7C99, pr);
                    P.coin(c, 496f, my - (pr ? 0f : 2f), 12f);
                    P.outText(c, "Mejorar  " + cost, 516f, my - (pr ? 0f : 2f), 23f, 0xFFFFFFFF, Paint.Align.LEFT);
                    g.ui.add(Game.B_UP0 + k, 468f, t, 700f, b);
                }
            }
        }
        if (!owned) {
            P.round(c, 8f, 516f, 712f, 700f, 18f, 0xC4082038);
            P.outText(c, "Compra este coche para poder mejorarlo", 360f, 596f, 25f, 0xFFFFFFFF, Paint.Align.CENTER);
            P.text(c, "Cada carrera te da monedas según tu posición", 360f, 636f, 22f, 0xFFC9E0F2, Paint.Align.CENTER);
        }
        W.end(c);
    }

    private void arrowBtn(Canvas c, int id, float l, float t, float r, float b, boolean right) {
        boolean pr = g.ui.pressed == id;
        P.round(c, l, t, r, b, 18f, pr ? 0xFF455A64 : Painter.PANEL_DK);
        P.arrow(c, (l + r) / 2f, (t + b) / 2f, 40f, right, 0xFFFFFFFF);
        g.ui.add(id, l - 6f, t - 10f, r + 6f, b + 10f);
    }

    // ------------------------------------------------------------------ ajustes y ayuda

    void settings(Canvas c) {
        W.begin(c);
        W.header(c, "AJUSTES", false);
        Progress p = g.prog;
        W.toggle(c, Game.B_SND, 20f, 88f, 700f, 146f, "Sonido", null, p.sound);
        W.toggle(c, Game.B_VIB, 20f, 152f, 700f, 210f, "Vibración", null, p.vibration);
        W.toggle(c, Game.B_AUTO, 20f, 216f, 700f, 296f, "Turbo automático", "Ayuda: el coche gasta el turbo solo en las rectas", p.assist);
        W.toggle(c, Game.B_CAM, 20f, 302f, 700f, 382f, "Cámara con zoom", "Sigue a tu coche como en DrawRace. Apagada: circuito entero", p.camMode == 1);
        int nr = activeRules();
        hud.button(c, Game.B_RULES, 20f, 396f, 700f, 454f, nr > 0 ? "REGLAS EXTRA  ·  " + nr + " activas" : "REGLAS EXTRA", 0xFF6A1B9A, 28f);
        hud.button(c, Game.B_HELP, 20f, 464f, 700f, 522f, "CÓMO SE JUEGA", 0xFF1E88E5, 28f);
        hud.button(c, Game.B_RESET, 20f, 532f, 700f, 590f, "BORRAR PROGRESO", 0xFF8E2A2A, 26f);
        P.text(c, "Trazo GP · versión 1.4", 360f, 626f, 21f, 0xFFD6ECFA, Paint.Align.CENTER);
        P.text(c, "Tus monedas, coches y estrellas se guardan en este teléfono", 360f, 660f, 20f, 0xFFD6ECFA, Paint.Align.CENTER);
        P.text(c, "Letra: Lilita One (licencia SIL Open Font License)", 360f, 692f, 18f, 0xFF9CCBE6, Paint.Align.CENTER);
        W.end(c);
        if (g.confirmReset) confirm(c);
    }

    private void confirm(Canvas c) {
        c.drawColor(0xCC000000);
        g.ui.clear();
        W.begin(c);
        W.panel(c, 70f, 190f, 650f, 520f, Painter.PANEL);
        P.text(c, "¿Borrar todo el progreso?", 360f, 240f, 34f, 0xFFFFFFFF, Paint.Align.CENTER);
        W.wrap(c, "Se perderán monedas, coches, mejoras y estrellas. No se puede deshacer.", 360f, 296f, 500f, 25f, 34f, 0xFFB0BEC5, Paint.Align.CENTER);
        hud.button(c, Game.B_RESET_NO, 96f, 400f, 350f, 490f, "CANCELAR", 0xFF455A64, 28f);
        hud.button(c, Game.B_RESET_YES, 370f, 400f, 624f, 490f, "SÍ, BORRAR", 0xFFC62828, 28f);
        W.end(c);
    }

    void help(Canvas c) {
        W.begin(c);
        W.header(c, "CÓMO SE JUEGA", false);
        W.panel(c, 14f, 84f, 706f, 640f, Painter.PANEL);
        String[] t = {
            "1. Toca tu coche y dibuja con el dedo UNA vuelta completa por el asfalto.",
            "2. Cuanto más suave la trazada, más rápido irás. Verde = rápido, rojo = lento.",
            "3. En carrera mantén pulsado para el TURBO. Úsalo en las rectas: en curva derrapas.",
            "4. LOCAL: todos los circuitos y coches desbloqueados. Cada uno elige coche, dibuja en secreto y se pasa el móvil.",
            "5. REGLAS EXTRA (en Ajustes): rebufo, franjas turbo y charcos, salida perfecta y lluvia.",
            "Teclado: Espacio o Enter = turbo · Q P Z M = turbo de los jugadores 1 a 4 · Retroceso = borrar."
        };
        float y = 126f;
        for (int i = 0; i < t.length; i++) {
            int n = W.wrap(c, t[i], 44f, y, 632f, 23f, 30f, i == t.length - 1 ? 0xFF80DEEA : 0xFFFFFFFF, Paint.Align.LEFT);
            y += n * 30f + 17f;
        }
        hud.button(c, Game.B_MENU, 200f, 654f, 520f, 712f, "ENTENDIDO", 0xFF2E9E4A, 28f);
        W.end(c);
    }
}

package com.trazogp;

/** Datos de partida (monedas, coches, mejoras, resultados) y reglas de la economia. Serializable a texto. */
final class Progress {
    int coins = 0;
    int selected = 0;
    int owned = 1;                                              // mascara de bits de coches comprados
    final int[][] up = new int[Car.COUNT][3];                  // niveles: motor, neumaticos, frenos
    final int[] stars = new int[Tracks.COUNT];
    final float[] best = new float[Tracks.COUNT];              // mejor tiempo de carrera (0 = ninguno)
    boolean sound = true, vibration = true, assist = false;   // assist = turbo automatico
    int races = 0;
    int rules = 0;                                              // reglas opcionales (bits de Rules)
    boolean balanced = true;                                   // local: coches equilibrados
    final int[] localCar = {0, 1, 2, 3};                       // local: coche de cada jugador
    int camMode = 1;                                           // 0 circuito entero, 1 camara que sigue con zoom
    final String[] names = {"", "", "", ""};                   // local: nombres elegidos (vacio = por defecto)
    int drawTime = 30;                                         // local: segundos para dibujar la vuelta (0 = sin limite)
    static final int[] DRAW_TIMES = {20, 30, 45, 0};

    static boolean validDrawTime(int v) {
        for (int t : DRAW_TIMES) if (t == v) return true;
        return false;
    }

    /** Limpia un nombre: letras, numeros, espacios y . - _ ; maximo 10 caracteres. */
    static String cleanName(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length() && b.length() < 10; i++) {
            char ch = s.charAt(i);
            if (Character.isLetterOrDigit(ch) || ch == '.' || ch == '-' || ch == '_' || (ch == ' ' && b.length() > 0)) b.append(ch);
        }
        return b.toString().trim();
    }

    // ------------------------------------------------------------------ reglas

    boolean has(int car) { return (owned & (1 << car)) != 0; }

    boolean unlocked(int track) { return track <= 0 || stars[track - 1] > 0; }

    Car.Stats stats(int car) {
        return Car.effective(car, up[car][0], up[car][1], up[car][2]);
    }

    Car.Stats stats() { return stats(selected); }

    static int starsFor(int position) { return Math.max(0, 4 - position); }

    static int reward(int tier, int position) {
        int[] base = {120, 70, 40, 15};
        float v = base[Math.max(1, Math.min(4, position)) - 1] * (1f + 0.18f * tier);
        return Math.round(v / 5f) * 5;
    }

    boolean buyCar(int car) {
        if (has(car) || coins < Car.PRICE[car]) return false;
        coins -= Car.PRICE[car];
        owned |= 1 << car;
        selected = car;
        return true;
    }

    boolean upgrade(int car, int kind) {
        int lv = up[car][kind];
        if (!has(car) || lv >= Car.MAX_LEVEL) return false;
        int cost = Car.upgradeCost(lv);
        if (coins < cost) return false;
        coins -= cost;
        up[car][kind] = lv + 1;
        return true;
    }

    /** Registra una carrera terminada. Devuelve las monedas ganadas (incluye bonus por estrellas nuevas). */
    int record(int track, int position, float time) {
        races++;
        int gain = reward(Tracks.get(track).tier, position);
        int s = starsFor(position);
        if (s > stars[track]) {
            gain += 60 * (s - stars[track]);
            stars[track] = s;
        }
        if (position <= 3 && (best[track] <= 0f || time < best[track])) best[track] = time;
        coins += gain;
        return gain;
    }

    void reset() {
        coins = 0; selected = 0; owned = 1; races = 0;
        for (int[] u : up) { u[0] = u[1] = u[2] = 0; }
        for (int i = 0; i < stars.length; i++) { stars[i] = 0; best[i] = 0f; }
    }

    // ------------------------------------------------------------------ texto

    String serialize() {
        StringBuilder b = new StringBuilder("v2");
        b.append('|').append(coins).append('|').append(selected).append('|').append(owned).append('|')
         .append(sound ? 1 : 0).append(vibration ? 1 : 0).append(assist ? 1 : 0).append('|').append(races).append('|');
        for (int c = 0; c < Car.COUNT; c++) for (int k = 0; k < 3; k++) b.append(up[c][k]).append(',');
        b.append('|');
        for (int i = 0; i < stars.length; i++) b.append(stars[i]).append(',');
        b.append('|');
        for (int i = 0; i < best.length; i++) b.append(best[i]).append(',');
        b.append('|').append(rules).append('|').append(balanced ? 1 : 0).append('|');
        for (int i = 0; i < localCar.length; i++) b.append(localCar[i]).append(',');
        b.append('|').append(camMode).append('|');
        for (int i = 0; i < names.length; i++) b.append(cleanName(names[i])).append(',');
        b.append('|').append(drawTime);
        return b.toString();
    }

    static Progress parse(String s) {
        Progress p = new Progress();
        if (s == null || !(s.startsWith("v1|") || s.startsWith("v2|"))) return p;
        boolean v1 = s.startsWith("v1|");
        try {
            String[] f = s.split("\\|", -1);
            p.coins = Math.max(0, Integer.parseInt(f[1]));
            p.selected = Math.max(0, Math.min(Car.COUNT - 1, Integer.parseInt(f[2])));
            p.owned = Integer.parseInt(f[3]) | 1;
            p.sound = f[4].charAt(0) == '1';
            p.vibration = f[4].charAt(1) == '1';
            p.assist = f[4].charAt(2) == '1';
            p.races = Math.max(0, Integer.parseInt(f[5]));
            String[] u = f[6].split(",");
            for (int c = 0; c < Car.COUNT; c++) {
                for (int k = 0; k < 3; k++) {
                    int idx = c * 3 + k;
                    if (idx < u.length && u[idx].length() > 0) {
                        p.up[c][k] = Math.max(0, Math.min(Car.MAX_LEVEL, Integer.parseInt(u[idx])));
                    }
                }
            }
            String[] st = f[7].split(",");
            for (int i = 0; i < st.length && i < (v1 ? 12 : Tracks.COUNT); i++) {
                if (st[i].length() > 0) p.stars[v1 ? Tracks.OLD_TO_NEW[i] : i] = Math.max(0, Math.min(3, Integer.parseInt(st[i])));
            }
            String[] bt = f[8].split(",");
            for (int i = 0; i < bt.length && i < (v1 ? 12 : Tracks.COUNT); i++) {
                if (bt[i].length() > 0) p.best[v1 ? Tracks.OLD_TO_NEW[i] : i] = Math.max(0f, Float.parseFloat(bt[i]));
            }
            if (!v1 && f.length >= 12) {
                p.rules = Math.max(0, Integer.parseInt(f[9])) & 15;
                p.balanced = f[10].equals("1");
                String[] lc = f[11].split(",");
                for (int i = 0; i < lc.length && i < p.localCar.length; i++) {
                    if (lc[i].length() > 0) p.localCar[i] = Math.max(0, Math.min(Car.COUNT - 1, Integer.parseInt(lc[i])));
                }
            }
            if (!v1 && f.length >= 14) {
                p.camMode = f[12].equals("0") ? 0 : 1;
                String[] nm = f[13].split(",", -1);
                for (int i = 0; i < nm.length && i < p.names.length; i++) p.names[i] = cleanName(nm[i]);
            }
            if (!v1 && f.length >= 15) {
                int dt = Integer.parseInt(f[14]);
                p.drawTime = validDrawTime(dt) ? dt : 30;
            }
            if (!p.has(p.selected)) p.selected = 0;
        } catch (RuntimeException e) {
            return new Progress();
        }
        return p;
    }
}

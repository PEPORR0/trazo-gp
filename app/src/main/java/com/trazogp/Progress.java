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
        StringBuilder b = new StringBuilder("v1");
        b.append('|').append(coins).append('|').append(selected).append('|').append(owned).append('|')
         .append(sound ? 1 : 0).append(vibration ? 1 : 0).append(assist ? 1 : 0).append('|').append(races).append('|');
        for (int c = 0; c < Car.COUNT; c++) for (int k = 0; k < 3; k++) b.append(up[c][k]).append(',');
        b.append('|');
        for (int i = 0; i < stars.length; i++) b.append(stars[i]).append(',');
        b.append('|');
        for (int i = 0; i < best.length; i++) b.append(best[i]).append(',');
        return b.toString();
    }

    static Progress parse(String s) {
        Progress p = new Progress();
        if (s == null || !s.startsWith("v1|")) return p;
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
            for (int i = 0; i < Tracks.COUNT && i < st.length; i++) {
                if (st[i].length() > 0) p.stars[i] = Math.max(0, Math.min(3, Integer.parseInt(st[i])));
            }
            String[] bt = f[8].split(",");
            for (int i = 0; i < Tracks.COUNT && i < bt.length; i++) {
                if (bt[i].length() > 0) p.best[i] = Math.max(0f, Float.parseFloat(bt[i]));
            }
            if (!p.has(p.selected)) p.selected = 0;
        } catch (RuntimeException e) {
            return new Progress();
        }
        return p;
    }
}

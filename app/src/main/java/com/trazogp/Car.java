package com.trazogp;

/** Coches del juego: especificaciones base, mejoras y rivales. */
final class Car {
    private Car() {}

    /** Prestaciones fisicas (unidades de mundo por segundo). */
    static final class Stats {
        float vmax;    // velocidad maxima
        float accel;   // aceleracion maxima
        float brake;   // frenada maxima
        float grip;    // aceleracion lateral maxima en curva

        Stats(float vmax, float accel, float brake, float grip) {
            this.vmax = vmax; this.accel = accel; this.brake = brake; this.grip = grip;
        }

        Stats scaled(float kv, float ka) {
            return new Stats(vmax * kv, accel * ka, brake * ka, grip * ka);
        }
    }

    static final int COUNT = 12;
    static final int MAX_LEVEL = 5;

    static final String[] NAMES = {"Rayo", "Búfalo", "Gato", "Cohete", "Fantasma", "Víbora", "Tiburón", "Lince", "Trueno",
        "Águila", "Dragón", "Meteoro"};
    static final String[] BLURB = {
        "Equilibrado. Ideal para empezar.",
        "Mucha potencia, poco agarre.",
        "Se pega al asfalto en las curvas.",
        "El más rápido en recta.",
        "Muy completo y muy estable.",
        "Arranca como un rayo: aceleración brutal.",
        "Estable y veloz en las rectas largas.",
        "Maestro de las curvas y las frenadas.",
        "Potencia pura: pide una buena trazada.",
        "Élite: rápido, ágil y muy equilibrado.",
        "Récord de velocidad punta.",
        "El mejor coche del juego."
    };
    /** Descripcion muy corta (una linea) para las listas del modo local. */
    static final String[] TAG = {
        "Equilibrado y fácil de llevar",
        "Potente, pero derrapa",
        "Se pega en las curvas",
        "Rey de las rectas",
        "Completo y muy estable",
        "Arranque brutal",
        "Veloz en rectas largas",
        "Curvas y frenadas de lujo",
        "Potencia pura",
        "Élite muy equilibrada",
        "Velocidad punta récord",
        "El mejor de todos"
    };
    static final String[] STAT_WORDS = {"velocidad", "aceleración", "frenos", "agarre"};

    /** Caracter del coche: prestacion donde mas destaca (0) y donde mas flojea (1), o -1 si ninguna (forma, no potencia total). */
    static int[] traits(int car) {
        float[] avg = new float[4], r = new float[4];
        for (int c = 0; c < COUNT; c++) for (int k = 0; k < 4; k++) avg[k] += BASE[c][k] / COUNT;
        float mean = 0f;
        for (int k = 0; k < 4; k++) { r[k] = BASE[car][k] / avg[k]; mean += r[k] / 4f; }
        int bi = 0, wi = 0;
        for (int k = 1; k < 4; k++) {
            if (r[k] > r[bi]) bi = k;
            if (r[k] < r[wi]) wi = k;
        }
        return new int[] {r[bi] / mean > 1.035f ? bi : -1, r[wi] / mean < 0.95f ? wi : -1};
    }

    static final int[] COLORS = {0xFFE53935, 0xFFFB8C00, 0xFF1E88E5, 0xFF8E24AA, 0xFF00ACC1, 0xFFC0CA33, 0xFF00897B, 0xFFD81B60,
        0xFFFF6F00, 0xFF3949AB, 0xFFB71C1C, 0xFFB0BEC5};
    static final int[] PRICE = {0, 800, 1200, 2200, 4000, 4400, 5400, 6600, 8000, 10000, 12500, 16000};
    //                                  vmax  accel brake grip
    static final float[][] BASE = {
        {440f, 330f, 760f, 520f},
        {480f, 360f, 700f, 470f},
        {420f, 340f, 820f, 600f},
        {520f, 400f, 720f, 480f},
        {500f, 390f, 860f, 600f},
        {515f, 470f, 780f, 560f},
        {575f, 420f, 800f, 545f},
        {530f, 440f, 900f, 660f},
        {620f, 470f, 780f, 560f},
        {600f, 470f, 900f, 680f},
        {680f, 500f, 820f, 620f},
        {660f, 520f, 960f, 740f}
    };

    // Escala global de ritmo (carreras legibles): velocidades x0.86, aceleraciones x0.86^2.
    static final float TIME_V = 0.86f, TIME_A = 0.7396f;

    static final String[] UPGRADE_NAMES = {"Motor", "Neumáticos", "Frenos"};
    private static final int[] UPGRADE_COST = {100, 200, 350, 600, 950};

    /** Prestaciones con mejoras: motor (vel. + aceleracion), neumaticos (agarre), frenos. */
    static Stats effective(int car, int engine, int tires, int brakes) {
        float[] b = BASE[car];
        return new Stats(TIME_V * b[0] * (1f + 0.040f * engine), TIME_A * b[1] * (1f + 0.070f * engine),
                         TIME_A * b[2] * (1f + 0.080f * brakes), TIME_A * b[3] * (1f + 0.060f * tires));
    }

    /**
     * Prestaciones "equilibradas": todos los coches con la misma potencia que el Rayo de serie, pero cada uno
     * con su caracter (mas punta, mas agarre, mas aceleracion...). Se usa en el modo local.
     */
    static Stats balanced(int car) {
        float[] b = BASE[car], r = BASE[0];
        float rv = b[0] / r[0], ra = b[1] / r[1], rb = b[2] / r[2], rg = b[3] / r[3];
        double g = Math.pow(rv, 0.4) * Math.pow(rg, 0.4) * Math.pow(ra, 0.1) * Math.pow(rb, 0.1);
        float e = 1.0f;
        return new Stats(TIME_V * r[0] * (float) Math.pow(rv / g, e), TIME_A * r[1] * (float) Math.pow(ra / g, e),
                         TIME_A * r[2] * (float) Math.pow(rb / g, e), TIME_A * r[3] * (float) Math.pow(rg / g, e));
    }

    /** Coche del modo local: equilibrado, o el coche real con todas las mejoras. */
    static Stats local(int car, boolean balanced) {
        return balanced ? balanced(car) : effective(car, MAX_LEVEL, MAX_LEVEL, MAX_LEVEL);
    }

    /** Coste de pasar del nivel 'level' al siguiente. */
    static int upgradeCost(int level) {
        return UPGRADE_COST[Math.max(0, Math.min(MAX_LEVEL - 1, level))];
    }

    // Rivales
    static final String[] RIVAL_NAMES = {"Vega", "Nikos", "Lupe", "Hugo", "Mika", "Dani", "Rocío", "Bruno", "Ivo", "Sara"};
    static final int[] RIVAL_COLORS = {0xFFFDD835, 0xFF43A047, 0xFFEC407A, 0xFFEEEEEE, 0xFF6D4C41, 0xFF5C6BC0};
}

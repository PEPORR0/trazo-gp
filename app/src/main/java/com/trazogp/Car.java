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

    static final int COUNT = 5;
    static final int MAX_LEVEL = 5;

    static final String[] NAMES = {"Rayo", "Búfalo", "Gato", "Cohete", "Fantasma"};
    static final String[] BLURB = {
        "Equilibrado. Ideal para empezar.",
        "Mucha potencia, poco agarre.",
        "Se pega al asfalto en las curvas.",
        "El más rápido en recta.",
        "Lo mejor de todo."
    };
    static final int[] COLORS = {0xFFE53935, 0xFFFB8C00, 0xFF1E88E5, 0xFF8E24AA, 0xFF00ACC1};
    static final int[] PRICE = {0, 800, 1200, 2200, 4000};
    //                                  vmax  accel brake grip
    static final float[][] BASE = {
        {440f, 330f, 760f, 520f},
        {480f, 360f, 700f, 470f},
        {420f, 340f, 820f, 600f},
        {520f, 400f, 720f, 480f},
        {500f, 390f, 860f, 600f}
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

    /** Coste de pasar del nivel 'level' al siguiente. */
    static int upgradeCost(int level) {
        return UPGRADE_COST[Math.max(0, Math.min(MAX_LEVEL - 1, level))];
    }

    // Rivales
    static final String[] RIVAL_NAMES = {"Vega", "Nikos", "Lupe", "Hugo", "Mika", "Dani", "Rocío", "Bruno", "Ivo", "Sara"};
    static final int[] RIVAL_COLORS = {0xFFFDD835, 0xFF43A047, 0xFFEC407A, 0xFFEEEEEE, 0xFF6D4C41, 0xFF5C6BC0};
}

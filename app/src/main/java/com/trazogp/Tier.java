package com.trazogp;

/**
 * Rangos de los coches (6 niveles, 2 coches por nivel) y su habilidad especial. Cuanto mas alto el rango,
 * mas potente la habilidad. Las habilidades solo actuan con el coche "de verdad" (campana y local sin
 * "coches equilibrados"); en el modo equilibrado no cuentan.
 */
final class Tier {
    private Tier() {}

    static final int COUNT = 6;
    static final String[] NAME = {"COMÚN", "POCO COMÚN", "RARO", "ÉPICO", "LEGENDARIO", "MÍTICO"};
    static final int[] COLOR = {0xFFB0BEC5, 0xFF4CD137, 0xFF29B6F6, 0xFFB44CE0, 0xFFFFB300, 0xFFFF4081};

    /** Bono de rango: velocidad extra permanente (en rectas) que da el rango, ademas de la habilidad. */
    static final float[] BONUS = {0f, 0.01f, 0.02f, 0.03f, 0.045f, 0.06f};

    static String pct(float f) {
        int t = Math.round(f * 1000f);
        return (t / 10) + (t % 10 != 0 ? "," + (t % 10) : "") + "%";
    }

    static int of(int car) { return Math.max(0, Math.min(COUNT - 1, car / 2)); }

    /** Color del rango; el mitico recorre el arcoiris. */
    static int color(int tier, float clock) {
        return tier < COUNT - 1 ? COLOR[tier] : rainbow(clock * 0.35f);
    }

    static int rainbow(float h) {
        h = h - (float) Math.floor(h);
        float x = h * 6f;
        int i = (int) x;
        float f = x - i;
        float q = 1f - f;
        float r, g, b;
        switch (i % 6) {
            case 0: r = 1f; g = f; b = 0.1f; break;
            case 1: r = q; g = 1f; b = 0.1f; break;
            case 2: r = 0.1f; g = 1f; b = f; break;
            case 3: r = 0.1f; g = q; b = 1f; break;
            case 4: r = f; g = 0.1f; b = 1f; break;
            default: r = 1f; g = 0.1f; b = q; break;
        }
        return 0xFF000000 | ((int) (r * 255f) << 16) | ((int) (g * 255f) << 8) | (int) (b * 255f);
    }

    // ---- efectos de las habilidades (indices en V[coche])
    static final int REGEN = 0,      // + recarga del tubo
        POWER = 1,                   // + potencia del turbo
        START = 2,                   // tubo con el que sale (0..1)
        COMEBACK = 3,                // + velocidad si no vas primero
        LAST = 4,                    // + velocidad en la ultima vuelta
        BURST = 5,                   // turbo gratis al empezar cada vuelta (fuerza)
        DRAIN = 6,                   // - gasto del turbo
        SKID = 7,                    // - derrape con turbo en curva
        PAD = 8,                     // + franjas turbo (regla extra)
        SLIP = 9,                    // - efecto del aceite (regla extra); 1 = inmune
        DRAFT = 10,                  // + rebufo (regla extra)
        LAUNCH = 11,                 // + salida perfecta (regla extra)
        N = 12;

    static final float[] NONE = new float[N];
    static final float[][] V = new float[Car.COUNT][N];

    static {
        V[0][REGEN] = 0.40f;
        V[1][DRAIN] = 0.25f; V[1][SLIP] = 0.5f;
        V[2][REGEN] = 0.30f; V[2][SKID] = 0.60f; V[2][PAD] = 0.60f;
        V[3][START] = 1f; V[3][LAUNCH] = 0.80f; V[3][POWER] = 0.10f;
        V[4][REGEN] = 0.40f; V[4][POWER] = 0.10f; V[4][DRAFT] = 1f;
        V[5][POWER] = 0.30f; V[5][DRAIN] = 0.20f;
        V[6][COMEBACK] = 0.12f; V[6][REGEN] = 0.20f;
        V[7][SKID] = 0.80f; V[7][REGEN] = 0.50f; V[7][POWER] = 0.12f; V[7][SLIP] = 1f;
        V[8][START] = 1f; V[8][REGEN] = 1.0f; V[8][POWER] = 0.20f; V[8][DRAIN] = 0.20f;
        V[9][LAST] = 0.16f; V[9][POWER] = 0.25f; V[9][DRAIN] = 0.20f;
        V[10][BURST] = 0.40f; V[10][DRAIN] = 0.30f; V[10][POWER] = 0.20f; V[10][PAD] = 1f;
        V[11][START] = 1f; V[11][REGEN] = 1.5f; V[11][POWER] = 0.35f; V[11][DRAIN] = 0.30f; V[11][SLIP] = 1f;
    }

    static final String[] PERK = {"Chispa", "Tanque grande", "Agarre felino", "Despegue", "Estela", "Veneno", "Remontada",
        "Instinto", "Tormenta", "Pico final", "Aliento de dragón", "Lluvia de estrellas"};
    static final String[] INFO = {
        "Recarga el tubo de turbo un 40% más rápido.",
        "El turbo dura un 33% más y el aceite le afecta la mitad.",
        "Recarga +30%, derrapa un 60% menos con turbo y las franjas turbo rinden +60%.",
        "Sale con el tubo lleno, la salida perfecta rinde mucho más y turbo +10%.",
        "Recarga +40%, turbo +10% y aprovecha el rebufo el doble.",
        "El turbo empuja un 30% más fuerte y dura un 25% más.",
        "Si no vas primero gana hasta un 12% de velocidad. Recarga +20%.",
        "Casi no derrapa, recarga +50%, turbo +12% e ignora el aceite.",
        "Sale con el tubo lleno, recarga el doble, turbo +20% y dura un 25% más.",
        "En la última vuelta gana hasta un 16% de velocidad. Turbo +25%, dura +25%.",
        "Turbo gratis de 2 s en cada vuelta. Turbo +20% y dura un 43% más.",
        "Tubo lleno al salir, recarga x2,5, turbo +35%, dura +43% e ignora el aceite."
    };
}

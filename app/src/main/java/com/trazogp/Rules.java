package com.trazogp;

/** Reglas opcionales (bits guardados en Progress.rules). */
final class Rules {
    private Rules() {}

    static final int DRAFT = 1, PADS = 2, LAUNCH = 4, RAIN = 8;
    static final int COUNT = 4;
    static final String[] NAME = {"Rebufo", "Franjas turbo y charcos", "Salida perfecta", "Lluvia"};
    static final String[] SHORT = {"Rebufo", "Franjas y charcos", "Salida perfecta", "Lluvia"};
    static final String[] INFO = {
        "Pegado al coche de delante ganas velocidad y turbo",
        "Las franjas verdes dan impulso y los charcos de aceite te frenan. Los rivales de la campaña no les afectan",
        "Pulsa el turbo justo al ponerse en verde. Si te adelantas, calas",
        "Menos agarre para todos: la trazada suave importa más"
    };

    static boolean on(int mask, int bit) { return (mask & bit) != 0; }

    /** Prestaciones bajo la lluvia: menos agarre y frenada. */
    static Car.Stats wet(Car.Stats s) { return new Car.Stats(s.vmax, s.accel, s.brake * 0.88f, s.grip * 0.80f); }
}

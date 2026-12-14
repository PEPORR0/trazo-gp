package com.trazogp;

/** Partida local (hotseat) de 2 a 4 jugadores: marcador, orden de turnos y rotacion de la parrilla. */
final class Match {
    static final int MAX = 4;
    static final int[] COLORS = {0xFFE53935, 0xFF1E88E5, 0xFF43A047, 0xFFFDD835};
    static final String[] NAMES = {"Rojo", "Azul", "Verde", "Amarillo"};
    /** Tecla de turbo de cada jugador (letras del teclado fisico: esquinas Q P Z M). */
    static final char[] KEYS = {'Q', 'P', 'Z', 'M'};
    static final int[] LAPS = {1, 2, 3, 5};

    String[] custom;                // nombres elegidos (de Progress); vacio = por defecto

    int players = 2;
    int lapsIdx = 2;                // 3 vueltas
    int trackIdx = 0;
    int raceNo = 0;                 // carreras ya disputadas
    final int[] points = new int[MAX];
    final int[] wins = new int[MAX];
    final float[] best = new float[MAX];   // mejor tiempo de carrera de cada jugador (0 = ninguno)
    final int[] lastPos = new int[MAX];    // posicion en la ultima carrera (1..N)
    final int[] lastPts = new int[MAX];    // puntos ganados en la ultima carrera

    // dibujo por turnos
    int current;                    // jugador que dibuja ahora
    final Line[] lines = new Line[MAX];

    int laps() { return LAPS[lapsIdx]; }

    /** Casilla de parrilla del jugador p en la carrera actual (rota en cada carrera). */
    int slotOf(int p) { return (p + raceNo) % players; }

    boolean hasCustom(int p) { return custom != null && custom[p] != null && custom[p].length() > 0; }

    String name(int p) { return hasCustom(p) ? custom[p] : NAMES[p]; }

    void newRace() {
        current = 0;
        for (int i = 0; i < MAX; i++) lines[i] = null;
    }

    void resetScores() {
        raceNo = 0;
        for (int i = 0; i < MAX; i++) { points[i] = 0; wins[i] = 0; best[i] = 0f; lastPos[i] = 0; lastPts[i] = 0; }
    }

    /** Anota el resultado de la carrera (los coches de la carrera estan en orden de jugador). */
    void record(Race r) {
        for (int p = 0; p < players; p++) {
            int pos = r.positionOf(p);
            int pts = players - pos + 1;
            lastPos[p] = pos;
            lastPts[p] = pts;
            points[p] += pts;
            if (pos == 1) wins[p]++;
            float t = r.racers[p].finish;
            if (t > 0f && (best[p] <= 0f || t < best[p])) best[p] = t;
        }
        raceNo++;
    }

    /** Jugador(es) lider del marcador (el primero en caso de empate; -1 si nadie ha puntuado). */
    int leader() {
        int b = -1;
        for (int p = 0; p < players; p++) {
            if (points[p] > 0 && (b < 0 || points[p] > points[b])) b = p;
        }
        return b;
    }
}

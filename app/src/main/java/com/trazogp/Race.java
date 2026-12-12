package com.trazogp;

import java.util.Random;

/**
 * Una carrera en vivo. Cada coche recorre su linea con un "tiempo base" (tau) que avanza a ritmo 1,
 * o a ritmo 1,3 mientras gasta turbo (tubo de nitro). Los humanos controlan el turbo; los rivales lo
 * gastan solos en las rectas. Si se acelera con turbo en una curva, el coche derrapa y pierde tiempo.
 * Los instantes de llegada salen de la simulacion.
 */
final class Race {
    static final int PLAYER = 3;                  // indice del jugador en el modo campana
    static final float STEP = 1f / 120f;
    static final float NITRO_GAIN = 0.30f;        // +30 % de ritmo con turbo
    static final float NITRO_DRAIN = 1f / 2.4f;   // un tubo lleno dura 2,4 s
    static final float NITRO_CHARGE = 1f / 14f;   // se recarga entero en 14 s
    static final float NITRO_START = 0.5f;
    static final float NITRO_LOCK = 0.4f;         // sin turbo durante la salida
    static final float SKID_K = 3.0f;             // severidad del derrape con turbo en curva
    static final float SKID_MIN = 0.5f;           // ritmo minimo mientras derrapa

    static final class Racer {
        String name;
        int color;
        boolean human;
        boolean auto;           // turbo automatico (rivales y ayuda del jugador)
        int seat = -1;          // puesto de mando de un humano (esquina del tubo)
        int slot;
        Line line;
        float[] cross;          // pasos por meta en tiempo base
        float tau;              // tiempo base recorrido
        float tank = NITRO_START;
        float boost;            // intensidad suavizada del turbo (0..1)
        boolean want;           // quiere turbo (mantener pulsado / decision de la IA)
        boolean active;         // esta gastando turbo ahora
        boolean skid;           // derrapando por usar turbo en curva
        float finish = -1f;     // instante real de llegada
        float[] lapAt;
        int lapsDone;
        float slack;            // IA: paciencia antes de gastar turbo
        float latBase;          // carga lateral sin turbo
        final Line.State st = new Line.State();   // estado para dibujar (con efecto del turbo)
    }

    final Track track;
    final int laps;
    final Racer[] racers;
    final int[] ord;
    float time;
    private float acc;

    private Race(Track tr, int laps, int count) {
        this.track = tr;
        this.laps = laps;
        this.racers = new Racer[count];
        this.ord = new int[count];
    }

    private static Racer racer(Line l, int laps, String name, int color, int slot) {
        Racer r = new Racer();
        r.name = name; r.color = color; r.slot = slot; r.line = l;
        r.cross = l.crossTimes(laps);
        r.lapAt = new float[laps];
        return r;
    }

    private static Line fallback(Track tr, int slot) {
        float[][] raw = Ai.raw(tr, new float[tr.n], slot, 0f, 0f, 700f);
        return Line.build(tr, raw[0], raw[1], tr.n, Ai.refCar().scaled(0.8f, 0.64f));
    }

    private static Line rival(Track tr, int idx, int slot, long seed) {
        Line l = Ai.rival(tr, idx, slot, seed);
        return l != null ? l : fallback(tr, slot);
    }

    /** Campana: tres rivales y el jugador (parrilla 3, la ultima). */
    static Race campaign(Track tr, Line playerLine, int playerColor, boolean autoNitro, long seed) {
        Race rc = new Race(tr, tr.laps, 4);
        Random rnd = new Random(seed);
        int nameBase = rnd.nextInt(Car.RIVAL_NAMES.length);
        int colBase = rnd.nextInt(Car.RIVAL_COLORS.length);
        for (int i = 0; i < 3; i++) {
            Racer r = racer(rival(tr, i, i, seed), tr.laps, Car.RIVAL_NAMES[(nameBase + i * 3) % Car.RIVAL_NAMES.length],
                            Car.RIVAL_COLORS[(colBase + i) % Car.RIVAL_COLORS.length], i);
            r.slack = rnd.nextFloat() * 0.25f;
            r.auto = true;
            rc.racers[i] = r;
        }
        Line pl = playerLine != null ? playerLine : rival(tr, 1, 3, seed + 99);
        Racer p = racer(pl, tr.laps, "Tú", playerColor, 3);
        p.human = true;
        p.auto = autoNitro;
        p.seat = 3;
        rc.racers[PLAYER] = p;
        rc.finishSetup();
        return rc;
    }

    /** Local: solo humanos. lines[i] debe haberse trazado desde la casilla slots[i]. */
    static Race versus(Track tr, Line[] lines, int[] slots, String[] names, int[] colors, int laps) {
        Race rc = new Race(tr, laps, lines.length);
        for (int i = 0; i < lines.length; i++) {
            Racer r = racer(lines[i], laps, names[i], colors[i], slots[i]);
            r.human = true;
            r.seat = i;
            rc.racers[i] = r;
        }
        rc.finishSetup();
        return rc;
    }

    /** Demostracion: cuatro rivales (fondo del menu). */
    static Race demo(Track tr, long seed) {
        Race rc = new Race(tr, tr.laps, 4);
        Random rnd = new Random(seed);
        for (int i = 0; i < 4; i++) {
            Racer r = racer(rival(tr, i % 3, i, seed + i), tr.laps, "IA", Car.RIVAL_COLORS[i % Car.RIVAL_COLORS.length], i);
            r.slack = rnd.nextFloat() * 0.25f;
            r.auto = true;
            rc.racers[i] = r;
        }
        rc.finishSetup();
        return rc;
    }

    private void finishSetup() {
        for (int i = 0; i < ord.length; i++) ord[i] = i;
        for (Racer r : racers) sample(r);
        sortOrder();
    }

    // ------------------------------------------------------------------ simulacion

    /** Mantener pulsado el turbo del humano i. */
    void setWant(int i, boolean on) {
        if (i >= 0 && i < racers.length && racers[i].human && !racers[i].auto) racers[i].want = on;
    }

    private boolean aiWants(Racer r) {
        if (r.finish >= 0f || time < 1.2f) return false;
        int i = ((int) r.st.u) % r.line.n;
        boolean straight = r.line.ahead[i] < 0.0040f && r.latBase < 0.35f;
        if (r.want) return straight && r.tank > 0.03f;
        return straight && r.tank > 0.38f + r.slack;
    }

    /** Estado dibujable del coche: velocidad y carga lateral aumentadas por el turbo. */
    private void sample(Racer r) {
        r.line.stateAt(r.tau, r.st);
        r.latBase = r.st.lat;
        float rate = 1f + NITRO_GAIN * r.boost;
        r.st.speed *= rate;
        r.st.lat = Math.min(1.5f, r.latBase * rate * rate);
    }

    private void stepOnce(float h) {
        time += h;
        for (Racer r : racers) {
            if (r.auto) r.want = aiWants(r);
            boolean on = r.want && r.tank > 0.01f && r.finish < 0f && time > NITRO_LOCK;
            r.active = on;
            r.boost += ((on ? 1f : 0f) - r.boost) * Math.min(1f, h * 9f);
            if (on) r.tank = Math.max(0f, r.tank - h * NITRO_DRAIN);
            else r.tank = Math.min(1f, r.tank + h * NITRO_CHARGE);

            float gain = NITRO_GAIN * r.boost;
            float rate = 1f + gain;
            float latB = r.latBase * rate * rate;
            r.skid = r.boost > 0.05f && latB > 1.0f;
            if (r.skid) rate = Math.max(SKID_MIN, rate - (latB - 1f) * SKID_K);   // se pasa de agarre: derrapa

            float prev = r.tau;
            r.tau += h * rate;
            while (r.lapsDone < laps && r.tau >= r.cross[r.lapsDone]) {
                float f = (r.cross[r.lapsDone] - prev) / Math.max(1e-6f, r.tau - prev);
                r.lapAt[r.lapsDone] = time - h + h * f;
                r.lapsDone++;
            }
            if (r.finish < 0f && r.lapsDone >= laps) r.finish = r.lapAt[laps - 1];
            sample(r);
        }
    }

    /** Avanza dt segundos (con subpasos fijos) y actualiza las posiciones. */
    void advance(float dt) {
        acc += Math.min(dt, 0.1f);
        int guard = 0;
        while (acc >= STEP && guard++ < 60) {
            stepOnce(STEP);
            acc -= STEP;
        }
        if (acc > STEP) acc = 0f;
        sortOrder();
    }

    /** Simula sin dibujar hasta que todos llegan (para los resultados finales). */
    void finishAll() {
        while (!allFinished() && time < 900f) stepOnce(STEP);
        sortOrder();
    }

    // ------------------------------------------------------------------ consultas

    int lapOf(int i) { return Math.min(laps, racers[i].lapsDone + 1); }

    boolean finished(int i) { return racers[i].finish >= 0f; }

    boolean allFinished() {
        for (Racer r : racers) if (r.finish < 0f) return false;
        return true;
    }

    boolean humansFinished() {
        for (Racer r : racers) if (r.human && r.finish < 0f) return false;
        return true;
    }

    /** Ultimo instante de llegada de un humano. */
    float lastHumanFinish() {
        float m = 0f;
        for (Racer r : racers) if (r.human && r.finish > m) m = r.finish;
        return m;
    }

    private boolean before(int a, int b) {
        Racer ra = racers[a], rb = racers[b];
        boolean fa = ra.finish >= 0f, fb = rb.finish >= 0f;
        if (fa && fb) return ra.finish < rb.finish || (ra.finish == rb.finish && a < b);
        if (fa) return true;
        if (fb) return false;
        if (ra.st.prog != rb.st.prog) return ra.st.prog > rb.st.prog;
        return a < b;
    }

    private void sortOrder() {
        for (int i = 1; i < ord.length; i++) {
            int v = ord[i], j = i - 1;
            while (j >= 0 && before(v, ord[j])) { ord[j + 1] = ord[j]; j--; }
            ord[j + 1] = v;
        }
    }

    /** Indices de los coches del primero al ultimo en este instante (array interno: no modificar). */
    int[] order() { return ord; }

    /** Posicion (1..N) del coche i. */
    int positionOf(int i) {
        for (int k = 0; k < ord.length; k++) if (ord[k] == i) return k + 1;
        return ord.length;
    }

    int playerPosition() { return positionOf(PLAYER); }
}

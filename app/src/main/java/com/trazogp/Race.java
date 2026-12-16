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

    // reglas opcionales
    static final float DRAFT_RANGE = 150f, DRAFT_SIDE = 46f, DRAFT_GAIN = 0.07f, DRAFT_TANK = 0.05f;
    static final float PAD_TIME = 1.2f, PAD_GAIN = 0.16f, OIL_TIME = 0.8f, OIL_LOSS = 0.30f;
    static final float LAUNCH_WINDOW = 0.32f, LAUNCH_TIME = 1.3f, LAUNCH_GAIN = 0.24f, FALSE_START = 1.4f;
    static final float BURST_TIME = 2f;
    static final int TAG_NONE = 0, TAG_PERFECT = 1, TAG_FALSE = 2, TAG_PAD = 3, TAG_OIL = 4, TAG_DRAFT = 5;

    static final class Racer {
        String name;
        int color;
        int model;              // forma del coche (0..Car.COUNT-1)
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
        float draft;            // rebufo (0..1)
        float padT, padG, slipT; // tiempo restante y fuerza del impulso (franja/salida) y tiempo de perdida (aceite/calado)
        int tag;                // ultimo suceso para el HUD (TAG_*)
        float tagT;             // tiempo que queda de mostrarlo
        boolean early, launched;
        int inItem = -1;        // objeto de pista sobre el que esta el coche
        int perk = -1;          // coche cuya habilidad especial esta activa (-1: ninguna)
        float[] pk = Tier.NONE; // efectos de esa habilidad
        float nitro = NITRO_GAIN, charge = NITRO_CHARGE, drain = NITRO_DRAIN, skidK = SKID_K;
        float burstT;           // turbo gratis (habilidad Dragon) que queda
        float bonus;            // bono de rango (velocidad extra)
        int rank = 1;           // puesto actual (1 = primero)
        final Line.State st = new Line.State();   // estado para dibujar (con efecto del turbo)
    }

    final Track track;
    final int laps;
    final Racer[] racers;
    final int[] ord;
    float time;
    int rules;                                    // reglas opcionales (bits de Rules)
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
            r.model = Math.min(Car.COUNT - 1, tr.tier * Car.COUNT / Tracks.COUNT + new Random(seed * 31 + i).nextInt(3));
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
            r.model = (int) Math.floorMod(seed + i * 5L, (long) Car.COUNT);
            rc.racers[i] = r;
        }
        rc.finishSetup();
        return rc;
    }

    /** Asigna la forma del coche del jugador i y, si perkOn, su habilidad especial. */
    void setCar(int i, int model, boolean perkOn) {
        Racer r = racers[i];
        r.model = Math.max(0, Math.min(Car.COUNT - 1, model));
        r.perk = perkOn ? r.model : -1;
        r.pk = perkOn ? Tier.V[r.model] : Tier.NONE;
        r.nitro = NITRO_GAIN * (1f + r.pk[Tier.POWER]);
        r.charge = NITRO_CHARGE * (1f + r.pk[Tier.REGEN]);
        r.drain = NITRO_DRAIN * (1f - r.pk[Tier.DRAIN]);
        r.skidK = SKID_K * (1f - r.pk[Tier.SKID]);
        r.tank = Math.max(NITRO_START, r.pk[Tier.START]);
        r.burstT = r.pk[Tier.BURST] > 0f ? BURST_TIME : 0f;
        r.bonus = perkOn ? Tier.BONUS[Tier.of(r.model)] : 0f;
        sample(r);
    }

    private void finishSetup() {
        for (int i = 0; i < ord.length; i++) ord[i] = i;
        for (Racer r : racers) sample(r);
        sortOrder();
    }

    // ------------------------------------------------------------------ simulacion

    /** Mantener pulsado el turbo del humano i. */
    void setWant(int i, boolean on) {
        if (i < 0 || i >= racers.length) return;
        Racer r = racers[i];
        if (!r.human || r.auto) return;
        if (on && !r.want && (rules & Rules.LAUNCH) != 0 && !r.launched && !r.early && time < LAUNCH_WINDOW) {
            r.launched = true;                     // salida perfecta: impulso y un poco de turbo
            r.padT = LAUNCH_TIME;
            r.padG = LAUNCH_GAIN * (1f + r.pk[Tier.LAUNCH]);
            r.tank = Math.min(1f, r.tank + 0.12f);
            tag(r, TAG_PERFECT, 1.8f);
        }
        r.want = on;
    }

    /** El jugador i tenia el turbo pulsado cuando se puso el verde. */
    void falseStart(int i) {
        Racer r = racers[i];
        if (!r.human || r.auto || (rules & Rules.LAUNCH) == 0) return;
        r.early = true;
        r.slipT = FALSE_START;
        tag(r, TAG_FALSE, 1.8f);
    }

    private static void tag(Racer r, int t, float dur) {
        r.tag = t;
        r.tagT = dur;
    }

    /** Rebufo: cuanto mas cerca y mas centrado detras de otro coche, mayor es el efecto. */
    private float draftTarget(Racer r) {
        float best = 0f;
        float ch = (float) Math.cos(r.st.heading), sh = (float) Math.sin(r.st.heading);
        for (Racer o : racers) {
            if (o == r || o.finish >= 0f) continue;
            float gap = o.st.prog - r.st.prog;
            if (gap < 12f || gap > DRAFT_RANGE) continue;
            float lat = Math.abs(-sh * (o.st.x - r.st.x) + ch * (o.st.y - r.st.y));
            if (lat > DRAFT_SIDE) continue;
            float q = (1f - gap / DRAFT_RANGE) * (1f - 0.6f * lat / DRAFT_SIDE);
            if (q > best) best = q;
        }
        return best;
    }

    /** Franjas turbo y charcos de aceite (solo coches humanos, dibujados por jugadores). */
    private void itemsCheck(Racer r) {
        int hit = -1;
        for (int k = 0; k < track.itemCount; k++) {
            float dx = r.st.x - track.ix[k], dy = r.st.y - track.iy[k], rad = track.ir[k];
            float ch = (float) Math.cos(track.ih[k]), sh = (float) Math.sin(track.ih[k]);
            float fwd = dx * ch + dy * sh, lat = -dx * sh + dy * ch;
            boolean in;
            if (track.ik[k] == 0) {
                in = Math.abs(fwd) < rad * 1.35f + 6f && Math.abs(lat) < rad * 0.85f + 9f;
            } else {
                float a = fwd / (rad * 1.38f + 4f), b = lat / (rad * 0.95f + 7f);
                in = a * a + b * b < 1f;
            }
            if (in) { hit = k; break; }
        }
        if (hit >= 0 && hit != r.inItem) {
            if (track.ik[hit] == 0) { r.padT = PAD_TIME; r.padG = PAD_GAIN * (1f + r.pk[Tier.PAD]); tag(r, TAG_PAD, 1.2f); }
            else if (r.pk[Tier.SLIP] < 1f) { r.slipT = OIL_TIME * (1f - r.pk[Tier.SLIP]); tag(r, TAG_OIL, 1.2f); }
        }
        r.inItem = hit;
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
        float rate = 1f + r.nitro * r.boost;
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
            if (on) r.tank = Math.max(0f, r.tank - h * r.drain);
            else r.tank = Math.min(1f, r.tank + h * r.charge);

            float extra = 0f, slow = 1f;
            if (rules != 0) {
                if ((rules & Rules.DRAFT) != 0 && r.finish < 0f) {
                    r.draft += (draftTarget(r) - r.draft) * Math.min(1f, h * 6f);
                    if (r.draft > 0.02f) {
                        extra += DRAFT_GAIN * (1f + r.pk[Tier.DRAFT]) * r.draft;
                        r.tank = Math.min(1f, r.tank + h * DRAFT_TANK * r.draft);
                        if (r.human && r.draft > 0.3f && r.tagT < 0.3f) tag(r, TAG_DRAFT, 0.4f);
                    }
                } else {
                    r.draft = 0f;
                }
                if (r.human && (rules & Rules.PADS) != 0 && r.finish < 0f) itemsCheck(r);
                if (r.padT > 0f) { extra += r.padG * Math.min(1f, r.padT / 0.3f); r.padT -= h; }
                if (r.slipT > 0f) { slow = 1f - OIL_LOSS * Math.min(1f, r.slipT / 0.3f); r.slipT -= h; }
            }
            if (r.tagT > 0f) r.tagT -= h;
            if (r.perk >= 0 && r.finish < 0f) {                    // habilidad especial del coche
                float[] pk = r.pk;
                extra += r.bonus;
                if (pk[Tier.COMEBACK] > 0f && r.rank > 1 && time > 2f) extra += pk[Tier.COMEBACK];
                if (pk[Tier.LAST] > 0f && r.lapsDone >= laps - 1) extra += pk[Tier.LAST];
                if (r.burstT > 0f && time > NITRO_LOCK) {
                    extra += pk[Tier.BURST] * Math.min(1f, r.burstT / 0.3f);
                    r.burstT -= h;
                }
            }

            float gain = r.nitro * r.boost;
            float rate = 1f + gain;
            float latB = r.latBase * rate * rate;
            r.skid = r.boost > 0.05f && latB > 1.0f;
            if (r.skid) rate = Math.max(SKID_MIN, rate - (latB - 1f) * r.skidK);   // se pasa de agarre: derrapa
            rate = (rate + extra * Math.max(0f, 1f - r.latBase * 1.1f)) * slow;   // extras: se apagan en curva fuerte

            float prev = r.tau;
            r.tau += h * rate;
            while (r.lapsDone < laps && r.tau >= r.cross[r.lapsDone]) {
                float f = (r.cross[r.lapsDone] - prev) / Math.max(1e-6f, r.tau - prev);
                r.lapAt[r.lapsDone] = time - h + h * f;
                r.lapsDone++;
                if (r.pk[Tier.BURST] > 0f && r.lapsDone < laps) r.burstT = BURST_TIME;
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
        for (int k = 0; k < ord.length; k++) racers[ord[k]].rank = k + 1;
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

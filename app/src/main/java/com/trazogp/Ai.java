package com.trazogp;

import java.util.Random;

/** Rivales: lineas de carrera sobre el circuito y calibracion de dificultad. */
final class Ai {
    private Ai() {}

    /** Con lluvia los rivales tambien pierden agarre (lo fija Game antes de crear la carrera). */
    static boolean rain;

    /** Coche de referencia (el inicial sin mejoras). */
    static Car.Stats refCar() { return Car.effective(0, 0, 0, 0); }

    /** Razon (tiempo de vuelta rival / vuelta ideal del coche de referencia) segun nivel del circuito. */
    static float ratio(int tier, int idx) {
        float u = Math.max(0f, Math.min(1f, tier / 34f));
        float base = 1.30f - 0.53f * (float) Math.pow(u, 0.9);
        float[] spread = {0.975f, 1.0f, 1.035f};
        return base * spread[idx % 3];
    }

    /**
     * Linea cruda (cerrada) que sigue los desplazamientos 'off' sobre la linea central,
     * empezando en la casilla 'slot' de la parrilla.
     */
    static float[][] raw(Track tr, float[] off, int slot, float wobAmp, float wobPhase, float wobLen) {
        int n = tr.n;
        float[] rx = new float[n], ry = new float[n];
        int s0 = tr.slotIdx(slot);
        float slotLat = tr.slotLateral(slot);
        float maxOff = tr.halfW - 17f;
        for (int j = 0; j < n; j++) {
            int idx = (s0 + j) % n;
            float srel = tr.relToStart(tr.cs[idx]);
            float w;                                    // peso de la posicion de parrilla
            if (srel > 0f) { float q = srel / 180f; w = (float) Math.exp(-q * q); }
            else if (srel >= -160f) w = 1f;
            else { float q = (-srel - 160f) / 180f; w = (float) Math.exp(-q * q); }
            float o = off[idx] + wobAmp * (float) Math.sin(2 * Math.PI * tr.cs[idx] / wobLen + wobPhase);
            if (o > maxOff) o = maxOff;
            if (o < -maxOff) o = -maxOff;
            o = o * (1f - w) + slotLat * w;
            rx[j] = tr.cx[idx] + tr.nx[idx] * o;
            ry[j] = tr.cy[idx] + tr.ny[idx] * o;
        }
        return new float[][] {rx, ry};
    }

    private static final float[] SCALES = {0f, 0.45f, 0.75f, 1.0f, 1.3f};

    /** Mejor desplazamiento (entre varias "agresividades" de la cuerda elastica) y su tiempo de vuelta. */
    static void optimize(Track tr) {
        if (tr.bestOff != null) return;
        float[] band = tr.bandOffsets();
        float bestT = Float.MAX_VALUE;
        float[] bestO = null;
        for (int s = 0; s < SCALES.length; s++) {
            float[] o = new float[tr.n];
            for (int i = 0; i < tr.n; i++) o[i] = band[i] * SCALES[s];
            float[][] r = raw(tr, o, 0, 0f, 0f, 700f);
            Line L = Line.build(tr, r[0], r[1], tr.n, refCar());
            if (L == null || !L.valid) continue;
            if (L.lapTime < bestT) { bestT = L.lapTime; bestO = o; }
        }
        if (bestO == null) { bestO = new float[tr.n]; bestT = 999f; }
        tr.bestOff = bestO;
        tr.bestTime = bestT;
        // potencial del mejor coche en este circuito (los trazados tecnicos dan menos margen: rivales algo mas lentos)
        float[][] r = raw(tr, bestO, 0, 0f, 0f, 700f);
        Line top = Line.build(tr, r[0], r[1], tr.n, Car.effective(Car.COUNT - 1, Car.MAX_LEVEL, Car.MAX_LEVEL, Car.MAX_LEVEL));
        if (top != null && top.valid && top.lapTime > 0f && bestT < 900f) tr.gain = bestT / top.lapTime;
    }

    /** Linea del rival 'idx' (0..2) en la casilla 'slot', calibrada a su nivel de dificultad. */
    static Line rival(Track tr, int idx, int slot, long seed) {
        optimize(tr);
        Random rnd = new Random(seed * 31L + idx * 7919L + tr.tier * 104729L);
        float amp = 2.5f + rnd.nextFloat() * 4f;
        float ph = rnd.nextFloat() * 6.2832f;
        float len = 520f + rnd.nextFloat() * 380f;
        float[][] r = raw(tr, tr.bestOff, slot, amp, ph, len);
        Line L = Line.build(tr, r[0], r[1], tr.n, refCar());
        if (L == null || !L.valid) return null;
        float fix = (float) Math.pow(1.46f / Math.max(1.1f, tr.gain), 0.6f);
        float target = tr.bestTime * ratio(tr.tier, idx) * fix * (1f + (rnd.nextFloat() - 0.5f) * 0.02f);
        float k = L.lapTime / target;
        L.setCar((rain ? Rules.wet(refCar()) : refCar()).scaled(k, k * k));
        return L;
    }
}

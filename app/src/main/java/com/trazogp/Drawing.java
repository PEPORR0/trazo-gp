package com.trazogp;

/**
 * Trazo que dibuja el jugador: empieza en su coche (casilla de parrilla) y da una vuelta al circuito.
 * Se completa solo al volver a la zona de salida. Despues se cierra con una curva suave.
 */
final class Drawing {
    static final float MIN_STEP = 3.5f;
    static final int MAX_POINTS = 2200;

    final Track track;
    final int slot;
    float[] x = new float[1024], y = new float[1024];
    int n;
    float prog;              // avance (relativo a la casilla) del ultimo punto, sin envolver
    boolean complete;
    boolean tooLong;

    private int hint;
    private float last;
    private final float[] out = new float[2];

    Drawing(Track track, int slot) {
        this.track = track;
        this.slot = slot;
        reset();
    }

    void reset() {
        n = 0;
        prog = 0f;
        complete = false;
        tooLong = false;
        float sx = track.slotX(slot), sy = track.slotY(slot);
        x[0] = sx; y[0] = sy; n = 1;
        hint = track.slotIdx(slot);
        track.project(sx, sy, hint, 10, out);
        last = out[1];
    }

    float startX() { return x[0]; }
    float startY() { return y[0]; }
    float endX() { return x[n - 1]; }
    float endY() { return y[n - 1]; }

    /** Fraccion de vuelta dibujada (0..1). */
    float fraction() {
        return Math.max(0f, Math.min(1f, prog / (track.length - 28f)));
    }

    boolean nearEnd(float px, float py, float radius) {
        return PathUtil.dist(px, py, x[n - 1], y[n - 1]) <= radius;
    }

    /** Anade un punto. Devuelve true si se acepto. */
    boolean add(float px, float py) {
        if (complete || tooLong) return false;
        if (n >= MAX_POINTS) { tooLong = true; return false; }
        float dx = px - x[n - 1], dy = py - y[n - 1];
        if (dx * dx + dy * dy < MIN_STEP * MIN_STEP) return false;
        if (n >= x.length) {
            x = java.util.Arrays.copyOf(x, n * 2);
            y = java.util.Arrays.copyOf(y, n * 2);
        }
        x[n] = px; y[n] = py; n++;
        int idx = track.project(px, py, hint, 40, out);
        hint = idx;
        float d = out[1] - last;
        float L = track.length;
        while (d > L / 2) d -= L;
        while (d <= -L / 2) d += L;
        prog += d;
        last = out[1];
        if (n > 20 && prog >= L - 28f) complete = true;
        return true;
    }

    /**
     * Piloto automatico: termina la vuelta siguiendo la linea central desde donde se dejo el trazo
     * (enlaza con suavidad). Se usa cuando se agota el tiempo para dibujar.
     */
    void autoComplete() {
        if (tooLong) reset();
        if (complete) return;
        int si = track.project(x[n - 1], y[n - 1], hint, 60, out);
        float off0 = out[0];
        float lim = track.halfW - 14f;
        off0 = Math.max(-lim, Math.min(lim, off0));
        float blend = 170f;
        int guard = (int) (track.length / Track.DS) + 20;
        for (int k = 2; k < guard && !complete; k += 2) {
            int i = track.wrapIdx(si + k);
            float f = Math.min(1f, k * Track.DS / blend);
            f = f * f * (3f - 2f * f);
            float w = off0 * (1f - f);
            if (!add(track.cx[i] + track.nx[i] * w, track.cy[i] + track.ny[i] * w) && n >= MAX_POINTS) break;
        }
    }

    /** Se puede cerrar y correr (vuelta casi completa)? */
    boolean closable() {
        return n > 20 && !tooLong && prog >= track.length - 130f;
    }

    /** Polilinea cerrada: puntos dibujados + curva suave de vuelta a la casilla. */
    float[][] closedRaw() {
        int bridge = 14;
        float[] rx = new float[n + bridge], ry = new float[n + bridge];
        System.arraycopy(x, 0, rx, 0, n);
        System.arraycopy(y, 0, ry, 0, n);
        int cnt = n;
        float ex = x[n - 1], ey = y[n - 1];
        float sx = x[0], sy = y[0];
        float chord = PathUtil.dist(ex, ey, sx, sy);
        if (chord > 4f) {
            int k = Math.max(0, n - 6);
            float tex = ex - x[k], tey = ey - y[k];
            float tl = (float) Math.sqrt(tex * tex + tey * tey);
            if (tl < 1e-3f) { tex = sx - ex; tey = sy - ey; tl = Math.max(1e-3f, chord); }
            tex /= tl; tey /= tl;
            int si = track.slotIdx(slot);
            float tsx = track.tx[si], tsy = track.ty[si];
            for (int i = 1; i <= bridge; i++) {
                float t = i / (float) (bridge + 1);
                float t2 = t * t, t3 = t2 * t;
                float h00 = 2 * t3 - 3 * t2 + 1, h10 = t3 - 2 * t2 + t, h01 = -2 * t3 + 3 * t2, h11 = t3 - t2;
                rx[cnt] = h00 * ex + h10 * chord * tex + h01 * sx + h11 * chord * tsx;
                ry[cnt] = h00 * ey + h10 * chord * tey + h01 * sy + h11 * chord * tsy;
                cnt++;
            }
        }
        float[] ox = new float[cnt], oy = new float[cnt];
        System.arraycopy(rx, 0, ox, 0, cnt);
        System.arraycopy(ry, 0, oy, 0, cnt);
        return new float[][] {ox, oy};
    }
}

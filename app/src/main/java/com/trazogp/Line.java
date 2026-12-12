package com.trazogp;

/**
 * Trayectoria cerrada de un coche (la dibujada por el jugador o la de un rival).
 * Se limpia, se ajusta al corredor del circuito, se calcula su curvatura y el perfil de velocidad
 * (limite de agarre en curva + aceleracion/frenada con circulo de friccion) y la linea de tiempo.
 * La carrera es determinista: el coche recorre la linea con la velocidad del perfil.
 */
final class Line {
    static final float DS = 5f;
    static final float VFLOOR = 30f;
    static final float LAM1 = 320f, LAM0 = 120f;           // filtro del trazo (longitudes de onda)
    static final float GRASS_V = 0.45f, GRASS_G = 0.55f;   // hierba: velocidad y agarre
    static final float WALL_V = 0.20f, WALL_G = 0.35f;     // roce con la valla

    Track track;
    Car.Stats car;
    int n;
    float length, ds;
    float[] x, y, hx, hy, kappa, gc, ahead;
    byte[] zone;            // 0 asfalto, 1 hierba, 2 valla
    float[] prog;           // n+1: progreso (relativo a la meta, sin envolver)
    float[] v, v1;          // n+1: velocidad estacionaria y de la 1a vuelta (salida parada)
    float[] t1, t2;         // n+1: tiempos acumulados
    float winding;
    boolean valid;
    float crossIdx;         // indice fraccionario del primer cruce de meta
    float lapTime;          // vuelta en regimen estacionario
    int grassCount, wallCount;

    /** Estado del coche en un instante. */
    static final class State {
        float x, y, heading, speed, lat, prog, u;
        int zone, lap;
    }

    private Line() {}

    /** Construye la linea a partir de una polilinea CERRADA 'cruda'. Devuelve null si es degenerada. */
    static Line build(Track tr, float[] rx, float[] ry, int rn, Car.Stats car) {
        if (rn < 6) return null;
        for (int i = 0; i < rn; i++) {
            if (!(Math.abs(rx[i]) < 1e5f) || !(Math.abs(ry[i]) < 1e5f)) return null;
        }
        if (PathUtil.closedLength(rx, ry, rn) > 2.2f * tr.length + 400f) return null;   // trazo desmesurado
        float[][] r = PathUtil.resampleClosed(rx, ry, rn, DS);
        if (r == null) return null;
        float[] x = r[0], y = r[1];
        int n = x.length;
        if (n < 40) return null;
        PathUtil.lowpassClosed(x, y, n, PathUtil.closedLength(x, y, n) / n, LAM1, LAM0);
        // el coche no puede salirse de las vallas: se proyecta de vuelta al corredor
        float[] out = new float[2];
        int hint = tr.nearestIndex(x[0], y[0]);
        for (int i = 0; i < n; i++) {
            int idx = tr.project(x[i], y[i], hint, 30, out);
            hint = idx;
            float off = out[0];
            if (off > tr.limit || off < -tr.limit) {
                float target = off > 0 ? tr.limit : -tr.limit;
                x[i] += (target - off) * tr.nx[idx];
                y[i] += (target - off) * tr.ny[idx];
            }
        }
        r = PathUtil.resampleClosed(x, y, n, DS);
        if (r == null) return null;
        x = r[0]; y = r[1]; n = x.length;
        PathUtil.taubinClosed(x, y, n, 6);
        Line L = new Line();
        L.track = tr; L.car = car; L.n = n; L.x = x; L.y = y;
        L.length = PathUtil.closedLength(x, y, n);
        L.ds = L.length / n;
        L.analyze();
        if (L.valid) L.solve();
        return L;
    }

    // ------------------------------------------------------------------ analisis geometrico

    private void analyze() {
        Track tr = track;
        hx = new float[n]; hy = new float[n];
        for (int i = 0; i < n; i++) {
            int a = PathUtil.wrap(i - 1, n), b = PathUtil.wrap(i + 1, n);
            float dx = x[b] - x[a], dy = y[b] - y[a];
            float l = (float) Math.sqrt(dx * dx + dy * dy);
            if (l < 1e-6f) { hx[i] = 1; hy[i] = 0; } else { hx[i] = dx / l; hy[i] = dy / l; }
        }
        kappa = PathUtil.curvature(x, y, n, 7);
        PathUtil.smoothScalarClosed(kappa, n, 2);
        ahead = new float[n];                              // curvatura maxima en los proximos ~220 u
        int win = Math.round(220f / ds);
        for (int i = 0; i < n; i++) {
            float m = 0f;
            for (int j = 0; j <= win; j += 2) {
                float a = Math.abs(kappa[(i + j) % n]);
                if (a > m) m = a;
            }
            ahead[i] = m;
        }

        zone = new byte[n];
        prog = new float[n + 1];
        float[] out = new float[2];
        float L = tr.length;
        int hint = tr.nearestIndex(x[0], y[0]);
        float last = 0;
        for (int i = 0; i < n; i++) {
            int idx = tr.project(x[i], y[i], hint, 30, out);
            hint = idx;
            float ad = Math.abs(out[0]);
            byte z = ad >= tr.limit - 1.5f ? (byte) 2 : (ad > tr.halfW + 2f ? (byte) 1 : (byte) 0);
            zone[i] = z;
            if (z == 1) grassCount++; else if (z == 2) wallCount++;
            if (i == 0) {
                prog[0] = tr.relToStart(out[1]);
            } else {
                float d = out[1] - last;
                while (d > L / 2) d -= L;
                while (d <= -L / 2) d += L;
                prog[i] = prog[i - 1] + d;
            }
            last = out[1];
        }
        tr.project(x[0], y[0], hint, 30, out);
        float d = out[1] - last;
        while (d > L / 2) d -= L;
        while (d <= -L / 2) d += L;
        prog[n] = prog[n - 1] + d;
        winding = (prog[n] - prog[0]) / L;

        // primer cruce de la meta
        float target = prog[0] <= 0 ? 0f : L;
        crossIdx = -1;
        for (int i = 0; i < n; i++) {
            if (prog[i] < target && prog[i + 1] >= target) {
                float den = prog[i + 1] - prog[i];
                crossIdx = i + (den > 1e-6f ? (target - prog[i]) / den : 0f);
                break;
            }
        }
        valid = winding > 0.85f && winding < 1.15f && crossIdx >= 0;
    }

    // ------------------------------------------------------------------ perfil de velocidad

    /** Cambia de coche reutilizando la geometria ya analizada. */
    void setCar(Car.Stats c) {
        car = c;
        solve();
    }

    private static float friction(float v, float k, float g) {
        float u = v * v * Math.abs(k) / g;
        if (u >= 1f) return 0.15f;
        return Math.max(0.15f, (float) Math.sqrt(1f - u * u));
    }

    private void solve() {
        float[] vcap = new float[n];
        gc = new float[n];
        for (int i = 0; i < n; i++) {
            float g = car.grip, vm = car.vmax;
            if (zone[i] == 1) { g *= GRASS_G; vm *= GRASS_V; }
            else if (zone[i] == 2) { g *= WALL_G; vm *= WALL_V; }
            gc[i] = g;
            float k = Math.max(Math.abs(kappa[i]), 1e-5f);
            vcap[i] = Math.max(VFLOOR, Math.min(vm, (float) Math.sqrt(g / k)));
        }
        float[] vv = vcap.clone();
        for (int pass = 0; pass < 3; pass++) {
            for (int s = 2 * n - 1; s >= 0; s--) {                 // frenada
                int i = s % n, j = (i + 1) % n;
                float f = friction(vv[i], kappa[i], gc[i]);
                float m = (float) Math.sqrt(vv[j] * vv[j] + 2f * car.brake * f * ds);
                if (m < vv[i]) vv[i] = m;
            }
            for (int s = 0; s < 2 * n; s++) {                       // aceleracion
                int i = s % n, j = (i + 1) % n;
                float f = friction(vv[i], kappa[i], gc[i]);
                float q = vv[i] / car.vmax;
                float a = car.accel * Math.max(0f, 1f - q * q) * f;
                float m = (float) Math.sqrt(vv[i] * vv[i] + 2f * a * ds);
                if (m < vv[j]) vv[j] = m;
            }
        }
        v = new float[n + 1];
        System.arraycopy(vv, 0, v, 0, n);
        v[n] = vv[0];

        v1 = new float[n + 1];                                      // 1a vuelta: salida parada
        v1[0] = 0f;
        for (int i = 0; i < n; i++) {
            float f = friction(v1[i], kappa[i], gc[i]);
            float q = v1[i] / car.vmax;
            float a = car.accel * Math.max(0f, 1f - q * q) * f;
            float m = (float) Math.sqrt(v1[i] * v1[i] + 2f * a * ds);
            v1[i + 1] = Math.min(m, v[i + 1]);
        }
        t1 = new float[n + 1];
        t2 = new float[n + 1];
        for (int i = 0; i < n; i++) {
            t1[i + 1] = t1[i] + 2f * ds / Math.max(1f, v1[i] + v1[i + 1]);
            t2[i + 1] = t2[i] + 2f * ds / (v[i] + v[i + 1]);
        }
        lapTime = t2[n];
        if (!(lapTime > 0.5f) || Float.isNaN(lapTime) || Float.isInfinite(t1[n])) valid = false;
    }

    // ------------------------------------------------------------------ linea de tiempo

    private float invSeg(float[] tt, float[] vv, float u) {
        int i = (int) u;
        if (i >= n) i = n - 1;
        if (i < 0) i = 0;
        float s = (u - i) * ds;
        float dt = tt[i + 1] - tt[i];
        float v0 = vv[i], v1_ = vv[i + 1];
        float a = dt > 1e-9f ? (v1_ - v0) / dt : 0f;
        float tau;
        if (Math.abs(a) < 1e-3f) tau = s / Math.max(v0, 1e-3f);
        else tau = (-v0 + (float) Math.sqrt(Math.max(0f, v0 * v0 + 2f * a * s))) / a;
        return tt[i] + Math.max(0f, Math.min(dt, tau));
    }

    private float seekSeg(float[] tt, float[] vv, float t) {
        int lo = 0, hi = n;
        while (hi - lo > 1) {
            int mid = (lo + hi) >>> 1;
            if (tt[mid] <= t) lo = mid; else hi = mid;
        }
        float dt = tt[lo + 1] - tt[lo];
        float tau = Math.max(0f, Math.min(dt, t - tt[lo]));
        float v0 = vv[lo], v1_ = vv[lo + 1];
        float a = dt > 1e-9f ? (v1_ - v0) / dt : 0f;
        float s = v0 * tau + 0.5f * a * tau * tau;
        return lo + Math.max(0f, Math.min(1f, s / ds));
    }

    /** Indice acumulado (fraccionario, sin envolver) recorrido en el instante t. */
    float uAt(float t) {
        if (t <= 0f) return 0f;
        if (t <= t1[n]) return seekSeg(t1, v1, t);
        float tt = t - t1[n];
        int full = (int) (tt / t2[n]);
        float rem = tt - full * t2[n];
        return n * (1 + full) + seekSeg(t2, v, rem);
    }

    /** Instante en que se alcanza el indice acumulado u. */
    float timeAt(float u) {
        if (u <= 0f) return 0f;
        if (u <= n) return invSeg(t1, v1, u);
        float uu = u - n;
        int full = (int) (uu / n);
        float rem = uu - full * n;
        return t1[n] + full * t2[n] + invSeg(t2, v, rem);
    }

    /** Instantes de paso por meta (uno por vuelta). */
    float[] crossTimes(int laps) {
        float[] r = new float[laps];
        for (int k = 0; k < laps; k++) r[k] = timeAt(crossIdx + n * k);
        return r;
    }

    void stateAt(float t, State s) {
        float u = uAt(t);
        int lap = (int) (u / n);
        float ul = u - lap * n;
        int i = (int) ul;
        if (i >= n) i = n - 1;
        float f = ul - i;
        int j = (i + 1) % n;
        s.u = u;
        s.lap = lap;
        s.x = x[i] + (x[j] - x[i]) * f;
        s.y = y[i] + (y[j] - y[i]) * f;
        float ax = hx[i] + (hx[j] - hx[i]) * f, ay = hy[i] + (hy[j] - hy[i]) * f;
        s.heading = (float) Math.atan2(ay, ax);
        float[] vv = lap == 0 ? v1 : v;
        float q = vv[i] * vv[i] + (vv[i + 1] * vv[i + 1] - vv[i] * vv[i]) * f;
        s.speed = (float) Math.sqrt(Math.max(0f, q));
        float k = kappa[i] + (kappa[j] - kappa[i]) * f;
        float g = gc[i];
        s.lat = Math.min(1.2f, s.speed * s.speed * Math.abs(k) / g);
        s.zone = zone[i];
        s.prog = prog[i] + (prog[i + 1] - prog[i]) * f + lap * (prog[n] - prog[0]);
    }
}

package com.trazogp;

import java.util.ArrayList;
import java.util.Random;

/**
 * Circuito: linea central cerrada y muestreada a paso uniforme.
 * Se define con un poligono y un radio de curva por vertice (cada esquina se redondea con un arco).
 */
final class Track {
    static final float DS = 5f;          // separacion entre muestras de la linea central
    static final float GRASS = 30f;      // franja de hierba entre el asfalto y la valla
    static final int SLOTS = 4;

    final String name;
    final int tier;
    final int laps;
    final long seed;
    final float halfW;                   // semi-ancho del asfalto
    final float limit;                   // distancia de la valla a la linea central
    int theme;                           // 0 hierba, 1 desierto, 2 nieve, 3 noche
    boolean fast;                        // circuito de alta velocidad

    int n;
    float[] cx, cy, tx, ty, nx, ny, cs;  // posicion, tangente, normal (izquierda) y arco acumulado
    float length;
    int startIdx;
    float minX, minY, maxX, maxY;
    float[] decX = new float[0], decY = new float[0], decR = new float[0];
    boolean hasStand;                                       // grada junto a la meta
    float standX, standY, standAng;
    int[] decK = new int[0];                                // 0 arbol, 1 arbusto, 2 especial del tema (roca, cactus, monton de nieve)
    float[] lampX = new float[0], lampY = new float[0];     // farolas (tema nocturno)
    private float[] band;                // cache del desplazamiento "cuerda elastica"
    float[] bestOff;                     // mejor linea de carrera (cache, ver Ai.optimize)
    float bestTime;                      // vuelta con esa linea y el coche de referencia
    float gain = 1.46f;                  // cuanto mas rapido es el mejor coche (al maximo) que el de referencia en este circuito

    Track(String name, int tier, int laps, float width, float[] poly, float[] radii,
          float startX, float startY, long seed) {
        this.name = name;
        this.tier = tier;
        this.laps = laps;
        this.seed = seed;
        this.halfW = width / 2f;
        this.limit = halfW + GRASS;
        buildCenterline(poly, radii);
        if (Float.isNaN(startX)) {
            startIdx = straightestIndex();
        } else {                       // meta: muestra mas cercana al punto indicado
            float bd = Float.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                float d = PathUtil.dist(cx[i], cy[i], startX, startY);
                if (d < bd) { bd = d; startIdx = i; }
            }
        }
        buildDecor();
        buildItems();
    }

    // ------------------------------------------------------------------ construccion

    private void buildCenterline(float[] poly, float[] radii) {
        int m = poly.length / 2;
        ArrayList<float[]> pts = new ArrayList<float[]>();
        for (int i = 0; i < m; i++) {
            float vx = poly[2 * i], vy = poly[2 * i + 1];
            int pi = (i + m - 1) % m, ni = (i + 1) % m;
            float ax = poly[2 * pi] - vx, ay = poly[2 * pi + 1] - vy;
            float bx = poly[2 * ni] - vx, by = poly[2 * ni + 1] - vy;
            float la = (float) Math.sqrt(ax * ax + ay * ay);
            float lb = (float) Math.sqrt(bx * bx + by * by);
            ax /= la; ay /= la; bx /= lb; by /= lb;
            float cosPhi = Math.max(-1f, Math.min(1f, ax * bx + ay * by));
            float phi = (float) Math.acos(cosPhi);            // angulo interior
            float r = radii[i];
            if (r <= 0.5f || phi > Math.PI - 0.02f) {          // recto: sin arco
                pts.add(new float[] {vx, vy});
                continue;
            }
            float tanHalf = (float) Math.tan(phi / 2);
            float t = r / tanHalf;
            float tmax = 0.5f * Math.min(la, lb);
            if (t > tmax) { t = tmax; r = t * tanHalf; }
            float p1x = vx + ax * t, p1y = vy + ay * t;
            float p2x = vx + bx * t, p2y = vy + by * t;
            float bisx = ax + bx, bisy = ay + by;
            float bl = (float) Math.sqrt(bisx * bisx + bisy * bisy);
            bisx /= bl; bisy /= bl;
            float dc = r / (float) Math.sin(phi / 2);
            float ccx = vx + bisx * dc, ccy = vy + bisy * dc;
            float a1 = (float) Math.atan2(p1y - ccy, p1x - ccx);
            float a2 = (float) Math.atan2(p2y - ccy, p2x - ccx);
            float delta = PathUtil.wrapAngle(a2 - a1);
            int steps = Math.max(2, (int) Math.ceil(Math.abs(delta) * r / 3f));
            for (int s = 0; s <= steps; s++) {
                float a = a1 + delta * s / steps;
                pts.add(new float[] {ccx + r * (float) Math.cos(a), ccy + r * (float) Math.sin(a)});
            }
        }
        int k = pts.size();
        float[] rx = new float[k], ry = new float[k];
        for (int i = 0; i < k; i++) { rx[i] = pts.get(i)[0]; ry[i] = pts.get(i)[1]; }
        float[][] rs = PathUtil.resampleClosed(rx, ry, k, DS);
        cx = rs[0]; cy = rs[1]; n = cx.length;
        PathUtil.smoothClosed(cx, cy, n, 2);
        tx = new float[n]; ty = new float[n]; nx = new float[n]; ny = new float[n]; cs = new float[n];
        float acc = 0;
        minX = minY = Float.MAX_VALUE; maxX = maxY = -Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            int a = PathUtil.wrap(i - 1, n), b = PathUtil.wrap(i + 1, n);
            float dx = cx[b] - cx[a], dy = cy[b] - cy[a];
            float l = (float) Math.sqrt(dx * dx + dy * dy);
            tx[i] = dx / l; ty[i] = dy / l;
            nx[i] = -ty[i]; ny[i] = tx[i];
            cs[i] = acc;
            acc += PathUtil.dist(cx[i], cy[i], cx[b], cy[b]);
            minX = Math.min(minX, cx[i]); maxX = Math.max(maxX, cx[i]);
            minY = Math.min(minY, cy[i]); maxY = Math.max(maxY, cy[i]);
        }
        length = acc;
    }

    /** Centro del tramo mas recto (curvatura media minima en +-200 unidades). */
    private int straightestIndex() {
        float[] k = PathUtil.curvature(cx, cy, n, 4);
        int w = Math.round(200f / DS);
        int best = 0;
        float bs = Float.MAX_VALUE;
        for (int i = 0; i < n; i += 2) {
            float s = 0;
            for (int j = -w; j <= w; j += 2) s += Math.abs(k[PathUtil.wrap(i + j, n)]);
            if (s < bs) { bs = s; best = i; }
        }
        return best;
    }

    /** Busca un hueco libre junto a la recta de meta para la grada. */
    private void computeStand() {
        hasStand = false;
        int si = startIdx;
        float d = limit + 38f;
        int skip = Math.round(260f / DS);
        for (int side = 1; side >= -1; side -= 2) {
            float x = cx[si] + nx[si] * d * side, y = cy[si] + ny[si] * d * side;
            boolean ok = true;
            for (int q = -1; q <= 1 && ok; q++) {
                float px = x + tx[si] * 70f * q, py = y + ty[si] * 70f * q;
                for (int i = 0; i < n; i += 2) {
                    int di = Math.abs(i - si);
                    di = Math.min(di, n - di);
                    if (di < skip) continue;
                    float dx = px - cx[i], dy = py - cy[i];
                    if (dx * dx + dy * dy < (limit + 64f) * (limit + 64f)) { ok = false; break; }
                }
            }
            if (ok) {
                hasStand = true;
                standX = x;
                standY = y;
                standAng = (float) Math.atan2(ty[si], tx[si]);
                return;
            }
        }
    }

    private void buildDecor() {
        computeStand();
        Random rnd = new Random(seed);
        float pad = limit + 230f;
        int tries = 420, cap = 90;
        float[] ax = new float[cap], ay = new float[cap], ar = new float[cap];
        int[] ak = new int[cap];
        int cnt = 0;
        float minD = limit + 44f;
        for (int t = 0; t < tries && cnt < cap; t++) {
            float px = minX - pad + rnd.nextFloat() * (maxX - minX + 2 * pad);
            float py = minY - pad + rnd.nextFloat() * (maxY - minY + 2 * pad);
            float kq = rnd.nextFloat();
            int kind = kq < 0.58f ? 0 : (kq < 0.82f ? 1 : 2);
            float rad = kind == 0 ? 14f + rnd.nextFloat() * 14f : (kind == 1 ? 8f + rnd.nextFloat() * 6f : 11f + rnd.nextFloat() * 10f);
            float best = Float.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                float dx = px - cx[i], dy = py - cy[i];
                float d2 = dx * dx + dy * dy;
                if (d2 < best) best = d2;
            }
            if (Math.sqrt(best) < minD + rad) continue;
            if (hasStand && PathUtil.dist(px, py, standX, standY) < 104f + rad) continue;
            boolean clash = false;
            for (int j = 0; j < cnt; j++) {
                if (PathUtil.dist(px, py, ax[j], ay[j]) < rad + ar[j] + 4f) { clash = true; break; }
            }
            if (clash) continue;
            ax[cnt] = px; ay[cnt] = py; ar[cnt] = rad; ak[cnt] = kind; cnt++;
        }
        decX = new float[cnt]; decY = new float[cnt]; decR = new float[cnt]; decK = new int[cnt];
        System.arraycopy(ak, 0, decK, 0, cnt);
        System.arraycopy(ax, 0, decX, 0, cnt);
        System.arraycopy(ay, 0, decY, 0, cnt);
        System.arraycopy(ar, 0, decR, 0, cnt);
        if (theme == 3) buildLamps();
    }

    /** Farolas cada ~260 unidades en el lado libre de la pista (circuito nocturno). */
    private void buildLamps() {
        float step = 260f;
        int cntMax = (int) (length / step) + 2;
        float[] lx = new float[cntMax], ly = new float[cntMax];
        int c = 0;
        float off = limit + 30f;
        for (float a = 40f; a < length - 60f && c < cntMax; a += step) {
            int i = 0;
            for (int k = 0; k < n; k++) if (cs[k] >= a) { i = k; break; }
            for (int side = 1; side >= -1 && side != 0; side -= 2) {
                float x = cx[i] + nx[i] * off * side, y = cy[i] + ny[i] * off * side;
                float best = Float.MAX_VALUE;
                for (int k = 0; k < n; k += 2) {
                    float dx = x - cx[k], dy = y - cy[k];
                    best = Math.min(best, dx * dx + dy * dy);
                }
                if (Math.sqrt(best) >= off - 4f) { lx[c] = x; ly[c] = y; c++; break; }
            }
        }
        lampX = new float[c]; lampY = new float[c];
        System.arraycopy(lx, 0, lampX, 0, c);
        System.arraycopy(ly, 0, lampY, 0, c);
    }

    // ------------------------------------------------------------------ consultas

    int wrapIdx(int i) { return PathUtil.wrap(i, n); }

    /**
     * Proyecta un punto sobre la linea central cerca de 'hint' (ventana +-win muestras).
     * out[0] = desplazamiento lateral con signo (positivo = izquierda de la marcha),
     * out[1] = progreso a lo largo del circuito. Devuelve el indice de la muestra.
     */
    int project(float px, float py, int hint, int win, float[] out) {
        int best = wrapIdx(hint);
        float bd = Float.MAX_VALUE;
        for (int k = -win; k <= win; k++) {
            int i = wrapIdx(hint + k);
            float dx = px - cx[i], dy = py - cy[i];
            float d2 = dx * dx + dy * dy;
            if (d2 < bd) { bd = d2; best = i; }
        }
        float dx = px - cx[best], dy = py - cy[best];
        out[0] = dx * nx[best] + dy * ny[best];
        out[1] = cs[best] + dx * tx[best] + dy * ty[best];
        return best;
    }

    /** Muestra mas cercana de toda la linea central. */
    int nearestIndex(float px, float py) {
        int best = 0;
        float bd = Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            float dx = px - cx[i], dy = py - cy[i];
            float d2 = dx * dx + dy * dy;
            if (d2 < bd) { bd = d2; best = i; }
        }
        return best;
    }

    /** Progreso relativo a la meta, en (-L/2, L/2]. */
    float relToStart(float s) {
        float r = s - cs[startIdx];
        while (r > length / 2) r -= length;
        while (r <= -length / 2) r += length;
        return r;
    }

    float slotBehind(int k) { return 34f + 40f * k; }
    float slotLateral(int k) { return (k % 2 == 0 ? 1f : -1f) * 16f; }
    int slotIdx(int k) { return wrapIdx(startIdx - Math.round(slotBehind(k) / DS)); }
    float slotX(int k) { int i = slotIdx(k); return cx[i] + nx[i] * slotLateral(k); }
    float slotY(int k) { int i = slotIdx(k); return cy[i] + ny[i] * slotLateral(k); }
    float slotHeading(int k) { int i = slotIdx(k); return (float) Math.atan2(ty[i], tx[i]); }

    /** Limites a mostrar (incluye vallas). */
    float[] viewBounds() {
        float m = limit + 26f;
        return new float[] {minX - m, minY - m, maxX + m, maxY + m};
    }

    // ------------------------------------------------------------------ cuerda elastica (linea de carrera ideal)

    /** Desplazamientos laterales (respecto a la linea central) de una linea corta y suave. */
    float[] bandOffsets() {
        if (band != null) return band;
        float m = halfW - 19f;
        float[] px = cx.clone(), py = cy.clone();
        for (int it = 0; it < 700; it++) {
            for (int i = 0; i < n; i++) {
                int a = i == 0 ? n - 1 : i - 1, b = i == n - 1 ? 0 : i + 1;
                float qx = px[i] + 0.5f * (0.5f * (px[a] + px[b]) - px[i]);
                float qy = py[i] + 0.5f * (0.5f * (py[a] + py[b]) - py[i]);
                float off = (qx - cx[i]) * nx[i] + (qy - cy[i]) * ny[i];
                if (off > m) off = m;
                if (off < -m) off = -m;
                px[i] = cx[i] + off * nx[i];
                py[i] = cy[i] + off * ny[i];
            }
        }
        float[] o = new float[n];
        for (int i = 0; i < n; i++) o[i] = (px[i] - cx[i]) * nx[i] + (py[i] - cy[i]) * ny[i];
        PathUtil.smoothScalarClosed(o, n, 6);
        band = o;
        return band;
    }

    // ------------------------------------------------------------------ objetos de pista (reglas opcionales)

    int itemCount;
    final float[] ix = new float[8], iy = new float[8], ir = new float[8], ih = new float[8], ia = new float[8];
    final int[] ik = new int[8];         // 0 = franja turbo, 1 = charco de aceite

    private float arcDist(float a, float b) {
        float d = Math.abs(a - b);
        return Math.min(d, length - d);
    }

    private void addItem(int idx, float lat, float rad, int kind) {
        if (itemCount >= ix.length) return;
        int i = wrapIdx(idx);
        ix[itemCount] = cx[i] + nx[i] * lat;
        iy[itemCount] = cy[i] + ny[i] * lat;
        ir[itemCount] = rad;
        ih[itemCount] = (float) Math.atan2(ty[i], tx[i]);
        ia[itemCount] = cs[i];
        ik[itemCount] = kind;
        itemCount++;
    }

    /** Franjas turbo en los tramos mas rectos y charcos de aceite en el interior de las curvas mas cerradas. */
    private void buildItems() {
        float[] k = PathUtil.curvature(cx, cy, n, 4);
        int w = Math.round(160f / DS);
        float[] ka = new float[n];
        for (int i = 0; i < n; i++) {
            float m = 0f;
            for (int d = -w; d <= w; d += 3) m = Math.max(m, Math.abs(k[wrapIdx(i + d)]));
            ka[i] = m;
        }
        for (int pass = 0; pass < 2; pass++) {
            float sep = pass == 0 ? 420f : 340f;
            for (int q = 0; q < 3; q++) {
                int best = -1;
                float bs = -1e9f;
                for (int i = 0; i < n; i += 4) {
                    if (Math.abs(relToStart(cs[i])) < 300f) continue;
                    boolean ok = true;
                    for (int m = 0; m < itemCount && ok; m++) ok = arcDist(cs[i], ia[m]) >= sep;
                    if (!ok) continue;
                    float sc = pass == 0 ? -ka[i] : Math.abs(k[i]);
                    if (sc > bs) { bs = sc; best = i; }
                }
                if (best < 0) break;
                if (pass == 0) addItem(best, (q % 2 == 0 ? 1f : -1f) * 0.42f * halfW, 26f, 0);
                else if (bs > 0.0012f) addItem(best, (k[best] >= 0f ? 1f : -1f) * 0.40f * halfW, 27f, 1);
            }
        }
    }

    // ------------------------------------------------------------------ validacion (pruebas)

    float minRadius() {
        float[] k = PathUtil.curvature(cx, cy, n, 4);
        float mx = 1e-6f;
        for (int i = 0; i < n; i++) mx = Math.max(mx, Math.abs(k[i]));
        return 1f / mx;
    }

    /** Distancia minima entre partes del circuito separadas mas de 'minArc' de recorrido. */
    float minSeparation(float minArc) {
        float best = Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                float da = Math.abs(cs[j] - cs[i]);
                da = Math.min(da, length - da);
                if (da < minArc) continue;
                float dx = cx[i] - cx[j], dy = cy[i] - cy[j];
                float d2 = dx * dx + dy * dy;
                if (d2 < best) best = d2;
            }
        }
        return (float) Math.sqrt(best);
    }
}

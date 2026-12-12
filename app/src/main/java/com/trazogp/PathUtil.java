package com.trazogp;

/** Utilidades geometricas para polilineas cerradas. Sin dependencias de Android. */
final class PathUtil {
    private PathUtil() {}

    static float dist(float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    static int wrap(int i, int n) {
        i %= n;
        return i < 0 ? i + n : i;
    }

    /** Envuelve un angulo a (-PI, PI]. */
    static float wrapAngle(float a) {
        final float PI = (float) Math.PI;
        while (a > PI) a -= 2 * PI;
        while (a <= -PI) a += 2 * PI;
        return a;
    }

    /** Longitud de una polilinea cerrada (incluye el tramo de cierre). */
    static float closedLength(float[] x, float[] y, int n) {
        float s = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            s += dist(x[i], y[i], x[j], y[j]);
        }
        return s;
    }

    /**
     * Remuestrea una polilinea CERRADA en pasos de arco uniformes (aprox. ds).
     * El primer punto de salida coincide con el primero de entrada.
     * Devuelve {xs, ys} o null si la polilinea es degenerada.
     */
    static float[][] resampleClosed(float[] x, float[] y, int n, float ds) {
        if (n < 3) return null;
        float total = closedLength(x, y, n);
        if (!(total > ds * 6)) return null;
        int m = Math.max(12, Math.round(total / ds));
        float step = total / m;
        float[] ox = new float[m];
        float[] oy = new float[m];
        int seg = 0;
        float segStart = 0;
        float segLen = dist(x[0], y[0], x[1 % n], y[1 % n]);
        for (int k = 0; k < m; k++) {
            float target = k * step;
            while (seg < n - 1 && segStart + segLen < target) {
                segStart += segLen;
                seg++;
                int j2 = (seg + 1) % n;
                segLen = dist(x[seg], y[seg], x[j2], y[j2]);
            }
            int j = (seg + 1) % n;
            float f = segLen > 1e-6f ? (target - segStart) / segLen : 0f;
            if (f < 0) f = 0;
            if (f > 1) f = 1;
            ox[k] = x[seg] + (x[j] - x[seg]) * f;
            oy[k] = y[seg] + (y[j] - y[seg]) * f;
        }
        return new float[][] {ox, oy};
    }

    /** Suavizado [1 2 1]/4 repetido sobre una polilinea cerrada (in situ). */
    static void smoothClosed(float[] x, float[] y, int n, int passes) {
        if (n < 4) return;
        float[] tx = new float[n];
        float[] ty = new float[n];
        for (int p = 0; p < passes; p++) {
            for (int i = 0; i < n; i++) {
                int a = i == 0 ? n - 1 : i - 1;
                int b = i == n - 1 ? 0 : i + 1;
                tx[i] = 0.25f * x[a] + 0.5f * x[i] + 0.25f * x[b];
                ty[i] = 0.25f * y[a] + 0.5f * y[i] + 0.25f * y[b];
            }
            System.arraycopy(tx, 0, x, 0, n);
            System.arraycopy(ty, 0, y, 0, n);
        }
    }

    /** Filtro de Taubin (lambda|mu) sobre polilinea cerrada: quita temblor sin encoger las curvas. */
    static void taubinClosed(float[] x, float[] y, int n, int iters) {
        if (n < 4) return;
        final float lam = 0.5f, mu = -0.53f;
        float[] tx = new float[n];
        float[] ty = new float[n];
        for (int it = 0; it < iters; it++) {
            for (int pass = 0; pass < 2; pass++) {
                float f = pass == 0 ? lam : mu;
                for (int i = 0; i < n; i++) {
                    int a = i == 0 ? n - 1 : i - 1;
                    int b = i == n - 1 ? 0 : i + 1;
                    tx[i] = x[i] + f * (0.5f * (x[a] + x[b]) - x[i]);
                    ty[i] = y[i] + f * (0.5f * (y[a] + y[b]) - y[i]);
                }
                System.arraycopy(tx, 0, x, 0, n);
                System.arraycopy(ty, 0, y, 0, n);
            }
        }
    }

    /**
     * Filtro paso-bajo en frecuencia sobre una curva cerrada de n puntos con separacion ds:
     * deja intactas las ondulaciones de longitud de onda >= lam1, elimina las < lam0 y las intermedias
     * se atenuan con un coseno elevado. No encoge las curvas amplias (pasa-banda plana).
     */
    static void lowpassClosed(float[] x, float[] y, int n, float ds, float lam1, float lam0) {
        int maxM = (int) Math.floor(n * ds / lam0);
        maxM = Math.min(maxM, n / 2 - 1);
        if (maxM < 1) return;
        double[] ct = new double[n], st = new double[n];
        for (int k = 0; k < n; k++) {
            ct[k] = Math.cos(2 * Math.PI * k / n);
            st[k] = Math.sin(2 * Math.PI * k / n);
        }
        double[] h = new double[maxM + 1];
        for (int m = 0; m <= maxM; m++) {
            double lam = m == 0 ? 1e9 : n * (double) ds / m;
            if (lam >= lam1) h[m] = 1.0;
            else if (lam <= lam0) h[m] = 0.0;
            else h[m] = 0.5 * (1.0 + Math.cos(Math.PI * (lam1 - lam) / (lam1 - lam0)));
        }
        for (int c = 0; c < 2; c++) {
            float[] a = c == 0 ? x : y;
            double[] re = new double[maxM + 1], im = new double[maxM + 1];
            for (int m = 0; m <= maxM; m++) {
                double sr = 0, si = 0;
                for (int k = 0; k < n; k++) {
                    int idx = (int) (((long) m * k) % n);
                    sr += a[k] * ct[idx];
                    si += a[k] * st[idx];
                }
                re[m] = (m == 0 ? 1.0 : 2.0) * sr / n;
                im[m] = 2.0 * si / n;
            }
            for (int k = 0; k < n; k++) {
                double v = re[0] * h[0];
                for (int m = 1; m <= maxM; m++) {
                    int idx = (int) (((long) m * k) % n);
                    v += h[m] * (re[m] * ct[idx] + im[m] * st[idx]);
                }
                a[k] = (float) v;
            }
        }
    }

    /** Suavizado [1 2 1]/4 de un array escalar cerrado (in situ). */
    static void smoothScalarClosed(float[] a, int n, int passes) {
        float[] t = new float[n];
        for (int p = 0; p < passes; p++) {
            for (int i = 0; i < n; i++) {
                int l = i == 0 ? n - 1 : i - 1;
                int r = i == n - 1 ? 0 : i + 1;
                t[i] = 0.25f * a[l] + 0.5f * a[i] + 0.25f * a[r];
            }
            System.arraycopy(t, 0, a, 0, n);
        }
    }

    /** Curvatura con signo (Menger) usando puntos separados k muestras. */
    static float[] curvature(float[] x, float[] y, int n, int k) {
        float[] c = new float[n];
        for (int i = 0; i < n; i++) {
            int a = wrap(i - k, n), b = wrap(i + k, n);
            float ux = x[i] - x[a], uy = y[i] - y[a];
            float vx = x[b] - x[i], vy = y[b] - y[i];
            float wx = x[b] - x[a], wy = y[b] - y[a];
            float cross = ux * vy - uy * vx;
            float la = (float) Math.sqrt(ux * ux + uy * uy);
            float lb = (float) Math.sqrt(vx * vx + vy * vy);
            float lc = (float) Math.sqrt(wx * wx + wy * wy);
            float den = la * lb * lc;
            c[i] = den > 1e-6f ? 2f * cross / den : 0f;
        }
        return c;
    }
}

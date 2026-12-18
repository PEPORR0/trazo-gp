package com.trazogp;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/**
 * Edificios con volumen vistos desde arriba: cada caja tiene tejado y paredes en perspectiva (se ven las caras que
 * miran al centro de la camara), ventanas, detalles y, en la ciudad, neones. Se dibujan de lejos a cerca.
 */
final class Urban {
    private static final int[][] WALLS = {
        {0xFFF1E2BD, 0xFFF7EFD8, 0xFFE0A77C, 0xFFE9D3A0},          // hierba: casas calidas
        {0xFFE9C98F, 0xFFDDB57A, 0xFFF0D9AB, 0xFFD3A068},          // desierto: adobe
        {0xFF9A6B3C, 0xFF7E5530, 0xFFB08254, 0xFF8A5E37},          // nieve: cabanas de madera
        {0xFF343C4E, 0xFF3D4560, 0xFF2A3445, 0xFF433853}           // ciudad de noche
    };
    private static final int[][] ROOFS = {
        {0xFFC9553A, 0xFFB5443A, 0xFF4F7D9E, 0xFF8A5A3C},
        {0xFFD9B27C, 0xFFC99A62, 0xFFF1E3C6, 0xFF3A8D8C},
        {0xFFF4F8FC, 0xFFE7EEF5, 0xFFD8E4EE, 0xFFF0F5FA},
        {0xFF5A6272, 0xFF68707F, 0xFF70627C, 0xFF566A70}
    };
    static final int[] NEON = {0xFFFF2D95, 0xFF2DE2FF, 0xFFFFB02D, 0xFF7CFF2D, 0xFFB04BFF};

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path poly = new Path(), warm = new Path(), cool = new Path(), dark = new Path();
    private final float[] bx = new float[4], by = new float[4], tx = new float[4], ty = new float[4];
    private int[] order = new int[0];
    private float[] dist = new float[0];

    Urban() {
        fill.setStyle(Paint.Style.FILL);
    }

    private static int mulc(int c, float k) {
        int r = Math.max(0, Math.min(255, (int) (((c >> 16) & 0xFF) * k)));
        int g = Math.max(0, Math.min(255, (int) (((c >> 8) & 0xFF) * k)));
        int b = Math.max(0, Math.min(255, (int) ((c & 0xFF) * k)));
        return (c & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    private static int mixc(int a, int b, float t) {
        int r = (int) (((a >> 16) & 0xFF) * (1f - t) + ((b >> 16) & 0xFF) * t);
        int g = (int) (((a >> 8) & 0xFF) * (1f - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * (1f - t) + (b & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static int hash(int a, int b, int c, int d) {
        int h = a * 73856093 ^ b * 19349663 ^ c * 83492791 ^ d * 2654435;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return h & 0x7FFFFFFF;
    }

    private final Path leaf = new Path();

    /** Copa de palmera vista desde arriba: abanico de hojas curvas en dos capas. */
    void palm(Canvas c, float x, float y, float r, float rot, int dark, int light) {
        for (int layer = 0; layer < 2; layer++) {
            float rr = layer == 0 ? r : r * 0.76f, wd = layer == 0 ? 0.27f : 0.19f, a0 = rot + (layer == 0 ? 0f : 0.39f);
            leaf.reset();
            for (int k = 0; k < 8; k++) {
                float a = a0 + k * 0.7854f;
                float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                float mx = x + ca * rr * 0.55f, my = y + sa * rr * 0.55f;
                float wx = -sa * rr * wd, wy = ca * rr * wd;
                leaf.moveTo(x, y);
                leaf.quadTo(mx + wx, my + wy, x + ca * rr, y + sa * rr);
                leaf.quadTo(mx - wx, my - wy, x, y);
            }
            fill.setColor(layer == 0 ? dark : light);
            c.drawPath(leaf, fill);
        }
        fill.setColor(0xFF4E3419);
        c.drawCircle(x, y, r * 0.17f, fill);
        fill.setColor(0x55FFFFFF);
        c.drawCircle(x - r * 0.05f, y - r * 0.06f, r * 0.07f, fill);
    }

    private void corners(Track t, int i) {
        float cx = t.bdX[i], cy = t.bdY[i], bw = t.bdW[i], bd = t.bdD[i];
        float ca = (float) Math.cos(t.bdA[i]), sa = (float) Math.sin(t.bdA[i]);
        for (int q = 0; q < 4; q++) {
            float ux = (q == 0 || q == 3) ? -bw : bw, uy = q < 2 ? -bd : bd;
            bx[q] = cx + ux * ca - uy * sa;
            by[q] = cy + ux * sa + uy * ca;
        }
    }

    private boolean visible(Track t, int i, float[] vis) {
        float r = (float) Math.sqrt(t.bdW[i] * t.bdW[i] + t.bdD[i] * t.bdD[i]) + 90f;
        return !(t.bdX[i] + r < vis[0] || t.bdX[i] - r > vis[2] || t.bdY[i] + r < vis[1] || t.bdY[i] - r > vis[3]);
    }

    /** Sombras sobre el suelo (y reflejo del neon en la acera). Va antes que los edificios y los coches. */
    void shadows(Canvas c, Track t, float[] vis) {
        int n = t.bdX.length;
        boolean city = t.theme == 3;
        for (int i = 0; i < n; i++) {
            if (!visible(t, i, vis)) continue;
            corners(t, i);
            float len = Math.min(26f, 5f + 6f * t.bdH[i]);
            for (int s = 1; s <= 3; s++) {
                float k = len * s / 3f;
                poly.reset();
                for (int q = 0; q < 4; q++) {
                    float px = bx[q] + 0.55f * k, py = by[q] + 0.83f * k;
                    if (q == 0) poly.moveTo(px, py); else poly.lineTo(px, py);
                }
                poly.close();
                fill.setColor(city ? 0x2E000000 : 0x1E000000);
                c.drawPath(poly, fill);
            }
            if (city && (t.bdK[i] % 5) < 2) {                      // luz del neon sobre la acera, delante de la fachada
                int q = t.bdF[i], q2 = (q + 1) & 3;
                float mx = (bx[q] + bx[q2]) / 2f, my = (by[q] + by[q2]) / 2f;
                float ox = mx - t.bdX[i], oy = my - t.bdY[i];
                float ol = (float) Math.sqrt(ox * ox + oy * oy);
                if (ol > 1e-3f) {
                    float gx = mx + ox / ol * 20f, gy = my + oy / ol * 20f;
                    int nc = NEON[(t.bdK[i] / 5) % NEON.length] & 0xFFFFFF;
                    fill.setColor(0x16000000 | nc);
                    c.drawCircle(gx, gy, 62f, fill);
                    fill.setColor(0x1C000000 | nc);
                    c.drawCircle(gx, gy, 34f, fill);
                }
            }
        }
    }

    /** Dibuja los edificios visibles de lejos a cerca (respecto al centro de la camara). */
    void draw(Canvas c, Track t, float[] vis, float camX, float camY, float camS, float clock) {
        int n = t.bdX.length;
        if (n == 0) return;
        if (order.length < n) { order = new int[n]; dist = new float[n]; }
        int m = 0;
        for (int i = 0; i < n; i++) {
            if (!visible(t, i, vis)) continue;
            float dx = t.bdX[i] - camX, dy = t.bdY[i] - camY;
            order[m++] = i;
            dist[i] = dx * dx + dy * dy;
        }
        for (int a = 1; a < m; a++) {
            int v = order[a];
            float dv = dist[v];
            int b = a - 1;
            while (b >= 0 && dist[order[b]] < dv) { order[b + 1] = order[b]; b--; }
            order[b + 1] = v;
        }
        boolean detail = camS > 0.42f;
        for (int a = 0; a < m; a++) one(c, t, order[a], camX, camY, detail, clock);
    }

    private void quadWall(Path p, int q, int q2, float u0, float v0, float u1, float v1) {
        wp(p, q, q2, u0, v0, true);
        wp(p, q, q2, u1, v0, false);
        wp(p, q, q2, u1, v1, false);
        wp(p, q, q2, u0, v1, false);
        p.close();
    }

    private void wp(Path p, int q, int q2, float u, float v, boolean move) {
        float gx = bx[q] + (bx[q2] - bx[q]) * u, gy = by[q] + (by[q2] - by[q]) * u;
        float hx = tx[q] + (tx[q2] - tx[q]) * u, hy = ty[q] + (ty[q2] - ty[q]) * u;
        float x = gx + (hx - gx) * v, y = gy + (hy - gy) * v;
        if (move) p.moveTo(x, y); else p.lineTo(x, y);
    }

    private void one(Canvas c, Track t, int i, float camX, float camY, boolean detail, float clock) {
        int th = t.theme;
        boolean city = th == 3;
        float cx = t.bdX[i], cy = t.bdY[i], bw = t.bdW[i], bd = t.bdD[i], lvl = t.bdH[i];
        int hs = t.bdK[i];
        int wallC = WALLS[th][hs & 3], roofC = ROOFS[th][(hs >> 2) & 3];
        corners(t, i);
        float f = 0.052f * lvl, far = 0f;
        for (int q = 0; q < 4; q++) far = Math.max(far, (float) Math.sqrt((bx[q] - camX) * (bx[q] - camX) + (by[q] - camY) * (by[q] - camY)));
        float cap = 0.85f * Math.min(bw, bd) + 5f * lvl;
        if (f * far > cap) f = cap / Math.max(1f, far);
        for (int q = 0; q < 4; q++) {
            tx[q] = camX + (bx[q] - camX) * (1f + f);
            ty[q] = camY + (by[q] - camY) * (1f + f);
        }
        int floors = city ? Math.max(2, Math.round(lvl * 2.6f)) : 1;
        boolean wantNeon = city && detail && (hs % 5) < 2;
        warm.reset(); cool.reset(); dark.reset();
        int bestWall = -1;
        float bestLen = 0f;
        for (int q = 0; q < 4; q++) {
            int q2 = (q + 1) & 3;
            float ex = bx[q2] - bx[q], ey = by[q2] - by[q], el = (float) Math.sqrt(ex * ex + ey * ey);
            float nxx = ey / el, nyy = -ex / el;
            float mx = (bx[q] + bx[q2]) / 2f, my = (by[q] + by[q2]) / 2f;
            if (nxx * (mx - cx) + nyy * (my - cy) < 0f) { nxx = -nxx; nyy = -nyy; }
            if (nxx * (camX - mx) + nyy * (camY - my) <= 0f) continue;          // cara que no se ve
            float lit = Math.max(0f, -(nxx * 0.45f + nyy * 0.89f));
            float sh = 0.55f + 0.5f * lit;
            poly.reset();
            quadWall(poly, q, q2, 0f, 0f, 1f, 1f);
            fill.setColor(mulc(wallC, sh));
            c.drawPath(poly, fill);
            poly.reset();                                                        // sombra de contacto y borde alto
            quadWall(poly, q, q2, 0f, 0f, 1f, 0.12f);
            fill.setColor(0x40000000);
            c.drawPath(poly, fill);
            poly.reset();
            quadWall(poly, q, q2, 0f, 0.93f, 1f, 1f);
            fill.setColor(0x26FFFFFF);
            c.drawPath(poly, fill);
            if (el > bestLen && q == t.bdF[i]) { bestLen = el; bestWall = q; }
            if (!detail) continue;
            int cols = Math.max(2, Math.round(el / (city ? 11f : 15f)));
            for (int j = 0; j < floors; j++) {
                float v0 = 0.14f + 0.72f * (j + 0.2f) / floors, v1 = 0.14f + 0.72f * (j + 0.78f) / floors;
                for (int k = 0; k < cols; k++) {
                    float u0 = (k + 0.2f) / cols, u1 = (k + 0.8f) / cols;
                    int h = hash(i, q, j, k) % 100;
                    Path target = !city ? cool : (h < 62 ? warm : (h < 72 ? cool : dark));
                    quadWall(target, q, q2, u0, v0, u1, v1);
                }
            }
        }
        if (detail) {
            if (city) {
                fill.setColor(0xFF121722);
                c.drawPath(dark, fill);
                fill.setColor(0xFF9FE3FF);
                c.drawPath(cool, fill);
                fill.setColor(0xFFFFD98A);
                c.drawPath(warm, fill);
            } else {
                fill.setColor(th == 2 ? 0xFFFFE2A0 : 0xFF516F86);
                c.drawPath(cool, fill);
            }
        }
        if (wantNeon && bestWall >= 0) neon(c, bestWall, NEON[(hs / 5) % NEON.length]);
        roof(c, t, i, roofC, detail, clock);
    }

    private void neon(Canvas c, int q, int color) {
        int q2 = (q + 1) & 3;
        int rgb = color & 0xFFFFFF;
        float[][] bands = {{0.07f, 0.93f, 0.43f, 0.77f, 0x22}, {0.11f, 0.89f, 0.49f, 0.71f, 0x40}, {0.16f, 0.84f, 0.545f, 0.655f, 0xFF}};
        for (float[] b : bands) {
            poly.reset();
            quadWall(poly, q, q2, b[0], b[2], b[1], b[3]);
            fill.setColor((((int) b[4]) << 24) | rgb);
            c.drawPath(poly, fill);
        }
        poly.reset();
        quadWall(poly, q, q2, 0.2f, 0.57f, 0.8f, 0.63f);
        fill.setColor(0xCCFFFFFF);
        c.drawPath(poly, fill);
    }

    private void roof(Canvas c, Track t, int i, int roofC, boolean detail, float clock) {
        int th = t.theme;
        boolean gable = th == 0 || th == 2;
        float lvl = t.bdH[i];
        float bw = t.bdW[i], bd = t.bdD[i];
        int hs = t.bdK[i];
        poly.reset();
        for (int q = 0; q < 4; q++) { if (q == 0) poly.moveTo(tx[q], ty[q]); else poly.lineTo(tx[q], ty[q]); }
        poly.close();
        fill.setColor(roofC);
        c.drawPath(poly, fill);
        float rx = (tx[0] + tx[1] + tx[2] + tx[3]) / 4f, ry = (ty[0] + ty[1] + ty[2] + ty[3]) / 4f;
        if (gable) {
            boolean alongX = bw >= bd;
            float r0x, r0y, r1x, r1y;
            if (alongX) { r0x = (tx[0] + tx[3]) / 2f; r0y = (ty[0] + ty[3]) / 2f; r1x = (tx[1] + tx[2]) / 2f; r1y = (ty[1] + ty[2]) / 2f; }
            else { r0x = (tx[0] + tx[1]) / 2f; r0y = (ty[0] + ty[1]) / 2f; r1x = (tx[3] + tx[2]) / 2f; r1y = (ty[3] + ty[2]) / 2f; }
            float mx = (r0x + r1x) / 2f, my = (r0y + r1y) / 2f;
            // mitad A: esquinas 0,1 (o 0,3) ; mitad B: el resto
            int a0 = 0, a1 = alongX ? 1 : 3, b0 = alongX ? 3 : 1, b1 = 2;
            for (int half = 0; half < 2; half++) {
                int p0 = half == 0 ? a0 : b0, p1 = half == 0 ? a1 : b1;
                poly.reset();
                poly.moveTo(tx[p0], ty[p0]);
                poly.lineTo(tx[p1], ty[p1]);
                poly.lineTo(half == 0 ? r1x : r1x, half == 0 ? r1y : r1y);
                poly.lineTo(r0x, r0y);
                poly.close();
                float hx = (tx[p0] + tx[p1]) / 2f - mx, hy = (ty[p0] + ty[p1]) / 2f - my;
                float hl = (float) Math.sqrt(hx * hx + hy * hy);
                float lit = hl > 1e-3f ? Math.max(0f, -(hx / hl * 0.45f + hy / hl * 0.89f)) : 0.3f;
                fill.setColor(mulc(roofC, 0.70f + 0.45f * lit));
                c.drawPath(poly, fill);
            }
            fill.setColor(0x55000000);
            fill.setStyle(Paint.Style.STROKE);
            fill.setStrokeWidth(1.4f);
            c.drawLine(r0x, r0y, r1x, r1y, fill);
            fill.setStyle(Paint.Style.FILL);
            if (detail && (hs & 7) < 3) {                                          // chimenea
                float cxm = mx + (r0x - r1x) * 0.22f, cym = my + (r0y - r1y) * 0.22f;
                fill.setColor(0xFF6B5A55);
                c.drawRect(cxm - 3f, cym - 3f, cxm + 3f, cym + 3f, fill);
                fill.setColor(0xFF2A2320);
                c.drawRect(cxm - 1.6f, cym - 1.6f, cxm + 1.6f, cym + 1.6f, fill);
            }
        } else {
            poly.reset();                                                          // azotea con pretil
            for (int q = 0; q < 4; q++) {
                float px = rx + (tx[q] - rx) * 0.86f, py = ry + (ty[q] - ry) * 0.86f;
                if (q == 0) poly.moveTo(px, py); else poly.lineTo(px, py);
            }
            poly.close();
            fill.setColor(mulc(roofC, 1.25f));
            c.drawPath(poly, fill);
            if (detail) {
                float ux = tx[1] - tx[0], uy = ty[1] - ty[0], vx = tx[3] - tx[0], vy = ty[3] - ty[0];
                for (int k = 0; k < (th == 3 ? 2 : 0); k++) {                       // aparatos de aire acondicionado (solo ciudad)
                    float a = 0.22f + 0.5f * (((hs >> (3 + k * 3)) & 7) / 7f), b = 0.25f + 0.5f * (((hs >> (6 + k * 3)) & 7) / 7f);
                    float px = tx[0] + ux * a + vx * b, py = ty[0] + uy * a + vy * b;
                    float s = Math.min(bw, bd) * 0.16f;
                    fill.setColor(0xFF59606C);
                    c.drawRect(px - s, py - s, px + s, py + s, fill);
                    fill.setColor(0xFF8A93A0);
                    c.drawRect(px - s * 0.7f, py - s * 0.7f, px + s * 0.7f, py + s * 0.7f, fill);
                }
                if (th == 3 && lvl > 2.8f) {                                        // baliza roja intermitente
                    int a = (int) (60f + 195f * (0.5f + 0.5f * Math.sin(clock * 3f + hs)));
                    fill.setColor((a << 24) | 0xFF3030);
                    c.drawCircle(rx, ry, 3.4f, fill);
                    fill.setColor(((a >> 2) << 24) | 0xFF3030);
                    c.drawCircle(rx, ry, 9f, fill);
                }
            }
        }
        poly.reset();
        for (int q = 0; q < 4; q++) { if (q == 0) poly.moveTo(tx[q], ty[q]); else poly.lineTo(tx[q], ty[q]); }
        poly.close();
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(1.2f);
        fill.setColor(0x30000000);
        c.drawPath(poly, fill);
        fill.setStyle(Paint.Style.FILL);
    }
}

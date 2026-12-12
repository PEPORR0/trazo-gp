package com.trazogp;

import android.graphics.Canvas;

/** Particulas sencillas (humo, polvo, chispas, confeti). Buffer circular, sin asignaciones por fotograma. */
final class Fx {
    static final int MAX = 260;
    private final float[] x = new float[MAX], y = new float[MAX], vx = new float[MAX], vy = new float[MAX];
    private final float[] life = new float[MAX], maxLife = new float[MAX], size = new float[MAX], grow = new float[MAX];
    private final int[] color = new int[MAX];
    private int head;

    void emit(float px, float py, float pvx, float pvy, float lifeSec, float sz, float growPerSec, int col) {
        int i = head;
        head = (head + 1) % MAX;
        x[i] = px; y[i] = py; vx[i] = pvx; vy[i] = pvy;
        life[i] = lifeSec; maxLife[i] = lifeSec; size[i] = sz; grow[i] = growPerSec; color[i] = col;
    }

    void clear() {
        for (int i = 0; i < MAX; i++) life[i] = 0f;
    }

    void update(float dt) {
        for (int i = 0; i < MAX; i++) {
            if (life[i] <= 0f) continue;
            life[i] -= dt;
            x[i] += vx[i] * dt;
            y[i] += vy[i] * dt;
            size[i] += grow[i] * dt;
            float damp = 1f - Math.min(1f, 2.2f * dt);
            vx[i] *= damp; vy[i] *= damp;
        }
    }

    void draw(Canvas c, Painter P) {
        for (int i = 0; i < MAX; i++) {
            if (life[i] <= 0f) continue;
            float f = life[i] / maxLife[i];
            int a = (int) (((color[i] >>> 24) & 0xFF) * f);
            P.circle(c, x[i], y[i], Math.max(0.5f, size[i]), (color[i] & 0x00FFFFFF) | (a << 24));
        }
    }
}

package com.trazogp;

/** Botones de modo inmediato: se registran al dibujar (en unidades de diseno) y se comprueban al tocar. */
final class Ui {
    static final int MAX = 80;
    private final float[] l = new float[MAX], t = new float[MAX], r = new float[MAX], b = new float[MAX];
    private final int[] id = new int[MAX];
    int count;
    int pressed = -1;          // boton que tiene el dedo encima
    float ox, oy;              // desplazamiento actual del lienzo (pantallas centradas)

    void begin() { count = 0; }

    /** Descarta los botones registrados (al abrir una ventana modal por encima). */
    void clear() { count = 0; }

    void add(int bid, float left, float top, float right, float bottom) {
        if (count >= MAX) return;
        l[count] = left + ox; t[count] = top + oy; r[count] = right + ox; b[count] = bottom + oy; id[count] = bid;
        count++;
    }

    /** Boton bajo el punto (el ultimo dibujado gana). Si no hay ninguno exacto, el mas cercano dentro de 'slop'. */
    int hit(float x, float y, float slop) {
        for (int i = count - 1; i >= 0; i--) {
            if (x >= l[i] && x <= r[i] && y >= t[i] && y <= b[i]) return id[i];
        }
        int best = -1;
        float bd = slop * slop;
        for (int i = count - 1; i >= 0; i--) {
            float dx = x < l[i] ? l[i] - x : (x > r[i] ? x - r[i] : 0f);
            float dy = y < t[i] ? t[i] - y : (y > b[i] ? y - b[i] : 0f);
            float d = dx * dx + dy * dy;
            if (d < bd) { bd = d; best = id[i]; }
        }
        return best;
    }
}

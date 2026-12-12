package com.trazogp;

/** Catalogo de circuitos. Se construyen bajo demanda y se guardan en cache. */
final class Tracks {
    private Tracks() {}

    static final int COUNT = 12;
    private static final Track[] cache = new Track[COUNT];

    static Track get(int i) {
        i = Math.max(0, Math.min(COUNT - 1, i));
        if (cache[i] == null) cache[i] = make(i);
        return cache[i];
    }

    /** Poligono "tipo engranaje/blob" con radio variable segun el angulo. */
    private static float[] polar(int count, float cx, float cy, float ax, float ay, float rot, float[] amp, float[] ph, float[] fr) {
        float[] p = new float[count * 2];
        for (int i = 0; i < count; i++) {
            double th = rot + 2 * Math.PI * i / count;
            double r = 1.0;
            for (int h = 0; h < amp.length; h++) r += amp[h] * Math.cos(fr[h] * th + ph[h]);
            p[2 * i] = cx + (float) (ax * r * Math.cos(th));
            p[2 * i + 1] = cy + (float) (ay * r * Math.sin(th));
        }
        return p;
    }

    private static float[] fill(int n, float v) {
        float[] r = new float[n];
        for (int i = 0; i < n; i++) r[i] = v;
        return r;
    }

    private static Track make(int i) {
        Track t;
        switch (i) {
            case 0:
                t = new Track("Óvalo Verde", 0, 3, 104,
                    new float[] {280, 240, 1320, 210, 1340, 780, 300, 800},
                    new float[] {210, 230, 220, 210}, 800, 790, 11);
                t.theme = 0;
                break;
            case 1:
                t = new Track("El Riñón", 1, 3, 100,
                    new float[] {230, 330, 520, 170, 800, 330, 1080, 170, 1370, 330, 1370, 740, 1250, 830, 350, 830, 230, 740},
                    new float[] {170, 150, 110, 150, 170, 170, 120, 120, 170}, 800, 830, 12);
                t.theme = 0;
                break;
            case 2:
                t = new Track("La Cuña", 2, 3, 98,
                    new float[] {250, 200, 1350, 200, 1350, 800, 900, 800, 900, 420, 700, 420, 700, 800, 250, 800},
                    new float[] {150, 150, 150, 100, 100, 100, 100, 150}, 800, 200, 13);
                t.theme = 1;
                break;
            case 3:
                t = new Track("Codo en L", 3, 3, 98,
                    new float[] {250, 200, 950, 200, 950, 470, 1350, 470, 1350, 800, 250, 800},
                    new float[] {140, 150, 130, 140, 140, 140}, 800, 800, 14);
                t.theme = 1;
                break;
            case 4:
                t = new Track("Hueso de Perro", 4, 3, 96,
                    new float[] {240, 230, 540, 230, 700, 400, 900, 400, 1060, 230, 1360, 230,
                                 1360, 770, 1060, 770, 900, 600, 700, 600, 540, 770, 240, 770},
                    new float[] {130, 110, 110, 110, 110, 130, 130, 110, 110, 110, 110, 130}, 420, 770, 15);
                t.theme = 2;
                break;
            case 5:
                t = new Track("Doble Horquilla", 5, 3, 96,
                    new float[] {250, 200, 450, 200, 450, 560, 650, 560, 650, 200, 1350, 200,
                                 1350, 800, 1150, 800, 1150, 440, 950, 440, 950, 800, 250, 800},
                    new float[] {140, 100, 100, 100, 100, 150, 150, 100, 100, 100, 100, 150}, 1000, 200, 16);
                t.theme = 2;
                break;
            case 6:
                t = new Track("Las Eses", 6, 3, 94,
                    new float[] {260, 240, 1340, 240, 1340, 640, 1160, 760, 960, 640, 760, 760, 560, 640, 360, 760, 240, 600},
                    new float[] {180, 180, 150, 110, 110, 110, 110, 110, 100}, 800, 240, 17);
                t.theme = 0;
                break;
            case 7: {
                float[] p = polar(10, 800, 500, 520, 330, (float) (-Math.PI / 2),
                    new float[] {0.0f}, new float[] {0f}, new float[] {1f});
                // engranaje: radios alternos
                for (int k = 0; k < 10; k++) {
                    float f = (k % 2 == 0) ? 1.0f : 0.62f;
                    p[2 * k] = 800 + (p[2 * k] - 800) * f;
                    p[2 * k + 1] = 500 + (p[2 * k + 1] - 500) * f;
                }
                float[] r = new float[10];
                for (int k = 0; k < 10; k++) r[k] = (k % 2 == 0) ? 75f : 110f;
                t = new Track("Engranaje", 7, 3, 92, p, r, (p[0] + p[2]) / 2f, (p[1] + p[3]) / 2f, 18);
                t.theme = 3;
                break;
            }
            case 8: {
                float[] p = polar(18, 800, 500, 560, 340, 0.3f,
                    new float[] {0.20f, 0.14f, 0.07f}, new float[] {0.4f, 1.1f, 2.0f}, new float[] {2f, 3f, 5f});
                t = new Track("Costa Brava", 8, 3, 92, p, fill(18, 120f), Float.NaN, 0f, 19);
                t.theme = 1;
                break;
            }
            case 9: {
                float[] p = polar(20, 800, 500, 560, 350, 1.2f,
                    new float[] {0.16f, 0.22f, 0.08f}, new float[] {2.0f, 0.2f, 1.0f}, new float[] {2f, 4f, 7f});
                t = new Track("Nudo Marinero", 9, 3, 90, p, fill(20, 100f), Float.NaN, 0f, 20);
                t.theme = 2;
                break;
            }
            case 10:
                t = new Track("L Técnica", 10, 3, 90,
                    new float[] {250, 200, 560, 200, 680, 280, 860, 280, 980, 200, 1130, 200, 1130, 520, 1350, 520,
                                 1350, 800, 980, 800, 860, 720, 680, 720, 560, 800, 250, 800},
                    new float[] {120, 70, 80, 80, 70, 110, 110, 120, 120, 70, 80, 80, 70, 120}, 1250, 520, 21);
                t.theme = 3;
                break;
            default:
                t = new Track("Gran Infierno", 11, 3, 80,
                    new float[] {150, 200, 330, 200, 330, 500, 500, 500, 500, 200, 1010, 200, 1010, 500, 1180, 500,
                                 1180, 200, 1360, 200, 1360, 800, 840, 800, 840, 480, 670, 480, 670, 800, 150, 800},
                    new float[] {100, 85, 85, 85, 85, 85, 85, 85, 85, 110, 110, 85, 85, 85, 85, 100}, 760, 200, 22);
                t.theme = 3;
                break;
        }
        return t;
    }
}

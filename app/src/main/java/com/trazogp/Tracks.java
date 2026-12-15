package com.trazogp;

/** Catalogo de circuitos. Se construyen bajo demanda y se guardan en cache. */
final class Tracks {
    private Tracks() {}

    static final int COUNT = 35;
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

    /** Orden de la campaña: 0..11 = circuitos clásicos, 100+k = circuitos nuevos. */
    private static final int[] ORDER = {
        0, 100, 1, 101, 2, 102, 3, 103, 104, 4, 105, 106, 5, 107, 108, 6, 109, 110, 8, 111, 112, 7, 113, 114,
        115, 9, 116, 117, 118, 10, 119, 120, 121, 122, 11};

    /** Posición actual de cada circuito clásico (sirve para migrar partidas guardadas con 12 circuitos). */
    static final int[] OLD_TO_NEW = new int[12];

    static {
        for (int i = 0; i < ORDER.length; i++) if (ORDER[i] < 100) OLD_TO_NEW[ORDER[i]] = i;
    }

    private static Track make(int i) {
        int id = ORDER[i];
        Track t = id < 100 ? makeOld(id, i) : makeNew(id - 100, i);
        if (id == 0) t.fast = true;
        t.decorate();
        return t;
    }

    private static final float[] NONE = new float[0];

    private static float[] A(float... v) { return v; }

    /** Circuito de alta velocidad: superelipse (n = 2 elipse, mayor = mas "cuadrada") con armonicos y curvas amplias. */
    private static Track blob(String name, int tier, float width, int count, float cx, float cy, float ax, float ay, float n,
                              float[] amp, float[] ph, float[] fr, int theme, long seed) {
        float[] p = new float[count * 2];
        for (int i = 0; i < count; i++) {
            double th = 2 * Math.PI * i / count;
            double c = Math.cos(th), s = Math.sin(th);
            double r = Math.pow(Math.pow(Math.abs(c) / ax, n) + Math.pow(Math.abs(s) / ay, n), -1.0 / n);
            double m = 1.0;
            for (int h = 0; h < amp.length; h++) m += amp[h] * Math.cos(fr[h] * th + ph[h]);
            p[2 * i] = cx + (float) (r * m * c);
            p[2 * i + 1] = cy + (float) (r * m * s);
        }
        Track t = new Track(name, tier, 3, width, p, fill(count, 900f), Float.NaN, 0f, seed);
        t.theme = theme;
        t.fast = true;
        return t;
    }

    private static Track makeNew(int k, int tier) {
        Track t;
        switch (k) {
            case 0: return blob("Superóvalo", tier, 118, 36, 850, 520, 840, 340, 2.5f, NONE, NONE, NONE, 0, 31L);
            case 1: return blob("Bumerán", tier, 116, 40, 850, 520, 800, 400, 2.2f, A(0.16f, 0.20f), A(1.5708f, 0f), A(1f, 2f), 1, 32L);
            case 2: return blob("Trébol Veloz", tier, 114, 40, 850, 520, 640, 600, 2f, A(0.15f), A(0f), A(3f), 0, 33L);
            case 3: return blob("La Gota", tier, 114, 40, 850, 520, 780, 420, 2f, A(0.28f, 0.06f), A(0f, 0.8f), A(1f, 3f), 3, 34L);
            case 4: return blob("Autopista", tier, 116, 40, 850, 520, 920, 260, 3f, NONE, NONE, NONE, 3, 35L);
            case 5: return blob("Triovalo", tier, 114, 40, 850, 520, 800, 380, 2.5f, A(0.07f, 0.09f), A(0.5f, 1.0f), A(2f, 3f), 1, 36L);
            case 6: return blob("Herradura", tier, 112, 44, 850, 520, 760, 520, 2f, A(0.22f, 0.12f), A(3.1416f, 0f), A(1f, 2f), 2, 37L);
            case 7:
                t = new Track("Pentágono Veloz", tier, 3, 114,
                    new float[] {850, 120, 1516, 604, 1262, 1386, 438, 1386, 184, 604},
                    new float[] {420, 420, 420, 420, 420}, Float.NaN, 0f, 38L);
                t.theme = 0; t.fast = true;
                return t;
            case 8:
                t = new Track("Rombo Veloz", tier, 3, 114, new float[] {850, 120, 1580, 520, 850, 920, 120, 520},
                    new float[] {400, 400, 400, 400}, Float.NaN, 0f, 39L);
                t.theme = 1; t.fast = true;
                return t;
            case 9: return blob("Pera Turbo", tier, 114, 40, 850, 520, 700, 450, 2.2f, A(0.26f), A(1.5708f), A(1f), 2, 40L);
            case 10: return blob("Cuatro Vientos", tier, 112, 44, 850, 520, 700, 560, 2f, A(0.09f), A(0.7854f), A(4f), 0, 41L);
            case 11: return blob("Cometa", tier, 114, 40, 850, 520, 920, 330, 2f, A(0.34f, 0.10f), A(3.1416f, 0f), A(1f, 2f), 3, 42L);
            case 12: return blob("Media Luna", tier, 112, 44, 850, 520, 800, 480, 2f, A(0.12f, 0.26f), A(1.5708f, 1.5708f), A(1f, 2f), 1, 43L);
            case 13:
                t = new Track("Ala Delta", tier, 3, 112, new float[] {150, 920, 1560, 500, 150, 80},
                    new float[] {420, 420, 420}, Float.NaN, 0f, 44L);
                t.theme = 2; t.fast = true;
                return t;
            case 14: return blob("Cinta Veloz", tier, 114, 40, 850, 520, 900, 380, 2.2f, A(0.16f), A(1.5708f), A(2f), 0, 45L);
            case 15:
                t = new Track("Zigzag Urbano", tier, 3, 96,
                    new float[] {150, 200, 1450, 200, 1450, 420, 480, 420, 480, 640, 1450, 640, 1450, 860, 150, 860},
                    new float[] {90, 110, 110, 110, 110, 110, 110, 90}, Float.NaN, 0f, 46L);
                t.theme = 3;
                return t;
            case 16: return blob("Estadio Nocturno", tier, 118, 40, 850, 520, 760, 440, 3f, NONE, NONE, NONE, 3, 47L);
            case 17: return blob("Cinturón", tier, 114, 44, 850, 520, 860, 360, 2.6f, A(0.10f), A(0f), A(3f), 1, 48L);
            case 18:
                t = new Track("Serpiente", tier, 3, 84,
                    new float[] {150, 150, 1450, 150, 1450, 330, 450, 330, 450, 510, 1450, 510, 1450, 690, 450, 690, 450, 870, 150, 870},
                    new float[] {90, 90, 90, 90, 90, 90, 90, 90, 90, 90}, Float.NaN, 0f, 49L);
                t.theme = 2;
                return t;
            case 19: return blob("Relámpago", tier, 114, 40, 850, 520, 820, 400, 2.2f, A(0.30f, 0.12f), A(0f, 1.2f), A(1f, 3f), 3, 50L);
            case 20: {
                float[] p = polar(32, 850, 520, 700, 400, 0f, A(0.16f), A(0f), A(8f));
                t = new Track("Cremallera", tier, 3, 92, p, fill(32, 70f), Float.NaN, 0f, 51L);
                t.theme = 0;
                return t;
            }
            case 21:
                t = new Track("Hexágono Veloz", tier, 3, 118,
                    new float[] {1570, 700, 1210, 1324, 490, 1324, 130, 700, 490, 76, 1210, 76},
                    new float[] {460, 460, 460, 460, 460, 460}, Float.NaN, 0f, 52L);
                t.theme = 1; t.fast = true;
                return t;
            default:
                t = new Track("Callejón", tier, 3, 90,
                    new float[] {200, 250, 900, 250, 900, 500, 1400, 500, 1400, 850, 700, 850, 700, 650, 200, 650},
                    new float[] {120, 100, 100, 120, 120, 100, 100, 120}, Float.NaN, 0f, 53L);
                t.theme = 1;
                return t;
        }
    }

    private static Track makeOld(int i, int tier) {
        Track t;
        switch (i) {
            case 0:
                t = new Track("Óvalo Verde", tier, 3, 104,
                    new float[] {280, 240, 1320, 210, 1340, 780, 300, 800},
                    new float[] {210, 230, 220, 210}, 800, 790, 11);
                t.theme = 0;
                break;
            case 1:
                t = new Track("El Riñón", tier, 3, 100,
                    new float[] {230, 330, 520, 170, 800, 330, 1080, 170, 1370, 330, 1370, 740, 1250, 830, 350, 830, 230, 740},
                    new float[] {170, 150, 110, 150, 170, 170, 120, 120, 170}, 800, 830, 12);
                t.theme = 0;
                break;
            case 2:
                t = new Track("La Cuña", tier, 3, 98,
                    new float[] {250, 200, 1350, 200, 1350, 800, 900, 800, 900, 420, 700, 420, 700, 800, 250, 800},
                    new float[] {150, 150, 150, 100, 100, 100, 100, 150}, 800, 200, 13);
                t.theme = 1;
                break;
            case 3:
                t = new Track("Codo en L", tier, 3, 98,
                    new float[] {250, 200, 950, 200, 950, 470, 1350, 470, 1350, 800, 250, 800},
                    new float[] {140, 150, 130, 140, 140, 140}, 800, 800, 14);
                t.theme = 1;
                break;
            case 4:
                t = new Track("Hueso de Perro", tier, 3, 96,
                    new float[] {240, 230, 540, 230, 700, 400, 900, 400, 1060, 230, 1360, 230,
                                 1360, 770, 1060, 770, 900, 600, 700, 600, 540, 770, 240, 770},
                    new float[] {130, 110, 110, 110, 110, 130, 130, 110, 110, 110, 110, 130}, 420, 770, 15);
                t.theme = 2;
                break;
            case 5:
                t = new Track("Doble Horquilla", tier, 3, 96,
                    new float[] {250, 200, 450, 200, 450, 560, 650, 560, 650, 200, 1350, 200,
                                 1350, 800, 1150, 800, 1150, 440, 950, 440, 950, 800, 250, 800},
                    new float[] {140, 100, 100, 100, 100, 150, 150, 100, 100, 100, 100, 150}, 1000, 200, 16);
                t.theme = 2;
                break;
            case 6:
                t = new Track("Las Eses", tier, 3, 94,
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
                t = new Track("Engranaje", tier, 3, 92, p, r, (p[0] + p[2]) / 2f, (p[1] + p[3]) / 2f, 18);
                t.theme = 3;
                break;
            }
            case 8: {
                float[] p = polar(18, 800, 500, 560, 340, 0.3f,
                    new float[] {0.20f, 0.14f, 0.07f}, new float[] {0.4f, 1.1f, 2.0f}, new float[] {2f, 3f, 5f});
                t = new Track("Costa Brava", tier, 3, 92, p, fill(18, 120f), Float.NaN, 0f, 19);
                t.theme = 1;
                break;
            }
            case 9: {
                float[] p = polar(20, 800, 500, 560, 350, 1.2f,
                    new float[] {0.16f, 0.22f, 0.08f}, new float[] {2.0f, 0.2f, 1.0f}, new float[] {2f, 4f, 7f});
                t = new Track("Nudo Marinero", tier, 3, 90, p, fill(20, 100f), Float.NaN, 0f, 20);
                t.theme = 2;
                break;
            }
            case 10:
                t = new Track("L Técnica", tier, 3, 90,
                    new float[] {250, 200, 560, 200, 680, 280, 860, 280, 980, 200, 1130, 200, 1130, 520, 1350, 520,
                                 1350, 800, 980, 800, 860, 720, 680, 720, 560, 800, 250, 800},
                    new float[] {120, 70, 80, 80, 70, 110, 110, 120, 120, 70, 80, 80, 70, 120}, 1250, 520, 21);
                t.theme = 3;
                break;
            default:
                t = new Track("Gran Infierno", tier, 3, 80,
                    new float[] {150, 200, 330, 200, 330, 500, 500, 500, 500, 200, 1010, 200, 1010, 500, 1180, 500,
                                 1180, 200, 1360, 200, 1360, 800, 840, 800, 840, 480, 670, 480, 670, 800, 150, 800},
                    new float[] {100, 85, 85, 85, 85, 85, 85, 85, 85, 110, 110, 85, 85, 85, 85, 100}, 760, 200, 22);
                t.theme = 3;
                break;
        }
        return t;
    }
}

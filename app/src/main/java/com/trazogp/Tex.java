package com.trazogp;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Matrix;
import android.graphics.Shader;

import java.util.Random;

/** Texturas procedurales que se repiten (suelo, asfalto, gravilla) para cada tema. Se crean una sola vez. */
final class Tex {
    private Tex() {}

    static final int GROUND_SIZE = 512, ASPHALT_SIZE = 256, GRAVEL_SIZE = 128;

    // colores del suelo (franja oscura, franja clara) y de la gravilla por tema: hierba, desierto, nieve, noche
    private static final int[][] GROUND = {
        {0xFF2E7236, 0xFF3A8841}, {0xFFC4A064, 0xFFD0AC72}, {0xFFCBDAE6, 0xFFDCE8F2}, {0xFF2A2E37, 0xFF2F333D}
    };
    private static final int[] ASPHALT = {0xFF3D4048, 0xFF4B474A, 0xFF454B55, 0xFF383C45};
    private static final int[] GRAVEL = {0xFF9C9D90, 0xFFB8935A, 0xFFC6D4DE, 0xFF4A3F3B};

    private static Bitmap sideBmp;
    private static BitmapShader sideShader;

    /** Acera de la ciudad: losetas claras con juntas. */
    static BitmapShader sidewalk() {
        if (sideShader == null) {
            int n = 128;
            float[] low = noise(n, 4, 4, 211), fine = noise(n, 64, 64, 223);
            Random r = new Random(19);
            int[] px = new int[n * n];
            for (int y = 0; y < n; y++) {
                for (int x = 0; x < n; x++) {
                    int i = y * n + x;
                    int tile = ((x / 16) * 7 + (y / 16) * 13) % 5;
                    float k = 1f + (low[i] - 0.5f) * 0.10f + (fine[i] - 0.5f) * 0.08f + (tile - 2) * 0.012f + (r.nextFloat() - 0.5f) * 0.03f;
                    int c = mul(0xFF878C95, k);
                    if (x % 16 == 0 || y % 16 == 0) c = mul(c, 0.78f);
                    else if (x % 16 == 1 || y % 16 == 1) c = mul(c, 1.07f);
                    px[i] = c;
                }
            }
            sideBmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
            sideBmp.setPixels(px, 0, n, 0, 0, n, n);
            sideShader = new BitmapShader(sideBmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        }
        return sideShader;
    }

    private static final Bitmap[] ground = new Bitmap[4], asphalt = new Bitmap[4], gravel = new Bitmap[4], road = new Bitmap[4];
    private static final BitmapShader[] gShader = new BitmapShader[4], aShader = new BitmapShader[4], rShader = new BitmapShader[4],
        dShader = new BitmapShader[4];

    /** Gestor de assets (lo pone GameView). Sin el, o si falta un archivo, se usan las texturas procedurales. */
    static AssetManager assets;

    static Bitmap asset(String name) {
        if (assets == null) return null;
        java.io.InputStream in = null;
        try {
            in = assets.open(name);
            return BitmapFactory.decodeStream(in);
        } catch (Throwable t) {
            return null;
        } finally {
            if (in != null) {
                try { in.close(); } catch (Throwable ignored) { }
            }
        }
    }

    /** Textura que cubre 'units' unidades de mundo por lado, sea cual sea su resolucion. */
    private static BitmapShader covering(Bitmap b, float units) {
        BitmapShader s = new BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        Matrix m = new Matrix();
        float k = units / b.getWidth();
        m.setScale(k, k);
        s.setLocalMatrix(m);
        return s;
    }

    static BitmapShader ground(int theme) {
        if (gShader[theme] == null) {
            Bitmap a = asset("art/ground" + theme + ".jpg");
            if (a != null) {
                ground[theme] = a;
                gShader[theme] = covering(a, 512f);
            } else {
                ground[theme] = makeGround(theme);
                gShader[theme] = new BitmapShader(ground[theme], Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            }
        }
        return gShader[theme];
    }

    /** Superficie del camino: tierra, arena compactada, nieve pisada o asfalto (textura de assets; si falta, la procedural). */
    static BitmapShader road(int theme) {
        if (dShader[theme] == null) {
            Bitmap a = asset("art/road" + theme + ".jpg");
            if (a != null) {
                road[theme] = a;
                dShader[theme] = covering(a, 256f);
            } else {
                return asphalt(theme);
            }
        }
        return dShader[theme];
    }

    static BitmapShader asphalt(int theme) {
        if (aShader[theme] == null) {
            asphalt[theme] = makeAsphalt(theme);
            aShader[theme] = new BitmapShader(asphalt[theme], Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        }
        return aShader[theme];
    }

    static BitmapShader gravel(int theme) {
        if (rShader[theme] == null) {
            gravel[theme] = makeGravel(theme);
            rShader[theme] = new BitmapShader(gravel[theme], Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        }
        return rShader[theme];
    }

    // ------------------------------------------------------------------ ruido

    private static float smooth(float t) { return t * t * (3f - 2f * t); }

    /** Ruido de valor que se repite (nx x ny celdas por lado), valores 0..1. */
    static float[] noise(int size, int nx, int ny, long seed) {
        Random r = new Random(seed);
        float[] lat = new float[nx * ny];
        for (int i = 0; i < lat.length; i++) lat[i] = r.nextFloat();
        float[] out = new float[size * size];
        for (int y = 0; y < size; y++) {
            float fy = (float) y * ny / size;
            int y0 = (int) fy, y1 = (y0 + 1) % ny;
            float ty = smooth(fy - y0);
            for (int x = 0; x < size; x++) {
                float fx = (float) x * nx / size;
                int x0 = (int) fx, x1 = (x0 + 1) % nx;
                float tx = smooth(fx - x0);
                float a = lat[y0 * nx + x0] + (lat[y0 * nx + x1] - lat[y0 * nx + x0]) * tx;
                float b = lat[y1 * nx + x0] + (lat[y1 * nx + x1] - lat[y1 * nx + x0]) * tx;
                out[y * size + x] = a + (b - a) * ty;
            }
        }
        return out;
    }

    private static int mul(int c, float k) {
        int r = Math.max(0, Math.min(255, Math.round(((c >> 16) & 0xFF) * k)));
        int g = Math.max(0, Math.min(255, Math.round(((c >> 8) & 0xFF) * k)));
        int b = Math.max(0, Math.min(255, Math.round((c & 0xFF) * k)));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 0xFF) * (1f - t) + ((b >> 16) & 0xFF) * t);
        int g = Math.round(((a >> 8) & 0xFF) * (1f - t) + ((b >> 8) & 0xFF) * t);
        int bl = Math.round((a & 0xFF) * (1f - t) + (b & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    // ------------------------------------------------------------------ texturas

    private static Bitmap makeGround(int th) {
        int n = GROUND_SIZE;
        float[] low = noise(n, 4, 4, 11 + th), mid = noise(n, 16, 16, 23 + th), fine = noise(n, 128, 128, 37 + th);
        float[] rip = noise(n, 3, 40, 53 + th);
        Random r = new Random(77 + th);
        int[] px = new int[n * n];
        for (int y = 0; y < n; y++) {
            boolean light = th != 3 && ((y / 32) & 1) == 1;                             // franjas de corte (hierba) / surcos
            int base = light ? GROUND[th][1] : GROUND[th][0];
            for (int x = 0; x < n; x++) {
                int i = y * n + x;
                float k = 1f + (low[i] - 0.5f) * 0.20f + (mid[i] - 0.5f) * 0.10f + (fine[i] - 0.5f) * 0.09f + (r.nextFloat() - 0.5f) * 0.04f;
                if (th == 1) k += (rip[i] - 0.5f) * 0.10f;                      // dunas
                int c = mul(base, k);
                if (th == 0 && fine[i] > 0.78f) c = mul(c, 1.08f);              // briznas claras
                if (th == 2 && r.nextInt(500) == 0) c = 0xFFFFFFFF;             // destellos
                if (th == 3) {                                                  // adoquines de la ciudad
                    int tile = ((x / 32) * 11 + (y / 32) * 5) % 4;
                    c = mul(c, 0.97f + 0.02f * tile);
                    if (x % 32 == 0 || y % 32 == 0) c = mul(c, 0.80f);
                    if (low[i] > 0.64f) c = mix(c, 0xFF2D3340, 0.35f);          // manchas de humedad
                }
                px[i] = c;
            }
        }
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        b.setPixels(px, 0, n, 0, 0, n, n);
        return b;
    }

    private static Bitmap makeAsphalt(int th) {
        int n = ASPHALT_SIZE;
        float[] low = noise(n, 4, 4, 91 + th), mid = noise(n, 24, 24, 97 + th), fine = noise(n, 128, 128, 101 + th);
        Random r = new Random(5 + th);
        int[] px = new int[n * n];
        for (int i = 0; i < px.length; i++) {
            float k = 1f + (low[i] - 0.5f) * 0.10f + (mid[i] - 0.5f) * 0.08f + (fine[i] - 0.5f) * 0.12f + (r.nextFloat() - 0.5f) * 0.07f;
            int c = mul(ASPHALT[th], k);
            int q = r.nextInt(120);
            if (q == 0) c = mul(c, 1.35f);                                      // grava clara
            else if (q == 1) c = mul(c, 0.72f);                                 // poro oscuro
            px[i] = c;
        }
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        b.setPixels(px, 0, n, 0, 0, n, n);
        return b;
    }

    private static Bitmap makeGravel(int th) {
        int n = GRAVEL_SIZE;
        float[] low = noise(n, 4, 4, 131 + th);
        Random r = new Random(9 + th);
        int[] px = new int[n * n];
        for (int i = 0; i < px.length; i++) {
            float k = 1f + (low[i] - 0.5f) * 0.14f + (r.nextFloat() - 0.5f) * 0.30f;
            px[i] = mul(GRAVEL[th], k);
        }
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        b.setPixels(px, 0, n, 0, 0, n, n);
        return b;
    }
}

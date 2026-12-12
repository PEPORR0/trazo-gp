package com.trazogp;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.Random;

/** Mundo en pantalla: circuito pre-renderizado, camara, coches, marcas de frenada y particulas. */
final class Scene {
    static final int L_FULL = 0, L_DRAW = 1, L_RACE1 = 2, L_RACE2 = 3, L_RACE4 = 4;
    private static final int MK = 1600;

    private final Game g;
    final Cam cam = new Cam();
    private Bitmap bmp;
    private Track bmpTrack;
    private int bmpLayout = -1, bmpW, bmpH;
    private final float[] mk = new float[MK * 4];
    private int mkHead, mkCount;
    private final float[] lastX = new float[8], lastY = new float[8];
    private final boolean[] lastOk = new boolean[4];
    private final Paint markPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random(7);
    private final float[] rc = new float[4];

    Scene(Game g) {
        this.g = g;
        markPaint.setStyle(Paint.Style.STROKE);
        markPaint.setStrokeCap(Paint.Cap.ROUND);
        markPaint.setStrokeWidth(3.4f);
        markPaint.setColor(0x3A000000);
    }

    /** Obliga a recrear el bitmap en la proxima llamada a layout() (cambio de tamano de pantalla). */
    void invalidate() { bmpLayout = -1; }

    private float px(float x) { return g.sl + x * g.u; }
    private float py(float y) { return g.st + y * g.u; }

    /** Rectangulo (unidades de diseno) donde se encaja el circuito en cada disposicion. */
    private void area(int layout) {
        float sw = g.SW, sh = g.SH;
        switch (layout) {
            case L_DRAW:  rc[0] = 8f; rc[1] = 78f; rc[2] = sw - 8f; rc[3] = sh - 112f; break;
            case L_RACE1: rc[0] = 8f; rc[1] = 76f; rc[2] = sw - 72f; rc[3] = sh - 26f; break;
            case L_RACE2: rc[0] = 8f; rc[1] = 136f; rc[2] = sw - 8f; rc[3] = sh - 70f; break;
            case L_RACE4: rc[0] = 8f; rc[1] = 136f; rc[2] = sw - 8f; rc[3] = sh - 136f; break;
            default:      rc[0] = 0f; rc[1] = 0f; rc[2] = sw; rc[3] = sh; break;
        }
    }

    /** Prepara camara y bitmap para el circuito y la disposicion (solo recalcula si algo cambio). */
    void layout(Track t, int layout) {
        if (t == bmpTrack && layout == bmpLayout && bmp != null && bmpW == g.W && bmpH == g.H) return;
        area(layout);
        cam.fit(t.viewBounds(), px(rc[0]), py(rc[1]), px(rc[2]), py(rc[3]));
        if (bmp != null) bmp.recycle();
        bmp = g.P.trackBitmap(t, cam, g.W, g.H);
        bmpTrack = t;
        bmpLayout = layout;
        bmpW = g.W;
        bmpH = g.H;
    }

    float worldX(float pxx, float pyy) { return cam.wx(pxx, pyy); }
    float worldY(float pxx, float pyy) { return cam.wy(pxx, pyy); }
    float screenX(float wx, float wy) { return cam.sx(wx, wy); }
    float screenY(float wx, float wy) { return cam.sy(wx, wy); }

    /** Pixeles (en pantalla) por unidad de mundo. */
    float scale() { return cam.s; }

    void drawTrack(Canvas c) {
        if (bmp != null) c.drawBitmap(bmp, 0f, 0f, null);
    }

    float carScale() {
        float k = 0.062f * Math.min(g.W, g.H) / (38f * cam.s);
        return Math.max(1f, Math.min(2.3f, k));
    }

    void clearEffects() {
        mkCount = 0;
        mkHead = 0;
        for (int i = 0; i < 4; i++) lastOk[i] = false;
        g.fx.clear();
    }

    // ------------------------------------------------------------------ efectos

    private float rf(float a, float b) { return a + rnd.nextFloat() * (b - a); }

    private void addMark(float x1, float y1, float x2, float y2) {
        int i = mkHead * 4;
        mk[i] = x1; mk[i + 1] = y1; mk[i + 2] = x2; mk[i + 3] = y2;
        mkHead = (mkHead + 1) % MK;
        if (mkCount < MK) mkCount++;
    }

    /** Llamas del turbo, humo de derrape, polvo de hierba y marcas de neumaticos. */
    void effects(Race r) {
        for (int i = 0; i < r.racers.length && i < 4; i++) {
            Race.Racer k = r.racers[i];
            Line.State s = k.st;
            float ch = (float) Math.cos(s.heading), sh = (float) Math.sin(s.heading);
            if (k.boost > 0.25f) {
                float bx = s.x - ch * 21f, by = s.y - sh * 21f;
                g.fx.emit(bx + rf(-2f, 2f), by + rf(-2f, 2f), -ch * 110f + rf(-25f, 25f), -sh * 110f + rf(-25f, 25f), 0.20f, rf(3.5f, 6f), -12f, 0xE6FF9800);
                g.fx.emit(bx, by, -ch * 140f + rf(-18f, 18f), -sh * 140f + rf(-18f, 18f), 0.16f, rf(2.5f, 4f), -10f, 0xE6FFEB3B);
                g.fx.emit(bx, by, -ch * 90f, -sh * 90f, 0.12f, 2.6f, -6f, 0xCC4FC3F7);
            }
            boolean sliding = s.lat > 0.9f || k.skid;
            if (sliding && s.speed > 60f) {
                float ax = s.x - ch * 10f, ay = s.y - sh * 10f;
                float nx = -sh, ny = ch;
                float w1x = ax + nx * 8f, w1y = ay + ny * 8f, w2x = ax - nx * 8f, w2y = ay - ny * 8f;
                if (lastOk[i]) {
                    addMark(lastX[i * 2], lastY[i * 2], w1x, w1y);
                    addMark(lastX[i * 2 + 1], lastY[i * 2 + 1], w2x, w2y);
                }
                lastX[i * 2] = w1x; lastY[i * 2] = w1y; lastX[i * 2 + 1] = w2x; lastY[i * 2 + 1] = w2y;
                lastOk[i] = true;
                if (rnd.nextInt(2) == 0) {
                    g.fx.emit(ax + rf(-3f, 3f), ay + rf(-3f, 3f), rf(-20f, 20f), rf(-20f, 20f), 0.45f, 3f, 14f, k.skid ? 0x88FFFFFF : 0x55EEEEEE);
                }
            } else {
                lastOk[i] = false;
            }
            if (s.zone == 1 && s.speed > 50f && rnd.nextInt(2) == 0) {
                g.fx.emit(s.x - ch * 14f + rf(-4f, 4f), s.y - sh * 14f + rf(-4f, 4f), rf(-30f, 30f), rf(-30f, 30f), 0.5f, 3.5f, 10f, 0x88B58B4A);
            }
        }
    }

    // ------------------------------------------------------------------ dibujo

    /** Coches (el lider encima), marcas y particulas. 'tag' dibuja un anillo en el coche humano unico. */
    void drawCars(Canvas c, Race r, boolean tag, float clock, Line ghost) {
        float k = carScale();
        g.P.pen = Math.max(1f, 6f / (cam.s * 5f));
        c.save();
        cam.apply(c);
        if (mkCount > 0) c.drawLines(mk, 0, mkCount * 4, markPaint);
        if (ghost != null) g.P.speedLine(c, ghost, 150);
        int[] ord = r.order();
        for (int i = ord.length - 1; i >= 0; i--) {
            Race.Racer rcr = r.racers[ord[i]];
            Line.State s = rcr.st;
            c.save();
            c.translate(s.x, s.y);
            c.scale(k, k);
            c.translate(-s.x, -s.y);
            g.P.car(c, s.x, s.y, s.heading, rcr.color, false);
            c.restore();
        }
        g.fx.draw(c, g.P);
        if (tag) {
            for (int i = 0; i < r.racers.length; i++) {
                Race.Racer rcr = r.racers[i];
                if (!rcr.human) continue;
                int a = 120 + (int) (90f * Math.sin(clock * 5f));
                g.P.ring(c, rcr.st.x, rcr.st.y, 27f * k, 2.4f, (a << 24) | 0xFFFFFF);
            }
        }
        c.restore();
    }

    /** Trazo del jugador (con grosor adaptado a la pantalla) y, si ya es valido, su perfil de velocidad. */
    void drawPen(Canvas c, Drawing d, Line l, int color) {
        if (d == null) return;
        g.P.pen = Math.max(1f, 8f / (cam.s * 5f));
        c.save();
        cam.apply(c);
        g.P.drawingLine(c, d, l != null ? 0x88FFFFFF : color);
        if (l != null) g.P.speedLine(c, l, 235);
        c.restore();
    }

    /** Coches en la parrilla (sin carrera): para la fase de dibujo. */
    void drawGrid(Canvas c, Track t, int slot, int color, boolean others) {
        float k = carScale();
        c.save();
        cam.apply(c);
        for (int s = Track.SLOTS - 1; s >= 0; s--) {
            if (s != slot && !others) continue;
            float x = t.slotX(s), y = t.slotY(s);
            c.save();
            c.translate(x, y);
            c.scale(k, k);
            c.translate(-x, -y);
            g.P.car(c, x, y, t.slotHeading(s), s == slot ? color : 0xFF6B7280, s != slot);
            c.restore();
        }
        c.restore();
    }
}

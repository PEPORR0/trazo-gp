package com.trazogp;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import java.util.Random;

/** Mundo en pantalla: suelo con textura, circuito horneado, decorado con perspectiva, camara con zoom, coches y efectos. */
final class Scene {
    static final int L_FULL = 0, L_DRAW = 1, L_RACE1 = 2, L_RACE2 = 3, L_RACE4 = 4;
    static final int F_NONE = 0, F_CAMPAIGN = 1, F_MULTI = 2, F_DEMO = 3;
    private static final int MK = 1600;
    private static final float FOLLOW_SPAN = 880f;     // unidades de mundo que se ven con la camara de seguimiento

    private final Game g;
    final Cam cam = new Cam();
    private TrackArt.Baked baked;
    private Track bakeTrack, camTrack;
    private int bakeW = -1, bakeH = -1, camLayout = -1;
    private final Urban urban = new Urban();
    private final Paint groundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bakePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Paint vigPaint;
    private int vigW, vigH;
    private final Path cone = new Path();
    private final float[] vis = new float[4];
    private float fx, fy, fz = 1f, leanX, leanY;
    private boolean fInit;
    private final float[] mk = new float[MK * 4];
    private int mkHead, mkCount;
    private final float[] lastX = new float[8], lastY = new float[8];
    private final boolean[] lastOk = new boolean[4];
    private final Paint markPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random(7);
    private final float[] rc = new float[4];
    private static final int RAIN_N = 70;
    private final float[] rainPts = new float[RAIN_N * 4];
    private final Paint rainPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    Scene(Game g) {
        this.g = g;
        markPaint.setStyle(Paint.Style.STROKE);
        markPaint.setStrokeCap(Paint.Cap.ROUND);
        markPaint.setStrokeWidth(3.4f);
        markPaint.setColor(0x3A000000);
        rainPaint.setStyle(Paint.Style.STROKE);
        rainPaint.setStrokeCap(Paint.Cap.ROUND);
        rainPaint.setColor(0x80D6EBFF);
        bakePaint.setFilterBitmap(true);
        groundPaint.setFilterBitmap(true);
        lightPaint.setShader(new LinearGradient(16f, 0f, 170f, 0f, 0x80FFF2C0, 0x00FFF2C0, Shader.TileMode.CLAMP));
    }

    private static float frac(float v) { return v - (float) Math.floor(v); }

    /** Lluvia: tinte azulado y gotas inclinadas sobre toda la pantalla. */
    void drawRain(Canvas c, float clock) {
        float w = g.W, h = g.H, len = h * 0.05f, slant = 0.22f;
        c.drawColor(0x330A1A3A);
        for (int i = 0; i < RAIN_N; i++) {
            float a = frac(i * 0.7548777f + 0.13f), b = frac(i * 0.5698403f + 0.71f);
            float spd = 0.8f + 0.7f * frac(i * 0.381966f);
            float yy = frac(b + clock * spd) * (h + len) - len;
            float xx = frac(a - yy * slant / w) * w;
            rainPts[i * 4] = xx;
            rainPts[i * 4 + 1] = yy;
            rainPts[i * 4 + 2] = xx - len * slant;
            rainPts[i * 4 + 3] = yy + len;
        }
        rainPaint.setStrokeWidth(Math.max(1.5f, w / 520f));
        c.drawLines(rainPts, 0, RAIN_N * 4, rainPaint);
    }

    /** Franjas turbo (verdes) y charcos de aceite (oscuros) de la regla "Franjas turbo y charcos". */
    void drawItems(Canvas c, Track t, float clock) {
        if (t == null || t.itemCount == 0) return;
        g.P.pen = Math.max(1f, 6f / (cam.s * 5f));
        c.save();
        cam.apply(c);
        for (int k = 0; k < t.itemCount; k++) {
            float r = t.ir[k];
            c.save();
            c.translate(t.ix[k], t.iy[k]);
            c.rotate((float) Math.toDegrees(t.ih[k]));
            if (t.ik[k] == 0) {
                g.P.round(c, -r * 1.35f, -r * 0.85f, r * 1.35f, r * 0.85f, r * 0.3f, 0xB0124A1C);
                g.P.roundLine(c, -r * 1.35f, -r * 0.85f, r * 1.35f, r * 0.85f, r * 0.3f, 2f, 0xFF69F0AE);
                for (int i = 0; i < 3; i++) {
                    float x = (i - 1) * r * 0.8f;
                    int a = 110 + (int) (120f * (0.5f + 0.5f * Math.sin(clock * 7f - i * 1.3f)));
                    int col = (a << 24) | 0x69F0AE;
                    g.P.line(c, x - r * 0.3f, -r * 0.55f, x + r * 0.25f, 0f, 3f, col);
                    g.P.line(c, x + r * 0.25f, 0f, x - r * 0.3f, r * 0.55f, 3f, col);
                }
            } else {
                c.scale(1.45f, 1f);
                g.P.circle(c, 0f, 0f, r * 0.95f, 0xE60A0D12);
                g.P.circle(c, -r * 0.12f, -r * 0.1f, r * 0.62f, 0xCC1B2230);
                g.P.circle(c, -r * 0.34f, -r * 0.3f, r * 0.17f, 0x66B3E5FC);
                g.P.ring(c, 0f, 0f, r * 0.95f, 1.6f, 0x55546E7A);
            }
            c.restore();
        }
        c.restore();
    }

    /** Obliga a recrear el circuito horneado y la camara en la proxima llamada a layout() (cambio de pantalla). */
    void invalidate() { camLayout = -1; bakeW = -1; }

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

    /** Prepara la camara (circuito entero) y el circuito horneado. Solo recalcula si algo cambio. */
    void layout(Track t, int layout) {
        if (t == camTrack && layout == camLayout && baked != null && bakeW == g.W && bakeH == g.H) return;
        area(layout);
        cam.fit(t.viewBounds(), px(rc[0]), py(rc[1]), px(rc[2]), py(rc[3]));
        fInit = false;
        fz = 1f;
        if (baked == null || t != bakeTrack || bakeW != g.W || bakeH != g.H) {
            if (baked != null) baked.bmp.recycle();
            baked = TrackArt.bake(t, g.W, g.H);
            bakeTrack = t;
            bakeW = g.W;
            bakeH = g.H;
            groundPaint.setShader(Tex.ground(t.theme));
        }
        camTrack = t;
        camLayout = layout;
    }

    // ------------------------------------------------------------------ camara

    private float zoomBase() {
        float z = (Math.min(cam.aw, cam.ah) / FOLLOW_SPAN) / cam.sFit;
        return Math.max(1f, Math.min(Cam.ZMAX, z));
    }

    /**
     * Camara cenital que se acerca y sigue la accion (como DrawRace): campana = tu coche con algo de vista
     * hacia delante; local = el grupo de coches; sin carrera o con la opcion apagada = circuito entero.
     */
    void follow(Race r, int mode, float dt, float rate) {
        if (camTrack == null) return;
        if (r != null && r.track != camTrack) return;
        if (!fInit) { fx = cam.cx; fy = cam.cy; fz = cam.zoom; fInit = true; }
        float tx = cam.bx, ty = cam.by, tz = 1f;
        if (g.prog.camMode == 1 && r != null && mode != F_NONE) {
            float zb = zoomBase();
            if (mode == F_MULTI) {
                float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, y1 = -Float.MAX_VALUE;
                int cnt = 0;
                for (int pass = 0; pass < 2 && cnt == 0; pass++) {
                    for (Race.Racer k : r.racers) {
                        if (pass == 0 && k.finish >= 0f) continue;
                        float ax = k.st.x + (float) Math.cos(k.st.heading) * 70f, ay = k.st.y + (float) Math.sin(k.st.heading) * 70f;
                        x0 = Math.min(x0, Math.min(k.st.x, ax)); x1 = Math.max(x1, Math.max(k.st.x, ax));
                        y0 = Math.min(y0, Math.min(k.st.y, ay)); y1 = Math.max(y1, Math.max(k.st.y, ay));
                        cnt++;
                    }
                }
                tx = (x0 + x1) / 2f;
                ty = (y0 + y1) / 2f;
                tz = Math.min(zb, cam.zoomFor((x1 - x0) + 460f, (y1 - y0) + 460f));
            } else {
                Race.Racer p = mode == F_DEMO ? r.racers[r.order()[0]] : r.racers[Race.PLAYER];
                if (mode == F_CAMPAIGN && p.finish >= 0f) {
                    tz = 1f;
                } else {
                    Line.State s = p.st;
                    float v = Math.min(1f, s.speed / Math.max(1f, p.line.car.vmax));
                    float ahead = Math.min(190f, s.speed * 0.42f);
                    tx = s.x + (float) Math.cos(s.heading) * ahead;
                    ty = s.y + (float) Math.sin(s.heading) * ahead;
                    tz = zb * (mode == F_DEMO ? 0.82f : 1.05f - 0.22f * v) * (1f - 0.07f * p.boost);
                }
            }
        }
        float kf = 1f - (float) Math.exp(-dt * 3.4f * rate), kz = 1f - (float) Math.exp(-dt * 1.7f * rate);
        fx += (tx - fx) * kf;
        fy += (ty - fy) * kf;
        fz += (tz - fz) * kz;
        cam.look(fx, fy, fz);
    }

    float worldX(float pxx, float pyy) { return cam.wx(pxx, pyy); }
    float worldY(float pxx, float pyy) { return cam.wy(pxx, pyy); }
    float screenX(float wx, float wy) { return cam.sx(wx, wy); }
    float screenY(float wx, float wy) { return cam.sy(wx, wy); }

    /** Pixeles (en pantalla) por unidad de mundo. */
    float scale() { return cam.s; }

    private void lean(float x, float y, float f, float max) {
        float dx = (x - cam.cx) * f, dy = (y - cam.cy) * f;
        float m = (float) Math.sqrt(dx * dx + dy * dy);
        if (m > max) { dx *= max / m; dy *= max / m; }
        leanX = dx;
        leanY = dy;
    }

    /** Suelo con textura, circuito horneado y decorado (arboles, rocas...) con perspectiva. */
    void drawTrack(Canvas c) {
        if (baked == null || camTrack == null) return;
        cam.visible(g.W, g.H, vis);
        float e = 10f / cam.s;
        c.save();
        cam.apply(c);
        c.drawRect(vis[0] - e, vis[1] - e, vis[2] + e, vis[3] + e, groundPaint);
        c.save();
        c.translate(baked.x0, baked.y0);
        c.scale(1f / baked.s, 1f / baked.s);
        c.drawBitmap(baked.bmp, 0f, 0f, bakePaint);
        c.restore();
        drawDecor(c, camTrack);
        c.restore();
    }

    private void drawDecor(Canvas c, Track t) {
        Painter P = g.P;
        int th = t.theme, n = t.decX.length;
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 0) urban.shadows(c, t, vis); else urban.draw(c, t, vis, cam.cx, cam.cy, cam.s, g.clock);
            for (int i = 0; i < n; i++) {
                float x = t.decX[i], y = t.decY[i], r = t.decR[i];
                if (x + r + 50f < vis[0] || x - r - 50f > vis[2] || y + r + 50f < vis[1] || y - r - 50f > vis[3]) continue;
                int k = t.decK[i];
                Bitmap sp = Sprites.pick(th, k, i);
                if (sp != null) {                                       // arbol, arbusto o roca ya dibujado
                    if (pass == 0) {
                        if (k == 0) softShadow(c, x + r * 0.75f, y + r * 1.05f, r * 2.0f, r * 1.25f);
                        else softShadow(c, x + r * 0.32f, y + r * 0.46f, r * 1.25f, r * 0.95f);
                    } else {
                        lean(x, y, k == 0 ? 0.05f : 0.02f, r * (k == 0 ? 1.2f : 0.6f));
                        Sprites.draw(c, sp, x + leanX, y + leanY, r * (k == 0 ? 1.75f : 1.3f));
                    }
                    continue;
                }
                boolean palm = k == 0 && (th == 1 || th == 3);
                if (pass == 0) {
                    if (palm) urban.palm(c, x + r * 0.95f, y + r * 1.15f, r * 1.3f, i * 0.7f, 0x2C000000, 0x00000000);
                    else P.circle(c, x + r * 0.42f, y + r * 0.52f, k == 0 ? r : r * 0.85f, th == 3 ? 0x44000000 : 0x38000000);
                    continue;
                }
                if (palm) {
                    lean(x, y, 0.085f, r * 2.2f);
                    float px2 = x + leanX, py2 = y + leanY;
                    P.line(c, x, y, px2, py2, 3.4f, 0xFF4E3922);
                    P.line(c, x, y, px2, py2, 1.5f, 0xFF8A6A44);
                    urban.palm(c, px2, py2, r * 1.4f, i * 0.7f, th == 3 ? 0xFF11592F : 0xFF2E7D32, th == 3 ? 0xFF35B05C : 0xFF69B84F);
                    continue;
                }
                float f = k == 0 ? 0.045f : (k == 1 ? 0.018f : 0.026f);
                lean(x, y, f, r * (k == 0 ? 1.1f : 0.6f));
                float lx = leanX, ly = leanY;
                switch (th) {
                    case 0:
                        if (k == 0) {
                            P.circle(c, x + lx * 0.35f, y + ly * 0.35f, r, 0xFF1E5A27);
                            P.circle(c, x + lx * 0.7f, y + ly * 0.7f, r * 0.8f, 0xFF2F7D32);
                            P.circle(c, x + lx, y + ly, r * 0.55f, 0xFF4C9A44);
                            P.circle(c, x + lx - r * 0.12f, y + ly - r * 0.16f, r * 0.22f, 0x66B9E39A);
                        } else if (k == 1) {
                            P.circle(c, x, y, r, 0xFF2A7030);
                            P.circle(c, x + lx, y + ly, r * 0.7f, 0xFF58A24B);
                            P.circle(c, x + lx - r * 0.15f, y + ly - r * 0.2f, r * 0.25f, 0x55D7F5B8);
                        } else {
                            P.spiky(c, x, y, r, 7, i * 0.9f, 0.86f, 0xFF7B817C);
                            P.spiky(c, x + lx, y + ly, r * 0.72f, 7, i * 0.9f + 0.2f, 0.86f, 0xFFA9AFA8);
                            P.circle(c, x + lx - r * 0.18f, y + ly - r * 0.2f, r * 0.2f, 0x55FFFFFF);
                        }
                        break;
                    case 1:
                        if (k == 0) {
                            P.circle(c, x + lx * 0.35f, y + ly * 0.35f, r, 0xFF6B7A38);
                            P.circle(c, x + lx * 0.7f, y + ly * 0.7f, r * 0.78f, 0xFF8A9A48);
                            P.circle(c, x + lx, y + ly, r * 0.5f, 0xFFA8B660);
                        } else if (k == 1) {
                            P.circle(c, x, y, r, 0xFF9C8650);
                            P.circle(c, x + lx, y + ly, r * 0.68f, 0xFFC0A96E);
                        } else if ((i & 1) == 0) {
                            P.circle(c, x, y, r * 0.5f, 0xFF2F6B3A);
                            P.circle(c, x - r * 0.7f, y + r * 0.1f, r * 0.3f, 0xFF3E7B46);
                            P.circle(c, x + r * 0.7f, y - r * 0.1f, r * 0.3f, 0xFF3E7B46);
                            P.circle(c, x + lx, y + ly, r * 0.52f, 0xFF4F9358);
                            P.circle(c, x + lx, y + ly, r * 0.14f, 0xFFEC6F9A);
                        } else {
                            P.spiky(c, x, y, r, 6, i * 0.7f, 0.84f, 0xFFB5804A);
                            P.spiky(c, x + lx, y + ly, r * 0.72f, 6, i * 0.7f + 0.3f, 0.84f, 0xFFD7A367);
                        }
                        break;
                    case 2:
                        if (k == 0) {
                            P.spiky(c, x + lx * 0.35f, y + ly * 0.35f, r, 10, i * 0.5f, 0.55f, 0xFF14463A);
                            P.spiky(c, x + lx * 0.7f, y + ly * 0.7f, r * 0.78f, 10, i * 0.5f + 0.15f, 0.55f, 0xFF1F6652);
                            P.spiky(c, x + lx, y + ly, r * 0.52f, 8, i * 0.5f + 0.3f, 0.55f, 0xFF2C8068);
                            P.circle(c, x + lx, y + ly, r * 0.2f, 0xDDF4FAFF);
                        } else if (k == 1) {
                            P.circle(c, x, y, r, 0xFFAFC4D4);
                            P.circle(c, x + lx - r * 0.1f, y + ly - r * 0.12f, r * 0.82f, 0xFFE8F1F7);
                            P.circle(c, x + lx - r * 0.25f, y + ly - r * 0.3f, r * 0.34f, 0xFFFFFFFF);
                        } else {
                            P.spiky(c, x, y, r, 7, i * 0.8f, 0.86f, 0xFF5E6B75);
                            P.spiky(c, x + lx, y + ly, r * 0.72f, 7, i * 0.8f + 0.2f, 0.86f, 0xFF8A98A3);
                            P.spiky(c, x + lx, y + ly - r * 0.12f, r * 0.45f, 6, i * 0.8f, 0.8f, 0xFFF4FAFF);
                        }
                        break;
                    default:
                        if (k == 0) {
                            P.circle(c, x + lx * 0.35f, y + ly * 0.35f, r, 0xFF08180F);
                            P.circle(c, x + lx * 0.7f, y + ly * 0.7f, r * 0.8f, 0xFF0F2B19);
                            P.circle(c, x + lx, y + ly, r * 0.55f, 0xFF18432A);
                        } else if (k == 1) {
                            P.circle(c, x, y, r, 0xFF0E2A18);
                            P.circle(c, x + lx, y + ly, r * 0.7f, 0xFF184A2B);
                        } else {
                            P.spiky(c, x, y, r, 7, i * 0.9f, 0.86f, 0xFF2A333A);
                            P.spiky(c, x + lx, y + ly, r * 0.72f, 7, i * 0.9f + 0.2f, 0.86f, 0xFF3A4650);
                        }
                        break;
                }
            }
            drawFlags(c, t, pass);
        }
    }

    // ------------------------------------------------------------------ banderines y sombras suaves

    private static final int[] FLAG = {0xFFE53935, 0xFFFDD835, 0xFF1E88E5, 0xFF43A047, 0xFFFB8C00};
    private final Paint shPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Track flagTrack;
    private float[] flagX = new float[0], flagY = new float[0];
    private int[] flagC = new int[0];

    {
        shPaint.setShader(new RadialGradient(0f, 0f, 1f, new int[] {0x8A000000, 0x5E000000, 0x00000000}, new float[] {0f, 0.55f, 1f},
            Shader.TileMode.CLAMP));
    }

    /** Sombra blanda alargada hacia donde cae la luz (abajo a la derecha). */
    private void softShadow(Canvas c, float x, float y, float rx, float ry) {
        c.save();
        c.translate(x, y);
        c.rotate(56f);
        c.scale(rx, ry);
        c.drawCircle(0f, 0f, 1f, shPaint);
        c.restore();
    }

    /** Banderines de colores plantados por fuera de la valla, a ratos y alternando lados. */
    private void buildFlags(Track t) {
        flagTrack = t;
        float[] fx2 = new float[80], fy2 = new float[80];
        int[] fc2 = new int[80];
        int cnt = 0;
        if (t.theme != 3) {
            Random r = new Random(t.seed * 131L + 17L);
            float off = t.limit + 28f;
            int n = t.n;
            int i = Math.round(r.nextFloat() * 24f);
            while (i < n && cnt < 80) {
                int side = r.nextBoolean() ? 1 : -1;
                float x = t.cx[i] + t.nx[i] * off * side, y = t.cy[i] + t.ny[i] * off * side;
                float best = Float.MAX_VALUE;
                for (int q = 0; q < n; q += 2) {
                    float dx = x - t.cx[q], dy = y - t.cy[q];
                    best = Math.min(best, dx * dx + dy * dy);
                }
                boolean ok = Math.sqrt(best) > off - 6f;
                if (ok && t.hasStand && PathUtil.dist(x, y, t.standX, t.standY) < 110f) ok = false;
                if (ok) {
                    fx2[cnt] = x;
                    fy2[cnt] = y;
                    fc2[cnt] = (cnt + r.nextInt(2)) % FLAG.length;
                    cnt++;
                }
                i += Math.round((130f + r.nextFloat() * 110f) / Track.DS);
            }
        }
        flagX = java.util.Arrays.copyOf(fx2, cnt);
        flagY = java.util.Arrays.copyOf(fy2, cnt);
        flagC = java.util.Arrays.copyOf(fc2, cnt);
    }

    private void drawFlags(Canvas c, Track t, int pass) {
        if (t.theme == 3) return;
        if (flagTrack != t) buildFlags(t);
        Painter P = g.P;
        for (int i = 0; i < flagX.length; i++) {
            float x = flagX[i], y = flagY[i];
            if (x < vis[0] - 40f || x > vis[2] + 40f || y < vis[1] - 40f || y > vis[3] + 40f) continue;
            if (pass == 0) {
                P.line(c, x + 1f, y + 1f, x + 13f, y + 20f, 5.5f, 0x2A000000);
                continue;
            }
            lean(x, y, 0.08f, 20f);
            float tx = x + leanX, ty = y + leanY;
            float ml = (float) Math.sqrt(leanX * leanX + leanY * leanY);
            if (ml < 7f) {                                              // siempre se ve algo de asta, aunque este bajo la camara
                float dx = x - cam.cx, dy = y - cam.cy, dl = (float) Math.sqrt(dx * dx + dy * dy);
                if (dl > 1e-3f) { tx = x + dx / dl * 7f; ty = y + dy / dl * 7f; }
            }
            P.line(c, x, y, tx, ty, 1.8f, 0xFF2A2A2A);
            float ax = x + (tx - x) * 0.28f, ay = y + (ty - y) * 0.28f;
            P.line(c, ax, ay, tx, ty, 7.5f, FLAG[flagC[i]]);
            P.line(c, ax, ay, tx, ty, 2.4f, 0xFFF5F5F5);
        }
    }

    /** Objetos altos (portico de salida, farolas): se dibujan por encima de los coches, con perspectiva. */
    private void drawTall(Canvas c) {
        Track t = camTrack;
        if (t == null) return;
        Painter P = g.P;
        int si = t.startIdx;
        float ang = (float) Math.atan2(t.ty[si], t.tx[si]);
        float w = t.limit + 12f;
        float ax = t.cx[si] - t.nx[si] * w, ay = t.cy[si] - t.ny[si] * w, bx = t.cx[si] + t.nx[si] * w, by = t.cy[si] + t.ny[si] * w;
        lean(ax, ay, 0.05f, 40f);
        float a2x = ax + leanX, a2y = ay + leanY;
        lean(bx, by, 0.05f, 40f);
        float b2x = bx + leanX, b2y = by + leanY;
        P.line(c, ax + 10f, ay + 14f, bx + 10f, by + 14f, 7f, 0x30000000);      // sombra del travesano
        P.line(c, ax, ay, a2x, a2y, 5f, 0xFF20252B);
        P.line(c, bx, by, b2x, b2y, 5f, 0xFF20252B);
        P.line(c, a2x, a2y, b2x, b2y, 10f, 0xFF2D323A);
        P.line(c, a2x, a2y, b2x, b2y, 3.2f, 0xFF67707C);
        float mx = (a2x + b2x) / 2f, my = (a2y + b2y) / 2f;
        c.save();
        c.translate(mx, my);
        c.rotate((float) Math.toDegrees(Math.atan2(b2y - a2y, b2x - a2x)));
        float cell = 6f;
        for (int q = 0; q < 12; q++) {
            P.rect(c, (q - 6) * cell, -5f, (q - 5) * cell, 0f, (q & 1) == 0 ? 0xFFF5F5F5 : 0xFF14161A);
            P.rect(c, (q - 6) * cell, 0f, (q - 5) * cell, 5f, (q & 1) == 0 ? 0xFF14161A : 0xFFF5F5F5);
        }
        c.restore();
        if (t.theme == 3) {
            for (int i = 0; i < t.lampX.length; i++) {
                float x = t.lampX[i], y = t.lampY[i];
                if (x < vis[0] - 60f || x > vis[2] + 60f || y < vis[1] - 60f || y > vis[3] + 60f) continue;
                lean(x, y, 0.05f, 26f);
                P.line(c, x, y, x + 9f, y + 12f, 3.2f, 0x40000000);
                P.line(c, x, y, x + leanX, y + leanY, 3f, 0xFF39414A);
                P.circle(c, x + leanX, y + leanY, 5.6f, 0xFF2E353D);
                P.circle(c, x + leanX, y + leanY, 24f, 0x1AFFD98A);
                P.circle(c, x + leanX, y + leanY, 13f, 0x2CFFD98A);
                P.circle(c, x + leanX, y + leanY, 4f, 0xFFFFEBB0);
            }
        }
    }

    /** Oscurece los bordes de la pantalla (efecto de camara). */
    void vignette(Canvas c) {
        if (vigPaint == null || vigW != g.W || vigH != g.H) {
            vigPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            float r = (float) Math.sqrt((double) g.W * g.W + (double) g.H * g.H) * 0.5f;
            vigPaint.setShader(new RadialGradient(g.W / 2f, g.H / 2f, r, new int[] {0x00000000, 0x00000000, 0x6A000000},
                                                  new float[] {0f, 0.56f, 1f}, Shader.TileMode.CLAMP));
            vigW = g.W;
            vigH = g.H;
        }
        c.drawRect(0f, 0f, g.W, g.H, vigPaint);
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
            boolean sliding = s.lat > 0.9f || k.skid || k.slipT > 0.3f;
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
            if (k.draft > 0.3f && s.speed > 60f && rnd.nextInt(3) == 0) {
                float side = rnd.nextBoolean() ? 9f : -9f;
                g.fx.emit(s.x + ch * 16f - sh * side, s.y + sh * 16f + ch * side, -ch * 70f, -sh * 70f, 0.28f, 1.7f, -2f, 0xAAFFFFFF);
            }
            if (k.padT > 0f && rnd.nextInt(2) == 0) {
                g.fx.emit(s.x - ch * 16f + rf(-5f, 5f), s.y - sh * 16f + rf(-5f, 5f), rf(-40f, 40f), rf(-40f, 40f), 0.35f, 3f, -6f, 0xDD69F0AE);
            }
            if (k.slipT > 0f && rnd.nextInt(2) == 0) {
                g.fx.emit(s.x + rf(-8f, 8f), s.y + rf(-8f, 8f), rf(-25f, 25f), rf(-25f, 25f), 0.5f, 3.5f, 8f, 0x99202733);
            }
            if (k.perk >= 0 && s.speed > 40f) {                          // estela del rango
                int tier = Tier.of(k.perk);
                if (tier >= 1 && rnd.nextInt(tier >= 4 ? 2 : (tier >= 2 ? 3 : 4)) == 0) {
                    int col = tier == 5 ? Tier.rainbow(r.time * 1.3f + rnd.nextFloat() * 0.4f)
                        : (tier == 4 ? (rnd.nextBoolean() ? 0xFFFFC107 : 0xFFFF6D00) : Tier.COLOR[tier]);
                    float big = tier >= 4 ? 5.2f : 3f;
                    g.fx.emit(s.x - ch * 18f + rf(-6f, 6f), s.y - sh * 18f + rf(-6f, 6f), -ch * 45f + rf(-30f, 30f), -sh * 45f + rf(-30f, 30f),
                        0.55f, rf(big * 0.7f, big), -4f, 0xD0000000 | (col & 0xFFFFFF));
                }
            }
            int th = camTrack != null ? camTrack.theme : 3;
            if (s.zone == 1 && s.speed > 50f && rnd.nextInt(2) == 0) {
                g.fx.emit(s.x - ch * 14f + rf(-4f, 4f), s.y - sh * 14f + rf(-4f, 4f), rf(-30f, 30f), rf(-30f, 30f), 0.5f, 3.5f, 10f,
                    th == 2 ? 0x88F4F8FF : (th == 1 ? 0x88D9B87A : 0x88B58B4A));
            }
            if (th != 3 && s.zone == 0 && s.speed > 110f && rnd.nextInt(3) == 0) {          // polvo del camino
                g.fx.emit(s.x - ch * 15f + rf(-5f, 5f), s.y - sh * 15f + rf(-5f, 5f), -ch * 25f + rf(-18f, 18f), -sh * 25f + rf(-18f, 18f),
                    0.6f, 2.6f, 15f, th == 0 ? 0x66B79A6C : (th == 1 ? 0x66E6CB92 : 0x77FFFFFF));
            }
        }
    }

    // ------------------------------------------------------------------ dibujo

    /** Coches (el lider encima), sombras, faros, marcas y particulas. 'tag' dibuja un anillo en el coche humano unico. */
    void drawCars(Canvas c, Race r, boolean tag, float clock, Line ghost) {
        float k = carScale();
        g.P.pen = Math.max(1f, 6f / (cam.s * 5f));
        c.save();
        cam.apply(c);
        if (mkCount > 0) c.drawLines(mk, 0, mkCount * 4, markPaint);
        if (ghost != null) g.P.speedLine(c, ghost, 150);
        int[] ord = r.order();
        for (int i = ord.length - 1; i >= 0; i--) {                    // sombras
            Race.Racer rcr = r.racers[ord[i]];
            Line.State s = rcr.st;
            c.save();
            c.translate(s.x, s.y);
            c.scale(k, k);
            c.translate(-s.x, -s.y);
            CarArt.shadow(g.P, c, s.x, s.y, s.heading, rcr.model);
            c.restore();
        }
        if (camTrack != null && camTrack.theme == 3) {                 // faros en la noche
            for (int i = 0; i < ord.length; i++) {
                Line.State s = r.racers[ord[i]].st;
                c.save();
                c.translate(s.x, s.y);
                c.rotate((float) Math.toDegrees(s.heading));
                c.scale(k, k);
                cone.reset();
                cone.moveTo(14f, -5f);
                cone.lineTo(170f, -46f);
                cone.lineTo(170f, 46f);
                cone.lineTo(14f, 5f);
                cone.close();
                c.drawPath(cone, lightPaint);
                c.restore();
            }
        }
        for (int i = ord.length - 1; i >= 0; i--) {                    // aura del rango (coches con habilidad)
            Race.Racer rcr = r.racers[ord[i]];
            if (rcr.perk >= 0 && Tier.of(rcr.perk) >= 2) aura(c, rcr.st.x, rcr.st.y, k, Tier.of(rcr.perk), clock);
        }
        for (int i = ord.length - 1; i >= 0; i--) {
            Race.Racer rcr = r.racers[ord[i]];
            Line.State s = rcr.st;
            c.save();
            c.translate(s.x, s.y);
            c.scale(k, k);
            c.translate(-s.x, -s.y);
            g.P.car(c, s.x, s.y, s.heading, rcr.color, rcr.model, false);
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
        drawTall(c);
        c.restore();
    }

    /** Resplandor bajo el coche segun su rango: azul, morado, dorado (con chispas) y arcoiris. */
    private void aura(Canvas c, float x, float y, float k, int tier, float clock) {
        int col = Tier.color(tier, clock) & 0xFFFFFF;
        float pulse = 0.5f + 0.5f * (float) Math.sin(clock * 4f + tier);
        float rad = (26f + tier * 2.2f + pulse * 3f) * k;
        g.P.circle(c, x, y, rad, ((0x20 + tier * 6) << 24) | col);
        g.P.ring(c, x, y, rad, 2.2f, (0x70 << 24) | col);
        if (tier >= 4) {
            for (int j = 0; j < 3; j++) {
                float a = clock * 2.2f + j * 2.094f;
                g.P.circle(c, x + (float) Math.cos(a) * rad, y + (float) Math.sin(a) * rad, 2.6f * k, 0xFFFFFFFF);
            }
        }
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
    void drawGrid(Canvas c, Track t, int slot, int color, int model, boolean others) {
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
            CarArt.shadow(g.P, c, x, y, t.slotHeading(s), s == slot ? model : 0);
            g.P.car(c, x, y, t.slotHeading(s), s == slot ? color : 0xFF6B7280, s == slot ? model : 0, s != slot);
            c.restore();
        }
        drawTall(c);
        c.restore();
    }
}

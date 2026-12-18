package com.trazogp;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.Random;

/**
 * Hornea en un bitmap transparente todo lo plano del circuito: sombra y muro, gravilla, pianos, asfalto con su
 * trazada gastada, lineas, meta, parrilla, grada y charcos de luz. El suelo y el decorado se dibujan aparte.
 */
final class TrackArt {
    private TrackArt() {}

    static final class Baked {
        Bitmap bmp;
        float x0, y0, s;       // esquina del mundo y pixeles por unidad
    }

    //                                   hierba      desierto    nieve       noche
    private static final int[] WALL = {0xFFE6E6E0, 0xFFF1EBDD, 0xFFB7C9D6, 0xFFAEBBC2};
    private static final int[] WALL_DARK = {0xFF7C807B, 0xFF8E8068, 0xFF52697A, 0xFF4F5A62};
    private static final int[] ACCENT = {0xFFD32F2F, 0xFFB4532A, 0xFF1E6FD0, 0xFFFFA000};
    private static final int[] KERB = {0xFFD32F2F, 0xFFD84315, 0xFF1565C0, 0xFFE53935};

    static Baked bake(Track t, int screenW, int screenH) {
        float m = t.limit + 40f;
        float x0 = t.minX - m, y0 = t.minY - m, x1 = t.maxX + m, y1 = t.maxY + m;
        float bw = x1 - x0, bh = y1 - y0;
        float fs = Math.max(Math.min(screenW / bw, screenH / bh), Math.min(screenW / bh, screenH / bw));
        float s = Math.max(0.45f, Math.min(1.75f * fs, 2560f / Math.max(bw, bh)));
        int w = Math.max(8, Math.round(bw * s)), h = Math.max(8, Math.round(bh * s));
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.scale(s, s);
        c.translate(-x0, -y0);
        draw(c, t);
        Baked b = new Baked();
        b.bmp = bmp;
        b.x0 = x0;
        b.y0 = y0;
        b.s = s;
        return b;
    }

    // ------------------------------------------------------------------ utilidades

    private static Path ring(Track t, float off) {
        Path p = new Path();
        for (int i = 0; i < t.n; i++) {
            float x = t.cx[i] + t.nx[i] * off, y = t.cy[i] + t.ny[i] * off;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
        return p;
    }

    private static boolean[] dilate(boolean[] f, int r) {
        int n = f.length;
        boolean[] o = new boolean[n];
        for (int i = 0; i < n; i++) {
            for (int d = -r; d <= r; d++) if (f[PathUtil.wrap(i + d, n)]) { o[i] = true; break; }
        }
        return o;
    }

    private static boolean[] not(boolean[] f) {
        boolean[] o = new boolean[f.length];
        for (int i = 0; i < f.length; i++) o[i] = !f[i];
        return o;
    }

    private static boolean[] clean(boolean[] f) {
        boolean[] a = not(dilate(not(dilate(f, 5)), 5));   // cierra huecos cortos
        return dilate(not(dilate(not(a), 4)), 4);          // quita tramos muy cortos
    }

    private static Path runs(Track t, boolean[] f, float off) {
        Path p = new Path();
        int n = t.n, i0 = -1;
        for (int i = 0; i < n; i++) if (!f[i]) { i0 = i; break; }
        if (i0 < 0) return ring(t, off);
        boolean open = false;
        for (int j = 1; j <= n; j++) {
            int i = (i0 + j) % n;
            if (f[i]) {
                float x = t.cx[i] + t.nx[i] * off, y = t.cy[i] + t.ny[i] * off;
                if (!open) { p.moveTo(x, y); open = true; } else p.lineTo(x, y);
            } else {
                open = false;
            }
        }
        return p;
    }

    private static void stroke(Canvas c, Paint p, Path path, float w, int color) {
        p.setShader(null);
        p.setColor(color);
        p.setStrokeWidth(w);
        c.drawPath(path, p);
    }

    private static void strokeTex(Canvas c, Paint p, Path path, float w, Shader sh) {
        p.setShader(sh);
        p.setColor(0xFFFFFFFF);
        p.setStrokeWidth(w);
        c.drawPath(path, p);
        p.setShader(null);
    }

    private static void dashed(Canvas c, Paint p, Path path, float w, int color, float on, float off, float phase) {
        p.setPathEffect(new DashPathEffect(new float[] {on, off}, phase));
        stroke(c, p, path, w, color);
        p.setPathEffect(null);
    }

    // ------------------------------------------------------------------ dibujo

    private static final Paint CLR = new Paint(Paint.ANTI_ALIAS_FLAG);

    static {
        CLR.setStyle(Paint.Style.STROKE);
        CLR.setStrokeJoin(Paint.Join.ROUND);
        CLR.setColor(0xFF000000);
        CLR.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
    }

    /** Borra (deja transparente) todo lo que queda a menos de w/2 de la linea central: asi se ve el suelo de debajo. */
    private static void clear(Canvas c, Path path, float w) {
        CLR.setStrokeWidth(w);
        c.drawPath(path, CLR);
    }

    private static void draw(Canvas c, Track t) {
        int th = t.theme;
        float L = t.limit, hw = t.halfW;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setFilterBitmap(true);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.BUTT);
        Path center = ring(t, 0f);
        float[] k = PathUtil.curvature(t.cx, t.cy, t.n, 6);

        if (th == 3) {                                                  // acera de la ciudad, por fuera del muro
            float o = L + 15.5f;
            stroke(c, p, center, 2f * (o + 31f), 0xFF2C3037);
            strokeTex(c, p, center, 2f * (o + 28f), Tex.sidewalk());
            stroke(c, p, center, 2f * (o + 28f), 0x1A0A0E18);
            stroke(c, p, center, 2f * (o + 6f), 0x20000000);
        }

        // sombra del muro sobre el suelo
        c.save();
        c.translate(5f, 8f);
        stroke(c, p, center, 2f * L + 46f, 0x0E000000);
        stroke(c, p, center, 2f * L + 38f, 0x14000000);
        stroke(c, p, center, 2f * L + 32f, 0x1E000000);
        c.restore();

        if (th == 3) cityEdge(c, p, t, center, k);
        else wildEdge(c, p, t, center);

        // camino
        if (th == 3) {
            strokeTex(c, p, center, 2f * hw, Tex.road(th));
            wear(c, p, t, 0x12000000, 0x16000000, 0x12000000);
            dashed(c, p, center, 2f * hw - 4f, 0x1C000000, 1.6f, 148f, 0f);  // juntas del asfalto
        } else {
            roadWild(c, p, t, center);
        }
        skids(c, p, t, k);
        zebras(c, p, t);
        if (th == 3) {
            Path el = ring(t, hw - 5f), er = ring(t, -(hw - 5f));
            stroke(c, p, el, 2.6f, 0xC8F2F2F2);
            stroke(c, p, er, 2.6f, 0xC8F2F2F2);
            dashed(c, p, center, 2.4f, 0x66FFFFFF, 16f, 30f, 0f);
        }

        // meta y parrilla
        int si = t.startIdx;
        c.save();
        c.translate(t.cx[si], t.cy[si]);
        c.rotate((float) Math.toDegrees(Math.atan2(t.ty[si], t.tx[si])));
        float cell = (hw - 5f) * 2f / 10f;
        p.setStyle(Paint.Style.FILL);
        for (int row = 0; row < 2; row++) {
            for (int q = 0; q < 10; q++) {
                p.setColor(((row + q) & 1) == 0 ? 0xFF14161A : 0xFFF5F5F5);
                c.drawRect(-cell + row * cell, -(hw - 5f) + q * cell, row * cell, -(hw - 5f) + (q + 1) * cell, p);
            }
        }
        c.restore();
        p.setStyle(Paint.Style.STROKE);
        RectF rf = new RectF();
        for (int q = 0; q < Track.SLOTS; q++) {
            c.save();
            c.translate(t.slotX(q), t.slotY(q));
            c.rotate((float) Math.toDegrees(t.slotHeading(q)));
            p.setStrokeWidth(1.8f);
            p.setColor(th == 3 ? 0xAAFFFFFF : 0x88FFFFFF);
            rf.set(-20f, -12f, 21f, 12f);
            c.drawRoundRect(rf, 3f, 3f, p);
            c.restore();
        }

        if (t.hasStand) stand(c, t);

        if (th == 3) {                                                  // charcos de luz de las farolas
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < t.lampX.length; i++) {
                p.setShader(new RadialGradient(t.lampX[i], t.lampY[i], 190f, 0x80FFD98A, 0x00FFD98A, Shader.TileMode.CLAMP));
                c.drawCircle(t.lampX[i], t.lampY[i], 190f, p);
            }
            p.setShader(null);
        }
    }

    /** Trazada gastada: bandas anchas y suaves por la mejor linea de carrera. */
    private static void wear(Canvas c, Paint p, Track t, int a, int b, int d) {
        if (t.bestOff == null) return;
        float hw = t.halfW;
        Path line = new Path();
        for (int i = 0; i < t.n; i++) {
            float x = t.cx[i] + t.nx[i] * t.bestOff[i], y = t.cy[i] + t.ny[i] * t.bestOff[i];
            if (i == 0) line.moveTo(x, y); else line.lineTo(x, y);
        }
        line.close();
        p.setStrokeCap(Paint.Cap.ROUND);
        stroke(c, p, line, hw * 0.78f, a);
        stroke(c, p, line, hw * 0.46f, b);
        stroke(c, p, line, hw * 0.20f, d);
        p.setStrokeCap(Paint.Cap.BUTT);
    }

    /** Ciudad: muro de hormigon con neon, gravilla y pianos pintados. */
    private static void cityEdge(Canvas c, Paint p, Track t, Path center, float[] k) {
        int th = 3;
        float L = t.limit, hw = t.halfW;
        stroke(c, p, center, 2f * L + 31f, WALL_DARK[th]);
        stroke(c, p, center, 2f * L + 26f, WALL[th]);
        dashed(c, p, center, 2f * L + 26f, ACCENT[th], 22f, 22f, 0f);
        stroke(c, p, center, 2f * L + 17f, 0x26000000);                 // cara interior en sombra
        int neon = Urban.NEON[(int) (t.seed % Urban.NEON.length)] & 0xFFFFFF;
        stroke(c, p, center, 2f * L + 15.5f, 0x20000000 | neon);        // luz de neon pegada al muro
        stroke(c, p, center, 2f * L + 13.5f, 0x40000000 | neon);
        dashed(c, p, center, 2f * L + 12f, 0xFF000000 | neon, 15f, 7f, 0f);
        dashed(c, p, center, 2f * L + 11f, 0xFFFFFFFF, 15f, 7f, 0f);

        // escapatoria: gravilla con la sombra del muro en su base
        strokeTex(c, p, center, 2f * L + 9f, Tex.gravel(th));
        stroke(c, p, center, 2f * L + 9f, 0x44000000);
        strokeTex(c, p, center, 2f * L + 2f, Tex.gravel(th));
        stroke(c, p, center, 2f * L + 2f, 0x22000000);
        strokeTex(c, p, center, 2f * L - 6f, Tex.gravel(th));

        // pianos en el interior de las curvas
        boolean[] plus = new boolean[t.n], minus = new boolean[t.n];
        float thr = 1f / (8f * hw);
        for (int i = 0; i < t.n; i++) {
            if (Math.abs(k[i]) < thr) continue;
            float sgn = k[i] * (t.nx[i] * -t.ty[i] + t.ny[i] * t.tx[i]);
            if (sgn > 0f) plus[i] = true; else minus[i] = true;
        }
        for (int side = 0; side < 2; side++) {
            boolean[] f = clean(side == 0 ? plus : minus);
            Path kp = runs(t, f, (side == 0 ? 1f : -1f) * (hw + 3.2f));
            dashed(c, p, kp, 9f, 0xFFF4F4F4, 13f, 13f, 13f);
            dashed(c, p, kp, 9f, KERB[th], 13f, 13f, 0f);
        }
    }

    /** Exterior (hierba, desierto, nieve): valla, franja de suelo con sombra y manchas de luz. Todo lo que queda
     *  dentro de la valla se borra para ver el suelo real, que se dibuja aparte. */
    private static void wildEdge(Canvas c, Paint p, Track t, Path center) {
        int th = t.theme;
        float L = t.limit;
        if (th == 0) {                                                  // valla de madera con dos travesanos
            stroke(c, p, center, 2f * (L + 15f), 0xFF3B2814);
            stroke(c, p, center, 2f * (L + 14.5f), 0xFFA8733F);
            stroke(c, p, center, 2f * (L + 13.9f), 0xFFC99560);
            stroke(c, p, center, 2f * (L + 13.4f), 0xFFA8733F);
            clear(c, center, 2f * (L + 13f));
            stroke(c, p, center, 2f * (L + 11.5f), 0xFF3B2814);
            stroke(c, p, center, 2f * (L + 11.1f), 0xFF9B6736);
            stroke(c, p, center, 2f * (L + 10.5f), 0xFFBE8A55);
            stroke(c, p, center, 2f * (L + 10f), 0xFF9B6736);
            clear(c, center, 2f * (L + 9.5f));
            dashed(c, p, center, 2f * (L + 16.2f), 0xFF24160A, 6.5f, 17.5f, 0f);       // postes
            dashed(c, p, center, 2f * (L + 15.4f), 0xFF8F5E30, 6.5f, 17.5f, 0f);
            dashed(c, p, center, 2f * (L + 14.6f), 0xFFB98450, 4.8f, 19.2f, 23.15f);
        } else {                                                        // muro de sillares (arena) o de bloques de hielo
            boolean sand = th == 1;
            stroke(c, p, center, 2f * (L + 16f), sand ? 0xFF5A4630 : 0xFF6F8AA3);
            stroke(c, p, center, 2f * (L + 15.4f), sand ? 0xFF9C7C52 : 0xFF9DB4C9);
            dashed(c, p, center, 2f * (L + 14.8f), sand ? 0xFFEBCB94 : 0xFFFFFFFF, 19f, 2.4f, 0f);
            dashed(c, p, center, 2f * (L + 13.6f), sand ? 0xFFDDBC84 : 0xFFE6F0F8, 19f, 2.4f, 0f);
            dashed(c, p, center, 2f * (L + 13.4f), ACCENT[th], 19f, 23.8f, 21.4f);
            stroke(c, p, center, 2f * (L + 11f), sand ? 0x2A000000 : 0x30203A5A);        // cara interior en sombra
        }
        stroke(c, p, center, 2f * (L + 8.5f), 0x38000000);              // oclusion junto a la valla
        clear(c, center, 2f * (L + 5.5f));
        stroke(c, p, center, 2f * (L + 5.5f), 0x1E000000);
        clear(c, center, 2f * (L + 2.5f));
        stroke(c, p, center, 2f * (L + 2.5f), 0x10000000);
        clear(c, center, 2f * (L - 0.5f));
        blotches(c, p, t);
    }

    /** Manchas grandes de luz y de sombra que rompen la repeticion del suelo. */
    private static void blotches(Canvas c, Paint p, Track t) {
        int th = t.theme;
        float m = t.limit + 40f;
        float x0 = t.minX - m, y0 = t.minY - m, w = t.maxX - t.minX + 2f * m, h = t.maxY - t.minY + 2f * m;
        int[] light = {0x1CFFF6B0, 0x22FFF0C8, 0x1EFFFFFF};
        int[] dark = {0x240A2A10, 0x1E5A3A10, 0x242A4C78};
        Random r = new Random(t.seed * 17L + 5L);
        int cnt = Math.max(8, Math.round(w * h / 80000f));
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < cnt; i++) {
            float x = x0 + r.nextFloat() * w, y = y0 + r.nextFloat() * h, rad = 90f + r.nextFloat() * 170f;
            int col = r.nextBoolean() ? light[th] : dark[th];
            p.setShader(new RadialGradient(x, y, rad, col, col & 0xFFFFFF, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, rad, p);
        }
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
    }

    /** Camino de tierra, arena compactada o nieve pisada: borde suave, matas, rodadas y manchas. */
    private static void roadWild(Canvas c, Paint p, Track t, Path center) {
        int th = t.theme;
        float hw = t.halfW;
        stroke(c, p, center, 2f * hw + 17f, 0x0E000000);                // borde suave
        stroke(c, p, center, 2f * hw + 10f, 0x1A000000);
        stroke(c, p, center, 2f * hw + 4.5f, 0x30000000);
        strokeTex(c, p, center, 2f * hw, Tex.road(th));
        wear(c, p, t, 0x10000000, 0x14000000, 0x10000000);

        // manchas sueltas sobre el camino
        Random r = new Random(t.seed * 29L + 11L);
        p.setStyle(Paint.Style.FILL);
        RectF ov = new RectF();
        int cnt = t.n / 3;
        for (int q = 0; q < cnt; q++) {
            int i = r.nextInt(t.n);
            float off = (r.nextFloat() * 2f - 1f) * hw * 0.92f;
            float x = t.cx[i] + t.nx[i] * off, y = t.cy[i] + t.ny[i] * off, rad = 4f + r.nextFloat() * 11f;
            p.setColor(r.nextBoolean() ? 0x16000000 : (th == 2 ? 0x18FFFFFF : 0x12FFE8C0));
            c.save();
            c.translate(x, y);
            c.rotate((float) Math.toDegrees(Math.atan2(t.ty[i], t.tx[i])));
            ov.set(-rad * 1.9f, -rad, rad * 1.9f, rad);
            c.drawOval(ov, p);
            c.restore();
        }
        p.setStyle(Paint.Style.STROKE);

        // rodadas: dos surcos por la mejor trazada
        if (t.bestOff != null) {
            int soft = th == 0 ? 0x16301808 : (th == 1 ? 0x18402810 : 0x162A3C58);
            int hard = th == 0 ? 0x402E1608 : (th == 1 ? 0x403A2010 : 0x4038485E);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int side = -1; side <= 1; side += 2) {
                Path rut = new Path();
                for (int i = 0; i < t.n; i++) {
                    float off = t.bestOff[i] + side * 5.5f;
                    float x = t.cx[i] + t.nx[i] * off, y = t.cy[i] + t.ny[i] * off;
                    if (i == 0) rut.moveTo(x, y); else rut.lineTo(x, y);
                }
                rut.close();
                stroke(c, p, rut, 7f, soft);
                stroke(c, p, rut, 3.4f, hard);
            }
            p.setStrokeCap(Paint.Cap.BUTT);
        }

        // matas en los bordes (hierba, arbustos secos o montoncitos de nieve)
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int side = -1; side <= 1; side += 2) {
            Path edge = ring(t, side * (hw + 0.8f));
            if (th == 0) {
                dashed(c, p, edge, 4.2f, 0xCC1C4A1C, 2.5f, 7.5f, (side + 1) * 3f);
                dashed(c, p, edge, 3.2f, 0xCC5A9C3A, 2f, 11f, 5f + (side + 1) * 4f);
                dashed(c, p, edge, 2.2f, 0xCC8CC650, 1.6f, 15f, 9f + (side + 1) * 5f);
            } else if (th == 1) {
                dashed(c, p, edge, 3.6f, 0xB07A7A3C, 2.4f, 9f, (side + 1) * 3f);
                dashed(c, p, edge, 2.6f, 0xB0B89A5E, 1.8f, 13f, 6f + (side + 1) * 4f);
            } else {
                dashed(c, p, edge, 4.4f, 0xA0B5CBE0, 3f, 9f, (side + 1) * 3f);
                dashed(c, p, edge, 3.6f, 0xF0FFFFFF, 2.6f, 11f, 4f + (side + 1) * 4f);
            }
        }
        p.setStrokeCap(Paint.Cap.BUTT);
    }

    /** Marcas de neumaticos gordas: derrapes en las curvas fuertes y "donuts" en alguna recta. */
    private static void skids(Canvas c, Paint p, Track t, float[] k) {
        Random r = new Random(t.seed * 7L + 3L);
        float hw = t.halfW;
        float thr = 1f / (11f * hw);
        int n = t.n, minSep = Math.round(300f / Track.DS), skipStart = Math.round(130f / Track.DS);
        int[] picked = new int[10];
        int cnt = 0;
        for (int pass = 0; pass < 10; pass++) {
            int best = -1;
            float bk = thr;
            for (int i = 0; i < n; i += 2) {
                float a = Math.abs(k[i]);
                if (a <= bk) continue;
                int di = Math.abs(i - t.startIdx);
                di = Math.min(di, n - di);
                if (di < skipStart) continue;
                boolean ok = true;
                for (int q = 0; q < cnt; q++) {
                    int dd = Math.abs(i - picked[q]);
                    if (Math.min(dd, n - dd) < minSep) { ok = false; break; }
                }
                if (!ok) continue;
                bk = a;
                best = i;
            }
            if (best < 0) break;
            picked[cnt++] = best;
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        for (int q = 0; q < cnt; q++) {
            int i0 = picked[q];
            float outSide = k[i0] > 0f ? -1f : 1f;
            int len = Math.round(150f / Track.DS);
            int marks = 2 + r.nextInt(2);
            for (int m = 0; m < marks; m++) {
                float amp = hw * (0.30f + 0.20f * m + 0.1f * r.nextFloat());
                float base = hw * (0.04f + 0.1f * r.nextFloat());
                int a0 = i0 - len / 2 - r.nextInt(8), a1 = i0 + len / 2 + r.nextInt(8);
                Path path = new Path();
                for (int i = a0; i <= a1; i++) {
                    float u = (i - a0) / (float) (a1 - a0);
                    float off = outSide * (base + amp * (float) Math.sin(Math.PI * u));
                    int ii = PathUtil.wrap(i, n);
                    float x = t.cx[ii] + t.nx[ii] * off, y = t.cy[ii] + t.ny[ii] * off;
                    if (i == a0) path.moveTo(x, y); else path.lineTo(x, y);
                }
                stroke(c, p, path, 14f, 0x12000000);
                stroke(c, p, path, 4.6f + r.nextFloat() * 1.8f, 0x58000000);
            }
        }
        // donuts: elipses a medio cerrar en un par de rectas
        float[] kk = PathUtil.curvature(t.cx, t.cy, n, 6);
        int win = Math.round(60f / Track.DS);
        int[] dn = new int[2];
        int dc = 0;
        for (int pass = 0; pass < 2; pass++) {
            int best = -1;
            float bs = Float.MAX_VALUE;
            for (int i = 0; i < n; i += 3) {
                int di = Math.abs(i - t.startIdx);
                di = Math.min(di, n - di);
                if (di < Math.round(260f / Track.DS)) continue;
                boolean far = true;
                for (int q = 0; q < dc; q++) {
                    int dd = Math.abs(i - dn[q]);
                    if (Math.min(dd, n - dd) < Math.round(420f / Track.DS)) { far = false; break; }
                }
                for (int zi : t.zebraIdx) {
                    int dd = Math.abs(i - zi);
                    if (Math.min(dd, n - dd) < Math.round(160f / Track.DS)) { far = false; break; }
                }
                if (!far) continue;
                float sc = 0f;
                for (int j = -win; j <= win; j += 3) sc += Math.abs(kk[PathUtil.wrap(i + j, n)]);
                if (sc < bs) { bs = sc; best = i; }
            }
            if (best < 0) break;
            dn[dc++] = best;
        }
        for (int q = 0; q < dc; q++) {
            int i = dn[q];
            float side = (q & 1) == 0 ? 0.28f : -0.28f;
            float x0 = t.cx[i] + t.nx[i] * hw * side, y0 = t.cy[i] + t.ny[i] * hw * side;
            float rot = (float) Math.atan2(t.ty[i], t.tx[i]) + (r.nextFloat() - 0.5f) * 0.6f;
            float cr = (float) Math.cos(rot), sr = (float) Math.sin(rot);
            for (int m = 0; m < 3; m++) {
                float rx = 30f - m * 6f + r.nextFloat() * 4f, ry = 13f - m * 2.4f;
                float a = r.nextFloat() * 6.28f, sweep = 3.6f + r.nextFloat() * 2.0f;
                Path path = new Path();
                for (int s = 0; s <= 28; s++) {
                    float ang = a + sweep * s / 28f;
                    float ex = rx * (float) Math.cos(ang) + m * 2f, ey = ry * (float) Math.sin(ang) + m * 1.5f;
                    float x = x0 + ex * cr - ey * sr, y = y0 + ex * sr + ey * cr;
                    if (s == 0) path.moveTo(x, y); else path.lineTo(x, y);
                }
                stroke(c, p, path, 12f, 0x10000000);
                stroke(c, p, path, 4.2f, 0x52000000);
            }
        }
        p.setStrokeCap(Paint.Cap.BUTT);
    }

    /** Pasos de cebra de la ciudad: franjas paralelas a la marcha, con lineas de detencion. */
    private static void zebras(Canvas c, Paint p, Track t) {
        if (t.zebraIdx.length == 0) return;
        float hw = t.halfW;
        p.setStyle(Paint.Style.FILL);
        for (int zi : t.zebraIdx) {
            c.save();
            c.translate(t.cx[zi], t.cy[zi]);
            c.rotate((float) Math.toDegrees(Math.atan2(t.ty[zi], t.tx[zi])));
            p.setColor(0xDDF2F2F2);
            for (float y = -(hw - 11f); y <= hw - 10f; y += 12f) c.drawRect(-14f, y - 3.6f, 14f, y + 3.6f, p);
            c.drawRect(-22f, -(hw - 6f), -19f, hw - 6f, p);
            c.drawRect(19f, -(hw - 6f), 22f, hw - 6f, p);
            p.setColor(0x24000000);
            for (float y = -(hw - 11f); y <= hw - 10f; y += 12f) c.drawRect(-14f, y + 3.6f, 14f, y + 5f, p);
            c.restore();
        }
        p.setStyle(Paint.Style.STROKE);
    }

    /** Grada vista desde arriba: sombra, graderio con publico y techo a rayas. */
    private static void stand(Canvas c, Track t) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF rf = new RectF();
        c.save();
        c.translate(t.standX, t.standY);
        c.rotate((float) Math.toDegrees(t.standAng));
        float hl = 78f, hd = 17f;
        p.setColor(0x38000000);
        rf.set(-hl + 5f, -hd + 8f, hl + 5f, hd + 8f);
        c.drawRoundRect(rf, 4f, 4f, p);
        p.setColor(0xFF3A404A);
        rf.set(-hl, -hd, hl, hd);
        c.drawRoundRect(rf, 4f, 4f, p);
        Random r = new Random(t.seed + 5);
        int[] crowd = {0xFFE53935, 0xFF1E88E5, 0xFFFDD835, 0xFFF5F5F5, 0xFF43A047, 0xFFFB8C00, 0xFFAB47BC};
        for (int row = 0; row < 4; row++) {
            for (float x = -hl + 5f; x < hl - 4f; x += 5.2f) {
                p.setColor(crowd[r.nextInt(crowd.length)]);
                c.drawCircle(x + r.nextFloat() * 1.5f, -hd + 4.5f + row * 6f, 1.9f, p);
            }
        }
        p.setColor(ACCENT[t.theme]);                                    // techo: mitad del graderio
        rf.set(-hl - 3f, -hd - 3f, hl + 3f, 1f);
        c.drawRoundRect(rf, 5f, 5f, p);
        p.setColor(0x40FFFFFF);
        for (float x = -hl + 4f; x < hl; x += 16f) c.drawRect(x, -hd - 3f, x + 8f, 1f, p);
        p.setColor(0x33000000);
        rf.set(-hl - 3f, -2f, hl + 3f, 1f);
        c.drawRect(rf, p);
        c.restore();
    }
}

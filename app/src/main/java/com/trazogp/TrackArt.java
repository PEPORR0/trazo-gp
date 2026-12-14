package com.trazogp;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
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

    private static void draw(Canvas c, Track t) {
        int th = t.theme;
        float L = t.limit, hw = t.halfW;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.BUTT);
        Path center = ring(t, 0f);

        // sombra del muro sobre el suelo
        c.save();
        c.translate(5f, 8f);
        stroke(c, p, center, 2f * L + 46f, 0x0E000000);
        stroke(c, p, center, 2f * L + 38f, 0x14000000);
        stroke(c, p, center, 2f * L + 32f, 0x1E000000);
        c.restore();

        // muro: borde oscuro, cuerpo claro y bloques de color
        stroke(c, p, center, 2f * L + 31f, WALL_DARK[th]);
        stroke(c, p, center, 2f * L + 26f, WALL[th]);
        dashed(c, p, center, 2f * L + 26f, ACCENT[th], 22f, 22f, 0f);
        stroke(c, p, center, 2f * L + 17f, 0x26000000);                 // cara interior en sombra

        // escapatoria: gravilla con la sombra del muro en su base
        strokeTex(c, p, center, 2f * L + 12f, Tex.gravel(th));
        stroke(c, p, center, 2f * L + 12f, 0x44000000);
        strokeTex(c, p, center, 2f * L + 2f, Tex.gravel(th));
        stroke(c, p, center, 2f * L + 2f, 0x22000000);
        strokeTex(c, p, center, 2f * L - 6f, Tex.gravel(th));

        // pianos en el interior de las curvas
        float[] k = PathUtil.curvature(t.cx, t.cy, t.n, 6);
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

        // asfalto
        strokeTex(c, p, center, 2f * hw, Tex.asphalt(th));
        if (t.bestOff != null) {                                        // trazada gastada
            Path line = new Path();
            for (int i = 0; i < t.n; i++) {
                float x = t.cx[i] + t.nx[i] * t.bestOff[i], y = t.cy[i] + t.ny[i] * t.bestOff[i];
                if (i == 0) line.moveTo(x, y); else line.lineTo(x, y);
            }
            line.close();
            p.setStrokeCap(Paint.Cap.ROUND);
            stroke(c, p, line, hw * 0.78f, 0x12000000);
            stroke(c, p, line, hw * 0.46f, 0x16000000);
            stroke(c, p, line, hw * 0.20f, 0x12000000);
            p.setStrokeCap(Paint.Cap.BUTT);
        }
        dashed(c, p, center, 2f * hw - 4f, 0x1C000000, 1.6f, 148f, 0f);  // juntas del asfalto
        Path el = ring(t, hw - 5f), er = ring(t, -(hw - 5f));
        stroke(c, p, el, 2.6f, 0xC8F2F2F2);
        stroke(c, p, er, 2.6f, 0xC8F2F2F2);
        dashed(c, p, center, 2.4f, 0x66FFFFFF, 16f, 30f, 0f);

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
            p.setColor(0xAAFFFFFF);
            rf.set(-20f, -12f, 21f, 12f);
            c.drawRoundRect(rf, 3f, 3f, p);
            c.restore();
        }

        if (t.hasStand) stand(c, t);

        if (th == 3) {                                                  // charcos de luz de las farolas
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < t.lampX.length; i++) {
                p.setShader(new RadialGradient(t.lampX[i], t.lampY[i], 150f, 0x66FFD98A, 0x00FFD98A, Shader.TileMode.CLAMP));
                c.drawCircle(t.lampX[i], t.lampY[i], 150f, p);
            }
            p.setShader(null);
        }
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

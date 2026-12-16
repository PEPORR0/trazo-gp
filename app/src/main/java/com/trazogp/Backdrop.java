package com.trazogp;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/** Fondo de los menus: azul con un patron de motivos de carreras (rueda, rayo, bandera, cronometro) que se desplaza despacio. */
final class Backdrop {
    private Backdrop() {}

    private static final int T = 192;
    private static final int BASE = 0xFF2A8FBC, DARK = 0xFF2380AB, LIGHT = 0xFF40A9D6;
    private static Paint tilePaint, shadePaint;
    private static int shadeH = -1;

    private static void motif(Canvas c, Paint f, Path p, int kind, float cx, float cy, float rot, int color) {
        c.save();
        c.translate(cx, cy);
        c.rotate(rot);
        f.setColor(color);
        switch (kind) {
            case 0: {                                           // rueda
                f.setStyle(Paint.Style.STROKE);
                f.setStrokeWidth(9f);
                c.drawCircle(0f, 0f, 22f, f);
                f.setStrokeWidth(4f);
                for (int i = 0; i < 5; i++) {
                    double a = i * Math.PI * 2.0 / 5.0;
                    c.drawLine((float) Math.cos(a) * 6f, (float) Math.sin(a) * 6f, (float) Math.cos(a) * 18f, (float) Math.sin(a) * 18f, f);
                }
                f.setStyle(Paint.Style.FILL);
                c.drawCircle(0f, 0f, 7f, f);
                break;
            }
            case 1: {                                           // rayo
                p.reset();
                p.moveTo(7f, -24f); p.lineTo(-14f, 4f); p.lineTo(-1f, 4f); p.lineTo(-7f, 24f); p.lineTo(15f, -6f); p.lineTo(2f, -6f);
                p.close();
                f.setStyle(Paint.Style.FILL);
                c.drawPath(p, f);
                break;
            }
            case 2: {                                           // bandera de cuadros
                f.setStyle(Paint.Style.FILL);
                for (int r = 0; r < 3; r++) for (int k = 0; k < 4; k++) {
                    if (((r + k) & 1) == 0) c.drawRect(-18f + k * 9f, -14f + r * 9f, -9f + k * 9f, -5f + r * 9f, f);
                }
                f.setStyle(Paint.Style.STROKE);
                f.setStrokeWidth(4f);
                c.drawLine(-19f, -16f, -19f, 24f, f);
                c.drawRect(-18f, -14f, 18f, 13f, f);
                break;
            }
            default: {                                          // cronometro
                f.setStyle(Paint.Style.STROKE);
                f.setStrokeWidth(7f);
                c.drawCircle(0f, 2f, 18f, f);
                f.setStrokeWidth(4f);
                c.drawLine(0f, 2f, 9f, -7f, f);
                f.setStyle(Paint.Style.FILL);
                c.drawRect(-5f, -26f, 5f, -20f, f);
                break;
            }
        }
        c.restore();
    }

    private static void build() {
        Bitmap bmp = Bitmap.createBitmap(T, T, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(BASE);
        Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
        f.setStrokeCap(Paint.Cap.ROUND);
        Path p = new Path();
        float[][] pos = {{48f, 46f, -14f}, {144f, 52f, 12f}, {50f, 146f, 10f}, {142f, 144f, -10f}};
        for (int k = 0; k < 4; k++) {
            motif(c, f, p, k, pos[k][0] + 2.5f, pos[k][1] + 2.5f, pos[k][2], LIGHT);
            motif(c, f, p, k, pos[k][0], pos[k][1], pos[k][2], DARK);
        }
        tilePaint = new Paint();
        tilePaint.setShader(new BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
    }

    static void draw(Canvas c, int w, int h, float clock) {
        if (tilePaint == null) build();
        float dx = (clock * 16f) % T, dy = (clock * 10f) % T;
        c.save();
        c.translate(dx, dy);
        c.drawRect(-T, -T, w, h, tilePaint);
        c.restore();
        if (shadePaint == null || shadeH != h) {
            shadePaint = new Paint();
            shadePaint.setShader(new LinearGradient(0f, 0f, 0f, h, new int[] {0x70041428, 0x00041428, 0x00041428, 0x90041428},
                new float[] {0f, 0.2f, 0.72f, 1f}, Shader.TileMode.CLAMP));
            shadeH = h;
        }
        c.drawRect(0f, 0f, w, h, shadePaint);
    }
}

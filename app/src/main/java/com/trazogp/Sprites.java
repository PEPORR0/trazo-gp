package com.trazogp;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.HashMap;

/** Sprites ya dibujados (arboles, arbustos, rocas, cactus...) que se cargan de assets/art. Si falta alguno, se dibuja por codigo. */
final class Sprites {
    private Sprites() {}

    // por tema (hierba, desierto, nieve, noche) y tipo (0 arbol, 1 arbusto, 2 especial)
    private static final String[][][] SET = {
        {{"pine0", "oak0", "pine1", "oak1"}, {"bush0", "bush1"}, {"rock0a", "rock0b"}},
        {{"palm0", "palm1"}, {"scrub0"}, {"cactus0", "rock1a", "cactus0", "rock1b"}},
        {{"pinesnow0", "pinesnow1"}, {"mound0"}, {"rock2a", "rock2b"}},
        null
    };

    private static final HashMap<String, Bitmap> cache = new HashMap<String, Bitmap>();
    private static final Paint PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);

    static {
        PAINT.setFilterBitmap(true);
    }

    static Bitmap get(String name) {
        Bitmap b = cache.get(name);
        if (b == null && !cache.containsKey(name)) {
            b = Tex.asset("art/" + name + ".png");
            cache.put(name, b);
        }
        return b;
    }

    /** Sprite del objeto 'i' de tipo 'k' en el tema 'th', o null si ese tema se dibuja por codigo. */
    static Bitmap pick(int th, int k, int i) {
        if (th < 0 || th >= SET.length || SET[th] == null || k < 0 || k > 2) return null;
        String[] a = SET[th][k];
        return get(a[Math.abs(i * 7 + 3) % a.length]);
    }

    /** Dibuja una imagen (no necesariamente cuadrada) centrada en (x, y) con 'w' de ancho y un giro en grados. */
    static void drawCentered(Canvas c, Bitmap b, float x, float y, float w, float deg) {
        float s = w / b.getWidth();
        c.save();
        c.translate(x, y);
        c.rotate(deg);
        c.scale(s, s);
        c.drawBitmap(b, -b.getWidth() / 2f, -b.getHeight() / 2f, PAINT);
        c.restore();
    }

    /** Dibuja el sprite centrado en (x, y), con 'half' unidades de mundo de medio lado. */
    static void draw(Canvas c, Bitmap b, float x, float y, float half) {
        float s = 2f * half / b.getWidth();
        c.save();
        c.translate(x - half, y - half);
        c.scale(s, s);
        c.drawBitmap(b, 0f, 0f, PAINT);
        c.restore();
    }
}

package com.trazogp;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import java.util.Random;

/** Sonidos generados por codigo (sin archivos). Todo va protegido: si algo falla, el juego sigue en silencio. */
final class Sfx {
    private static final int RATE = 22050;

    private final AudioTrack[] fx = new AudioTrack[7];
    private AudioTrack engine;
    private boolean engineOn;
    private int engineRate;

    Sfx() {
        try {
            fx[Game.SFX_CLICK] = make(tone(0.045f, 1200f, 900f, 0.45f, 0), 0.7f);
            fx[Game.SFX_BEEP] = make(tone(0.14f, 660f, 660f, 0.5f, 1), 0.6f);
            fx[Game.SFX_GO] = make(tone(0.42f, 990f, 990f, 0.5f, 1), 0.7f);
            fx[Game.SFX_NITRO] = make(whoosh(0.7f), 0.8f);
            fx[Game.SFX_FINISH] = make(join(tone(0.12f, 523f, 523f, 0.5f, 0), tone(0.12f, 659f, 659f, 0.5f, 0),
                tone(0.12f, 784f, 784f, 0.5f, 0), tone(0.4f, 1047f, 1047f, 0.5f, 0)), 0.8f);
            fx[Game.SFX_ERROR] = make(tone(0.18f, 200f, 140f, 0.5f, 1), 0.6f);
            fx[Game.SFX_COIN] = make(join(tone(0.07f, 1319f, 1319f, 0.45f, 0), tone(0.16f, 1760f, 1760f, 0.45f, 0)), 0.7f);
        } catch (Throwable t) {
            // sin audio
        }
        try {
            short[] e = engineWave();
            engine = make(e, 0.25f);
            engine.setLoopPoints(0, e.length, -1);
        } catch (Throwable t) {
            engine = null;
        }
    }

    private static AudioTrack make(short[] data, float vol) {
        AudioTrack t = new AudioTrack.Builder()
            .setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build())
            .setAudioFormat(new AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build())
            .setBufferSizeInBytes(data.length * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build();
        t.write(data, 0, data.length);
        t.setVolume(vol);
        return t;
    }

    private static short[] join(short[]... parts) {
        int n = 0;
        for (short[] p : parts) n += p.length;
        short[] out = new short[n];
        int k = 0;
        for (short[] p : parts) { System.arraycopy(p, 0, out, k, p.length); k += p.length; }
        return out;
    }

    /** wave: 0 = seno, 1 = cuadrada suave. */
    private static short[] tone(float sec, float f0, float f1, float vol, int wave) {
        int n = (int) (sec * RATE);
        short[] s = new short[n];
        double ph = 0;
        for (int i = 0; i < n; i++) {
            float t = i / (float) n;
            ph += 2.0 * Math.PI * (f0 + (f1 - f0) * t) / RATE;
            double v = Math.sin(ph);
            if (wave == 1) v = 0.65 * Math.signum(v) * 0.6 + 0.4 * v;
            float env = Math.min(1f, Math.min(i / (RATE * 0.004f), (n - i) / (RATE * 0.03f)));
            s[i] = (short) (v * env * vol * 32767.0);
        }
        return s;
    }

    private static short[] whoosh(float sec) {
        int n = (int) (sec * RATE);
        short[] s = new short[n];
        Random r = new Random(5);
        float lp = 0f;
        double ph = 0;
        for (int i = 0; i < n; i++) {
            float t = i / (float) n;
            lp += (r.nextFloat() * 2f - 1f - lp) * (0.15f + 0.5f * t);
            ph += 2.0 * Math.PI * (120f + 380f * t) / RATE;
            float env = (float) Math.sin(Math.PI * Math.pow(t, 0.6));
            s[i] = (short) ((lp * 0.9f + (float) Math.sin(ph) * 0.35f) * env * 0.5f * 32767f);
        }
        return s;
    }

    private static short[] engineWave() {
        int n = RATE / 10;          // 0,1 s: ciclos enteros de 100 Hz
        short[] s = new short[n];
        for (int i = 0; i < n; i++) {
            double p = 2.0 * Math.PI * i / n * 10.0;
            double v = Math.sin(p) * 0.5 + Math.sin(p * 2.0) * 0.28 + Math.sin(p * 3.0) * 0.18 + Math.sin(p * 5.0) * 0.1;
            s[i] = (short) (v * 0.55 * 32767.0);
        }
        return s;
    }

    void play(int id) {
        try {
            AudioTrack t = id >= 0 && id < fx.length ? fx[id] : null;
            if (t == null) return;
            t.stop();
            t.reloadStaticData();
            t.play();
        } catch (Throwable e) {
            // ignorar
        }
    }

    /** level 0 = apagado; 0..1 = intensidad (tono y volumen del motor). */
    void engine(float level) {
        try {
            if (engine == null) return;
            if (level <= 0.01f) {
                if (engineOn) { engine.pause(); engineOn = false; }
                return;
            }
            int rate = (int) (RATE * (0.7f + 1.2f * level));
            if (Math.abs(rate - engineRate) > RATE / 40) {
                engine.setPlaybackRate(rate);
                engineRate = rate;
            }
            engine.setVolume(0.08f + 0.2f * level);
            if (!engineOn) { engine.play(); engineOn = true; }
        } catch (Throwable e) {
            // ignorar
        }
    }

    void release() {
        try {
            for (AudioTrack t : fx) if (t != null) t.release();
            if (engine != null) engine.release();
        } catch (Throwable e) {
            // ignorar
        }
    }
}

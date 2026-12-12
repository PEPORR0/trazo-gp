package com.trazogp;

import android.content.Context;
import android.content.SharedPreferences;

/** Guarda y carga la partida en SharedPreferences. */
final class Store {
    private static final String FILE = "trazogp";
    private static final String KEY = "progress";
    private final SharedPreferences sp;

    Store(Context ctx) {
        sp = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    Progress load() {
        try {
            return Progress.parse(sp.getString(KEY, null));
        } catch (RuntimeException e) {
            return new Progress();
        }
    }

    void save(Progress p) {
        try {
            sp.edit().putString(KEY, p.serialize()).apply();
        } catch (RuntimeException e) {
            // sin almacenamiento: se ignora
        }
    }
}

package com.trazogp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputFilter;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.EditText;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;
import android.view.DisplayCutout;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;

/** Vista unica del juego: dibuja Game en cada fotograma y le pasa los toques y teclas. */
final class GameView extends View implements Game.Host {
    private final Activity activity;
    private final Store store;
    private final Sfx sound;
    private final Paint errPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Game game;
    private long last;
    private int il, it, ir, ib;
    private String err;

    GameView(Activity a) {
        super(a);
        activity = a;
        store = new Store(a);
        sound = new Sfx();
        try {
            Painter.FONT = android.graphics.Typeface.createFromAsset(a.getAssets(), "fonts/LilitaOne-Regular.ttf");
        } catch (Throwable t) {
            Painter.FONT = null;
        }
        try {
            Tex.assets = a.getAssets();
        } catch (Throwable t) {
            Tex.assets = null;
        }
        game = new Game(this, store.load());
        errPaint.setColor(0xFFFF5252);
        errPaint.setTextSize(30f);
        setFocusable(true);
        setFocusableInTouchMode(true);
        requestFocus();
    }

    // ------------------------------------------------------------------ ciclo de vida

    void pause() {
        try {
            game.input.pause();
            store.save(game.prog);
            sound.engine(0f);
        } catch (RuntimeException e) {
            // ignorar
        }
    }

    void resume() { last = 0L; }

    void destroy() { sound.release(); }

    boolean back() {
        try {
            return game.input.back();
        } catch (RuntimeException e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    protected void onDraw(Canvas c) {
        long now = System.nanoTime();
        float dt = last == 0L ? 0f : (now - last) / 1e9f;
        last = now;
        try {
            game.update(dt);
            game.draw(c);
        } catch (RuntimeException e) {
            err = e.toString();
            try { game.goMenu(); } catch (RuntimeException e2) { /* nada */ }
        }
        if (err != null) c.drawText(err, 20f, getHeight() - 40f, errPaint);
        postInvalidateOnAnimation();
    }

    private void applySize() {
        if (getWidth() > 0 && getHeight() > 0) game.resize(getWidth(), getHeight(), il, it, ir, ib);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        applySize();
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets in) {
        int l = in.getSystemWindowInsetLeft(), t = in.getSystemWindowInsetTop();
        int r = in.getSystemWindowInsetRight(), b = in.getSystemWindowInsetBottom();
        if (Build.VERSION.SDK_INT >= 28) {
            DisplayCutout dc = in.getDisplayCutout();
            if (dc != null) {
                l = Math.max(l, dc.getSafeInsetLeft());
                t = Math.max(t, dc.getSafeInsetTop());
                r = Math.max(r, dc.getSafeInsetRight());
                b = Math.max(b, dc.getSafeInsetBottom());
            }
        }
        il = l; it = t; ir = r; ib = b;
        applySize();
        return in;
    }

    // ------------------------------------------------------------------ entrada

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        try {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_POINTER_DOWN: {
                    int i = e.getActionIndex();
                    game.input.down(e.getPointerId(i), e.getX(i), e.getY(i));
                    break;
                }
                case MotionEvent.ACTION_MOVE: {
                    int n = e.getPointerCount();
                    int hs = e.getHistorySize();
                    for (int i = 0; i < n; i++) {
                        int id = e.getPointerId(i);
                        for (int h = 0; h < hs; h++) game.input.move(id, e.getHistoricalX(i, h), e.getHistoricalY(i, h));
                        game.input.move(id, e.getX(i), e.getY(i));
                    }
                    break;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_POINTER_UP: {
                    int i = e.getActionIndex();
                    game.input.up(e.getPointerId(i), e.getX(i), e.getY(i), false);
                    break;
                }
                case MotionEvent.ACTION_CANCEL: {
                    for (int i = 0; i < e.getPointerCount(); i++) game.input.up(e.getPointerId(i), e.getX(i), e.getY(i), true);
                    break;
                }
                default:
                    break;
            }
        } catch (RuntimeException ex) {
            err = ex.toString();
        }
        return true;
    }

    private static int map(int k) {
        switch (k) {
            case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_NUMPAD_ENTER: case KeyEvent.KEYCODE_DPAD_CENTER: return Game.K_ENTER;
            case KeyEvent.KEYCODE_SPACE: return Game.K_SPACE;
            case KeyEvent.KEYCODE_DEL: case KeyEvent.KEYCODE_FORWARD_DEL: return Game.K_DEL;
            case KeyEvent.KEYCODE_T: return Game.K_T;
            case KeyEvent.KEYCODE_C: return Game.K_C;
            case KeyEvent.KEYCODE_G: return Game.K_G;
            case KeyEvent.KEYCODE_Q: return Game.K_Q;
            case KeyEvent.KEYCODE_P: return Game.K_P;
            case KeyEvent.KEYCODE_Z: return Game.K_Z;
            case KeyEvent.KEYCODE_M: return Game.K_M;
            case KeyEvent.KEYCODE_1: return Game.K_1;
            case KeyEvent.KEYCODE_2: return Game.K_2;
            case KeyEvent.KEYCODE_3: return Game.K_3;
            case KeyEvent.KEYCODE_4: return Game.K_4;
            default: return 0;
        }
    }

    /** Teclado fisico (Titan 2). Devuelve true si la tecla se usa en el juego. */
    boolean key(int keyCode, boolean down, int repeat) {
        int code = map(keyCode);
        if (code == 0) return false;
        if (repeat > 0) return true;
        try {
            return game.input.key(code, down) || code == Game.K_ENTER;
        } catch (RuntimeException e) {
            err = e.toString();
            return true;
        }
    }

    // ------------------------------------------------------------------ servicios para Game

    @Override public void save() { store.save(game.prog); }

    @Override public void sfx(int id) { if (game.prog.sound) sound.play(id); }

    @Override public void engine(float level) { sound.engine(game.prog.sound ? level : 0f); }

    @Override
    public void haptic(int kind) {
        if (game.prog.vibration) performHapticFeedback(kind == 0 ? HapticFeedbackConstants.VIRTUAL_KEY : HapticFeedbackConstants.LONG_PRESS);
    }

    @Override public void quit() { activity.finish(); }

    /** Pide el nombre de un jugador del modo local con un cuadro de texto (teclado tactil o fisico). */
    @Override
    public void askName(final int player, String current) {
        try {
            final EditText et = new EditText(activity);
            et.setSingleLine(true);
            et.setText(game.match.hasCustom(player) ? current : "");
            et.setHint(Match.NAMES[player]);
            et.setFilters(new InputFilter[] {new InputFilter.LengthFilter(10)});
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            et.setSelectAllOnFocus(true);
            AlertDialog.Builder b = new AlertDialog.Builder(activity);
            b.setTitle("Nombre del jugador " + (player + 1));
            b.setView(et);
            b.setPositiveButton("Aceptar", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { game.setName(player, et.getText().toString()); }
            });
            b.setNegativeButton("Cancelar", null);
            AlertDialog dlg = b.create();
            if (dlg.getWindow() != null) dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
            dlg.show();
        } catch (RuntimeException e) {
            err = e.toString();
        }
    }
}

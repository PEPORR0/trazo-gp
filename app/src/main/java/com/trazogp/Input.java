package com.trazogp;

/** Entrada: dedos, teclas y botones. Traduce los eventos a acciones sobre Game. */
final class Input {
    private final Game g;
    private final int[] btn = new int[16];        // boton pulsado por cada puntero (-1: ninguno)
    private final int[] owner = new int[16];      // jugador al que pertenece cada dedo durante la carrera
    private final int[] touches = new int[4];     // dedos activos por jugador
    private final boolean[] keyHeld = new boolean[4];
    private final boolean[] wasHeld = new boolean[4];

    Input(Game g) {
        this.g = g;
        for (int i = 0; i < 16; i++) { btn[i] = -1; owner[i] = -1; }
    }

    /** Suelta todos los turbos (cambio de estado, pausa). */
    void clearRace() {
        for (int i = 0; i < 16; i++) owner[i] = -1;
        for (int i = 0; i < 4; i++) { touches[i] = 0; keyHeld[i] = false; wasHeld[i] = false; }
    }

    /** El jugador p mantiene pulsado el turbo (dedo o tecla). */
    boolean held(int p) {
        return p >= 0 && p < 4 && (touches[p] > 0 || keyHeld[p]);
    }

    /** Traslada los turbos mantenidos (dedos y teclas) a la carrera. */
    void applyTo(Race r) {
        int seats = g.mp ? g.match.players : 1;
        for (int p = 0; p < seats; p++) {
            boolean held = touches[p] > 0 || keyHeld[p];
            r.setWant(g.mp ? p : Race.PLAYER, held);
        }
    }

    // ------------------------------------------------------------------ dedos

    void down(int id, float px, float py) {
        id &= 15;
        float x = g.dx(px), y = g.dy(py);
        int b = g.ui.hit(x, y, 8f);
        if (b >= 0) {
            btn[id] = b;
            g.ui.pressed = b;
            return;
        }
        btn[id] = -1;
        if (g.state == Game.S_DRAW) {
            g.strokeDown(px, py);
        } else if (g.state == Game.S_RACE || g.state == Game.S_COUNT) {
            if (g.paused) return;
            int p = 0;
            if (g.mp) {
                p = (y < g.SH * 0.5f ? 0 : 2) + (x < g.SW * 0.5f ? 0 : 1);
                if (p >= g.match.players) return;
            }
            owner[id] = p;
            touches[p]++;
        }
    }

    void move(int id, float px, float py) {
        id &= 15;
        if (btn[id] >= 0) return;
        if (g.state == Game.S_DRAW) g.strokeMove(px, py);
    }

    void up(int id, float px, float py, boolean cancel) {
        id &= 15;
        if (btn[id] >= 0) {
            int b = btn[id];
            btn[id] = -1;
            if (g.ui.pressed == b) g.ui.pressed = -1;
            if (!cancel && g.ui.hit(g.dx(px), g.dy(py), 8f) == b) onButton(b);
            return;
        }
        if (g.state == Game.S_DRAW) g.strokeEnd();
        if (owner[id] >= 0) {
            int p = owner[id];
            owner[id] = -1;
            if (touches[p] > 0) touches[p]--;
        }
    }

    // ------------------------------------------------------------------ teclado

    boolean key(int code, boolean down) {
        int st = g.state;
        if (st == Game.S_RACE || st == Game.S_COUNT) {
            int seat = -1;
            if (!g.mp) {
                if (code == Game.K_SPACE || code == Game.K_ENTER || code == Game.K_T) seat = 0;
            } else if (code == Game.K_Q) seat = 0;
            else if (code == Game.K_P) seat = 1;
            else if (code == Game.K_Z) seat = 2;
            else if (code == Game.K_M) seat = 3;
            if (seat >= 0) {
                if (seat < (g.mp ? g.match.players : 1) && !g.paused) keyHeld[seat] = down;
                if (g.paused && down && (code == Game.K_ENTER || code == Game.K_SPACE)) onButton(Game.B_RESUME);
                return true;
            }
        }
        if (!down) return false;
        switch (st) {
            case Game.S_MENU:
                if (code == Game.K_ENTER || code == Game.K_1) { onButton(Game.B_PLAY); return true; }
                if (code == Game.K_2) { onButton(Game.B_LOCAL); return true; }
                if (code == Game.K_3 || code == Game.K_G) { onButton(Game.B_GARAGE); return true; }
                if (code == Game.K_4) { onButton(Game.B_SETTINGS); return true; }
                return false;
            case Game.S_MP_PICK:
                if (code >= Game.K_1 && code <= Game.K_3) { g.trackPage = code - Game.K_1; return true; }
                return false;
            case Game.S_MP_CARS:
                if (code >= Game.K_1 && code < Game.K_1 + g.match.players) { onButton(Game.B_MPCAR + (code - Game.K_1) * 2 + 1); return true; }
                if (code == Game.K_ENTER) { onButton(Game.B_MPGO); return true; }
                return false;
            case Game.S_TRACKS: {
                if (code >= Game.K_1 && code <= Game.K_3) { g.trackPage = code - Game.K_1; return true; }
                if (code == Game.K_ENTER) {
                    int rec = g.menus.recommended();
                    if (rec < 0) {
                        rec = 0;
                        for (int i = 0; i < Tracks.COUNT; i++) if (g.prog.unlocked(i)) rec = i;
                    }
                    g.startDraw(rec);
                    return true;
                }
                return false;
            }
            case Game.S_DRAW:
                if (code == Game.K_ENTER || code == Game.K_SPACE) { onButton(Game.B_GO); return true; }
                if (code == Game.K_DEL || code == Game.K_C) { onButton(Game.B_CLEAR); return true; }
                return false;
            case Game.S_RESULT:
                if (code == Game.K_ENTER) { onButton(g.hasNext() ? Game.B_NEXT : Game.B_AGAIN); return true; }
                return false;
            case Game.S_MP_SETUP:
                if (code == Game.K_2) { onButton(Game.B_PLAYERS); return true; }
                if (code == Game.K_3) { onButton(Game.B_PLAYERS + 1); return true; }
                if (code == Game.K_4) { onButton(Game.B_PLAYERS + 2); return true; }
                if (code == Game.K_ENTER) { onButton(Game.B_START); return true; }
                return false;
            case Game.S_CURTAIN:
                if (code == Game.K_ENTER || code == Game.K_SPACE) { onButton(Game.B_READY); return true; }
                return false;
            case Game.S_MP_RESULT:
                if (code == Game.K_ENTER) { onButton(Game.B_REMATCH); return true; }
                return false;
            default:
                return false;
        }
    }

    // ------------------------------------------------------------------ atras

    /** Devuelve true si el juego lo ha gestionado (si no, la actividad cierra la app). */
    boolean back() {
        switch (g.state) {
            case Game.S_MENU:
                return false;
            case Game.S_TRACKS: case Game.S_GARAGE: case Game.S_SETTINGS:
                if (g.confirmReset) { g.confirmReset = false; return true; }
                g.goMenu();
                return true;
            case Game.S_HELP:
                g.state = g.helpFrom;
                return true;
            case Game.S_MP_SETUP:
                g.goMenu();
                return true;
            case Game.S_MP_CARS: case Game.S_MP_PICK:
                g.state = Game.S_MP_SETUP;
                return true;
            case Game.S_RULES:
                g.state = g.rulesFrom;
                return true;
            case Game.S_DRAW:
                if (g.mp) g.goMpSetup(false); else g.goTracks();
                return true;
            case Game.S_CURTAIN:
                g.goMpSetup(false);
                return true;
            case Game.S_COUNT: case Game.S_RACE:
                if (g.paused) g.paused = false; else pause();
                return true;
            case Game.S_RESULT:
                g.goTracks();
                return true;
            case Game.S_MP_RESULT:
                g.goMenu();
                return true;
            default:
                return false;
        }
    }

    void pause() {
        if (g.state == Game.S_RACE || g.state == Game.S_COUNT) {
            g.paused = true;
            clearRace();
        }
    }

    // ------------------------------------------------------------------ botones

    void onButton(int id) {
        Progress p = g.prog;
        g.host.sfx(Game.SFX_CLICK);
        if (id >= Game.B_TRACK && id < Game.B_TRACK + Tracks.COUNT) {
            int i = id - Game.B_TRACK;
            if (g.state == Game.S_MP_PICK) { g.match.trackIdx = i; g.state = Game.S_MP_SETUP; }
            else if (p.unlocked(i)) g.startDraw(i);
            else g.host.sfx(Game.SFX_ERROR);
            return;
        }
        if (id >= Game.B_PAGE && id < Game.B_PAGE + MenuScreens.PAGES) {
            g.trackPage = id - Game.B_PAGE;
            return;
        }
        if (id >= Game.B_RULE && id < Game.B_RULE + Rules.COUNT) {
            p.rules ^= 1 << (id - Game.B_RULE);
            g.host.save();
            return;
        }
        if (id >= Game.B_MPCAR && id < Game.B_MPCAR + 8) {
            int pl = (id - Game.B_MPCAR) / 2, dir = (id - Game.B_MPCAR) % 2;
            p.localCar[pl] = (p.localCar[pl] + (dir == 1 ? 1 : Car.COUNT - 1)) % Car.COUNT;
            g.host.save();
            return;
        }
        if (id >= Game.B_GCAR && id < Game.B_GCAR + Car.COUNT) {
            g.garageCar = id - Game.B_GCAR;
            return;
        }
        if (id >= Game.B_NAME && id < Game.B_NAME + Match.MAX) {
            int pl = id - Game.B_NAME;
            g.host.askName(pl, g.match.name(pl));
            return;
        }
        if (id >= Game.B_UP0 && id < Game.B_UP0 + 3) {
            if (p.upgrade(g.garageCar, id - Game.B_UP0)) { g.host.sfx(Game.SFX_COIN); g.host.save(); } else g.host.sfx(Game.SFX_ERROR);
            return;
        }
        if (id >= Game.B_PLAYERS && id < Game.B_PLAYERS + 3) {
            int n = id - Game.B_PLAYERS + 2;
            if (g.match.players != n) { g.match.players = n; g.match.resetScores(); }
            return;
        }
        if (id >= Game.B_LAPS && id < Game.B_LAPS + Match.LAPS.length) {
            g.match.lapsIdx = id - Game.B_LAPS;
            return;
        }
        if (id >= Game.B_TIME && id < Game.B_TIME + Progress.DRAW_TIMES.length) {
            p.drawTime = Progress.DRAW_TIMES[id - Game.B_TIME];
            g.host.save();
            return;
        }
        switch (id) {
            case Game.B_BACK:
                back();
                break;
            case Game.B_PLAY:
                g.goTracks();
                break;
            case Game.B_LOCAL:
                g.goMpSetup(true);
                break;
            case Game.B_GARAGE:
                g.garageCar = p.selected;
                g.state = Game.S_GARAGE;
                break;
            case Game.B_SETTINGS:
                g.confirmReset = false;
                g.state = Game.S_SETTINGS;
                break;
            case Game.B_HELP:
                g.helpFrom = g.state;
                g.state = Game.S_HELP;
                break;
            case Game.B_MENU:
                if (g.state == Game.S_HELP) g.state = g.helpFrom; else g.goMenu();
                break;
            case Game.B_CLEAR:
                if (g.timeUpT > 0f) break;
                g.clearStroke();
                break;
            case Game.B_GO:
                if (g.state != Game.S_DRAW || g.timeUpT > 0f) break;
                if (g.line == null) {
                    g.toast(g.drawing != null && g.drawing.n > 1 ? "Sigue hasta cerrar la vuelta en la meta" : "Toca tu coche y dibuja una vuelta completa");
                    g.host.sfx(Game.SFX_ERROR);
                } else if (g.mp) {
                    g.confirmMpLinePublic();
                } else {
                    g.startCountdown();
                }
                break;
            case Game.B_PAUSE:
                pause();
                break;
            case Game.B_RESUME:
                g.paused = false;
                break;
            case Game.B_QUIT:
                if (g.mp) g.goMenu(); else g.goTracks();
                break;
            case Game.B_SKIP:
                g.paused = false;
                if (g.race != null) g.finishRace();
                break;
            case Game.B_NEXT:
                g.startDraw(g.trackIdx + 1);
                break;
            case Game.B_AGAIN:
                if (g.line != null && !g.mp) g.startCountdown(); else g.startDraw(g.trackIdx);
                break;
            case Game.B_REDRAW:
                g.startDraw(g.trackIdx);
                break;
            case Game.B_CAR_PREV:
                g.garageCar = (g.garageCar + Car.COUNT - 1) % Car.COUNT;
                break;
            case Game.B_CAR_NEXT:
                g.garageCar = (g.garageCar + 1) % Car.COUNT;
                break;
            case Game.B_BUY:
                if (!p.has(g.garageCar)) {
                    if (p.buyCar(g.garageCar)) { g.host.sfx(Game.SFX_COIN); g.host.save(); } else g.host.sfx(Game.SFX_ERROR);
                } else if (p.selected != g.garageCar) {
                    p.selected = g.garageCar;
                    g.host.save();
                }
                break;
            case Game.B_SND:
                p.sound = !p.sound;
                g.host.save();
                break;
            case Game.B_VIB:
                p.vibration = !p.vibration;
                g.host.save();
                break;
            case Game.B_AUTO:
                p.assist = !p.assist;
                g.host.save();
                break;
            case Game.B_CAM:
                p.camMode = p.camMode == 1 ? 0 : 1;
                g.host.save();
                break;
            case Game.B_RESET:
                g.confirmReset = true;
                break;
            case Game.B_RESET_YES:
                p.reset();
                g.confirmReset = false;
                g.garageCar = 0;
                g.host.save();
                break;
            case Game.B_RESET_NO:
                g.confirmReset = false;
                break;
            case Game.B_TR_PREV:
                g.match.trackIdx = (g.match.trackIdx + Tracks.COUNT - 1) % Tracks.COUNT;
                break;
            case Game.B_TR_NEXT:
                g.match.trackIdx = (g.match.trackIdx + 1) % Tracks.COUNT;
                break;
            case Game.B_START:
                g.goMpCars();
                break;
            case Game.B_MPGO:
                g.startMatch();
                break;
            case Game.B_PICK:
                g.trackPage = g.match.trackIdx / MenuScreens.PAGE_SIZE;
                g.state = Game.S_MP_PICK;
                break;
            case Game.B_BAL:
                p.balanced = !p.balanced;
                g.host.save();
                break;
            case Game.B_RULES:
                g.rulesFrom = g.state;
                g.state = Game.S_RULES;
                break;
            case Game.B_READY:
                g.beginMpTurn();
                break;
            case Game.B_REMATCH:
                g.startMatch();
                break;
            case Game.B_OTHER:
                g.goMpSetup(false);
                break;
            default:
                break;
        }
    }
}

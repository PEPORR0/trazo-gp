package com.trazogp;

import android.graphics.Canvas;

import java.util.Random;

/** Estado y logica del juego. No depende de vistas de Android: dibuja sobre un Canvas y recibe eventos simples. */
final class Game {
    // ---- estados
    static final int S_MENU = 0, S_TRACKS = 1, S_DRAW = 2, S_COUNT = 3, S_RACE = 4, S_RESULT = 5, S_GARAGE = 6,
        S_SETTINGS = 7, S_HELP = 8, S_MP_SETUP = 9, S_CURTAIN = 10, S_MP_RESULT = 11, S_MP_CARS = 12, S_MP_PICK = 13, S_RULES = 14;

    // ---- botones
    static final int B_BACK = 1, B_PLAY = 2, B_LOCAL = 3, B_GARAGE = 4, B_SETTINGS = 5, B_HELP = 6,
        B_CLEAR = 20, B_GO = 21, B_PAUSE = 22, B_RESUME = 23, B_QUIT = 24, B_SKIP = 25,
        B_NEXT = 30, B_AGAIN = 31, B_REDRAW = 32, B_MENU = 33,
        B_CAR_PREV = 40, B_CAR_NEXT = 41, B_BUY = 42, B_UP0 = 43,
        B_SND = 50, B_VIB = 51, B_AUTO = 52, B_RESET = 53, B_RESET_YES = 54, B_RESET_NO = 55,
        B_PLAYERS = 60, B_LAPS = 64, B_TR_PREV = 70, B_TR_NEXT = 71, B_START = 72,
        B_READY = 80, B_REMATCH = 81, B_OTHER = 82, B_TRACK = 100,
        B_RULE = 200, B_MPCAR = 240, B_PAGE = 250, B_PICK = 260, B_MPGO = 261, B_BAL = 262, B_RULES = 263, B_CAM = 264, B_NAME = 270, B_TIME = 275;

    // ---- teclas (las traduce GameView)
    static final int K_ENTER = 1, K_SPACE = 2, K_DEL = 3, K_T = 5, K_C = 6, K_G = 7,
        K_Q = 10, K_P = 11, K_Z = 12, K_M = 13, K_1 = 21, K_2 = 22, K_3 = 23, K_4 = 24;

    // ---- sonidos
    static final int SFX_CLICK = 0, SFX_BEEP = 1, SFX_GO = 2, SFX_NITRO = 3, SFX_FINISH = 4, SFX_ERROR = 5, SFX_COIN = 6;

    /** Servicios de la plataforma. */
    interface Host {
        void save();
        void sfx(int id);
        void engine(float level);
        void haptic(int kind);
        void quit();
        void askName(int player, String current);
    }

    final Host host;
    final Progress prog;
    final Painter P = new Painter();
    final Ui ui = new Ui();
    final Fx fx = new Fx();
    final Scene scene = new Scene(this);
    final Hud hud = new Hud(this);
    final Widgets wid = new Widgets(this);
    final MenuScreens menus = new MenuScreens(this, wid, hud);
    final RaceScreens races = new RaceScreens(this, wid, hud);
    final Input input = new Input(this);
    final Match match = new Match();

    // ---- pantalla
    int W = 720, H = 720;
    float sl, st, sr, sb;           // margenes seguros en pixeles
    float u = 1f;                   // pixeles por unidad de diseno
    float SW = 720f, SH = 720f;     // area segura en unidades de diseno

    float clock, hintT;
    int state = S_MENU;
    boolean mp;
    boolean paused;

    // ---- partida
    int trackIdx;
    Track track;
    Drawing drawing;
    Line line;
    boolean stroking;
    float drawT, drawLimit;         // reloj para dibujar (modo local): segundos que quedan / total (0 = sin limite)
    float timeUpT;                  // >0: se acabo el tiempo, se muestra el aviso antes de pasar al siguiente
    boolean timeUpAuto;             // el piloto automatico termino la vuelta
    private int tickSec = -1;
    String msg;
    float msgT;
    Race race;
    float countT, endT, resT;
    int resPos, resCoins, resNewStars;
    float resTime;
    boolean resRecord;
    int garageCar;
    boolean confirmReset;
    int helpFrom = S_MENU;
    int rulesFrom = S_SETTINGS;
    int trackPage;
    private final boolean[] prevActive = new boolean[4];
    private float engineLevel;
    private long seedCounter = System.nanoTime();

    // ---- fondo animado del menu
    Race demoRace;
    Track demoTrack;
    private int demoIdx = -1;

    Game(Host host, Progress prog) {
        this.host = host;
        this.prog = prog;
        garageCar = prog.selected;
        match.trackIdx = 0;
        match.custom = prog.names;
    }

    void resize(int w, int h, int il, int it, int ir, int ib) {
        W = Math.max(1, w);
        H = Math.max(1, h);
        sl = il; st = it; sr = ir; sb = ib;
        float aw = Math.max(1f, W - il - ir), ah = Math.max(1f, H - it - ib);
        u = Math.min(aw, ah) / 720f;
        SW = aw / u;
        SH = ah / u;
        scene.invalidate();
    }

    float dx(float px) { return (px - sl) / u; }
    float dy(float py) { return (py - st) / u; }

    // ------------------------------------------------------------------ utilidades

    String fmtTime(float t) {
        if (t < 0f) t = 0f;
        int tt = (int) (t * 10f);
        int m = tt / 600, s = (tt / 10) % 60, d = tt % 10;
        return m + ":" + (s < 10 ? "0" : "") + s + "." + d;
    }

    String fmtLap(float t) {
        int v = Math.round(t * 100f);
        int f = v % 100;
        return (v / 100) + "." + (f < 10 ? "0" : "") + f + " s";
    }

    void toast(String s) {
        msg = s;
        msgT = 2.6f;
    }

    boolean hasNext() {
        return trackIdx + 1 < Tracks.COUNT && prog.unlocked(trackIdx + 1);
    }

    private long nextSeed() {
        seedCounter = seedCounter * 6364136223846793005L + 1442695040888963407L;
        return seedCounter >>> 8;
    }

    // ------------------------------------------------------------------ flujo

    void goMenu() {
        state = S_MENU;
        mp = false;
        paused = false;
        line = null;
        drawing = null;
        race = null;
        confirmReset = false;
        input.clearRace();
        host.engine(0f);
    }

    void goTracks() {
        int rec = menus.recommended();
        trackPage = rec < 0 ? MenuScreens.PAGES - 1 : rec / MenuScreens.PAGE_SIZE;
        state = S_TRACKS;
        mp = false;
        paused = false;
        race = null;
        input.clearRace();
    }

    void goMpSetup(boolean reset) {
        if (reset) match.resetScores();
        state = S_MP_SETUP;
        mp = true;
        paused = false;
        race = null;
        input.clearRace();
    }

    void goMpCars() {
        state = S_MP_CARS;
        mp = true;
        paused = false;
        race = null;
        input.clearRace();
    }

    private Car.Stats wetIf(Car.Stats s) {
        return Rules.on(prog.rules, Rules.RAIN) ? Rules.wet(s) : s;
    }

    /** Prestaciones del coche del jugador p en el modo local (equilibrado o completo). */
    Car.Stats mpStats(int p) {
        return wetIf(Car.local(prog.localCar[p], prog.balanced));
    }

    /** Nombre elegido por un jugador del modo local (lo llama la plataforma tras el cuadro de texto). */
    void setName(int p, String s) {
        if (p < 0 || p >= prog.names.length) return;
        prog.names[p] = Progress.cleanName(s);
        host.save();
    }

    void startDraw(int idx) {
        trackIdx = Math.max(0, Math.min(Tracks.COUNT - 1, idx));
        track = Tracks.get(trackIdx);
        Ai.optimize(track);
        mp = false;
        drawing = new Drawing(track, Race.PLAYER);
        line = null;
        stroking = false;
        drawLimit = 0f;
        drawT = 0f;
        timeUpT = 0f;
        msg = null;
        msgT = 0f;
        paused = false;
        scene.layout(track, Scene.L_DRAW);
        state = S_DRAW;
    }

    void startMatch() {
        mp = true;
        track = Tracks.get(match.trackIdx);
        match.newRace();
        scene.layout(track, Scene.L_DRAW);
        line = null;
        drawing = null;
        state = S_CURTAIN;
    }

    /** El jugador de turno pasa de la cortina a dibujar. */
    void beginMpTurn() {
        int p = match.current;
        drawing = new Drawing(track, match.slotOf(p));
        line = null;
        stroking = false;
        drawLimit = prog.drawTime;
        drawT = drawLimit;
        timeUpT = 0f;
        timeUpAuto = false;
        tickSec = -1;
        msg = null;
        msgT = 0f;
        state = S_DRAW;
    }

    /** Reloj del jugador de turno: avisa al final y, si se agota, acepta su vuelta o la termina el piloto automatico. */
    private void updateDrawClock(float dt) {
        if (!mp || drawLimit <= 0f || drawing == null) return;
        if (timeUpT > 0f) {
            timeUpT -= dt;
            if (timeUpT <= 0f) { timeUpT = 0f; confirmMpLinePublic(); }
            return;
        }
        drawT -= dt;
        if (drawT > 0f) {
            int sec = (int) Math.ceil(drawT);
            if (sec <= 5 && sec != tickSec) { tickSec = sec; host.sfx(SFX_BEEP); }
            return;
        }
        timeUp();
    }

    /** Se acabo el tiempo: si la vuelta ya estaba cerrada se acepta; si no, el piloto automatico la completa. */
    void timeUp() {
        drawT = 0f;
        stroking = false;
        timeUpAuto = false;
        if (line == null) {
            boolean ok = drawing.n >= 8 && !drawing.tooLong && (drawing.complete || drawing.closable());
            if (ok) line = makeLine(drawing, false);
            if (line == null) {                                   // vuelta incompleta o no valida
                if (!ok) { drawing.autoComplete(); } else { drawing.reset(); drawing.autoComplete(); }
                timeUpAuto = true;
                line = makeLine(drawing, true);
                if (line == null) {                               // ultimo recurso: la linea central entera
                    drawing.reset();
                    drawing.autoComplete();
                    line = makeLine(drawing, true);
                }
                if (line == null) line = Line.build(track, track.cx, track.cy, track.n, mpStats(match.current).scaled(0.92f, 0.92f));
            }
        }
        timeUpT = 1.6f;
        host.sfx(SFX_ERROR);
        host.haptic(1);
    }

    void confirmMpLinePublic() {
        match.lines[match.current] = line;
        line = null;
        drawing = null;
        if (match.current + 1 < match.players) {
            match.current++;
            state = S_CURTAIN;
        } else {
            startCountdown();
        }
    }

    void startCountdown() {
        int layout = mp ? (match.players <= 2 ? Scene.L_RACE2 : Scene.L_RACE4) : Scene.L_RACE1;
        scene.layout(track, layout);
        if (mp) {
            int n = match.players;
            Line[] ls = new Line[n];
            int[] slots = new int[n];
            String[] names = new String[n];
            int[] cols = new int[n];
            for (int p = 0; p < n; p++) {
                ls[p] = match.lines[p];
                slots[p] = match.slotOf(p);
                names[p] = match.name(p);
                cols[p] = Match.COLORS[p];
            }
            race = Race.versus(track, ls, slots, names, cols, match.laps());
        } else {
            Ai.rain = Rules.on(prog.rules, Rules.RAIN);
            race = Race.campaign(track, line, Car.COLORS[prog.selected], prog.assist, nextSeed());
        }
        race.rules = prog.rules;
        if (mp) {
            for (int p = 0; p < match.players; p++) race.racers[p].model = prog.localCar[p];
        } else {
            race.racers[Race.PLAYER].model = prog.selected;
        }
        scene.clearEffects();
        input.clearRace();
        for (int i = 0; i < 4; i++) prevActive[i] = false;
        countT = 0f;
        hintT = 0f;
        endT = 0f;
        paused = false;
        state = S_COUNT;
        host.sfx(SFX_BEEP);
    }

    void finishRace() {
        race.finishAll();
        paused = false;
        input.clearRace();
        if (mp) {
            match.record(race);
            state = S_MP_RESULT;
        } else {
            Race.Racer p = race.racers[Race.PLAYER];
            resPos = race.positionOf(Race.PLAYER);
            resTime = p.finish;
            float oldBest = prog.best[trackIdx];
            int oldStars = prog.stars[trackIdx];
            resRecord = resPos <= 3 && oldBest > 0f && resTime < oldBest;
            resCoins = prog.record(trackIdx, resPos, resTime);
            resNewStars = Math.max(0, Progress.starsFor(resPos) - oldStars);
            state = S_RESULT;
        }
        resT = 0f;
        host.sfx(SFX_FINISH);
        host.save();
    }

    // ------------------------------------------------------------------ dibujo a mano

    void strokeDown(float px, float py) {
        if (drawing == null || state != S_DRAW || drawing.complete || timeUpT > 0f) return;
        float wx = scene.worldX(px, py), wy = scene.worldY(px, py);
        float rad = 80f * u / scene.scale();
        if (!drawing.nearEnd(wx, wy, rad)) return;
        stroking = true;
        line = null;
        lastWX = drawing.endX();
        lastWY = drawing.endY();
        strokeTo(wx, wy);
    }

    private float lastWX, lastWY;

    void strokeMove(float px, float py) {
        if (!stroking || drawing == null) return;
        strokeTo(scene.worldX(px, py), scene.worldY(px, py));
    }

    private void strokeTo(float wx, float wy) {
        float dxw = wx - lastWX, dyw = wy - lastWY;
        float dist = (float) Math.sqrt(dxw * dxw + dyw * dyw);
        int steps = Math.max(1, (int) Math.ceil(dist / 9f));
        for (int i = 1; i <= steps; i++) {
            float f = i / (float) steps;
            drawing.add(lastWX + dxw * f, lastWY + dyw * f);
            if (drawing.complete) break;
        }
        lastWX = wx;
        lastWY = wy;
        if (drawing.tooLong) {
            toast("Trazo demasiado largo. Pulsa BORRAR y prueba otra vez");
            host.sfx(SFX_ERROR);
            stroking = false;
        } else if (drawing.n > 12 && drawing.prog < -90f) {
            toast("Sentido contrario: sigue la dirección de tu coche");
            host.sfx(SFX_ERROR);
            drawing.reset();
            stroking = false;
        } else if (drawing.complete) {
            strokeEnd();
        }
    }

    void strokeEnd() {
        if (!stroking) return;
        stroking = false;
        if (drawing == null || drawing.n < 8) return;
        if (drawing.complete || drawing.closable()) buildLine();
    }

    /** Construye la linea de carrera a partir de un trazo (con el piloto automatico las prestaciones bajan un 8 %). */
    private Line makeLine(Drawing d, boolean auto) {
        float[][] raw = d.closedRaw();
        Car.Stats cs = mp ? mpStats(match.current) : wetIf(prog.stats());
        if (auto) cs = cs.scaled(0.92f, 0.92f);
        Line l = Line.build(track, raw[0], raw[1], raw[0].length, cs);
        return (l == null || !l.valid) ? null : l;
    }

    private void buildLine() {
        Line l = makeLine(drawing, false);
        if (l == null) {
            toast("Trazo no válido: da una vuelta por el asfalto");
            host.sfx(SFX_ERROR);
            drawing.reset();
            line = null;
        } else {
            line = l;
            host.sfx(SFX_CLICK);
            host.haptic(0);
        }
    }

    void clearStroke() {
        if (drawing != null) drawing.reset();
        line = null;
        stroking = false;
    }

    // ------------------------------------------------------------------ actualizacion

    void update(float dt) {
        if (dt > 0.1f) dt = 0.1f;
        if (dt < 0f) dt = 0f;
        clock += dt;
        if (msgT > 0f) msgT -= dt;
        switch (state) {
            case S_MENU: case S_TRACKS: case S_GARAGE: case S_SETTINGS: case S_HELP: case S_MP_SETUP: case S_MP_CARS: case S_MP_PICK: case S_RULES:
                updateDemo(dt);
                scene.follow(demoRace, state == S_MENU ? Scene.F_DEMO : Scene.F_NONE, dt, 0.6f);
                break;
            case S_COUNT:
                updateCount(dt);
                if (!paused) scene.follow(race, mp ? Scene.F_MULTI : Scene.F_CAMPAIGN, dt, 0.65f);
                break;
            case S_RACE:
                updateRace(dt);
                break;
            case S_RESULT: case S_MP_RESULT:
                resT += dt;
                if (race != null) {
                    race.advance(dt);
                    scene.effects(race);
                    scene.follow(race, Scene.F_NONE, dt, 1.2f);
                }
                break;
            case S_DRAW:
                updateDrawClock(dt);
                break;
            default:
                break;
        }
        fx.update(dt);
        updateEngine(dt);
    }

    private void updateDemo(float dt) {
        if (demoRace == null) {
            if (clock > 0.12f) buildDemo();
            return;
        }
        demoRace.advance(dt);
        scene.effects(demoRace);
        if (demoRace.time > 110f) buildDemo();
    }

    private void buildDemo() {
        int idx = demoIdx;
        if (demoRace == null || idx < 0) idx = (int) (nextSeed() % Tracks.COUNT);
        else idx = (idx + 1 + (int) (nextSeed() % 3)) % Tracks.COUNT;
        demoIdx = idx;
        demoTrack = Tracks.get(idx);
        Ai.rain = false;
        demoRace = Race.demo(demoTrack, nextSeed());
        scene.clearEffects();
    }

    private void updateCount(float dt) {
        if (paused) return;
        float prev = countT;
        countT += dt;
        for (int k = 1; k <= 3; k++) {
            if (prev < k && countT >= k) host.sfx(k < 3 ? SFX_BEEP : SFX_GO);
        }
        if (countT >= 3f) {
            if (race != null && Rules.on(race.rules, Rules.LAUNCH)) {      // salida en falso: turbo pulsado antes del verde
                boolean bad = false;
                for (int i = 0; i < (mp ? match.players : 1); i++) {
                    if (input.held(i) && !race.racers[mp ? i : Race.PLAYER].auto) { race.falseStart(mp ? i : Race.PLAYER); bad = true; }
                }
                if (bad) host.sfx(SFX_ERROR);
            }
            state = S_RACE;
            hintT = 0f;
        }
    }

    private void updateRace(float dt) {
        if (paused || race == null) return;
        hintT += dt;
        countT += dt;
        input.applyTo(race);
        float adv = dt;
        if (race.humansFinished()) {
            endT += dt;
            adv = dt * 2.4f;
        }
        race.advance(adv);
        scene.effects(race);
        scene.follow(race, mp ? Scene.F_MULTI : Scene.F_CAMPAIGN, dt, 1f);
        for (int i = 0; i < race.racers.length && i < 4; i++) {
            Race.Racer k = race.racers[i];
            if (k.human) {
                if (k.active && !prevActive[i]) {
                    host.sfx(SFX_NITRO);
                    host.haptic(1);
                }
                prevActive[i] = k.active;
            }
        }
        if (race.humansFinished() && endT > 1.7f && (race.allFinished() || endT > 3.2f)) finishRace();
        else if (race.time > 600f) finishRace();
    }

    private void updateEngine(float dt) {
        float target = 0f;
        if (state == S_RACE && !paused && race != null) {
            float best = 0f;
            for (Race.Racer k : race.racers) {
                if (k.human && k.finish < 0f) best = Math.max(best, k.st.speed / Math.max(1f, k.line.car.vmax * 1.3f));
            }
            target = Math.min(1f, best);
        }
        engineLevel += (target - engineLevel) * Math.min(1f, dt * 6f);
        host.engine(engineLevel < 0.02f ? 0f : engineLevel);
    }

    // ------------------------------------------------------------------ dibujo

    private void backdrop(Canvas c, int dim) {
        if (demoRace != null && demoTrack != null) {
            scene.layout(demoTrack, Scene.L_FULL);
            scene.drawTrack(c);
            scene.drawCars(c, demoRace, false, clock, null);
            scene.vignette(c);
            c.drawColor(dim);
        } else {
            c.drawColor(0xFF111A2B);
        }
    }

    private void uiSpace(Canvas c) {
        c.translate(sl, st);
        c.scale(u, u);
    }

    void draw(Canvas c) {
        c.drawColor(0xFF0B1220);
        ui.begin();
        switch (state) {
            case S_MENU:
                backdrop(c, 0xA80A0F1A);
                c.save(); uiSpace(c); menus.menu(c); c.restore();
                break;
            case S_TRACKS:
                backdrop(c, 0xE00A0F1A);
                c.save(); uiSpace(c); menus.tracks(c); c.restore();
                break;
            case S_GARAGE:
                backdrop(c, 0xE60A0F1A);
                c.save(); uiSpace(c); menus.garage(c); c.restore();
                break;
            case S_SETTINGS:
                backdrop(c, 0xE60A0F1A);
                c.save(); uiSpace(c); menus.settings(c); c.restore();
                break;
            case S_HELP:
                backdrop(c, 0xE60A0F1A);
                c.save(); uiSpace(c); menus.help(c); c.restore();
                break;
            case S_MP_SETUP:
                backdrop(c, 0xE60A0F1A);
                c.save(); uiSpace(c); races.mpSetup(c); c.restore();
                break;
            case S_MP_CARS:
                backdrop(c, 0xE60A0F1A);
                c.save(); uiSpace(c); races.mpCars(c); c.restore();
                break;
            case S_MP_PICK:
                backdrop(c, 0xE00A0F1A);
                c.save(); uiSpace(c); menus.pick(c); c.restore();
                break;
            case S_RULES:
                backdrop(c, 0xE60A0F1A);
                c.save(); uiSpace(c); menus.rules(c); c.restore();
                break;
            case S_CURTAIN:
                c.save(); uiSpace(c); races.curtain(c); c.restore();
                break;
            case S_DRAW:
                drawDrawState(c);
                break;
            case S_COUNT: case S_RACE:
                drawRaceScene(c);
                c.save(); uiSpace(c);
                if (mp) hud.raceMP(c, race, match); else hud.race1(c, race);
                if (state == S_COUNT || countT < 3.8f) hud.countdown(c, countT);
                if (paused) races.pause(c);
                c.restore();
                break;
            case S_RESULT: case S_MP_RESULT:
                drawRaceScene(c);
                c.save(); uiSpace(c);
                if (state == S_RESULT) races.result(c); else races.mpResult(c);
                c.restore();
                break;
            default:
                break;
        }
    }

    private void drawRaceScene(Canvas c) {
        int ru = race != null ? race.rules : prog.rules;
        scene.drawTrack(c);
        if (Rules.on(ru, Rules.PADS)) scene.drawItems(c, track, clock);
        scene.drawCars(c, race, !mp, clock, mp ? null : line);
        if (Rules.on(ru, Rules.RAIN)) scene.drawRain(c, clock);
        scene.vignette(c);
    }

    private void drawDrawState(Canvas c) {
        scene.drawTrack(c);
        if (Rules.on(prog.rules, Rules.PADS)) scene.drawItems(c, track, clock);
        int slot = mp ? match.slotOf(match.current) : Race.PLAYER;
        int col = mp ? Match.COLORS[match.current] : Car.COLORS[prog.selected];
        scene.drawGrid(c, track, slot, col, mp ? prog.localCar[match.current] : prog.selected, !mp);
        scene.drawPen(c, drawing, line, col);
        if (Rules.on(prog.rules, Rules.RAIN)) scene.drawRain(c, clock);
        scene.vignette(c);
        c.save(); uiSpace(c);
        hud.drawUi(c);
        c.restore();
    }
}

package com.example.nanonodenexus;

import com.almasb.fxgl.app.ApplicationMode;
import com.almasb.fxgl.app.GameApplication;
import com.almasb.fxgl.app.GameSettings;
import com.almasb.fxgl.app.scene.FXGLMenu;
import com.almasb.fxgl.app.scene.GameView;
import com.almasb.fxgl.app.scene.SceneFactory;
import com.example.nanonodenexus.audio.AudioManager;
import com.example.nanonodenexus.data.LineData;
import com.example.nanonodenexus.effects.EffectsLayer;
import com.example.nanonodenexus.effects.LinkOverlay;
import com.example.nanonodenexus.effects.RouteOverlay;
import com.example.nanonodenexus.storage.GameDatabase;
import com.example.nanonodenexus.storage.Progress;
import com.example.nanonodenexus.storage.SaveGame;
import com.example.nanonodenexus.ui.*;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Parent;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import static com.almasb.fxgl.dsl.FXGL.*;

/** Einstieg: Fenster, Eingaben und das Zusammenspiel von Spielregeln, Darstellung und Datenbank. */
public class MainApp extends GameApplication {

    private static final int WIDTH = Game.FIELD + 2 * Hud.PANEL_WIDTH;
    private static final int HEIGHT = Game.FIELD;

    private GameDatabase database;
    private Progress progress;
    private WindowManager window;
    private CrtOverlay crt;
    private boolean crtEnabled = true;
    private boolean shakeEnabled = true;

    private Game game;
    private EffectsLayer effects;
    private RouteOverlay route;
    private LinkOverlay links;
    private Hud hud;
    private BuildCursor cursor;

    private Difficulty nextDifficulty = Difficulty.NORMAL;
    /** Wird beim nächsten Spielstart geladen; null bedeutet neuer Lauf. */
    private SaveGame nextSave;

    private int speed = 1;
    private int speedBeforePause = 1;
    private TowerType selectedType;
    private DefenseTower selectedTower;
    private boolean strikeArmed;
    /** Die Besprechung kann erst starten, wenn die Spielszene sichtbar ist. */
    private boolean briefingPending;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    protected void initSettings(GameSettings settings) {
        settings.setWidth(WIDTH);
        settings.setHeight(HEIGHT);
        settings.setTitle("NanoNode - Nexus");
        settings.setVersion("2.0");
        settings.setAppIcon("icon.png");
        settings.setApplicationMode(ApplicationMode.RELEASE);
        settings.setFullScreenAllowed(true);
        settings.setManualResizeEnabled(true);
        settings.setPreserveResizeRatio(true);
        // Die Welt rechnet nur, wenn onUpdate es will: so entstehen Pause und Zeitraffer
        settings.setSingleStep(true);
        settings.setMainMenuEnabled(true);
        settings.setGameMenuEnabled(true);
        settings.setSceneFactory(new SceneFactory() {
            @Override
            public FXGLMenu newMainMenu() {
                return new MainMenu();
            }

            @Override
            public FXGLMenu newGameMenu() {
                return new PauseMenu();
            }
        });
    }

    @Override
    protected void onPreInit() {
        database = new GameDatabase(DBConnection.defaultPath());
        progress = new Progress(database);
        crt = new CrtOverlay();
        crtEnabled = Boolean.parseBoolean(database.getSetting("crt", "true"));
        shakeEnabled = Boolean.parseBoolean(database.getSetting("shake", "true"));
        crt.setVisible(crtEnabled);
        AudioManager.setMusicVolume(Double.parseDouble(database.getSetting("volume.music", "0.5")));
        AudioManager.setSoundVolume(Double.parseDouble(database.getSetting("volume.sound", "0.6")));

        Stage stage = (Stage) Window.getWindows().getFirst();
        window = new WindowManager(stage, database);
        // FXGL setzt sonst ein Bild als Mauszeiger, sobald eine Szene keinen eigenen hat
        useSystemCursor(stage.getScene().getRoot());
        stage.getScene().rootProperty().addListener((o, old, root) -> useSystemCursor(root));
        stage.iconifiedProperty().addListener((o, old, minimized) -> AudioManager.setPaused(minimized));
        stage.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            // F allein reicht auch, auf dem Mac belegt das System F11. In Textfeldern bleibt es ein Buchstabe.
            boolean typing = e.getTarget() instanceof TextInputControl;
            if (e.getCode() == KeyCode.F11 || e.getCode() == KeyCode.F && !typing) window.toggleFullscreen();
        });
    }

    private static void useSystemCursor(Parent root) {
        root.setCursor(Cursor.DEFAULT);
    }

    @Override
    protected void initGameVars(Map<String, Object> vars) {
        game = new Game(this, nextSave != null ? nextSave.difficulty : nextDifficulty);
        effects = new EffectsLayer();
        route = new RouteOverlay();
        links = new LinkOverlay();
        hud = new Hud(this);
        cursor = new BuildCursor();
        speed = 1;
        selectedType = TowerType.EMP;
        selectedTower = null;
        strikeArmed = false;
    }

    @Override
    protected void initGame() {
        getGameWorld().addEntityFactory(new NNNFactory());
        getGameScene().setBackgroundColor(Color.rgb(8, 2, 20));
        getGameScene().getViewport().setX(-Hud.PANEL_WIDTH);
        getGameScene().addGameView(new GameView(route.getNode(), 0));
        getGameScene().addGameView(new GameView(links.getNode(), NNNFactory.Z_ENEMY + 1));
        getGameScene().addGameView(new GameView(effects.getNode(), NNNFactory.Z_EFFECTS));

        if (nextSave != null) game.restore(nextSave);
        else game.startLevel();
        nextSave = null;
    }

    @Override
    protected void initUI() {
        // Nichts vom Spielfeld ragt in die Seitenleisten
        cursor.setTranslateX(Hud.PANEL_WIDTH);
        Group clipped = new Group(cursor);
        clipped.setClip(new Rectangle(Hud.PANEL_WIDTH, 0, Game.FIELD, Game.FIELD));
        clipped.setMouseTransparent(true);
        getGameScene().addUINodes(clipped, hud);
        attachCrt(getGameScene().getContentRoot());
    }

    @Override
    protected void initInput() {
        for (TowerType type : TowerType.values()) {
            onKeyDown(KeyCode.valueOf("DIGIT" + (type.ordinal() + 1)), "Build " + type, () -> selectType(type));
        }
        for (Ability ability : Ability.values()) {
            onKeyDown(KeyCode.valueOf(ability.key), ability.title, () -> useAbility(ability));
        }
        onKeyDown(KeyCode.SPACE, "Pause", () -> setSpeed(speed == 0 ? speedBeforePause : 0));
        onKeyDown(KeyCode.TAB, "Speed", () -> setSpeed(speed % 3 + 1));
        onKeyDown(KeyCode.N, "Next wave", () -> game.callNextWave());
        onKeyDown(KeyCode.U, "Upgrade", this::upgradeSelected);
        onKeyDown(KeyCode.X, "Sell", this::sellSelected);
        onKeyDown(KeyCode.T, "Targeting", this::cycleTargeting);
        bindWalk(KeyCode.UP, 0, -1);
        bindWalk(KeyCode.DOWN, 0, 1);
        bindWalk(KeyCode.LEFT, -1, 0);
        bindWalk(KeyCode.RIGHT, 1, 0);
        onKeyDown(KeyCode.S, "Save", () -> saveGame(1));

        getInput().addEventHandler(MouseEvent.MOUSE_PRESSED, event -> {
            double x = getInput().getMouseXWorld();
            double y = getInput().getMouseYWorld();
            if (x < 0 || y < 0 || x >= Game.FIELD || y >= Game.FIELD) return;
            if (event.getButton() == MouseButton.PRIMARY) onFieldClicked(x, y);
            else if (event.getButton() == MouseButton.SECONDARY) onFieldRightClicked(x, y);
        });
    }

    private void bindWalk(KeyCode key, int dx, int dy) {
        onKey(key, "Vex " + key, () -> game.getVex().step(dx, dy));
    }

    /** Hebt zuerst eine Auswahl auf, sonst schickt es Vex los. */
    private void onFieldRightClicked(double x, double y) {
        if (strikeArmed || selectedType != null || selectedTower != null) {
            clearSelection();
            return;
        }
        Point cell = Game.getCellAt(x, y);
        game.getVex().moveTo(cell);
        effects.ring((cell.x() + 0.5) * Game.CELL, (cell.y() + 0.5) * Game.CELL, 20, 4, game.getVex().getColor(), 0.4, 3);
        AudioManager.play("click");
    }

    private void onFieldClicked(double x, double y) {
        if (strikeArmed) {
            strikeArmed = false;
            game.strike(x, y);
            return;
        }
        Point cell = Game.getCellAt(x, y);
        if (game.isVisible(cell) && game.collectCache(cell)) return;

        DefenseTower tower = game.getTower(cell.x(), cell.y());
        if (tower != null) {
            selectedTower = tower;
            selectedType = null;
            AudioManager.play("click");
        } else if (selectedType != null) {
            if (game.build(selectedType, cell) == null) AudioManager.play("error");
        } else {
            selectedTower = null;
        }
    }

    @Override
    protected void onUpdate(double tpf) {
        if (briefingPending) {
            briefingPending = false;
            showBriefing();
            return;
        }
        double step = Math.min(tpf, 0.05);
        for (int i = 0; i < speed; i++) {
            game.update(step);
            getGameScene().step(step);
        }
        effects.update(step * Math.min(speed, 2));
        route.update(game, step);
        links.update(game, step);
        hud.update(game, step);
        cursor.update(this, getInput().getMouseXWorld(), getInput().getMouseYWorld());
        updateCamera();
        if (game.getState() == Game.State.RUNNING) AudioManager.music(getTrack());
    }

    private String getTrack() {
        if (game.isFinalBattle()) return "finale";
        return game.getBoss() != null ? "boss" : "game";
    }

    private void showBriefing() {
        Campaign.mission(game.getLevel()).ifPresent(mission -> getSceneService().pushSubScene(
                new StoryScene(CampaignMap.briefing(game.getLevel(), mission), mission.briefing(), () -> { })));
    }

    private void updateCamera() {
        double power = shakeEnabled && speed > 0 ? effects.getShake() : 0;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        getGameScene().getViewport().setX(-Hud.PANEL_WIDTH + (random.nextDouble() - 0.5) * power);
        getGameScene().getViewport().setY((random.nextDouble() - 0.5) * power);
    }

    // --- Rückmeldungen aus dem Spiel ---

    public void setInfo(String text, double duration) {
        hud.setInfo(text, duration);
    }

    public void log(String line) {
        hud.log(line);
    }

    public void radio(LineData line) {
        hud.radio(line);
    }

    void onLevelStarted() {
        selectedTower = null;
        strikeArmed = false;
        setInfo("LEVEL " + game.getLevel(), 3);
        if (nextSave != null) return;
        // Automatischer Spielstand, auf den "Retry level" zurückspringt
        database.save(GameDatabase.AUTOSAVE, game.toSaveGame());
        briefingPending = true;
    }

    void onLevelCleared(Game.LevelResult result) {
        boolean finale = Campaign.isFinale(game.getLevel());
        setInfo(finale ? "NEURA IS GONE" : "NEXUS DOWN", 2.5);
        selectedTower = null;
        runOnce(() -> {
            if (finale) showEpilogue(result);
            else getSceneService().pushSubScene(new PerkScene(game, result));
        }, Duration.seconds(2.2));
    }

    private void showEpilogue(Game.LevelResult result) {
        AudioManager.music("menu");
        getSceneService().pushSubScene(new StoryScene(Neon.heading("THE GRID FALLS SILENT", 40, Neon.CYAN), Campaign.epilogue(),
                () -> getSceneService().pushSubScene(new GameOverScene(game, result))));
    }

    void onGameOver(int chips) {
        setInfo("YOU DIED!", 3);
        AudioManager.play("gameover");
        runOnce(() -> getSceneService().pushSubScene(new GameOverScene(game, chips)), Duration.seconds(1.6));
    }

    void onTowerRemoved(DefenseTower tower) {
        if (tower == selectedTower) selectedTower = null;
    }

    // --- Bedienung ---

    public void selectType(TowerType type) {
        if (!progress.isUnlocked(type)) {
            log(type.data().name() + " is locked. Get it in the Black Market.");
            AudioManager.play("error");
            return;
        }
        strikeArmed = false;
        selectedTower = null;
        selectedType = selectedType == type ? null : type;
        AudioManager.play("click");
    }

    private void clearSelection() {
        strikeArmed = false;
        selectedType = null;
        selectedTower = null;
    }

    public void useAbility(Ability ability) {
        if (!game.isReady(ability)) {
            AudioManager.play("error");
            return;
        }
        switch (ability) {
            case STRIKE -> strikeArmed = !strikeArmed;
            case FREEZE -> game.freeze();
            case OVERCLOCK -> game.overclock();
            case HACK -> {
                if (!game.hack()) {
                    log("No bot close enough to Vex.");
                    AudioManager.play("error");
                }
            }
        }
    }

    public void upgradeSelected() {
        if (selectedTower != null) game.upgrade(selectedTower);
    }

    public void sellSelected() {
        if (selectedTower != null) game.sell(selectedTower);
    }

    public void cycleTargeting() {
        if (selectedTower == null) return;
        selectedTower.setTargetMode(selectedTower.getTargetMode().next());
        AudioManager.play("click");
    }

    /** 0 hält das Geschehen an, Bauen bleibt möglich. */
    public void setSpeed(int speed) {
        if (speed == 0 && this.speed > 0) speedBeforePause = this.speed;
        this.speed = speed;
    }

    public void openMenu() {
        getGameController().gotoGameMenu();
    }

    public void newGame(Difficulty difficulty) {
        nextDifficulty = difficulty;
        nextSave = null;
        getGameController().startNewGame();
    }

    public void loadGame(int slot) {
        database.load(slot).ifPresentOrElse(save -> {
            nextSave = save;
            getGameController().startNewGame();
        }, () -> AudioManager.play("error"));
    }

    public void saveGame(int slot) {
        if (game.getState() != Game.State.RUNNING) return;
        boolean saved = database.save(slot, game.toSaveGame());
        log(saved ? "Progress saved to slot " + slot + "." : "Saving failed. Check the console.");
        AudioManager.play(saved ? "pickup" : "error");
    }

    // --- Einstellungen ---

    public void onMainMenu() {
        strikeArmed = false;
    }

    /** Es gibt nur eine Röhre, sie wandert mit der sichtbaren Szene. */
    public void attachCrt(Pane root) {
        if (crt.getParent() != root) root.getChildren().add(crt);
        crt.toFront();
    }

    public void setCrtEnabled(boolean enabled) {
        crtEnabled = enabled;
        crt.setVisible(enabled);
        database.setSetting("crt", enabled);
    }

    public boolean isCrtEnabled() {
        return crtEnabled;
    }

    public void setShakeEnabled(boolean enabled) {
        shakeEnabled = enabled;
        database.setSetting("shake", enabled);
    }

    public boolean isShakeEnabled() {
        return shakeEnabled;
    }

    public void setMusicVolume(double volume) {
        AudioManager.setMusicVolume(volume);
        database.setSetting("volume.music", volume);
    }

    public void setSoundVolume(double volume) {
        AudioManager.setSoundVolume(volume);
        database.setSetting("volume.sound", volume);
    }

    // --- Zugriff ---

    public Game getGame() {
        return game;
    }

    public EffectsLayer getEffects() {
        return effects;
    }

    public Hud getHud() {
        return hud;
    }

    public GameDatabase getDatabase() {
        return database;
    }

    public Progress getProgress() {
        return progress;
    }

    public WindowManager getWindow() {
        return window;
    }

    public int getSpeed() {
        return speed;
    }

    public TowerType getSelectedType() {
        return selectedType;
    }

    public DefenseTower getSelectedTower() {
        return selectedTower;
    }

    public boolean isStrikeArmed() {
        return strikeArmed;
    }
}

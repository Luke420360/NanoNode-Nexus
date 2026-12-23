package com.example.nanonodenexus.ui;

import com.almasb.fxgl.app.scene.FXGLMenu;
import com.almasb.fxgl.app.scene.MenuType;
import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.scene.Scene;
import com.example.nanonodenexus.Difficulty;
import com.example.nanonodenexus.MainApp;
import com.example.nanonodenexus.audio.AudioManager;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;

import java.util.concurrent.ThreadLocalRandom;

/** Startbildschirm. */
public class MainMenu extends FXGLMenu {

    private final SynthwaveBackground background = new SynthwaveBackground();
    private final StackPane center = new StackPane();
    private final Group title = new Group();
    private Text ghostLeft;
    private Text ghostRight;
    private double time;
    private double glitchTimer = 3;

    public MainMenu() {
        super(MenuType.MAIN_MENU);
        center.setPrefSize(getAppWidth(), getAppHeight());
        buildTitle();
        getContentRoot().getChildren().addAll(background, title, center);
    }

    private static MainApp app() {
        return FXGL.getAppCast();
    }

    private void buildTitle() {
        String name = "NANONODE NEXUS";
        ghostLeft = Neon.heading(name, 68, Neon.CYAN);
        ghostRight = Neon.heading(name, 68, Neon.PINK);
        Text front = Neon.heading(name, 68, Color.WHITE);
        ghostLeft.setEffect(null);
        ghostRight.setEffect(null);
        ghostLeft.setOpacity(0.8);
        ghostRight.setOpacity(0.8);
        Text sub = Neon.label("2150 // BREAK THE MAZE // KILL THE MACHINE", 32, Neon.YELLOW);
        title.getChildren().addAll(ghostLeft, ghostRight, front, sub);
        double width = front.getLayoutBounds().getWidth();
        title.setTranslateX((getAppWidth() - width) / 2);
        title.setTranslateY(190);
        sub.setTranslateX((width - sub.getLayoutBounds().getWidth()) / 2);
        sub.setTranslateY(48);
    }

    @Override
    public void onEnteredFrom(Scene previous) {
        showHome();
        app().onMainMenu();
        app().attachCrt(getContentRoot());
        AudioManager.music("menu");
    }

    private void showHome() {
        title.setVisible(true);
        VBox menu = Neon.column(10);
        menu.setAlignment(Pos.CENTER);
        int saveCount = app().getDatabase().listSaves().size();
        double w = 380;
        double h = 50;

        Neon.Button resume = new Neon.Button("CONTINUE", w, h, 30, Neon.GREEN,
                () -> app().getDatabase().latestSlot().ifPresent(app()::loadGame));
        resume.setEnabled(saveCount > 0);
        Neon.Button load = new Neon.Button("LOAD GAME", w, h, 30, Neon.CYAN, () -> show(MenuPages.load(app(), this::showHome)));
        load.setEnabled(saveCount > 0);

        menu.getChildren().addAll(
                new Neon.Button("NEW GAME", w, h, 30, Neon.PINK, this::showDifficulty),
                resume,
                load,
                new Neon.Button("BLACK MARKET", w, h, 30, Neon.YELLOW, () -> show(MarketPage.create(app().getProgress(), this::showHome))),
                new Neon.Button("HALL OF FAME", w, h, 30, Neon.CYAN, () -> show(MenuPages.highscores(app().getDatabase(), this::showHome))),
                new Neon.Button("HOW TO PLAY", w, h, 30, Neon.CYAN, () -> show(MenuPages.help(this::showHome))),
                new Neon.Button("SETTINGS", w, h, 30, Neon.CYAN, () -> show(MenuPages.settings(app(), this::showHome))),
                new Neon.Button("QUIT", w, h, 30, Neon.RED, () -> getController().exit()));
        menu.setTranslateY(130);
        center.getChildren().setAll(menu);
    }

    private void showDifficulty() {
        HBox row = Neon.row(18);
        row.setAlignment(Pos.CENTER);
        Color[] colors = {Neon.GREEN, Neon.YELLOW, Neon.RED};
        String[] hints = {"Weaker bots, more iron.\nScore x0.7", "The way it is meant\nto be played.", "Tougher bots, less iron.\nScore x1.5"};
        for (Difficulty difficulty : Difficulty.values()) {
            int i = difficulty.ordinal();
            VBox card = Neon.column(16, new Neon.Button(difficulty.name(), 200, 64, 32, colors[i], () -> app().newGame(difficulty)),
                    Neon.label(hints[i], 22, Neon.TEXT));
            card.setAlignment(Pos.TOP_CENTER);
            row.getChildren().add(card);
        }
        VBox box = Neon.column(34, Neon.heading("CHOOSE YOUR RISK", 20, Neon.PINK), row,
                new Neon.Button("BACK", 180, 44, 26, Neon.CYAN, this::showHome));
        box.setAlignment(Pos.CENTER);
        StackPane dialog = Neon.dialog(760, 370, Neon.PINK, box);
        dialog.setTranslateY(110);
        center.getChildren().setAll(dialog);
    }

    private void show(Node page) {
        title.setVisible(false);
        center.getChildren().setAll(page);
    }

    @Override
    protected void onUpdate(double tpf) {
        time += tpf;
        background.update(tpf);

        // Farbversatz atmet leicht und springt gelegentlich kurz
        double shift = 3 + Math.sin(time * 2);
        glitchTimer -= tpf;
        if (glitchTimer < 0) {
            shift = ThreadLocalRandom.current().nextDouble(-16, 16);
            if (glitchTimer < -0.18) glitchTimer = ThreadLocalRandom.current().nextDouble(2, 5);
        }
        ghostLeft.setTranslateX(-shift);
        ghostRight.setTranslateX(shift);
    }
}

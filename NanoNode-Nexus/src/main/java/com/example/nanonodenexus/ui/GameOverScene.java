package com.example.nanonodenexus.ui;

import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.scene.SubScene;
import com.example.nanonodenexus.Game;
import com.example.nanonodenexus.MainApp;
import com.example.nanonodenexus.storage.GameDatabase;
import javafx.geometry.Pos;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;

/** Ende eines Laufs: Bilanz, Eintrag in die Bestenliste, Neustart. */
public class GameOverScene extends SubScene {

    private static final int MAX_NAME = 10;

    private final MainApp app = FXGL.getAppCast();
    private final Game game;
    private final TextField name = new TextField();
    private boolean submitted;

    /** Niederlage. */
    public GameOverScene(Game game, int chips) {
        this(game, new Game.LevelResult(0, chips, false), false);
    }

    /** Kampagne gewonnen. */
    public GameOverScene(Game game, Game.LevelResult result) {
        this(game, result, true);
    }

    private GameOverScene(Game game, Game.LevelResult result, boolean won) {
        this.game = game;
        GameDatabase database = app.getDatabase();
        int best = database.getHighscores(1).stream().mapToInt(GameDatabase.Highscore::score).findFirst().orElse(0);
        boolean record = game.getScore() > best;

        Text stats = Neon.label("Level %d   Wave %d   %d kills   %d:%02d min".formatted(game.getLevel(), game.getDirector().getWave(),
                game.getKills(), (int) game.getPlayTime() / 60, (int) game.getPlayTime() % 60), 30, Neon.TEXT);
        Text score = Neon.heading(MenuPages.number(game.getScore()), 40, Neon.YELLOW);
        Text recordText = Neon.label(record ? "NEW HIGH SCORE" : "Best: " + MenuPages.number(best), 28, record ? Neon.GREEN : Neon.MUTED);

        name.setText(database.getSetting("callsign", "OPERATOR"));
        name.setTextFormatter(new TextFormatter<>(change -> change.getControlNewText().length() <= MAX_NAME ? change : null));
        name.setFont(Neon.text(28));
        name.setPrefWidth(200);
        name.setAlignment(Pos.CENTER);
        name.setStyle("-fx-background-color: #1c0b3a; -fx-text-fill: #3cebff; -fx-border-color: #3cebff; -fx-border-width: 2;"
                + " -fx-background-radius: 0; -fx-border-radius: 0;");
        Neon.Button[] submit = new Neon.Button[1];
        submit[0] = new Neon.Button("SUBMIT", 150, 48, 28, Neon.CYAN, () -> {
            submitScore();
            submit[0].setText("SAVED");
            submit[0].setEnabled(false);
        });
        name.setOnAction(e -> {
            submitScore();
            submit[0].setText("SAVED");
            submit[0].setEnabled(false);
        });
        HBox entry = Neon.row(14, Neon.label("Callsign", 28, Neon.TEXT), name, submit[0]);
        entry.setAlignment(Pos.CENTER);

        HBox buttons = Neon.row(16,
                won ? new Neon.Button("GO ENDLESS", 200, 54, 28, Neon.GREEN, () -> {
                    FXGL.getSceneService().popSubScene();
                    FXGL.getSceneService().pushSubScene(new PerkScene(game, result));
                }) : new Neon.Button("RETRY LEVEL", 200, 54, 28, Neon.GREEN, () -> app.loadGame(GameDatabase.AUTOSAVE)),
                new Neon.Button("NEW RUN", 200, 54, 28, Neon.PINK, () -> leave(() -> app.newGame(game.getDifficulty()))),
                new Neon.Button("MAIN MENU", 200, 54, 28, Neon.CYAN, () -> leave(() -> FXGL.getGameController().gotoMainMenu())));
        buttons.setAlignment(Pos.CENTER);

        VBox box = Neon.column(24, Neon.heading(won ? "YOU ARE FREE" : "YOU DIED!", won ? 44 : 52, won ? Neon.GREEN : Neon.RED), stats, score, recordText,
                PerkScene.chips(result), entry, buttons);
        box.setAlignment(Pos.CENTER);
        double w = FXGL.getAppWidth();
        double h = FXGL.getAppHeight();
        getContentRoot().getChildren().add(new StackPane(new Rectangle(w, h, Color.rgb(30, 2, 14, 0.7)),
                Neon.dialog(800, 600, won ? Neon.GREEN : Neon.RED, box)));
    }

    private void submitScore() {
        if (submitted) return;
        submitted = true;
        String callsign = name.getText().isBlank() ? "OPERATOR" : name.getText().strip().toUpperCase();
        name.setDisable(true);
        app.getDatabase().setSetting("callsign", callsign);
        app.getDatabase().addHighscore(callsign, game.getScore(), game.getLevel(), game.getKills(), game.getDifficulty());
    }

    /** Wer den Lauf ohne Klick auf SUBMIT beendet, landet trotzdem in der Liste. */
    private void leave(Runnable next) {
        submitScore();
        next.run();
    }
}

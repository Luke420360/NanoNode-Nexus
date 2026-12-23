package com.example.nanonodenexus.ui;

import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.input.UserAction;
import com.almasb.fxgl.scene.SubScene;
import com.example.nanonodenexus.audio.AudioManager;
import com.example.nanonodenexus.data.LineData;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;

import java.util.List;

/** Funkgespräch mit Porträt. Klick oder Leertaste führt weiter, ESC überspringt alles. */
public class StoryScene extends SubScene {

    private static final double LETTERS_PER_SECOND = 55;

    private final List<LineData> lines;
    private final Runnable onFinished;
    private final ImageView portrait = new ImageView();
    private final Text name = Neon.heading("", 20, Neon.CYAN);
    private final Text text = Neon.wrapped("", 32, Neon.TEXT, 700);
    private int index = -1;
    private double letters;
    private boolean finished;

    /** @param header Inhalt über dem Gespräch, etwa Missionstitel und Karte */
    public StoryScene(Node header, List<LineData> lines, Runnable onFinished) {
        this.lines = lines;
        this.onFinished = onFinished;
        double w = FXGL.getAppWidth();
        double h = FXGL.getAppHeight();

        portrait.setFitWidth(200);
        portrait.setFitHeight(200);
        HBox talk = Neon.row(28, portrait, Neon.column(18, name, text));
        talk.setAlignment(Pos.TOP_LEFT);
        StackPane dialog = Neon.dialog(1040, 270, Neon.PINK, talk);
        Text hint = Neon.label("SPACE or click to continue   ESC to skip", 24, Neon.MUTED);
        VBox box = Neon.column(28, header, Neon.spacer(), dialog, hint);
        box.setAlignment(Pos.TOP_CENTER);
        box.setPadding(new Insets(110, 0, 60, 0));
        box.setPrefSize(w, h);
        getContentRoot().getChildren().addAll(new Rectangle(w, h, Color.rgb(8, 2, 20, 0.86)), box);

        getContentRoot().setOnMousePressed(e -> advance());
        bind("Continue", KeyCode.SPACE, this::advance);
        bind("Continue with enter", KeyCode.ENTER, this::advance);
        // Erst beim Loslassen, sonst öffnet derselbe Tastendruck das Pausenmenü
        getInput().addAction(new UserAction("Skip") {
            @Override
            protected void onActionEnd() {
                finish();
            }
        }, KeyCode.ESCAPE);
        next();
    }

    private void bind(String title, KeyCode key, Runnable action) {
        getInput().addAction(new UserAction(title) {
            @Override
            protected void onActionBegin() {
                action.run();
            }
        }, key);
    }

    static Color colorOf(String speaker) {
        return switch (speaker) {
            case "VEX" -> Color.web("#b46eff");
            case "NEURA" -> Neon.RED;
            default -> Neon.CYAN;
        };
    }

    static String portraitOf(String speaker) {
        return "portraits/" + speaker.toLowerCase() + ".png";
    }

    /** Erst den Satz zu Ende tippen, dann weiter. */
    private void advance() {
        if (letters < lines.get(index).text().length()) letters = lines.get(index).text().length();
        else next();
    }

    private void next() {
        index++;
        if (index >= lines.size()) {
            index = lines.size() - 1;
            finish();
            return;
        }
        LineData line = lines.get(index);
        letters = 0;
        name.setText(line.speaker());
        name.setFill(colorOf(line.speaker()));
        portrait.setImage(SpriteView.load(portraitOf(line.speaker())));
        AudioManager.play("hover");
    }

    private void finish() {
        if (finished) return;
        finished = true;
        FXGL.getSceneService().popSubScene();
        onFinished.run();
    }

    @Override
    protected void onUpdate(double tpf) {
        String line = lines.get(index).text();
        letters = Math.min(line.length(), letters + tpf * LETTERS_PER_SECOND);
        text.setText(line.substring(0, (int) letters));
    }
}

package com.example.nanonodenexus.ui;

import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.scene.SubScene;
import com.example.nanonodenexus.Game;
import com.example.nanonodenexus.Perk;
import com.example.nanonodenexus.audio.AudioManager;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;

import java.util.List;

/** Nach einem gewonnenen Level: eine von drei Verbesserungen wählen. */
public class PerkScene extends SubScene {

    private boolean chosen;

    public PerkScene(Game game, Game.LevelResult result) {
        double w = FXGL.getAppWidth();
        double h = FXGL.getAppHeight();
        HBox cards = Neon.row(26);
        cards.setAlignment(Pos.CENTER);
        List<Perk> perks = game.drawPerks();
        KeyCode[] keys = {KeyCode.DIGIT1, KeyCode.DIGIT2, KeyCode.DIGIT3};
        for (int i = 0; i < perks.size(); i++) {
            Perk perk = perks.get(i);
            cards.getChildren().add(card(game, perk, i + 1));
            getInput().addAction(new com.almasb.fxgl.input.UserAction("Perk " + (i + 1)) {
                @Override
                protected void onActionBegin() {
                    choose(game, perk);
                }
            }, keys[i]);
        }

        VBox box = Neon.column(30,
                Neon.heading("NEXUS DESTROYED", 40, Neon.YELLOW),
                Neon.label("Level %d cleared   +%s points   Next: %s".formatted(game.getLevel(), MenuPages.number(result.bonus()),
                        com.example.nanonodenexus.Theme.forLevel(game.getLevel() + 1).title), 30, Neon.TEXT),
                chips(result),
                Neon.label("Install one upgrade", 28, Neon.PINK), cards);
        box.setAlignment(Pos.CENTER);
        StackPane root = new StackPane(new Rectangle(w, h, Color.rgb(8, 2, 20, 0.78)), box);
        getContentRoot().getChildren().add(root);
        AudioManager.play("victory");
    }

    static Text chips(Game.LevelResult result) {
        return Neon.label("+" + result.chips() + " data chips" + (result.objectiveMet() ? ", bonus goal reached" : ""), 30, Neon.CYAN);
    }

    private Node card(Game game, Perk perk, int number) {
        Color color = Color.web(perk.color);
        Polygon frame = Neon.frame(280, 250, 20, Neon.PANEL, color);
        Text title = Neon.label(perk.title.toUpperCase(), 34, color);
        Text description = Neon.wrapped(perk.description, 26, Neon.TEXT, 230);
        description.setTextAlignment(TextAlignment.CENTER);
        int owned = game.getPerk(perk);
        VBox content = Neon.column(20, Neon.label("[" + number + "]", 24, Neon.MUTED), title, description,
                Neon.label(owned == 0 ? "NEW" : "OWNED x" + owned, 22, Neon.MUTED));
        content.setAlignment(Pos.CENTER);
        StackPane card = new StackPane(frame, content);
        card.setOnMouseEntered(e -> {
            frame.setFill(color.deriveColor(0, 1, 0.35, 0.95));
            card.setTranslateY(-8);
            AudioManager.play("hover");
        });
        card.setOnMouseExited(e -> {
            frame.setFill(Neon.PANEL);
            card.setTranslateY(0);
        });
        card.setOnMousePressed(e -> choose(game, perk));
        return card;
    }

    private void choose(Game game, Perk perk) {
        if (chosen) return;
        chosen = true;
        AudioManager.play("upgrade");
        FXGL.getSceneService().popSubScene();
        game.nextLevel(perk);
    }
}

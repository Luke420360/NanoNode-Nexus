package com.example.nanonodenexus.ui;

import com.example.nanonodenexus.Theme;
import com.example.nanonodenexus.Upgrade;
import com.example.nanonodenexus.audio.AudioManager;
import com.example.nanonodenexus.storage.Progress;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;

/** Schwarzmarkt: Daten-Chips gegen dauerhafte Verbesserungen, neue Türme, Perks und Farbwelten. */
final class MarketPage {

    private static final int COLUMNS = 5;
    private static final double CARD_WIDTH = 228;
    private static final double CARD_HEIGHT = 172;

    private final Progress progress;
    private final Text chips = Neon.label("", 34, Neon.CYAN);
    private final GridPane grid = new GridPane();

    private MarketPage(Progress progress) {
        this.progress = progress;
        grid.setHgap(14);
        grid.setVgap(14);
        grid.setAlignment(Pos.CENTER);
        refresh();
    }

    static Node create(Progress progress, Runnable back) {
        MarketPage page = new MarketPage(progress);
        VBox box = Neon.column(18, Neon.heading("BLACK MARKET", 26, Neon.YELLOW), page.chips, page.grid,
                Neon.label("Clear levels and bonus goals to earn data chips. Everything here stays yours in every run.", 23, Neon.MUTED),
                new Neon.Button("BACK", 180, 44, 26, Neon.YELLOW, back));
        box.setAlignment(Pos.CENTER);
        return Neon.dialog(1300, 830, Neon.YELLOW, box);
    }

    private void refresh() {
        chips.setText(MenuPages.number(progress.getChips()) + " data chips");
        grid.getChildren().clear();
        for (Upgrade upgrade : Upgrade.values()) {
            grid.add(card(upgrade), upgrade.ordinal() % COLUMNS, upgrade.ordinal() / COLUMNS);
        }
    }

    private Node card(Upgrade upgrade) {
        Color color = Color.web(upgrade.color);
        int level = progress.level(upgrade);
        boolean complete = level == upgrade.maxLevel;
        boolean active = upgrade.world() != null && progress.getWorld() == upgrade.world();

        Text title = Neon.label(upgrade.title.toUpperCase(), 25, color);
        Text description = Neon.wrapped(upgrade.description, 21, Neon.TEXT, CARD_WIDTH - 28);
        description.setTextAlignment(TextAlignment.CENTER);
        VBox content = Neon.column(9, title, description, Neon.spacer());
        if (upgrade.maxLevel > 1) content.getChildren().add(Neon.label("Level " + level + " / " + upgrade.maxLevel, 21, Neon.MUTED));
        content.getChildren().add(Neon.label(status(upgrade, complete, active), 25,
                complete ? Neon.GREEN : progress.canBuy(upgrade) ? Neon.CYAN : Neon.RED));
        content.setAlignment(Pos.TOP_CENTER);
        content.setMaxSize(CARD_WIDTH - 24, CARD_HEIGHT - 26);

        Color fill = active ? color.deriveColor(0, 1, 0.3, 1) : Neon.PANEL;
        Polygon frame = Neon.frame(CARD_WIDTH, CARD_HEIGHT, 14, fill, color);
        StackPane card = new StackPane(frame, content);
        card.setOpacity(complete || progress.canBuy(upgrade) ? 1 : 0.6);
        card.setOnMouseEntered(e -> {
            frame.setFill(color.deriveColor(0, 1, 0.35, 0.95));
            AudioManager.play("hover");
        });
        card.setOnMouseExited(e -> frame.setFill(fill));
        card.setOnMousePressed(e -> choose(upgrade, complete, active));
        return card;
    }

    private String status(Upgrade upgrade, boolean complete, boolean active) {
        if (!complete) return upgrade.cost(progress.level(upgrade)) + " chips";
        if (upgrade.world() == null) return "OWNED";
        return active ? "ACTIVE" : "OWNED, CLICK TO USE";
    }

    private void choose(Upgrade upgrade, boolean complete, boolean active) {
        Theme world = upgrade.world();
        if (complete && world != null) {
            progress.setWorld(active ? null : world);
            AudioManager.play("click");
        } else {
            AudioManager.play(progress.buy(upgrade) ? "upgrade" : "error");
        }
        refresh();
    }
}

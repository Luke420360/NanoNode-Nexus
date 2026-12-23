package com.example.nanonodenexus.ui;

import com.example.nanonodenexus.Game;
import javafx.geometry.Bounds;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Ein Infofenster für die ganze Anzeige. Es erscheint neben dem Element, auf das der Mauszeiger zeigt. */
public class InfoTip extends Group {

    public record Content(String title, Color color, String text) {
    }

    /** Ein Ziel auf dem Spielfeld, das kein eigenes Bedienelement ist. */
    public record FieldTarget(Object key, double x, double y, Supplier<Content> content) {
    }

    private record Source(double delay, Supplier<Content> content) {
    }

    private static final double DWELL = 0.45;
    private static final double WIDTH = 360;
    private static final double MARGIN = 16;

    private final Map<Node, Source> sources = new LinkedHashMap<>();
    private final Text title = Neon.label("", 28, Neon.CYAN);
    private final Text text = Neon.wrapped("", 22, Neon.TEXT, WIDTH - 2 * MARGIN);
    private final Group frame = new Group();
    private final VBox box = Neon.column(8, title, text);
    private Object hovered;
    private Content shown;
    private double hoverTime;

    public InfoTip() {
        setMouseTransparent(true);
        setVisible(false);
        box.setLayoutX(MARGIN);
        box.setLayoutY(MARGIN - 4);
        getChildren().addAll(frame, box);
    }

    /** Kleines i, das seinen Text sofort zeigt. */
    public Node icon(Supplier<Content> content) {
        Circle circle = new Circle(11, Neon.PANEL);
        circle.setStroke(Neon.MUTED);
        circle.setStrokeWidth(1.5);
        StackPane icon = new StackPane(circle, Neon.label("i", 22, Neon.TEXT));
        icon.setMinSize(26, 26);
        icon.setMaxSize(26, 26);
        icon.hoverProperty().addListener((o, old, hover) -> circle.setStroke(hover ? Neon.CYAN : Neon.MUTED));
        sources.put(icon, new Source(0, content));
        return icon;
    }

    /** Zeigt Text nach kurzem Verweilen, damit beim Überfahren nichts aufblitzt. */
    public void attach(Node node, Supplier<Content> content) {
        sources.put(node, new Source(DWELL, content));
    }

    /** @param target worauf der Mauszeiger auf dem Spielfeld zeigt, oder null */
    public void update(double tpf, FieldTarget target) {
        Node anchor = sources.keySet().stream().filter(Node::isHover).findFirst().orElse(null);
        Object now = anchor != null ? anchor : target != null ? target.key() : null;
        hoverTime = now == hovered ? hoverTime + tpf : 0;
        hovered = now;
        boolean visible = now != null && hoverTime >= (anchor != null ? sources.get(anchor).delay() : DWELL);
        setVisible(visible);
        if (!visible) return;

        if (anchor == null) {
            double height = fill(target.content().get());
            boolean fits = target.x() + Game.CELL + WIDTH < Game.FIELD;
            place(target.x() + (fits ? Game.CELL : -Game.CELL - WIDTH), target.y() - height / 2, height);
        } else {
            double height = fill(sources.get(anchor).content().get());
            Bounds bounds = getParent().sceneToLocal(anchor.localToScene(anchor.getBoundsInLocal()));
            boolean left = bounds.getCenterX() < Hud.PANEL_WIDTH;
            place(left ? 12 : Game.FIELD - WIDTH - 12, bounds.getMinY() - 8, height);
        }
    }

    /** @param x linker Rand, gemessen ab dem Spielfeld */
    private void place(double x, double y, double height) {
        setTranslateX(Hud.PANEL_WIDTH + x);
        setTranslateY(Math.clamp(y, 12, Game.FIELD - height - 12));
    }

    /** Setzt den Inhalt und liefert die Höhe des Fensters. */
    private double fill(Content content) {
        if (!content.equals(shown)) {
            shown = content;
            title.setText(content.title());
            title.setFill(content.color());
            text.setText(content.text());
        }
        double height = box.prefHeight(-1) + 2 * MARGIN;
        frame.getChildren().setAll(Neon.frame(WIDTH, height, 14, Color.rgb(16, 6, 36, 0.97), content.color()));
        return height;
    }
}

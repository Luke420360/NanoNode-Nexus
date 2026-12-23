package com.example.nanonodenexus.ui;

import com.example.nanonodenexus.audio.AudioManager;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.Shape;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

import java.util.HashMap;
import java.util.Map;
import java.util.function.DoubleConsumer;

/** Baukasten für die Oberfläche: Farben, Schriften, Knöpfe, Balken und Rahmen im Retro-Neon-Stil. */
public final class Neon {

    public static final Color CYAN = Color.web("#3cebff");
    public static final Color PINK = Color.web("#ff3cc8");
    public static final Color YELLOW = Color.web("#ffd746");
    public static final Color GREEN = Color.web("#5dff8f");
    public static final Color RED = Color.web("#ff3355");
    public static final Color TEXT = Color.web("#d9d2ff");
    public static final Color MUTED = Color.web("#8f84c4");
    public static final Color PANEL = Color.rgb(13, 5, 30, 0.94);

    private static final Map<String, Font> FONTS = new HashMap<>();

    private Neon() {
    }

    /** Lesbare Terminalschrift für Fließtext und Werte. */
    public static Font text(double size) {
        return font("VT323-Regular.ttf", size);
    }

    /** Klobige Arcade-Schrift für Überschriften. */
    public static Font title(double size) {
        return font("PressStart2P-Regular.ttf", size);
    }

    private static synchronized Font font(String file, double size) {
        return FONTS.computeIfAbsent(file + size, key -> {
            Font font = Font.loadFont(Neon.class.getResourceAsStream("/assets/fonts/" + file), size);
            return font != null ? font : Font.font("Monospaced", size);
        });
    }

    public static Text label(String content, double size, Color color) {
        Text text = new Text(content);
        text.setFont(text(size));
        text.setFill(color);
        return text;
    }

    public static Text heading(String content, double size, Color color) {
        Text text = new Text(content);
        text.setFont(title(size));
        text.setFill(color);
        text.setEffect(new DropShadow(size * 0.8, color));
        return text;
    }

    public static Text wrapped(String content, double size, Color color, double width) {
        Text text = label(content, size, color);
        text.setWrappingWidth(width);
        return text;
    }

    /** Kleines Symbol aus einem SVG-Pfad. */
    public static SVGPath icon(String path, Color color) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.setFill(color);
        return icon;
    }

    /** Rechteck mit zwei abgeschrägten Ecken. */
    public static Polygon frame(double width, double height, double cut, Color fill, Color stroke) {
        Polygon shape = new Polygon(cut, 0, width, 0, width, height - cut, width - cut, height, 0, height, 0, cut);
        shape.setFill(fill);
        shape.setStroke(stroke);
        shape.setStrokeWidth(2);
        return shape;
    }

    /** Fensterrahmen mit Inhalt, für Menüs und Dialoge. */
    public static StackPane dialog(double width, double height, Color color, Node content) {
        Polygon frame = frame(width, height, 22, PANEL, color);
        frame.setEffect(new DropShadow(30, color.deriveColor(0, 1, 1, 0.7)));
        StackPane pane = new StackPane(frame, content);
        pane.setMinSize(width, height);
        pane.setMaxSize(width, height);
        StackPane.setMargin(content, new Insets(28));
        return pane;
    }

    public static HBox row(double spacing, Node... children) {
        HBox box = new HBox(spacing, children);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    public static VBox column(double spacing, Node... children) {
        return new VBox(spacing, children);
    }

    public static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        VBox.setVgrow(region, Priority.ALWAYS);
        return region;
    }

    /** Knopf mit Hover-Leuchten und Klickgeräusch. */
    public static class Button extends StackPane {
        private final Polygon frame;
        private final Shape content;
        private final Color color;

        public Button(String label, double width, double height, double fontSize, Color color, Runnable action) {
            this(label(label, fontSize, color), width, height, color, action);
        }

        /** @param content Beschriftung oder Symbol */
        public Button(Shape content, double width, double height, Color color, Runnable action) {
            this.content = content;
            this.color = color;
            frame = frame(width, height, Math.min(10, height / 4), PANEL, color);
            getChildren().addAll(frame, content);
            setMinSize(width, height);
            setMaxSize(width, height);

            setOnMouseEntered(e -> {
                highlight(true);
                AudioManager.play("hover");
            });
            setOnMouseExited(e -> highlight(false));
            setOnMousePressed(e -> {
                AudioManager.play("click");
                action.run();
                e.consume();
            });
        }

        private void highlight(boolean on) {
            frame.setFill(on ? color : PANEL);
            content.setFill(on ? Color.web("#12051f") : color);
        }

        public void setText(String label) {
            if (content instanceof Text text) text.setText(label);
        }

        public void setEnabled(boolean enabled) {
            if (enabled == !isDisabled()) return;
            setDisable(!enabled);
            // Der Hintergrund bleibt deckend, sonst wird der Knopf auf hellem Grund unlesbar
            content.setOpacity(enabled ? 1 : 0.4);
            frame.setStroke(enabled ? color : color.deriveColor(0, 1, 0.4, 1));
            if (!enabled) highlight(false);
        }
    }

    /** Segmentierter Fortschrittsbalken. */
    public static class Bar extends Pane {
        private final Rectangle fill;
        private final double width;

        public Bar(double width, double height, Color color) {
            this.width = width;
            Rectangle back = new Rectangle(width, height, Color.rgb(40, 22, 74));
            fill = new Rectangle(width, height, color);
            getChildren().addAll(back, fill);
            for (double x = 10; x < width; x += 10) {
                getChildren().add(new Rectangle(x, 0, 2, height) {{ setFill(PANEL); }});
            }
            setMinSize(width, height);
            setMaxSize(width, height);
        }

        public void set(double ratio) {
            fill.setWidth(width * Math.clamp(ratio, 0, 1));
        }

        public void setColor(Color color) {
            fill.setFill(color);
        }
    }

    /** Schieberegler von 0 bis 1. */
    public static class Slider extends Pane {
        private final DoubleProperty value = new SimpleDoubleProperty();

        public Slider(double width, double initial, Color color, DoubleConsumer onChange) {
            double height = 22;
            value.set(initial);
            Rectangle back = new Rectangle(0, 8, width, 6);
            back.setFill(Color.rgb(60, 34, 104));
            Rectangle fill = new Rectangle(0, 8, 0, 6);
            fill.setFill(color);
            fill.widthProperty().bind(value.multiply(width));
            Rectangle knob = new Rectangle(0, 0, 10, height);
            knob.setFill(Color.WHITE);
            knob.setStroke(color);
            knob.xProperty().bind(value.multiply(width - 10));
            getChildren().addAll(back, fill, knob);
            setPickOnBounds(true);
            setMinSize(width, height);
            setMaxSize(width, height);

            setOnMousePressed(e -> change(e.getX() / width, onChange));
            setOnMouseDragged(e -> change(e.getX() / width, onChange));
            setOnMouseReleased(e -> AudioManager.play("click"));
        }

        private void change(double newValue, DoubleConsumer onChange) {
            value.set(Math.round(Math.clamp(newValue, 0, 1) * 20) / 20.0);
            onChange.accept(value.get());
        }
    }
}

package com.example.nanonodenexus.ui;

import com.almasb.fxgl.dsl.FXGL;
import com.example.nanonodenexus.storage.GameDatabase;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;

/** Vollbild und Fenstergröße. Beides überlebt einen Neustart. */
public class WindowManager {

    private static final double RATIO = (double) FXGL.getAppWidth() / FXGL.getAppHeight();

    private final Stage stage;
    private final GameDatabase database;
    /** Nach einem Start im Vollbild kennt das System noch keine Fenstergröße, zu der es zurückkehren könnte. */
    private boolean startedFullscreen;
    private final BooleanProperty fullscreen = FXGL.getSettings().getFullScreen();

    public WindowManager(Stage stage, GameDatabase database) {
        this.stage = stage;
        this.database = database;

        stage.setMinWidth(640);
        stage.setMinHeight(440);
        restoreSize();

        // Der grüne Knopf auf dem Mac schaltet am Spiel vorbei um, deshalb in beide Richtungen abgleichen
        stage.fullScreenProperty().addListener((o, old, now) -> {
            fullscreen.set(now);
            database.setSetting("fullscreen", now);
            if (!now && startedFullscreen) {
                startedFullscreen = false;
                Platform.runLater(this::restoreSize);
            }
        });
        // FXGL merkt sich Vollbild ebenfalls; maßgeblich ist die Datenbank
        boolean wanted = Boolean.parseBoolean(database.getSetting("fullscreen", "false"));
        startedFullscreen = wanted;
        fullscreen.set(wanted);
        stage.setFullScreen(wanted);
    }

    private void restoreSize() {
        double scale = Double.parseDouble(database.getSetting("window.scale", "0.85"));
        setScale(scale);
    }

    /** Fenstergröße als Anteil des nutzbaren Bildschirms, das Seitenverhältnis bleibt erhalten. */
    public void setScale(double scale) {
        if (stage.isFullScreen()) stage.setFullScreen(false);
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        double borderX = Math.max(0, stage.getWidth() - stage.getScene().getWidth());
        double borderY = Math.max(0, stage.getHeight() - stage.getScene().getHeight());
        double height = Math.min(screen.getHeight() - borderY, (screen.getWidth() - borderX) / RATIO) * scale;

        stage.setWidth(height * RATIO + borderX);
        stage.setHeight(height + borderY);
        stage.setX(screen.getMinX() + (screen.getWidth() - stage.getWidth()) / 2);
        stage.setY(screen.getMinY() + (screen.getHeight() - stage.getHeight()) / 2);
        database.setSetting("window.scale", scale);
    }

    public void toggleFullscreen() {
        stage.setFullScreen(!stage.isFullScreen());
    }

    public boolean isFullscreen() {
        return stage.isFullScreen();
    }
}

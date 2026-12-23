package com.example.nanonodenexus.effects;

import com.example.nanonodenexus.Game;
import javafx.geometry.Point2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/** Leuchtende Leitungen zwischen Türmen, die eine Kombo bilden. Funken laufen zum Nutznießer. */
public class LinkOverlay {

    private static final double REDRAW_INTERVAL = 0.05;

    private final Canvas canvas = new Canvas(Game.FIELD, Game.FIELD);
    private boolean dirty;
    private double time;
    private double redrawTimer;

    public LinkOverlay() {
        canvas.setMouseTransparent(true);
    }

    public Canvas getNode() {
        return canvas;
    }

    public void update(Game game, double tpf) {
        time += tpf;
        redrawTimer -= tpf;
        if (redrawTimer > 0 || !dirty && game.getLinks().isEmpty()) return;
        redrawTimer = REDRAW_INTERVAL;
        dirty = !game.getLinks().isEmpty();

        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setGlobalAlpha(1);
        g.clearRect(0, 0, Game.FIELD, Game.FIELD);
        for (Game.Link link : game.getLinks()) {
            Point2D from = link.partner().getCenter().add(0, 12);
            Point2D to = link.owner().getCenter().add(0, 12);
            Color color = link.partner().getColor();
            g.setStroke(color);
            g.setGlobalAlpha(0.25);
            g.setLineWidth(7);
            g.strokeLine(from.getX(), from.getY(), to.getX(), to.getY());
            g.setGlobalAlpha(0.8);
            g.setLineWidth(2);
            g.strokeLine(from.getX(), from.getY(), to.getX(), to.getY());
            Point2D spark = from.interpolate(to, time * 1.2 % 1);
            g.setGlobalAlpha(1);
            g.setFill(Color.WHITE);
            g.fillRect(spark.getX() - 2.5, spark.getY() - 2.5, 5, 5);
        }
    }
}

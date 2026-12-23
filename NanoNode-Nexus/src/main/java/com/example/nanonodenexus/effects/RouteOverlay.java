package com.example.nanonodenexus.effects;

import com.example.nanonodenexus.*;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.List;

/** Laufende Pfeile auf dem Weg, den die Gegner gerade nehmen. */
public class RouteOverlay {

    private static final double REDRAW_INTERVAL = 0.05;

    private final Canvas canvas = new Canvas(Game.FIELD, Game.FIELD);
    private List<AStarMazeCell> route = List.of();
    private int knownMapVersion = -1;
    private double time;
    private double redrawTimer;

    public RouteOverlay() {
        canvas.setMouseTransparent(true);
    }

    public Canvas getNode() {
        return canvas;
    }

    public void update(Game game, double tpf) {
        time += tpf;
        redrawTimer -= tpf;
        if (redrawTimer > 0) return;
        redrawTimer = REDRAW_INTERVAL;
        if (knownMapVersion != game.getMapVersion()) {
            knownMapVersion = game.getMapVersion();
            route = game.findRoute(game.getEnemyBase().getCell());
        }

        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, Game.FIELD, Game.FIELD);
        g.setStroke(game.getTheme().accent.interpolate(Color.WHITE, 0.2));
        g.setLineWidth(2.5);
        double half = Game.CELL / 2.0;

        for (int i = 0; i < route.size() - 1; i++) {
            AStarMazeCell from = route.get(i);
            AStarMazeCell to = route.get(i + 1);
            if (!game.isVisible(new Point(from.getX(), from.getY()))) continue;
            int dx = to.getX() - from.getX();
            int dy = to.getY() - from.getY();
            double x = from.getX() * Game.CELL + half + dx * half;
            double y = from.getY() * Game.CELL + half + dy * half;
            double wave = Math.sin(time * 5 - i * 0.7);
            g.setGlobalAlpha(0.14 + 0.36 * Math.max(0, wave));
            g.strokePolyline(
                    new double[]{x - dx * 5 - dy * 6, x + dx * 3, x - dx * 5 + dy * 6},
                    new double[]{y - dy * 5 - dx * 6, y + dy * 3, y - dy * 5 + dx * 6}, 3);
        }
        g.setGlobalAlpha(1);
    }
}

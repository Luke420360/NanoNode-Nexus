package com.example.nanonodenexus.effects;

import com.example.nanonodenexus.Game;
import com.example.nanonodenexus.NexusMaze;
import com.example.nanonodenexus.Theme;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;

import java.util.Random;

/** Boden und Neonwände eines Labyrinths. Wird nur neu gezeichnet, wenn sich Wände ändern. */
public class MazeView extends Canvas {

    public MazeView(NexusMaze maze, Theme theme) {
        super(Game.FIELD, Game.FIELD);
        setMouseTransparent(true);
        draw(maze, theme);
    }

    public void draw(NexusMaze maze, Theme theme) {
        GraphicsContext g = getGraphicsContext2D();
        drawFloor(g, theme);
        drawWalls(g, maze, theme);
    }

    private void drawFloor(GraphicsContext g, Theme theme) {
        Random random = new Random(theme.ordinal());
        int cell = Game.CELL;
        for (int x = 0; x < Game.GRID; x++) {
            for (int y = 0; y < Game.GRID; y++) {
                double shade = (x + y) % 2 == 0 ? 0.35 : 0.6;
                g.setFill(theme.floorDark.interpolate(theme.floorLight, shade + random.nextDouble(-0.15, 0.15)));
                g.fillRect(x * cell, y * cell, cell, cell);

                g.setStroke(theme.wall);
                g.setLineWidth(1);
                g.setGlobalAlpha(0.07);
                g.strokeRect(x * cell + 0.5, y * cell + 0.5, cell - 1, cell - 1);

                // Vereinzelte Leiterbahnen als Bodenmuster
                if (random.nextInt(4) == 0) {
                    double px = x * cell + 10 + random.nextInt(3) * 8;
                    double py = y * cell + 10 + random.nextInt(3) * 8;
                    g.setGlobalAlpha(0.16);
                    g.strokePolyline(new double[]{px, px + 12, px + 20}, new double[]{py, py, py + 8}, 3);
                    g.setFill(theme.accent);
                    g.fillRect(px - 2, py - 2, 4, 4);
                    g.fillRect(px + 18, py + 6, 4, 4);
                }
                g.setGlobalAlpha(1);
            }
        }
    }

    private void drawWalls(GraphicsContext g, NexusMaze maze, Theme theme) {
        g.setLineCap(StrokeLineCap.ROUND);
        // Von breit und blass nach schmal und hell: ergibt den Neonschein
        double[] widths = {16, 11, 7, 3.6};
        double[] alphas = {0.07, 0.12, 0.25, 1};
        for (int i = 0; i < widths.length; i++) {
            strokeWalls(g, maze, theme.wall, widths[i], alphas[i]);
        }
        strokeWalls(g, maze, theme.wall.interpolate(Color.WHITE, 0.75), 1.2, 0.95);
    }

    private void strokeWalls(GraphicsContext g, NexusMaze maze, Color color, double width, double alpha) {
        int c = Game.CELL;
        g.setStroke(color);
        g.setGlobalAlpha(alpha);
        g.setLineWidth(width);
        // Zusammenhängende Wände als eine Linie, sonst überlagern sich die Enden sichtbar
        for (int y = 0; y < Game.GRID; y++) {
            for (int x = 0; x < Game.GRID; x++) {
                if (y == 0 || !maze.hasTopWall(x, y)) continue;
                int end = x;
                while (end < Game.GRID && maze.hasTopWall(end, y)) end++;
                g.strokeLine(x * c, y * c, end * c, y * c);
                x = end;
            }
        }
        for (int x = 0; x < Game.GRID; x++) {
            for (int y = 0; y < Game.GRID; y++) {
                if (x == 0 || !maze.hasLeftWall(x, y)) continue;
                int end = y;
                while (end < Game.GRID && maze.hasLeftWall(x, end)) end++;
                g.strokeLine(x * c, y * c, x * c, end * c);
                y = end;
            }
        }
        g.strokeRect(1, 1, Game.FIELD - 2, Game.FIELD - 2);
        g.setGlobalAlpha(1);
    }
}

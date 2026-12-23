package com.example.nanonodenexus.Components;

import com.almasb.fxgl.entity.component.Component;
import com.example.nanonodenexus.Game;
import com.example.nanonodenexus.ui.Neon;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

import java.util.concurrent.ThreadLocalRandom;

/** Nebel des Krieges: weicht mit jedem Abschuss zurück und flimmert wie korrupte Daten. */
public class FoWComponent extends Component {

    private static final double REDRAW_INTERVAL = 0.09;
    private static final String GLYPHS = "01<>/\\#=+*%$ABCDEF";

    private final Game game;
    private final Color fogColor;
    private final Color glyphColor;
    private final FoWCell[][] cells = new FoWCell[Game.GRID][Game.GRID];
    private final char[][] glyphs = new char[Game.GRID * 2][Game.GRID * 2];
    /** Ein Pixel je Zelle plus Rand; beim Vergrößern entsteht der weiche Verlauf. */
    private final WritableImage mask = new WritableImage(Game.GRID + 2, Game.GRID + 2);
    private final Canvas canvas = new Canvas(Game.FIELD, Game.FIELD);
    private double redrawTimer;

    public FoWComponent(Game game) {
        this.game = game;
        this.fogColor = game.getTheme().fog;
        this.glyphColor = game.getTheme().wall;
        for (int x = 0; x < Game.GRID; x++) {
            for (int y = 0; y < Game.GRID; y++) cells[x][y] = new FoWCell(targetAlpha(x, y));
        }
        for (char[] column : glyphs) {
            for (int i = 0; i < column.length; i++) column[i] = randomGlyph();
        }
        canvas.setMouseTransparent(true);
        draw();
    }

    @Override
    public void onAdded() {
        entity.getViewComponent().addChild(canvas);
    }

    private double targetAlpha(int x, int y) {
        double depth = game.getFogDepth(x, y);
        if (depth <= 0) return 0;
        return depth <= 1 ? 0.62 : depth <= 2 ? 0.88 : 0.985;
    }

    @Override
    public void onUpdate(double tpf) {
        redrawTimer -= tpf;
        if (redrawTimer > 0) return;
        redrawTimer = REDRAW_INTERVAL;

        for (int x = 0; x < Game.GRID; x++) {
            for (int y = 0; y < Game.GRID; y++) cells[x][y].approach(targetAlpha(x, y), REDRAW_INTERVAL * 1.4);
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < 60; i++) {
            glyphs[random.nextInt(glyphs.length)][random.nextInt(glyphs.length)] = randomGlyph();
        }
        draw();
    }

    private void draw() {
        PixelWriter pixels = mask.getPixelWriter();
        int last = Game.GRID - 1;
        for (int x = -1; x <= Game.GRID; x++) {
            for (int y = -1; y <= Game.GRID; y++) {
                double alpha = cells[Math.clamp(x, 0, last)][Math.clamp(y, 0, last)].getAlpha();
                pixels.setColor(x + 1, y + 1, Color.color(fogColor.getRed(), fogColor.getGreen(), fogColor.getBlue(), alpha));
            }
        }

        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, Game.FIELD, Game.FIELD);
        g.setImageSmoothing(true);
        g.drawImage(mask, -Game.CELL, -Game.CELL, Game.FIELD + 2 * Game.CELL, Game.FIELD + 2 * Game.CELL);

        g.setFont(Neon.text(20));
        g.setFill(glyphColor);
        double step = Game.CELL / 2.0;
        for (int x = 0; x < glyphs.length; x++) {
            for (int y = 0; y < glyphs.length; y++) {
                double alpha = cells[x / 2][y / 2].getAlpha();
                if (alpha < 0.8) continue;
                // Die Hälfte der Plätze bleibt dunkel, damit es nach Datenregen aussieht
                int brightness = (glyphs[x][y] * 7 + x * 13) % 10;
                if (brightness < 5) continue;
                g.setGlobalAlpha(0.03 * (brightness - 4));
                g.fillText(String.valueOf(glyphs[x][y]), x * step + 7, y * step + 18);
            }
        }
        g.setGlobalAlpha(1);
    }

    private static char randomGlyph() {
        return GLYPHS.charAt(ThreadLocalRandom.current().nextInt(GLYPHS.length()));
    }
}

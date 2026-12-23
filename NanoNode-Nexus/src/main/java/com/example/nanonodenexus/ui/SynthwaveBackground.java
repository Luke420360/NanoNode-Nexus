package com.example.nanonodenexus.ui;

import com.almasb.fxgl.dsl.FXGL;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;

import java.util.Random;

/** Bewegter Hintergrund des Hauptmenüs: Sonne, Skyline, Sterne und ein Gitter, das auf einen zuläuft. */
public class SynthwaveBackground extends Canvas {

    private static final double HORIZON = 0.62;

    private final double w = FXGL.getAppWidth();
    private final double h = FXGL.getAppHeight();
    private final double horizon = h * HORIZON;
    private final double[][] stars = new double[130][3];
    private final double[][] towers = new double[46][3];
    private final long windowSeed = 2150;
    private double time;

    public SynthwaveBackground() {
        super(FXGL.getAppWidth(), FXGL.getAppHeight());
        setMouseTransparent(true);
        Random random = new Random(windowSeed);
        for (double[] star : stars) {
            star[0] = random.nextDouble() * w;
            star[1] = random.nextDouble() * horizon * 0.85;
            star[2] = random.nextDouble() * 6;
        }
        double x = -10;
        for (double[] tower : towers) {
            tower[0] = x;
            tower[1] = 26 + random.nextDouble() * 34;
            // Zur Mitte hin niedriger, damit die Sonne frei bleibt
            double edge = Math.abs(x - w / 2) / (w / 2);
            tower[2] = 22 + random.nextDouble() * 60 + edge * edge * 190 * (0.5 + random.nextDouble() / 2);
            x += tower[1] - 2;
        }
        update(0);
    }

    public void update(double tpf) {
        time += tpf;
        GraphicsContext g = getGraphicsContext2D();
        g.setGlobalAlpha(1);
        g.setFill(gradient(0, horizon, Color.web("#07021a"), Color.web("#2b0a52"), Color.web("#8a1c7c")));
        g.fillRect(0, 0, w, horizon);
        drawStars(g);
        drawSun(g);
        drawSkyline(g);
        drawGrid(g);
    }

    private static LinearGradient gradient(double from, double to, Color... colors) {
        Stop[] stops = new Stop[colors.length];
        for (int i = 0; i < colors.length; i++) stops[i] = new Stop(i / (colors.length - 1.0), colors[i]);
        return new LinearGradient(0, from, 0, to, false, CycleMethod.NO_CYCLE, stops);
    }

    private void drawStars(GraphicsContext g) {
        g.setFill(Color.WHITE);
        for (double[] star : stars) {
            g.setGlobalAlpha(0.25 + 0.55 * Math.abs(Math.sin(time * 0.8 + star[2])));
            g.fillRect(star[0], star[1], 2, 2);
        }
        g.setGlobalAlpha(1);
    }

    private void drawSun(GraphicsContext g) {
        double r = 205;
        double cx = w / 2;
        double cy = horizon - 120;
        for (int i = 6; i > 0; i--) {
            g.setGlobalAlpha(0.045);
            g.setFill(Neon.PINK);
            double glow = r + i * 16;
            g.fillOval(cx - glow, cy - glow, glow * 2, glow * 2);
        }
        g.setGlobalAlpha(1);

        // Sonne aus Streifen, nach unten hin mit wachsenden, langsam wandernden Lücken
        g.setFill(gradient(cy - r, cy + r, Color.web("#ffe95c"), Color.web("#ff8a3c"), Color.web("#ff2d95")));
        double drift = (time * 7) % 26;
        for (double y = -r; y < r; y += 1) {
            double depth = (y + r * 0.1) / r;
            double phase = ((y - drift) % 26 + 26) % 26;
            if (depth > 0 && phase < depth * 15) continue;
            double half = Math.sqrt(r * r - y * y);
            g.fillRect(cx - half, cy + y, half * 2, 1.6);
        }
    }

    private void drawSkyline(GraphicsContext g) {
        Random windows = new Random(windowSeed);
        for (double[] tower : towers) {
            double top = horizon - tower[2];
            g.setFill(Color.web("#12052b"));
            g.fillRect(tower[0], top, tower[1], tower[2]);
            g.setStroke(Color.web("#7a2bd6"));
            g.setLineWidth(1);
            g.strokeLine(tower[0], top, tower[0] + tower[1], top);
            for (double y = top + 7; y < horizon - 6; y += 9) {
                for (double x = tower[0] + 5; x < tower[0] + tower[1] - 6; x += 8) {
                    double lit = windows.nextDouble();
                    if (lit > 0.34) continue;
                    g.setFill(lit < 0.12 ? Neon.CYAN : lit < 0.24 ? Neon.PINK : Neon.YELLOW);
                    g.setGlobalAlpha(0.35 + 0.45 * Math.abs(Math.sin(time * 0.5 + lit * 90)));
                    g.fillRect(x, y, 3, 3);
                }
            }
            g.setGlobalAlpha(1);
        }
    }

    private void drawGrid(GraphicsContext g) {
        g.setFill(gradient(horizon, h, Color.web("#3a0b5e"), Color.web("#0a0320")));
        g.fillRect(0, horizon, w, h - horizon);
        double depth = h - horizon;

        for (int pass = 0; pass < 2; pass++) {
            g.setStroke(pass == 0 ? Neon.PINK : Color.web("#ff8fe0"));
            g.setLineWidth(pass == 0 ? 6 : 1.6);
            double strength = pass == 0 ? 0.18 : 0.85;
            for (int i = -26; i <= 26; i++) {
                g.setGlobalAlpha(strength * 0.7);
                g.strokeLine(w / 2 + i * 34, horizon, w / 2 + i * 240, h);
            }
            double offset = (time * 0.55) % 1;
            for (int i = 0; i < 16; i++) {
                double t = (i + offset) / 16;
                g.setGlobalAlpha(strength * Math.min(1, t * 3));
                double y = horizon + depth * t * t * t;
                g.strokeLine(0, y, w, y);
            }
        }
        g.setGlobalAlpha(1);
        g.setStroke(Color.web("#ffc2f0"));
        g.setLineWidth(2);
        g.strokeLine(0, horizon, w, horizon);
    }
}

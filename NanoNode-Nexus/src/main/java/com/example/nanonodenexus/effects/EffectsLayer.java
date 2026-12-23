package com.example.nanonodenexus.effects;

import com.example.nanonodenexus.Game;
import com.example.nanonodenexus.ui.Neon;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.TextAlignment;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Zeichnet alle kurzlebigen Effekte auf eine einzige Leinwand: Partikel, Strahlen, Ringe, Zahlen.
 * Bewusst ohne BlendMode.ADD: JavaFX kopiert dafür bei jedem Zeichenbefehl die ganze Leinwand um.
 */
public class EffectsLayer {

    private static final int MAX_PARTICLES = 900;

    private final Canvas canvas = new Canvas(Game.FIELD, Game.FIELD);
    private final List<Particle> particles = new ArrayList<>();
    private final List<Shape> shapes = new ArrayList<>();
    private final List<Label> labels = new ArrayList<>();
    private double shake;
    private boolean dirty;

    public EffectsLayer() {
        canvas.setMouseTransparent(true);
    }

    public Canvas getNode() {
        return canvas;
    }

    // --- Auslöser ---

    public void burst(double x, double y, Color color, int count, double speed, double life, double size) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < count && particles.size() < MAX_PARTICLES; i++) {
            double angle = random.nextDouble(Math.PI * 2);
            double v = speed * random.nextDouble(0.2, 1);
            particles.add(new Particle(x, y, Math.cos(angle) * v, Math.sin(angle) * v,
                    life * random.nextDouble(0.5, 1), size * random.nextDouble(0.6, 1.3), color));
        }
    }

    public void trail(double x, double y, Color color, double size) {
        if (particles.size() < MAX_PARTICLES) particles.add(new Particle(x, y, 0, 0, 0.18, size, color));
    }

    public void explosion(double x, double y, Color color, double power) {
        burst(x, y, color, (int) (18 * power), 170 + 30 * power, 0.55 + 0.1 * power, 4 + power * 0.6);
        burst(x, y, Color.WHITE, (int) (7 * power), 110, 0.3, 4);
        glow(x, y, color, 26 + 18 * power, 0.28 + 0.05 * power);
        ring(x, y, 4, 22 + 20 * power, color, 0.35 + 0.05 * power, 2 + power * 0.7);
        if (power > 2) shake(5 * power);
    }

    public void ring(double x, double y, double from, double to, Color color, double life, double width) {
        shapes.add(new Ring(x, y, from, to, color, life, width));
    }

    public void glow(double x, double y, Color color, double radius, double life) {
        shapes.add(new Glow(x, y, radius, color, life));
    }

    public void beam(double x1, double y1, double x2, double y2, Color color, double width, double life) {
        shapes.add(new Line(new double[]{x1, x2}, new double[]{y1, y2}, color, width, life));
    }

    /** Gezackter Blitz zwischen zwei Punkten. */
    public void bolt(double x1, double y1, double x2, double y2, Color color, double width, double life) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double length = Math.hypot(x2 - x1, y2 - y1);
        int points = Math.max(3, (int) (length / 14));
        double[] xs = new double[points];
        double[] ys = new double[points];
        for (int i = 0; i < points; i++) {
            double t = i / (points - 1.0);
            double jitter = i == 0 || i == points - 1 ? 0 : random.nextDouble(-9, 9);
            xs[i] = x1 + (x2 - x1) * t - (y2 - y1) / Math.max(1, length) * jitter;
            ys[i] = y1 + (y2 - y1) * t + (x2 - x1) / Math.max(1, length) * jitter;
        }
        shapes.add(new Line(xs, ys, color, width, life));
    }

    public void text(double x, double y, String text, Color color, double size) {
        labels.add(new Label(x + ThreadLocalRandom.current().nextDouble(-6, 6), y, text, color, size));
    }

    public void shake(double power) {
        shake = Math.max(shake, Math.min(power, 18));
    }

    /** Aktueller Ausschlag der Kamera in Pixeln. */
    public double getShake() {
        return shake;
    }

    // --- Zeichnen ---

    public void update(double tpf) {
        shake = shake < 0.4 ? 0 : shake * Math.pow(0.02, tpf);
        boolean empty = particles.isEmpty() && shapes.isEmpty() && labels.isEmpty();
        if (empty && !dirty) return;
        dirty = !empty;

        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setGlobalAlpha(1);
        g.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());

        shapes.removeIf(s -> (s.age += tpf) >= s.life);
        for (Shape s : shapes) s.draw(g, 1 - s.age / s.life);

        particles.removeIf(p -> (p.age += tpf) >= p.life);
        double drag = Math.pow(0.08, tpf);
        for (Particle p : particles) {
            p.x += p.vx * tpf;
            p.y += p.vy * tpf;
            p.vx *= drag;
            p.vy *= drag;
            double left = 1 - p.age / p.life;
            double size = p.size * (0.4 + 0.6 * left);
            g.setGlobalAlpha(left);
            g.setFill(p.color);
            g.fillRect(p.x - size / 2, p.y - size / 2, size, size);
        }

        g.setTextAlign(TextAlignment.CENTER);
        labels.removeIf(l -> (l.age += tpf) >= Label.LIFE);
        for (Label l : labels) {
            double t = l.age / Label.LIFE;
            double x = Math.clamp(l.x, 50, Game.FIELD - 50);
            double y = Math.max(22, l.y - 26 * t);
            g.setGlobalAlpha(Math.min(1, 2.5 * (1 - t)));
            g.setFont(Neon.text(l.size));
            g.setFill(Color.rgb(8, 2, 20, 0.9));
            g.fillText(l.text, x + 1.5, y + 1.5);
            g.setFill(l.color);
            g.fillText(l.text, x, y);
        }
        g.setGlobalAlpha(1);
    }

    private static class Particle {
        double x, y, vx, vy, age;
        final double life, size;
        final Color color;

        Particle(double x, double y, double vx, double vy, double life, double size, Color color) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.life = life;
            this.size = size;
            this.color = color;
        }
    }

    private static class Label {
        static final double LIFE = 0.95;
        final double x, y, size;
        final String text;
        final Color color;
        double age;

        Label(double x, double y, String text, Color color, double size) {
            this.x = x;
            this.y = y;
            this.text = text;
            this.color = color;
            this.size = size;
        }
    }

    private abstract static class Shape {
        final Color color;
        final double life;
        double age;

        Shape(Color color, double life) {
            this.color = color;
            this.life = life;
        }

        /** @param left Anteil der Restlebenszeit, 1 bis 0 */
        abstract void draw(GraphicsContext g, double left);
    }

    private static class Ring extends Shape {
        final double x, y, from, to, width;

        Ring(double x, double y, double from, double to, Color color, double life, double width) {
            super(color, life);
            this.x = x;
            this.y = y;
            this.from = from;
            this.to = to;
            this.width = width;
        }

        @Override
        void draw(GraphicsContext g, double left) {
            double r = from + (to - from) * (1 - left * left);
            g.setStroke(color);
            g.setGlobalAlpha(left * 0.25);
            g.setLineWidth(width * 4);
            g.strokeOval(x - r, y - r, r * 2, r * 2);
            g.setGlobalAlpha(left);
            g.setLineWidth(Math.max(1, width * left));
            g.strokeOval(x - r, y - r, r * 2, r * 2);
        }
    }

    private static class Glow extends Shape {
        final double x, y, radius;

        Glow(double x, double y, double radius, Color color, double life) {
            super(color, life);
            this.x = x;
            this.y = y;
            this.radius = radius;
        }

        @Override
        void draw(GraphicsContext g, double left) {
            g.setFill(color);
            for (int i = 1; i <= 4; i++) {
                double r = radius * i / 4 * (0.6 + 0.4 * left);
                g.setGlobalAlpha(left * 0.22);
                g.fillOval(x - r, y - r, r * 2, r * 2);
            }
        }
    }

    private static class Line extends Shape {
        final double[] xs, ys;
        final double width;

        Line(double[] xs, double[] ys, Color color, double width, double life) {
            super(color, life);
            this.xs = xs;
            this.ys = ys;
            this.width = width;
        }

        @Override
        void draw(GraphicsContext g, double left) {
            g.setLineCap(StrokeLineCap.ROUND);
            g.setStroke(color);
            g.setGlobalAlpha(left * 0.25);
            g.setLineWidth(width * 3.5);
            g.strokePolyline(xs, ys, xs.length);
            g.setGlobalAlpha(left);
            g.setLineWidth(Math.max(1, width * left));
            g.strokePolyline(xs, ys, xs.length);
            g.setStroke(Color.WHITE);
            g.setLineWidth(Math.max(0.6, width * left * 0.4));
            g.strokePolyline(xs, ys, xs.length);
        }
    }
}

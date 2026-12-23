package com.example.nanonodenexus.Components;

import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.entity.component.Component;
import com.example.nanonodenexus.*;
import com.example.nanonodenexus.audio.AudioManager;
import com.example.nanonodenexus.effects.EffectsLayer;
import javafx.geometry.Point2D;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/** Mörsergranate: fliegt im Bogen zum Ziel und verletzt alles im Radius. */
public class ShellComponent extends Component {

    private static final double FLIGHT_TIME = 0.65;

    private final Point2D start;
    private final Entity target;
    private final int damage;
    private final double radius;
    private final Color color;
    private final boolean chilling;
    private Point2D goal;
    private double time;

    public ShellComponent(Point2D start, Entity target, int damage, double radius, Color color, boolean chilling) {
        this.start = start;
        this.target = target;
        this.damage = damage;
        this.radius = radius;
        this.color = color;
        this.chilling = chilling;
        this.goal = target.getCenter();
    }

    @Override
    public void onAdded() {
        entity.setPosition(start);
        Circle ball = new Circle(6, Color.WHITE);
        ball.setStroke(color);
        ball.setStrokeWidth(3);
        entity.getViewComponent().addChild(ball);
    }

    @Override
    public void onUpdate(double tpf) {
        time += tpf;
        if (target.isActive()) goal = target.getCenter();
        double t = Math.min(1, time / FLIGHT_TIME);
        Point2D ground = start.interpolate(goal, t);
        entity.setPosition(ground.subtract(0, Math.sin(t * Math.PI) * 60));

        MainApp app = FXGL.getAppCast();
        app.getEffects().trail(entity.getX(), entity.getY(), color, 5);
        if (t >= 1) {
            entity.removeFromWorld();
            explode(app.getGame(), app.getEffects());
        }
    }

    private void explode(Game game, EffectsLayer effects) {
        effects.explosion(goal.getX(), goal.getY(), color, 1.8);
        effects.ring(goal.getX(), goal.getY(), 6, radius, color, 0.35, 4);
        effects.shake(2.5);
        AudioManager.play("explode");
        for (Enemy enemy : game.getEnemies()) {
            if (!enemy.isTargetable() || enemy.getCenter().distance(goal) > radius) continue;
            if (chilling) enemy.slow(0.6, 2);
            enemy.hit(damage);
        }
        if (game.isBaseVisible() && game.getEnemyBase().getCenter().distance(goal) <= radius) game.getEnemyBase().takeDamage(damage);
    }
}

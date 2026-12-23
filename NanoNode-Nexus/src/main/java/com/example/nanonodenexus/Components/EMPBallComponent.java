package com.example.nanonodenexus.Components;

import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.entity.component.Component;
import com.example.nanonodenexus.Enemy;
import com.example.nanonodenexus.Entity;
import com.example.nanonodenexus.Game;
import com.example.nanonodenexus.MainApp;
import com.example.nanonodenexus.audio.AudioManager;
import javafx.geometry.Point2D;
import javafx.scene.paint.Color;

/** Zielsuchendes EMP-Geschoss. */
public class EMPBallComponent extends Component {

    private static final Color COLOR = Color.web("#ff9ad0");

    private final Point2D initPoint;
    private final Entity target;
    private final int damage;
    private final double speed;
    private final boolean arcing;

    public EMPBallComponent(Point2D initPoint, Entity target, int damage, double speed, boolean arcing) {
        this.initPoint = initPoint;
        this.target = target;
        this.damage = damage;
        this.speed = speed;
        this.arcing = arcing;
    }

    @Override
    public void onAdded() {
        entity.setPosition(initPoint);
    }

    @Override
    public void onUpdate(double tpf) {
        if (!target.isActive()) {
            entity.removeFromWorld();
            return;
        }
        Point2D position = entity.getPosition();
        Point2D goal = target.getCenter();
        FXGL.<MainApp>getAppCast().getEffects().trail(position.getX(), position.getY(), COLOR, 4);

        if (position.distance(goal) <= speed * tpf + 6) {
            entity.removeFromWorld();
            onTargetHit(goal);
            return;
        }
        entity.translate(goal.subtract(position).normalize().multiply(speed * tpf));
    }

    private void onTargetHit(Point2D at) {
        MainApp app = FXGL.getAppCast();
        app.getEffects().burst(at.getX(), at.getY(), COLOR, 5, 110, 0.25, 3);
        AudioManager.play("hit");
        if (arcing) arc(app, at);
        if (target instanceof Enemy enemy) enemy.hit(damage);
        else target.takeDamage(damage);
    }

    /** Kombo mit einer Tesla-Spule: die Hälfte des Schadens springt auf den nächsten Bot über. */
    private void arc(MainApp app, Point2D at) {
        Enemy second = app.getGame().nearestEnemy(at, 2 * Game.CELL, target);
        if (second == null) return;
        Point2D to = second.getCenter();
        app.getEffects().bolt(at.getX(), at.getY(), to.getX(), to.getY(), COLOR, 2, 0.18);
        second.hit(damage / 2);
    }
}

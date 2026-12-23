package com.example.nanonodenexus.Components;

import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.entity.component.Component;
import com.example.nanonodenexus.Entity;
import com.example.nanonodenexus.Game;
import com.example.nanonodenexus.MainApp;
import com.example.nanonodenexus.audio.AudioManager;
import com.example.nanonodenexus.towers.DroneBay;
import javafx.geometry.Point2D;

/** Jagddrohne: kreist um ihre Bay und fliegt Angriffe auf Bots in deren Reichweite. */
public class WingmanComponent extends Component {

    private static final double SPEED = 230;
    private static final double FIRE_RANGE = 1.6 * Game.CELL;

    private final DroneBay bay;
    private final int index;
    private double angle;
    private double cooldown;

    public WingmanComponent(DroneBay bay, int index) {
        this.bay = bay;
        this.index = index;
        this.angle = index * 2.1;
    }

    @Override
    public void onAdded() {
        entity.setPosition(bay.getEntity().getPosition());
    }

    @Override
    public void onUpdate(double tpf) {
        if (!bay.isActive()) {
            entity.removeFromWorld();
            return;
        }
        if (index >= bay.getDroneCount()) {
            bay.onDroneRemoved();
            entity.removeFromWorld();
            return;
        }

        angle += tpf * 2.4;
        cooldown -= tpf;
        Entity target = bay.isWorking() ? bay.getDroneTarget(index) : null;
        Point2D center = (target != null ? target : bay).getCenter();
        double radius = target != null ? 40 : 30;
        Point2D goal = center.add(Math.cos(angle) * radius - Game.CELL / 2.0, Math.sin(angle) * radius * 0.7 - Game.CELL / 2.0 - 8);
        Point2D way = goal.subtract(entity.getPosition());
        entity.translate(way.magnitude() <= SPEED * tpf ? way : way.normalize().multiply(SPEED * tpf));

        if (target != null && cooldown <= 0) shoot(target);
    }

    private void shoot(Entity target) {
        Point2D from = entity.getPosition().add(Game.CELL / 2.0, Game.CELL / 2.0);
        Point2D to = target.getCenter();
        if (from.distance(to) > FIRE_RANGE) return;
        cooldown = bay.getInterval();
        FXGL.<MainApp>getAppCast().getEffects().beam(from.getX(), from.getY(), to.getX(), to.getY(), bay.getColor(), 2, 0.12);
        AudioManager.play("hit");
        DroneBay.shoot(target, bay.getDamage());
    }
}

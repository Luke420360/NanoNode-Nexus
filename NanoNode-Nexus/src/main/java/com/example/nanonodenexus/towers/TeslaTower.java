package com.example.nanonodenexus.towers;

import com.example.nanonodenexus.*;
import com.example.nanonodenexus.audio.AudioManager;
import javafx.geometry.Point2D;

import java.util.HashSet;
import java.util.Set;

/** Blitz, der auf weitere Gegner überspringt. Jede Stufe bringt zwei Sprünge mehr. */
public class TeslaTower extends DefenseTower {

    private static final double JUMP_RANGE = 2.2 * Game.CELL;

    public TeslaTower(Point cell) {
        super(TowerType.TESLA, cell);
    }

    @Override
    protected boolean fire() {
        Entity target = findTarget();
        if (target == null) return false;

        Set<Entity> struck = new HashSet<>();
        Point2D from = getMuzzle();
        double damage = getDamage();
        int jumps = 2 * getLevel() + (has(Synergy.CONDUCTOR) ? 2 : 0);

        for (int i = 0; i <= jumps && target != null; i++) {
            Point2D to = target.getCenter();
            effects().bolt(from.getX(), from.getY(), to.getX(), to.getY(), getColor(), 3, 0.22);
            struck.add(target);
            Entity next = nearestUnstruck(to, struck);
            damage(target, (int) damage);
            damage *= 0.8;
            from = to;
            target = next;
        }
        AudioManager.play("shoot_tesla");
        return true;
    }

    private Entity nearestUnstruck(Point2D from, Set<Entity> struck) {
        Enemy best = null;
        for (Enemy enemy : game().getEnemies()) {
            if (struck.contains(enemy) || !enemy.isTargetable() || !game().isVisible(enemy.getCell())) continue;
            double distance = enemy.getCenter().distance(from);
            if (distance <= JUMP_RANGE && (best == null || distance < best.getCenter().distance(from))) best = enemy;
        }
        return best;
    }
}

package com.example.nanonodenexus.towers;

import com.example.nanonodenexus.*;
import com.example.nanonodenexus.audio.AudioManager;
import javafx.geometry.Point2D;

/** Durchschlägt Panzerung und trifft alles auf der Schusslinie. */
public class RailTower extends DefenseTower {

    public RailTower(Point cell) {
        super(TowerType.RAIL, cell);
    }

    @Override
    protected boolean fire() {
        Entity target = findTarget();
        if (target == null) return false;

        Point2D from = getMuzzle();
        Point2D direction = target.getCenter().subtract(from).normalize();
        double length = getRange() + Game.CELL / 2.0;
        Point2D to = from.add(direction.multiply(length));

        for (Enemy enemy : game().getEnemies()) {
            if (enemy == target || !enemy.isTargetable() || !game().isVisible(enemy.getCell())) continue;
            Point2D rel = enemy.getCenter().subtract(from);
            double along = rel.dotProduct(direction);
            double aside = Math.abs(rel.getX() * direction.getY() - rel.getY() * direction.getX());
            if (along > 0 && along < length && aside < 18) enemy.takeDamage(damageTo(enemy));
        }

        Point2D hit = target.getCenter();
        effects().beam(from.getX(), from.getY(), to.getX(), to.getY(), getColor(), 7, 0.35);
        effects().burst(hit.getX(), hit.getY(), getColor(), 12, 170, 0.4, 4);
        target.takeDamage(damageTo(target));
        AudioManager.play("shoot_rail");
        return true;
    }

    private int damageTo(Entity target) {
        boolean shatters = has(Synergy.SHATTER) && target instanceof Enemy enemy && enemy.isChilled();
        return shatters ? getDamage() * 8 / 5 : getDamage();
    }
}

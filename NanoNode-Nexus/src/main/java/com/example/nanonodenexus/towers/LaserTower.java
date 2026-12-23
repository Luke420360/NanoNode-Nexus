package com.example.nanonodenexus.towers;

import com.example.nanonodenexus.*;
import com.example.nanonodenexus.audio.AudioManager;
import javafx.geometry.Point2D;

/** Dauerstrahl, der sich auf einem Ziel bis auf vierfachen Schaden aufheizt. Panzerung hilft nicht dagegen. */
public class LaserTower extends DefenseTower {

    private static final double HEAT_PER_SHOT = 0.07;

    private Entity target;
    private double heat;

    public LaserTower(Point cell) {
        super(TowerType.LASER, cell);
    }

    @Override
    protected boolean fire() {
        // Beim Ziel bleiben, solange es geht. Vom Nexus lässt der Strahl aber für jeden Bot ab.
        if (!(target instanceof Enemy) || !canHit(target)) {
            Entity next = findTarget();
            if (next != target) heat = 0;
            target = next;
        }
        if (target == null) return false;

        heat = Math.min(1, heat + HEAT_PER_SHOT * (has(Synergy.FOCUS) ? 2 : 1));
        Point2D from = getMuzzle();
        Point2D to = target.getCenter();
        effects().beam(from.getX(), from.getY(), to.getX(), to.getY(), getColor(), 2 + 5 * heat, 0.24);
        if (heat > 0.6) effects().burst(to.getX(), to.getY(), getColor(), 2, 90, 0.25, 3);
        AudioManager.play("laser");
        target.takeDamage((int) (getDamage() * (1 + 3 * heat)));
        return true;
    }
}

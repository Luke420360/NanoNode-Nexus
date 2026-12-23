package com.example.nanonodenexus.towers;

import com.example.nanonodenexus.*;
import com.example.nanonodenexus.audio.AudioManager;
import javafx.geometry.Point2D;

import java.util.List;

/** Verlangsamt und verletzt alles in Reichweite. Den Nexus greift er nicht an. */
public class CryoTower extends DefenseTower {

    private static final double[] SLOW = {0.6, 0.5, 0.4};

    public CryoTower(Point cell) {
        super(TowerType.CRYO, cell);
    }

    @Override
    protected boolean fire() {
        List<Enemy> targets = enemiesInRange();
        if (targets.isEmpty()) return false;

        Point2D c = getCenter();
        effects().ring(c.getX(), c.getY(), 8, getRange(), getColor(), 0.55, 3);
        for (Enemy enemy : targets) {
            enemy.slow(SLOW[getLevel() - 1], 1.6);
            damage(enemy, getDamage());
        }
        AudioManager.play("shoot_cryo");
        return true;
    }
}

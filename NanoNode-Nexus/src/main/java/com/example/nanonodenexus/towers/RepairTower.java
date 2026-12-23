package com.example.nanonodenexus.towers;

import com.example.nanonodenexus.*;
import javafx.geometry.Point2D;

/** Repariert Türme und den Operator in Reichweite. */
public class RepairTower extends DefenseTower {

    public RepairTower(Point cell) {
        super(TowerType.REPAIR, cell);
    }

    @Override
    protected boolean fire() {
        boolean repaired = false;
        for (DefenseTower tower : game().getTowers()) repaired |= repair(tower);
        repaired |= repair(game().getPlayer());
        if (!repaired) return false;

        Point2D c = getCenter();
        effects().ring(c.getX(), c.getY(), 6, getRange(), getColor(), 0.7, 2);
        return true;
    }

    private boolean repair(Entity ally) {
        if (ally == null || !ally.isActive() || ally.getHp() == ally.getMaxHp() || distanceTo(ally) > getRange()) return false;
        ally.heal(getDamage());
        Point2D from = getMuzzle();
        Point2D to = ally.getCenter();
        effects().beam(from.getX(), from.getY(), to.getX(), to.getY(), getColor(), 2, 0.3);
        return true;
    }
}

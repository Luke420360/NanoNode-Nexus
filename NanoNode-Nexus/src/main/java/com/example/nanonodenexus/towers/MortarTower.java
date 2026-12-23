package com.example.nanonodenexus.towers;

import com.example.nanonodenexus.*;
import com.example.nanonodenexus.audio.AudioManager;

/** Verschießt langsame Granaten mit großem Explosionsradius. */
public class MortarTower extends DefenseTower {

    public MortarTower(Point cell) {
        super(TowerType.MORTAR, cell);
    }

    @Override
    protected boolean fire() {
        Entity target = findTarget();
        if (target == null) return false;
        double radius = (1.1 + 0.2 * getLevel()) * Game.CELL;
        NNNFactory.spawnShell(getMuzzle(), target, getDamage(), radius, getColor(), has(Synergy.FROST));
        effects().glow(getMuzzle().getX(), getMuzzle().getY(), getColor(), 26, 0.2);
        AudioManager.play("shoot_mortar");
        return true;
    }
}

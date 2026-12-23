package com.example.nanonodenexus;

import com.example.nanonodenexus.audio.AudioManager;
import javafx.geometry.Point2D;

/** EMP-Turm: schneller Allrounder, ab Stufe 3 mit Doppelschuss. */
public class DefenseTowerSimple extends DefenseTower {

    protected DefenseTowerSimple(Point cell) {
        super(TowerType.EMP, cell);
    }

    @Override
    protected boolean fire() {
        Entity target = findTarget();
        if (target == null) return false;

        Point2D muzzle = getMuzzle();
        if (getLevel() == MAX_LEVEL) {
            NNNFactory.spawnEmpBall(muzzle.add(-6, 0), target, getDamage() * 3 / 5, has(Synergy.ARC));
            NNNFactory.spawnEmpBall(muzzle.add(6, 0), target, getDamage() * 3 / 5, has(Synergy.ARC));
        } else {
            NNNFactory.spawnEmpBall(muzzle, target, getDamage(), has(Synergy.ARC));
        }
        effects().glow(muzzle.getX(), muzzle.getY(), getColor(), 16, 0.12);
        AudioManager.play("shoot_emp");
        return true;
    }
}

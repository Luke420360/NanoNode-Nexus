package com.example.nanonodenexus.bosses;

import com.example.nanonodenexus.EnemyType;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.geometry.Point2D;

/** Schützt sein Gefolge mit Schilden und friert Türme ein. */
public class Warden extends Boss {

    private boolean frost;

    public Warden(EnemyType type, Point2D start, double hpScale, SpriteView view) {
        super(type, start, hpScale, view);
    }

    @Override
    protected double useTrick(int phase) {
        frost = !frost;
        if (frost) freezeTowers(1 + phase, 2.5);
        else shieldBots(3, 0.4);
        return 4.5 - 0.5 * phase;
    }

    @Override
    protected void onPhase(int phase) {
        setShield(getMaxHp() / 10);
    }
}

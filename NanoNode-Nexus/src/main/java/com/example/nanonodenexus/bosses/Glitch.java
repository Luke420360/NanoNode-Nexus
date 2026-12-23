package com.example.nanonodenexus.bosses;

import com.example.nanonodenexus.EnemyType;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.geometry.Point2D;

/** Vex als Zerrbild: springt voraus und hetzt Türme aufeinander. */
public class Glitch extends Boss {

    private boolean jump;

    public Glitch(EnemyType type, Point2D start, double hpScale, SpriteView view) {
        super(type, start, hpScale, view);
    }

    @Override
    protected double useTrick(int phase) {
        jump = !jump;
        if (jump) jumpAhead(1 + phase);
        else hackTower(4 + phase);
        return 4.5 - 0.5 * phase;
    }

    @Override
    protected void onPhase(int phase) {
        summon(EnemyType.PHANTOM, 2);
    }
}

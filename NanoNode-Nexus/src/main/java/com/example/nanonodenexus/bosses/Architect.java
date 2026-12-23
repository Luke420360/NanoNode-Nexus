package com.example.nanonodenexus.bosses;

import com.example.nanonodenexus.EnemyType;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.geometry.Point2D;

/** Baut das Labyrinth um, während alle darin unterwegs sind. */
public class Architect extends Boss {

    public Architect(EnemyType type, Point2D start, double hpScale, SpriteView view) {
        super(type, start, hpScale, view);
    }

    @Override
    protected double useTrick(int phase) {
        rebuildWalls(4 + 2 * phase);
        return 8 - phase;
    }

    @Override
    protected void onPhase(int phase) {
        summon(EnemyType.TANK, phase - 1);
    }
}

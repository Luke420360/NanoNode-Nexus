package com.example.nanonodenexus.bosses;

import com.example.nanonodenexus.EnemyType;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.geometry.Point2D;

/** Brutmutter, die ständig Schwärmlinge wirft. */
public class Hive extends Boss {

    public Hive(EnemyType type, Point2D start, double hpScale, SpriteView view) {
        super(type, start, hpScale, view);
    }

    @Override
    protected double useTrick(int phase) {
        summon(EnemyType.SWARM, 1 + phase);
        return 5;
    }

    @Override
    protected void onPhase(int phase) {
        summon(EnemyType.SPLITTER, phase - 1);
    }
}

package com.example.nanonodenexus.bosses;

import com.example.nanonodenexus.EnemyType;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.geometry.Point2D;

/** Stampft Türme aus und wird mit jeder Phase schneller. */
public class Titan extends Boss {

    public Titan(EnemyType type, Point2D start, double hpScale, SpriteView view) {
        super(type, start, hpScale, view);
    }

    @Override
    protected double useTrick(int phase) {
        stomp(2.6, 2.5);
        return 8 - phase;
    }

    @Override
    protected double getSpeedFactor() {
        return 1 + 0.2 * Math.max(0, getPhase() - 1);
    }
}

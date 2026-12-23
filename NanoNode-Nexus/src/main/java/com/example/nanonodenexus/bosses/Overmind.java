package com.example.nanonodenexus.bosses;

import com.example.nanonodenexus.EnemyType;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.geometry.Point2D;

/** NEURA selbst. Jede Phase borgt sich die Tricks anderer Wächter, die Reihenfolge ist immer dieselbe. */
public class Overmind extends Boss {

    private int turn;

    public Overmind(EnemyType type, Point2D start, double hpScale, SpriteView view) {
        super(type, start, hpScale, view);
    }

    @Override
    protected double useTrick(int phase) {
        turn++;
        switch (phase) {
            case 1 -> {
                if (turn % 2 == 0) stomp(3, 2);
                else summon(EnemyType.DRONE, 3);
            }
            case 2 -> {
                if (turn % 3 == 0) shieldBots(4, 0.4);
                else if (turn % 3 == 1) summon(EnemyType.SWARM, 4);
                else hackTower(5);
            }
            default -> {
                if (turn % 3 == 0) rebuildWalls(8);
                else if (turn % 3 == 1) freezeTowers(4, 2.5);
                else summon(EnemyType.PHANTOM, 2);
            }
        }
        return 5;
    }

    @Override
    protected void onPhase(int phase) {
        summon(EnemyType.TANK, 2);
    }
}

package com.example.nanonodenexus.towers;

import com.example.nanonodenexus.*;

/** Schießt nicht selbst, sondern hält einen kleinen Schwarm Jagddrohnen in der Luft. */
public class DroneBay extends DefenseTower {

    private int launched;

    public DroneBay(Point cell) {
        super(TowerType.BAY, cell);
    }

    /** Drohnen je Ausbaustufe, dazu eine durch die Kombo mit einem EMP-Turm. */
    public int getDroneCount() {
        return 1 + getLevel() + (has(Synergy.WINGMEN) ? 1 : 0);
    }

    @Override
    protected boolean fire() {
        if (launched >= getDroneCount()) return false;
        NNNFactory.spawnWingman(this, launched++);
        return true;
    }

    /** Eine Drohne ist gelandet, weil es weniger geworden sind. */
    public void onDroneRemoved() {
        launched--;
    }

    /** Ziel für eine Drohne; sie verteilen sich auf die nächsten Bots. */
    public Entity getDroneTarget(int index) {
        var enemies = enemiesInRange();
        if (enemies.isEmpty()) return findTarget();
        return enemies.stream().sorted(java.util.Comparator.comparingInt(Enemy::getRemainingCells)).toList().get(index % enemies.size());
    }

    public static void shoot(Entity target, int damage) {
        damage(target, damage);
    }
}

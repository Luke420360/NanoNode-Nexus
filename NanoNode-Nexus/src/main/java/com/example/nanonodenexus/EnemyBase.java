package com.example.nanonodenexus;

import com.example.nanonodenexus.audio.AudioManager;
import com.example.nanonodenexus.data.EnemyBaseData;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.geometry.Point2D;
import javafx.scene.paint.Color;

/** Der feindliche Nexus: erzeugt Wellen, wehrt sich gegen nahe Türme und muss fallen. */
public class EnemyBase extends Base {

    private static final Color COLOR = Color.web("#ff3c8c");

    private final EnemyBaseData data;
    private final SpriteView view;
    private double zapTimer;
    private double sinceHit = 10;
    private double regeneration;
    private boolean alarmed;

    protected EnemyBase(EnemyBaseData data, Point cell, int maxHp, SpriteView view) {
        super(cell, maxHp, EntityType.ENEMY_BASE);
        this.data = data;
        this.view = view;
        this.zapTimer = data.interval();
    }

    /** Beim Laden eines Spielstands soll der Alarm nicht noch einmal auslösen. */
    public void setAlarmed(boolean alarmed) {
        this.alarmed = alarmed;
    }

    public boolean isAlarmed() {
        return alarmed;
    }

    @Override
    public void onUpdate(double tpf) {
        if (!isActive) return;
        view.update(tpf);

        sinceHit += tpf;
        if (sinceHit > 6) {
            regeneration += getMaxHp() * 0.004 * tpf;
            heal((int) regeneration);
            regeneration -= (int) regeneration;
        }

        zapTimer -= tpf;
        if (zapTimer <= 0) zapNearestTower();
    }

    private void zapNearestTower() {
        DefenseTower nearest = null;
        for (DefenseTower tower : game().getTowers()) {
            if (distanceTo(tower) > data.range() * Game.CELL) continue;
            if (nearest == null || distanceTo(tower) < distanceTo(nearest)) nearest = tower;
        }
        if (nearest == null) {
            zapTimer = 0.5;
            return;
        }
        zapTimer = data.interval();
        Point2D from = getCenter();
        Point2D to = nearest.getCenter();
        effects().bolt(from.getX(), from.getY(), to.getX(), to.getY(), COLOR, 4, 0.4);
        effects().burst(to.getX(), to.getY(), COLOR, 12, 130, 0.4, 4);
        AudioManager.play("shoot_tesla");
        nearest.takeDamage(data.damage() + 8 * game().getLevel());
    }

    @Override
    protected void onDamaged(int damage) {
        view.flash();
        sinceHit = 0;
        if (!alarmed && getHp() > 0 && getHpRatio() < 0.5) {
            alarmed = true;
            game().onBaseAlarm();
        }
    }

    @Override
    public Color getColor() {
        return COLOR;
    }

    @Override
    protected void onDeath() {
        Point2D c = getCenter();
        effects().explosion(c.getX(), c.getY(), COLOR, 5);
        effects().explosion(c.getX(), c.getY(), Color.web("#ffd746"), 3);
        AudioManager.play("explode_big");
        game().onBaseDestroyed();
    }
}

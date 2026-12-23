package com.example.nanonodenexus;

import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.entity.component.Component;
import com.example.nanonodenexus.effects.EffectsLayer;
import javafx.geometry.Point2D;
import javafx.scene.paint.Color;

/** Basis aller Spielobjekte mit Lebenspunkten. */
public abstract class Entity extends Component {

    protected boolean isActive = true;
    private int hp;
    private int maxHp;
    protected final EntityType entityType;

    protected Entity(int maxHp, EntityType type) {
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.entityType = type;
    }

    protected static Game game() {
        return FXGL.<MainApp>getAppCast().getGame();
    }

    protected static EffectsLayer effects() {
        return FXGL.<MainApp>getAppCast().getEffects();
    }

    /** Mittelpunkt in Weltkoordinaten. */
    public Point2D getCenter() {
        return entity.getPosition().add(Game.CELL / 2.0, Game.CELL / 2.0);
    }

    /** Zelle, in der der Mittelpunkt liegt. */
    public Point getCell() {
        Point2D center = getCenter();
        return new Point((int) (center.getX() / Game.CELL), (int) (center.getY() / Game.CELL));
    }

    public double distanceTo(Entity other) {
        return getCenter().distance(other.getCenter());
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public EntityType getEntityType() {
        return entityType;
    }

    /** Ob Türme dieses Ziel gerade treffen können. */
    public boolean isTargetable() {
        return isActive;
    }

    public int getHp() {
        return hp;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public double getHpRatio() {
        return (double) hp / maxHp;
    }

    public void setHp(int hp, int maxHp) {
        this.maxHp = Math.max(1, maxHp);
        this.hp = Math.max(0, Math.min(hp, this.maxHp));
    }

    public void takeDamage(int damage) {
        if (!isActive || damage <= 0) return;
        hp = Math.max(0, hp - damage);
        onDamaged(damage);
        if (hp == 0) die();
    }

    public void heal(int amount) {
        if (isActive) hp = Math.min(maxHp, hp + amount);
    }

    public void die() {
        if (!isActive) return;
        isActive = false;
        onDeath();
        entity.removeFromWorld();
    }

    /** Farbe für Lebensbalken und Trümmer. */
    public abstract Color getColor();

    protected void onDamaged(int damage) {
    }

    protected abstract void onDeath();
}

package com.example.nanonodenexus;

import com.example.nanonodenexus.audio.AudioManager;
import com.example.nanonodenexus.data.EnemyData;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.geometry.Point2D;
import javafx.scene.paint.Color;

import java.util.concurrent.ThreadLocalRandom;

public class Enemy extends MovableEntity {

    private static final double ATTACK_INTERVAL = 1.4;
    private static final Color HACK_COLOR = Color.web("#5dff8f");
    private static final Color SHIELD_COLOR = Color.web("#5ad2ff");

    private final EnemyType type;
    private final EnemyData data;
    private final SpriteView view;
    private final Point2D start;
    private final Color color;
    private final double hpScale;

    private double attackTimer = 0.5;
    private double healTimer = 2;
    private double phaseClock = ThreadLocalRandom.current().nextDouble(2);
    private double slowTimer;
    private double slowFactor = 1;
    private double stunTimer;
    private double hackTimer;
    private int shield;

    protected Enemy(EnemyType type, Point2D start, double hpScale, SpriteView view) {
        super((int) Math.round(type.data().hp() * hpScale), EntityType.ENEMY);
        this.type = type;
        this.data = type.data();
        this.start = start;
        this.hpScale = hpScale;
        this.view = view;
        this.color = Color.web(data.color());
    }

    @Override
    public void onAdded() {
        entity.setPosition(start);
    }

    public EnemyType getType() {
        return type;
    }

    public EnemyData getData() {
        return data;
    }

    public double getHpScale() {
        return hpScale;
    }

    @Override
    public Color getColor() {
        return color;
    }

    /** Phantome sind zeitweise körperlos und dann nicht zu treffen. */
    public boolean isPhased() {
        return type == EnemyType.PHANTOM && stunTimer <= 0 && phaseClock % 3.4 > 2.2;
    }

    @Override
    public boolean isTargetable() {
        return isActive && !isPhased() && !isHacked();
    }

    public void slow(double factor, double seconds) {
        slowFactor = type.isBoss() ? Math.sqrt(factor) : factor;
        slowTimer = Math.max(slowTimer, seconds);
    }

    public void stun(double seconds) {
        stunTimer = Math.max(stunTimer, type.isBoss() ? seconds * 0.4 : seconds);
    }

    public boolean isChilled() {
        return slowTimer > 0 || stunTimer > 0;
    }

    /** Vex übernimmt den Bot: er kämpft gegen die anderen und zerlegt sich danach selbst. */
    public void hack(double seconds) {
        hackTimer = seconds;
        attackTimer = 0;
        view.setTint(HACK_COLOR);
    }

    public boolean isHacked() {
        return hackTimer > 0;
    }

    /** Schild, das Treffer schluckt. Es stapelt sich nicht. */
    public void setShield(int amount) {
        shield = Math.max(shield, amount);
        view.setShield(true);
    }

    @Override
    public void takeDamage(int damage) {
        int absorbed = Math.min(shield, damage);
        shield -= absorbed;
        if (absorbed > 0 && shield == 0) {
            view.setShield(false);
            effects().ring(getCenter().getX(), getCenter().getY(), 14, 34, SHIELD_COLOR, 0.3, 3);
        }
        super.takeDamage(damage - absorbed);
    }

    /** Schaden abzüglich Panzerung. Panzerbrechende Treffer rufen takeDamage direkt auf. */
    public void hit(int damage) {
        takeDamage(Math.max(1, damage - data.armor()));
    }

    @Override
    public void onUpdate(double tpf) {
        if (!isActive) return;

        attackTimer -= tpf;
        stunTimer -= tpf;
        slowTimer -= tpf;
        if (slowTimer <= 0) slowFactor = 1;
        if (stunTimer <= 0) phaseClock += tpf;

        if (isHacked()) {
            fightForVex(tpf);
            return;
        }

        view.setChilled(slowTimer > 0 || stunTimer > 0);
        view.setGhost(isPhased());
        view.update(stunTimer > 0 ? 0 : tpf * slowFactor);

        if (stunTimer > 0) return;
        act(tpf);
        attackVex();
        walk(tpf * data.moveSpeed() * slowFactor * getSpeedFactor());
    }

    protected double getSpeedFactor() {
        return 1;
    }

    private void fightForVex(double tpf) {
        hackTimer -= tpf;
        view.setChilled(false);
        view.update(tpf);
        if (hackTimer <= 0) {
            Point2D c = getCenter();
            game().damageArea(c, 1.6 * Game.CELL, 90 + data.damage() * 2, this);
            effects().explosion(c.getX(), c.getY(), HACK_COLOR, 2);
            die();
            return;
        }
        if (attackTimer > 0) return;
        Enemy target = game().nearestEnemy(getCenter(), 3 * Game.CELL);
        if (target == null) return;
        attackTimer = 0.5;
        Point2D from = getCenter();
        Point2D to = target.getCenter();
        effects().beam(from.getX(), from.getY(), to.getX(), to.getY(), HACK_COLOR, 3, 0.15);
        view.setFacing(to.getX() - from.getX());
        target.takeDamage(data.damage() * 2 + 12 * game().getLevel());
    }

    /** Bots schlagen im Vorbeigehen nach Vex. */
    private void attackVex() {
        Hacker vex = game().getVex();
        if (attackTimer > 0 || !vex.isActive() || distanceTo(vex) > 0.9 * Game.CELL) return;
        attackTimer = ATTACK_INTERVAL;
        strike(vex);
    }

    @Override
    protected void onMove(Point2D direction) {
        view.setFacing(direction.getX());
    }

    @Override
    protected boolean attackBlocker(int x, int y) {
        Entity blocker = game().getTower(x, y);
        if (blocker == null && x == Player.CELL.x() && y == Player.CELL.y()) blocker = game().getPlayer();
        if (blocker == null || !blocker.isActive()) return false;

        if (attackTimer <= 0) {
            attackTimer = ATTACK_INTERVAL;
            strike(blocker);
        }
        return true;
    }

    private void strike(Entity target) {
        Point2D from = getCenter();
        Point2D to = target.getCenter();
        effects().beam(from.getX(), from.getY(), to.getX(), to.getY(), color, 3, 0.15);
        effects().burst(to.getX(), to.getY(), color, 6, 90, 0.3, 3);
        view.setFacing(to.getX() - from.getX());
        target.takeDamage(data.damage());
    }

    /** Besonderheit des Typs, läuft nur, wenn der Bot nicht betäubt ist. */
    protected void act(double tpf) {
        if (type != EnemyType.MEDIC) return;
        healTimer -= tpf;
        if (healTimer > 0) return;
        healTimer = 1.2;

        boolean healed = false;
        for (Enemy other : game().getEnemies()) {
            if (other == this || other.getHp() == other.getMaxHp() || distanceTo(other) > 2 * Game.CELL) continue;
            other.heal((int) (16 * hpScale));
            healed = true;
        }
        Point2D c = getCenter();
        if (healed) effects().ring(c.getX(), c.getY(), 10, 2 * Game.CELL, color, 0.5, 2);
    }

    @Override
    protected void onDamaged(int damage) {
        view.flash();
    }

    @Override
    protected void onDeath() {
        Point2D c = getCenter();
        boolean boss = type.isBoss();
        effects().explosion(c.getX(), c.getY(), color, boss ? 3 : data.size());
        AudioManager.play(boss ? "explode_big" : "explode");
        game().onEnemyKilled(this);
    }
}

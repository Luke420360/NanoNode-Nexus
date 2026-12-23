package com.example.nanonodenexus;

import com.example.nanonodenexus.audio.AudioManager;
import com.example.nanonodenexus.data.TowerData;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.geometry.Point2D;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Gemeinsames Verhalten aller Türme: Zielsuche, Feuerrate, Ausbau. */
public abstract class DefenseTower extends Base {

    public static final int MAX_LEVEL = 3;
    private static final double[] DAMAGE_FACTOR = {1, 1.65, 2.6};
    private static final double[] UPGRADE_COST = {0.8, 1.3};
    private static final Color HACK_COLOR = Color.web("#ff5adc");

    public enum TargetMode {
        FIRST, NEAREST, STRONGEST;

        public TargetMode next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private final TowerType type;
    private final TowerData data;
    private SpriteView view;
    private TargetMode targetMode = TargetMode.FIRST;
    private int level = 1;
    private int invested;
    private double cooldown = 0.3;
    private double disabledTimer;
    private double hackTimer;
    private final Set<Synergy> synergies = EnumSet.noneOf(Synergy.class);

    protected DefenseTower(TowerType type, Point cell) {
        super(cell, type.data().hp(), EntityType.TOWER);
        this.type = type;
        this.data = type.data();
    }

    /** Einmal feuern. Liefert false, wenn kein Ziel da ist; dann bleibt der Turm schussbereit. */
    protected abstract boolean fire();

    @Override
    public void onAdded() {
        super.onAdded();
        if (getHp() == data.hp()) refreshMaxHp();
    }

    @Override
    public void onUpdate(double tpf) {
        if (!isActive) return;
        view.update(tpf);
        if (disabledTimer > 0) {
            disabledTimer -= tpf;
            view.setGhost(disabledTimer > 0);
            return;
        }
        if (hackTimer > 0) {
            hackTimer -= tpf;
            if (hackTimer <= 0) view.setTint(null);
        }
        cooldown -= tpf;
        if (cooldown <= 0 && (isHacked() ? fireAtAllies() : fire())) cooldown = getInterval();
    }

    public boolean isWorking() {
        return isActive && disabledTimer <= 0 && !isHacked();
    }

    /** Glitch übernimmt den Turm: er schießt so lange auf den nächsten eigenen Turm. */
    public void hack(double seconds) {
        hackTimer = seconds;
        cooldown = 0.6;
        view.setTint(HACK_COLOR);
    }

    public boolean isHacked() {
        return hackTimer > 0;
    }

    private boolean fireAtAllies() {
        DefenseTower victim = null;
        for (DefenseTower tower : game().getTowers()) {
            if (tower == this || distanceTo(tower) > 3 * Game.CELL) continue;
            if (victim == null || distanceTo(tower) < distanceTo(victim)) victim = tower;
        }
        if (victim == null) return false;
        Point2D from = getMuzzle();
        Point2D to = victim.getCenter();
        effects().bolt(from.getX(), from.getY(), to.getX(), to.getY(), HACK_COLOR, 3, 0.25);
        victim.takeDamage((int) (20 + 5 * game().getLevel() * Math.min(1.5, getInterval())));
        return true;
    }

    // --- Kombos ---

    public boolean has(Synergy synergy) {
        return synergies.contains(synergy);
    }

    public Set<Synergy> getSynergies() {
        return synergies;
    }

    void setSynergies(Set<Synergy> active) {
        synergies.clear();
        synergies.addAll(active);
    }

    @Override
    public void takeDamage(int damage) {
        super.takeDamage(has(Synergy.BULWARK) ? (int) Math.ceil(damage * 0.65) : damage);
    }

    // --- Werte ---

    public int getDamage() {
        double linked = synergies.isEmpty() ? 0 : 0.15 * game().getPerk(Perk.LINK_AMP);
        return (int) Math.round(data.damage() * DAMAGE_FACTOR[level - 1] * (1 + 0.15 * game().getPerk(Perk.OVERVOLT)) * (1 + linked));
    }

    /** Reichweite in Pixeln. */
    public double getRange() {
        return rangeOf(type, level, game());
    }

    public static double rangeOf(TowerType type, int level, Game game) {
        return (type.data().range() + 0.35 * (level - 1)) * (1 + 0.08 * game.getPerk(Perk.LONG_SIGHT)) * Game.CELL;
    }

    public double getInterval() {
        double interval = data.interval() / (1 + 0.12 * (level - 1)) / (1 + 0.12 * game().getPerk(Perk.RAPID_FIRE));
        if (has(Synergy.UPLINK)) interval /= 1.25;
        return game().isOverclocked() ? interval / 2 : interval;
    }

    private void refreshMaxHp() {
        double ratio = getHpRatio();
        int max = (int) (data.hp() * (1 + 0.5 * (level - 1)) * (1 + 0.4 * game().getPerk(Perk.NANO_PLATING)));
        setHp((int) Math.ceil(max * ratio), max);
    }

    // --- Ausbau ---

    public boolean canUpgrade() {
        return level < MAX_LEVEL;
    }

    public int getUpgradeCost() {
        return canUpgrade() ? game().price((int) (data.cost() * UPGRADE_COST[level - 1])) : 0;
    }

    public void upgrade() {
        level++;
        refreshMaxHp();
        heal(getMaxHp());
        view.setPips(level - 1, getColor());
    }

    public int getSellValue() {
        return (int) (invested * 0.7 * (0.5 + 0.5 * getHpRatio()));
    }

    public void invest(int iron) {
        invested += iron;
    }

    /** Stellt den Zustand aus einem Spielstand wieder her. */
    public void restore(int level, int hp, int invested, TargetMode mode) {
        this.level = level;
        this.invested = invested;
        this.targetMode = mode;
        refreshMaxHp();
        setHp(hp, getMaxHp());
        view.setPips(level - 1, getColor());
    }

    public void disable(double seconds) {
        disabledTimer = Math.max(disabledTimer, seconds);
    }

    // --- Zielsuche ---

    protected List<Enemy> enemiesInRange() {
        List<Enemy> result = new ArrayList<>();
        for (Enemy enemy : game().getEnemies()) {
            if (canHit(enemy)) result.add(enemy);
        }
        return result;
    }

    protected boolean canHit(Entity target) {
        return target.isTargetable() && game().isVisible(target.getCell()) && distanceTo(target) <= getRange();
    }

    /** Bestes Ziel nach Zielmodus; ohne Gegner in Reichweite der feindliche Nexus, sonst null. */
    protected Entity findTarget() {
        Enemy best = null;
        for (Enemy enemy : enemiesInRange()) {
            if (best == null || isBetter(enemy, best)) best = enemy;
        }
        if (best != null) return best;
        EnemyBase base = game().getEnemyBase();
        return base != null && canHit(base) ? base : null;
    }

    private boolean isBetter(Enemy a, Enemy b) {
        return switch (targetMode) {
            case FIRST -> a.getRemainingCells() < b.getRemainingCells();
            case NEAREST -> distanceTo(a) < distanceTo(b);
            case STRONGEST -> a.getHp() > b.getHp();
        };
    }

    /** Fügt Schaden zu und beachtet bei Gegnern die Panzerung. */
    protected static void damage(Entity target, int damage) {
        if (target instanceof Enemy enemy) enemy.hit(damage);
        else target.takeDamage(damage);
    }

    /** Mündung an der Turmspitze. */
    protected Point2D getMuzzle() {
        return getCenter().add(0, -16);
    }

    // --- Zugriff ---

    public void setView(SpriteView view) {
        this.view = view;
    }

    public TowerType getType() {
        return type;
    }

    public TowerData getData() {
        return data;
    }

    public int getLevel() {
        return level;
    }

    public int getInvested() {
        return invested;
    }

    public TargetMode getTargetMode() {
        return targetMode;
    }

    public void setTargetMode(TargetMode targetMode) {
        this.targetMode = targetMode;
    }

    @Override
    public Color getColor() {
        return type.color();
    }

    @Override
    protected void onDamaged(int damage) {
        view.flash();
    }

    @Override
    protected void onDeath() {
        Point2D c = getCenter();
        effects().explosion(c.getX(), c.getY(), getColor(), 1.6);
        AudioManager.play("explode");
        game().onTowerDestroyed(this);
    }
}

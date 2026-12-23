package com.example.nanonodenexus;

import com.example.nanonodenexus.audio.AudioManager;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.geometry.Point2D;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.List;

/**
 * Vex, die steuerbare Figur im Labyrinth: lüftet den Nebel um sich herum, sammelt Datencaches ein,
 * schießt auf nahe Bots und hackt sie. Nach einem Ausfall kommt sie am Kern zurück.
 */
public class Hacker extends Entity {

    public static final double SIGHT = 2.6;
    private static final Color COLOR = Color.web("#b46eff");
    private static final double SPEED = 150;
    private static final double RANGE = 2.5 * Game.CELL;
    private static final double HACK_RANGE = 3.2 * Game.CELL;
    private static final double RESPAWN_TIME = 12;

    private final SpriteView view;
    private final Point start;
    private final List<Point> path = new ArrayList<>();
    private int knownMapVersion;
    private double attackTimer;
    private double sinceHit = 10;
    private double regeneration;
    private double respawnTimer;

    protected Hacker(Point start, SpriteView view) {
        super(1, EntityType.PLAYER);
        this.start = start;
        this.view = view;
    }

    /** Beim Laden wird die Welt geleert, während die alte Runde noch kurz abgefragt wird. */
    @Override
    public void onRemoved() {
        isActive = false;
    }

    @Override
    public void onAdded() {
        place(start);
        int hp = maxHp();
        setHp(hp, hp);
        view.setAnimated(false);
    }

    private static double training() {
        return 1 + 0.2 * game().getUpgrade(Upgrade.VEX);
    }

    private static int maxHp() {
        return (int) ((160 + 25 * game().getLevel()) * training());
    }

    private void place(Point cell) {
        entity.setPosition(cell.x() * Game.CELL, cell.y() * Game.CELL);
        path.clear();
    }

    // --- Befehle ---

    public void moveTo(Point target) {
        path.clear();
        if (!isActive) return;
        for (AStarMazeCell cell : game().findWalk(getCell(), target)) path.add(new Point(cell.getX(), cell.getY()));
        knownMapVersion = game().getMapVersion();
    }

    /** Ein Schritt mit den Pfeiltasten. */
    public void step(int dx, int dy) {
        Point cell = getCell();
        if (path.size() > 1 || !game().getMaze().isOpen(cell.x(), cell.y(), cell.x() + dx, cell.y() + dy)) return;
        path.clear();
        path.add(new Point(cell.x() + dx, cell.y() + dy));
        knownMapVersion = game().getMapVersion();
    }

    /** Ziel des laufenden Wegs oder null. */
    public Point getDestination() {
        return path.isEmpty() ? null : path.getLast();
    }

    /** Nächster Bot, den ein Hack jetzt treffen würde, oder null. */
    public Enemy getHackTarget() {
        return isActive ? game().nearestEnemy(getCenter(), HACK_RANGE) : null;
    }

    public void hack(Enemy enemy) {
        Point2D from = getCenter();
        Point2D to = enemy.getCenter();
        effects().bolt(from.getX(), from.getY(), to.getX(), to.getY(), COLOR, 5, 0.5);
        effects().ring(to.getX(), to.getY(), 6, 44, COLOR, 0.5, 4);
        AudioManager.play("overclock");
        if (enemy.getType().isBoss()) {
            enemy.stun(4);
            enemy.takeDamage((int) (enemy.getMaxHp() * 0.04));
        } else {
            enemy.hack(9);
        }
    }

    // --- Ablauf ---

    @Override
    public void onUpdate(double tpf) {
        view.update(tpf);
        if (!isActive) {
            respawnTimer -= tpf;
            if (respawnTimer <= 0) respawn();
            return;
        }
        attackTimer -= tpf;
        sinceHit += tpf;
        if (sinceHit > 4) {
            regeneration += getMaxHp() * 0.05 * tpf;
            heal((int) regeneration);
            regeneration -= (int) regeneration;
        }
        walk(SPEED * tpf);
        game().collectCache(getCell());
        if (attackTimer <= 0) attack();
    }

    private void walk(double remaining) {
        // Der Architekt kann den Weg verbauen
        if (!path.isEmpty() && knownMapVersion != game().getMapVersion()) moveTo(path.getLast());
        view.setAnimated(!path.isEmpty());
        while (!path.isEmpty() && remaining > 0) {
            Point2D goal = new Point2D(path.getFirst().x() * Game.CELL, path.getFirst().y() * Game.CELL);
            Point2D way = goal.subtract(entity.getPosition());
            double distance = way.magnitude();
            view.setFacing(way.getX());
            if (distance > remaining) {
                entity.translate(way.normalize().multiply(remaining));
                return;
            }
            entity.setPosition(goal);
            remaining -= distance;
            path.removeFirst();
        }
    }

    private void attack() {
        Enemy target = game().nearestEnemy(getCenter(), RANGE);
        if (target == null) return;
        attackTimer = 0.5;
        Point2D from = getCenter();
        Point2D to = target.getCenter();
        if (path.isEmpty()) view.setFacing(to.getX() - from.getX());
        effects().beam(from.getX(), from.getY(), to.getX(), to.getY(), COLOR, 3, 0.14);
        AudioManager.play("shoot_emp");
        target.hit((int) ((16 + 6 * game().getLevel()) * training()));
    }

    @Override
    protected void onDamaged(int damage) {
        view.flash();
        sinceHit = 0;
    }

    /** Fällt nur aus und bleibt dafür in der Welt. */
    @Override
    public void die() {
        if (!isActive) return;
        isActive = false;
        onDeath();
    }

    @Override
    protected void onDeath() {
        Point2D c = getCenter();
        effects().explosion(c.getX(), c.getY(), COLOR, 2);
        AudioManager.play("damage");
        knockOut();
        game().say("VEX", "Signal lost! Give me a moment, I'll reconnect at the core.");
    }

    private void knockOut() {
        respawnTimer = RESPAWN_TIME;
        path.clear();
        entity.setVisible(false);
    }

    private void respawn() {
        isActive = true;
        entity.setVisible(true);
        place(Player.CELL);
        setHp(maxHp(), maxHp());
        Point2D c = getCenter();
        effects().ring(c.getX(), c.getY(), 4, 50, COLOR, 0.6, 4);
        AudioManager.play("pickup");
    }

    /** Stellt den Zustand aus einem Spielstand wieder her. */
    void restore(int hp) {
        if (hp > 0) {
            setHp(hp, maxHp());
        } else {
            isActive = false;
            setHp(0, maxHp());
            knockOut();
        }
    }

    /** Sekunden bis zur Rückkehr, 0 im Einsatz. */
    public double getRespawnTime() {
        return isActive ? 0 : Math.max(0, respawnTimer);
    }

    @Override
    public Color getColor() {
        return COLOR;
    }
}

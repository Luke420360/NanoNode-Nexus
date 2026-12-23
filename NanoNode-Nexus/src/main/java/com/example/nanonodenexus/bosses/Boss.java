package com.example.nanonodenexus.bosses;

import com.example.nanonodenexus.*;
import com.example.nanonodenexus.audio.AudioManager;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.geometry.Point2D;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Gemeinsames aller Bosse: drei Phasen nach Lebenspunkten und der Vorrat an Tricks, aus dem sie sich bedienen. */
public abstract class Boss extends Enemy {

    /** Mehr Bots gleichzeitig soll kein Boss herbeirufen. */
    private static final int MAX_BOTS = 45;

    /** 0, bis der Boss das erste Mal handelt. So meldet ein geladener Boss seine Phase nicht neu an. */
    private int phase;
    private double cooldown = 3;

    protected Boss(EnemyType type, Point2D start, double hpScale, SpriteView view) {
        super(type, start, hpScale, view);
    }

    /** Setzt den nächsten Trick ein und liefert die Pause bis zum übernächsten in Sekunden. */
    protected abstract double useTrick(int phase);

    /** Beginn von Phase 2 und 3. */
    protected void onPhase(int phase) {
    }

    @Override
    protected void act(double tpf) {
        int now = getHpRatio() > 0.66 ? 1 : getHpRatio() > 0.33 ? 2 : 3;
        if (now > phase) {
            boolean announce = phase > 0;
            phase = now;
            if (announce) {
                Point2D c = getCenter();
                effects().ring(c.getX(), c.getY(), 20, 5 * Game.CELL, getColor(), 0.9, 8);
                effects().shake(10);
                AudioManager.play("alarm");
                game().announce(getData().name().toUpperCase() + " PHASE " + phase);
                onPhase(phase);
            }
        }
        cooldown -= tpf;
        if (cooldown <= 0) cooldown = useTrick(phase);
    }

    protected int getPhase() {
        return phase;
    }

    // --- Tricks ---

    private Stream<DefenseTower> towersWithin(double cells) {
        return game().getTowers().stream().filter(t -> distanceTo(t) <= cells * Game.CELL)
                .sorted(Comparator.comparingDouble(this::distanceTo));
    }

    /** Legt alle Türme im Umkreis kurz lahm. */
    protected void stomp(double cells, double seconds) {
        List<DefenseTower> hit = towersWithin(cells).toList();
        if (hit.isEmpty()) return;
        hit.forEach(t -> t.disable(seconds));
        Point2D c = getCenter();
        effects().ring(c.getX(), c.getY(), 12, cells * Game.CELL, getColor(), 0.6, 5);
        effects().shake(6);
        AudioManager.play("shoot_mortar");
    }

    /** Friert die nächsten Türme ein. */
    protected void freezeTowers(int count, double seconds) {
        towersWithin(4.5).limit(count).forEach(tower -> {
            tower.disable(seconds);
            zap(tower);
            AudioManager.play("freeze");
        });
    }

    protected void shieldBots(double cells, double shareOfHp) {
        Point2D c = getCenter();
        effects().ring(c.getX(), c.getY(), 12, cells * Game.CELL, getColor(), 0.7, 4);
        for (Enemy bot : game().getEnemies()) {
            if (bot != this && !bot.isHacked() && distanceTo(bot) <= cells * Game.CELL) bot.setShield((int) (bot.getMaxHp() * shareOfHp));
        }
    }

    protected void summon(EnemyType bot, int count) {
        for (int i = 0; i < count && game().getEnemies().size() < MAX_BOTS; i++) {
            Point2D c = getCenter();
            effects().burst(c.getX(), c.getY(), getColor(), 6, 110, 0.4, 4);
            game().spawnEnemy(bot, entity.getPosition().add((i % 3 - 1) * 6, (i / 3 % 3 - 1) * 6), getHpScale());
        }
    }

    /** Dreht den nächsten Turm um, der noch auf unserer Seite steht. */
    protected void hackTower(double seconds) {
        towersWithin(5).filter(t -> !t.isHacked()).findFirst().ifPresent(tower -> {
            tower.hack(seconds);
            zap(tower);
            AudioManager.play("phase");
        });
    }

    protected void jumpAhead(int cells) {
        Point2D from = getCenter();
        blink(cells);
        Point2D to = getCenter();
        if (from.equals(to)) return;
        effects().burst(from.getX(), from.getY(), getColor(), 20, 140, 0.4, 4);
        effects().beam(from.getX(), from.getY(), to.getX(), to.getY(), getColor(), 4, 0.3);
        effects().burst(to.getX(), to.getY(), getColor(), 20, 140, 0.4, 4);
        AudioManager.play("phase");
    }

    protected void rebuildWalls(int changes) {
        game().reshapeMaze(getCell(), 5, changes);
        effects().shake(7);
        AudioManager.play("explode");
    }

    private void zap(DefenseTower tower) {
        Point2D from = getCenter();
        Point2D to = tower.getCenter();
        effects().bolt(from.getX(), from.getY(), to.getX(), to.getY(), getColor(), 4, 0.4);
        effects().ring(to.getX(), to.getY(), 6, 34, getColor(), 0.5, 3);
    }
}

package com.example.nanonodenexus;

import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.dsl.components.HealthIntComponent;
import com.almasb.fxgl.entity.SpawnData;
import com.almasb.fxgl.entity.component.Component;
import com.almasb.fxgl.time.LocalTimer;
import com.example.nanonodenexus.data.EnemyData;
import javafx.geometry.Point2D;
import javafx.scene.shape.Line;
import javafx.util.Duration;

import java.util.*;

import static com.almasb.fxgl.dsl.FXGL.newLocalTimer;
import static com.almasb.fxgl.dsl.FXGL.spawn;

public class Enemy extends Entity {

    private int damage = 30;
    private int droppedIron;
    private Entity player; // Reference to the player entity

    public double getSpeed() {
        return speed;
    }

    private double speed = 260;
    private ArrayList<Point2D> destination;
    private LocalTimer timer = newLocalTimer();
    private Duration interval = Duration.seconds(2);

    public void setModifier(int damage, double speed, int hp) {
        this.setDamage(damage);
        this.speed = speed;
        this.setHp(hp);
        HealthIntComponent health = this.getGameEntity().getComponent(HealthIntComponent.class);
        health.setMaxValue(hp);
        health.setValue(hp);
    }

    protected Enemy(EnemyData data) {
        super(new Point(250, 250), data.hp(), new Point(48, 48), EntityType.ENEMY);
        this.setImage("Enemy.png");
        this.destination = new ArrayList<Point2D>();
    }

    public int getDamage() {
        return damage;
    }

    public void setDamage(int damage) {
        this.damage = damage;
    }

    public int getDroppedIron() {
        return droppedIron;
    }

    public void attack(Entity entity) {
        entity.takeDamage(this.damage);
    }

    public void setDestination(Point2D destination) {
        this.destination.add(destination);
    }

    @Override
    public void onAdded() {

        Point enemyBasePos = FXGL.geto("enemyBasePos");
        Point playerPos = FXGL.geto("playerPos");
        MazePathfinding pathFinding = FXGL.geto("pathFinding");
        int maceCellWidth = FXGL.geti("maceCellWidth");
        Game game = FXGL.geto("gameInstance");

        List<AStarMazeCell> path = FXGL.geto("path");
        if (path.isEmpty()) {
            path = pathFinding.findPath(
                    enemyBasePos.x() / maceCellWidth,
                    enemyBasePos.y() / maceCellWidth,
                    playerPos.x(),
                    playerPos.y());
            FXGL.set("path", path);
        }

        entity.setPosition(enemyBasePos.x(), enemyBasePos.y());
        for (AStarMazeCell cell : path) {
            this.setDestination(game.getPosFromPoint(cell.getX(), cell.getY()));
        }
    }

    @Override
    public void onUpdate(double tpf) {
        if (!this.isActive) return;
        super.onUpdate(tpf);
        if (this.destination.isEmpty()) return;

        // Distance the enemy may cover in this frame
        double remaining = tpf * speed;
        while (!this.destination.isEmpty()) {
            Point2D myPos = this.getGameEntity().getPosition();
            Point2D dest = this.destination.getFirst();
            double distance = myPos.distance(dest);

            if (distance > remaining) {
                // Move the enemy towards the next cell
                Point2D direction = dest.subtract(myPos).normalize();
                this.getGameEntity().translate(direction.multiply(remaining));
                return;
            }

            // Cell reached: attack whatever blocks the next one, otherwise keep walking
            this.getGameEntity().setPosition(dest);
            remaining -= distance;
            if (this.destination.size() > 1 && attackBlocker(this.destination.get(1))) return;
            this.destination.removeFirst();
        }
    }

    private boolean attackBlocker(Point2D cell) {
        Game game = FXGL.geto("gameInstance");
        com.almasb.fxgl.entity.Entity blocker = game.getEntity((int) cell.getX(), (int) cell.getY(), EntityType.TOWER);
        if (blocker == null) blocker = game.getEntity((int) cell.getX(), (int) cell.getY(), EntityType.PLAYER);
        if (blocker == null) return false;

        if (timer.elapsed(interval)) {
            blocker.getComponent(HealthIntComponent.class).damage(this.damage);
            timer.capture();
        }
        return true;
    }

}

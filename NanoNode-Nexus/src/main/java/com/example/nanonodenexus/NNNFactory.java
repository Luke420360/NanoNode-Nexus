package com.example.nanonodenexus;

import com.almasb.fxgl.entity.Entity;
import com.almasb.fxgl.entity.EntityFactory;
import com.almasb.fxgl.entity.SpawnData;
import com.almasb.fxgl.entity.Spawns;
import com.example.nanonodenexus.Components.*;
import com.example.nanonodenexus.data.EMPBallData;
import com.example.nanonodenexus.data.EnemyBaseData;
import com.example.nanonodenexus.data.PlayerData;
import com.example.nanonodenexus.effects.MazeView;
import com.example.nanonodenexus.towers.DroneBay;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.geometry.Point2D;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;

import java.util.concurrent.ThreadLocalRandom;

import static com.almasb.fxgl.dsl.FXGL.*;

/** Baut alle Objekte der Spielwelt. Die statischen spawn-Methoden sind die typsichere Seite davon. */
public class NNNFactory implements EntityFactory {

    /** Bleibt im Speicher: Türme feuern dutzendfach je Sekunde, die Datei soll nicht jedes Mal gelesen werden. */
    private EMPBallData ballData;

    // Zeichenreihenfolge
    public static final int Z_MAZE = -10;
    public static final int Z_CACHE = 1;
    public static final int Z_BASE = 5;
    public static final int Z_ENEMY = 10;
    public static final int Z_TOWER = 12;
    public static final int Z_VEX = 13;
    public static final int Z_PROJECTILE = 15;
    public static final int Z_EFFECTS = 20;
    public static final int Z_FOG = 30;

    // --- Typsichere Aufrufe ---

    public static Enemy spawnEnemy(EnemyType type, Point2D position, double hpScale) {
        // Bosse sind Unterklassen, getComponent sucht aber nur die exakte Klasse
        return spawn("Enemy", new SpawnData().put("type", type).put("start", position).put("hpScale", hpScale))
                .getComponents().stream().filter(Enemy.class::isInstance).map(Enemy.class::cast).findFirst().orElseThrow();
    }

    public static Player spawnPlayer(PlayerData data) {
        return spawn("Player", new SpawnData().put("playerData", data)).getComponent(Player.class);
    }

    public static Hacker spawnVex(Point cell) {
        return spawn("Vex", new SpawnData().put("cell", cell)).getComponent(Hacker.class);
    }

    public static void spawnWingman(DroneBay bay, int index) {
        spawn("Wingman", new SpawnData().put("bay", bay).put("index", index));
    }

    public static EnemyBase spawnEnemyBase(EnemyBaseData data, Point cell, int maxHp) {
        return spawn("EnemyBase", new SpawnData().put("enemyBaseData", data).put("cell", cell).put("maxHp", maxHp))
                .getComponent(EnemyBase.class);
    }

    public static DefenseTower spawnTower(TowerType type, Point cell) {
        return spawn("Tower", new SpawnData().put("type", type).put("cell", cell)).getObject("tower");
    }

    public static void spawnEmpBall(Point2D from, com.example.nanonodenexus.Entity target, int damage, boolean arcing) {
        spawn("EmpBall", new SpawnData().put("initPoint", from).put("target", target).put("damage", damage).put("arcing", arcing));
    }

    public static void spawnShell(Point2D from, com.example.nanonodenexus.Entity target, int damage, double radius,
                                  Color color, boolean chilling) {
        spawn("Shell", new SpawnData().put("initPoint", from).put("target", target)
                .put("damage", damage).put("radius", radius).put("color", color).put("chilling", chilling));
    }

    public static Entity spawnCache(Point cell) {
        return spawn("Cache", new SpawnData().put("cell", cell));
    }

    public static MazeView spawnMaze(NexusMaze maze, Theme theme) {
        MazeView view = new MazeView(maze, theme);
        spawn("Maze", new SpawnData().put("view", view));
        return view;
    }

    public static void spawnFog(Game game) {
        spawn("FoW", new SpawnData().put("game", game));
    }

    // --- Bauanleitungen ---

    @Spawns("FoW")
    public Entity newFoW(SpawnData data) {
        return entityBuilder().type(EntityType.FOG).zIndex(Z_FOG).with(new FoWComponent(data.get("game"))).build();
    }

    @Spawns("Maze")
    public Entity newMaze(SpawnData data) {
        return entityBuilder().type(EntityType.DECOR).zIndex(Z_MAZE)
                .view(data.<MazeView>get("view")).build();
    }

    @Spawns("Cache")
    public Entity newCache(SpawnData data) {
        Point cell = data.get("cell");
        SpriteView view = new SpriteView(56, "cache.png");
        return entityBuilder().type(EntityType.CACHE).zIndex(Z_CACHE)
                .at(cell.x() * Game.CELL, cell.y() * Game.CELL)
                .view(view).with(new HoverComponent(view)).build();
    }

    @Spawns("Enemy")
    public Entity newEnemy(SpawnData data) {
        EnemyType type = data.get("type");
        String image = "enemies/" + type.data().imageName();
        // Bosse sind größer gezeichnet, ihr Rand für den Schein ist mitskaliert
        SpriteView view = new SpriteView(66 * type.data().size(), image + "_0.png", image + "_1.png");
        view.setOffset(ThreadLocalRandom.current().nextDouble(-6, 6), ThreadLocalRandom.current().nextDouble(-6, 6));
        Enemy enemy = type.create(data.get("start"), data.<Double>get("hpScale"), view);
        return entityBuilder().type(EntityType.ENEMY).zIndex(Z_ENEMY).view(view)
                .with(enemy).with(new HealthbarComponent(enemy, type.isBoss() ? 64 : 34, type.isBoss()))
                .build();
    }

    @Spawns("Player")
    public Entity newPlayer(SpawnData data) {
        PlayerData playerData = data.get("playerData");
        SpriteView view = new SpriteView(66, "players/" + playerData.imageName(), "players/" + playerData.imageName2());
        view.setAnimated(false);
        // Ein Stück ins Feld gerückt, sonst schneidet der Rand den Kopf ab
        view.setOffset(2, 5);
        Player player = new Player(playerData, view);
        return entityBuilder().type(EntityType.PLAYER).zIndex(Z_TOWER).view(view)
                .with(player).with(new HealthbarComponent(player, 44, true)).build();
    }

    @Spawns("Vex")
    public Entity newVex(SpawnData data) {
        SpriteView view = new SpriteView(58, "players/vex_0.png", "players/vex_1.png");
        Hacker vex = new Hacker(data.get("cell"), view);
        return entityBuilder().type(EntityType.PLAYER).zIndex(Z_VEX).view(view)
                .with(vex).with(new HealthbarComponent(vex, 34, true)).build();
    }

    @Spawns("Wingman")
    public Entity newWingman(SpawnData data) {
        SpriteView view = new SpriteView(38, "towers/wingman.png");
        return entityBuilder().type(EntityType.DECOR).zIndex(Z_PROJECTILE).view(view)
                .with(new WingmanComponent(data.get("bay"), data.<Integer>get("index"))).build();
    }

    @Spawns("EnemyBase")
    public Entity newEnemyBase(SpawnData data) {
        EnemyBaseData baseData = data.get("enemyBaseData");
        SpriteView view = new SpriteView(92, baseData.imageName());
        EnemyBase base = new EnemyBase(baseData, data.get("cell"), data.<Integer>get("maxHp"), view);
        return entityBuilder().type(EntityType.ENEMY_BASE).zIndex(Z_BASE).view(view)
                .with(base).with(new HoverComponent(view)).with(new HealthbarComponent(base, 60, true)).build();
    }

    @Spawns("Tower")
    public Entity newTower(SpawnData data) {
        TowerType type = data.get("type");
        SpriteView view = new SpriteView(74, type.data().imageName());
        DefenseTower tower = type.create(data.get("cell"));
        tower.setView(view);
        Entity entity = entityBuilder().type(EntityType.TOWER).zIndex(Z_TOWER).view(view)
                .with(tower).with(new HealthbarComponent(tower, 38, false)).build();
        entity.setProperty("tower", tower);
        return entity;
    }

    @Spawns("EmpBall")
    public Entity newEmpBall(SpawnData data) {
        if (ballData == null) ballData = getAssetLoader().loadJSON("empBalls/empBall.json", EMPBallData.class).orElseThrow();
        ImageView view = new ImageView(SpriteView.load(ballData.imageName()));
        view.setFitWidth(Game.CELL);
        view.setFitHeight(Game.CELL);
        view.setTranslateX(-Game.CELL / 2.0);
        view.setTranslateY(-Game.CELL / 2.0);
        return entityBuilder().type(EntityType.EMPBALL).zIndex(Z_PROJECTILE).view(view)
                .with(new EMPBallComponent(data.get("initPoint"), data.get("target"), data.<Integer>get("damage"), ballData.moveSpeed(),
                        data.<Boolean>get("arcing")))
                .build();
    }

    @Spawns("Shell")
    public Entity newShell(SpawnData data) {
        return entityBuilder().type(EntityType.EMPBALL).zIndex(Z_PROJECTILE)
                .with(new ShellComponent(data.get("initPoint"), data.get("target"), data.<Integer>get("damage"),
                        data.<Double>get("radius"), data.get("color"), data.<Boolean>get("chilling")))
                .build();
    }
}

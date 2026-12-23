package com.example.nanonodenexus.storage;

import com.example.nanonodenexus.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class GameDatabaseTest {

    @TempDir
    Path folder;
    private GameDatabase database;

    @BeforeEach
    void open() {
        database = new GameDatabase(folder.resolve("test.db"));
    }

    @AfterEach
    void close() {
        database.close();
    }

    private static SaveGame sample(int level) {
        SaveGame s = new SaveGame();
        s.level = level;
        s.difficulty = Difficulty.HARD;
        s.iron = 1234;
        s.score = 9876;
        s.kills = 42;
        s.levelKills = 12;
        s.playTime = 321.5;
        s.clearView = 11.25;
        s.wave = 6;
        s.countdown = 7.5;
        s.pending = List.of(EnemyType.TANK, EnemyType.DRONE);
        s.playerHp = 310;
        s.playerMaxHp = 550;
        s.basePos = new Point(14, 17);
        s.baseHp = 1500;
        s.baseMaxHp = 3100;
        s.baseAlarmed = true;
        s.maze = new NexusMaze(Game.GRID, Game.GRID, new Random(1), 0.1).serialize();
        s.perks.put(Perk.OVERVOLT, 2);
        s.cooldowns.addAll(List.of(1.5, 0.0, 30.25));
        s.caches.add(new Point(3, 9));
        s.stats = "1,2,3,4,55";
        s.vexPos = new Point(5, 6);
        s.vexHp = 77;
        s.towers.add(new SaveGame.TowerState(TowerType.TESLA, new Point(2, 3), 3, 99, 1800, DefenseTower.TargetMode.STRONGEST));
        s.enemies.add(new SaveGame.EnemyState(EnemyType.TITAN, 100.5, 48, 2000, 1.4));
        return s;
    }

    @Test
    void saveGameComesBackUnchanged() {
        SaveGame saved = sample(4);
        assertTrue(database.save(1, saved));
        SaveGame loaded = database.load(1).orElseThrow();

        assertEquals(saved.level, loaded.level);
        assertEquals(saved.difficulty, loaded.difficulty);
        assertEquals(saved.iron, loaded.iron);
        assertEquals(saved.score, loaded.score);
        assertEquals(saved.kills, loaded.kills);
        assertEquals(saved.levelKills, loaded.levelKills);
        assertEquals(saved.playTime, loaded.playTime);
        assertEquals(saved.clearView, loaded.clearView);
        assertEquals(saved.wave, loaded.wave);
        assertEquals(saved.countdown, loaded.countdown);
        assertEquals(saved.pending, loaded.pending);
        assertEquals(saved.playerHp, loaded.playerHp);
        assertEquals(saved.playerMaxHp, loaded.playerMaxHp);
        assertEquals(saved.basePos, loaded.basePos);
        assertEquals(saved.baseHp, loaded.baseHp);
        assertEquals(saved.baseMaxHp, loaded.baseMaxHp);
        assertTrue(loaded.baseAlarmed);
        assertEquals(saved.maze, loaded.maze);
        assertEquals(saved.perks, loaded.perks);
        assertEquals(saved.cooldowns, loaded.cooldowns);
        assertEquals(saved.caches, loaded.caches);
        assertEquals(saved.towers, loaded.towers);
        assertEquals(saved.enemies, loaded.enemies);
        assertEquals(saved.stats, loaded.stats);
        assertEquals(saved.vexPos, loaded.vexPos);
        assertEquals(saved.vexHp, loaded.vexHp);
    }

    @Test
    void saveGamesFromBeforeTheCampaignStillLoad() throws SQLException {
        assertTrue(database.save(1, sample(4)));
        database.close();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + folder.resolve("test.db"));
             Statement statement = connection.createStatement()) {
            for (String column : List.of("stats", "vex_x", "vex_y", "vex_hp")) {
                statement.execute("ALTER TABLE savegame DROP COLUMN " + column);
            }
            statement.execute("DROP TABLE upgrade");
        }
        open();

        SaveGame loaded = database.load(1).orElseThrow();
        assertEquals(4, loaded.level);
        assertNull(loaded.stats);
        assertEquals(new Point(0, 0), loaded.vexPos);
        assertEquals(100, MissionStats.deserialize(loaded.stats).lowestCorePercent);
        assertTrue(database.getUpgrades().isEmpty());
    }

    @Test
    void purchasesSurviveARestart() {
        Progress progress = new Progress(database);
        assertFalse(progress.buy(Upgrade.LASER));
        progress.addChips(Upgrade.LASER.cost(0) + Upgrade.CORE.cost(0) + Upgrade.CORE.cost(1) + 3);
        assertFalse(progress.isUnlocked(TowerType.LASER));
        assertTrue(progress.buy(Upgrade.LASER));
        assertFalse(progress.buy(Upgrade.LASER), "Türme gibt es nur einmal");
        assertTrue(progress.buy(Upgrade.CORE));
        assertTrue(progress.buy(Upgrade.CORE));
        progress.setWorld(Theme.NOIR);

        Progress later = new Progress(database);
        assertEquals(3, later.getChips());
        assertEquals(2, later.level(Upgrade.CORE));
        assertTrue(later.isUnlocked(TowerType.LASER));
        assertFalse(later.isUnlocked(TowerType.BAY));
        assertEquals(Theme.NOIR, later.getWorld());
    }

    @Test
    void savingTwiceReplacesTheSlot() {
        database.save(1, sample(1));
        database.save(1, sample(2));
        assertEquals(1, database.listSaves().size());
        SaveGame loaded = database.load(1).orElseThrow();
        assertEquals(2, loaded.level);
        assertEquals(1, loaded.towers.size());
    }

    @Test
    void failedSaveKeepsTheOldOne() {
        database.save(1, sample(3));
        SaveGame broken = sample(9);
        broken.towers.add(null);
        assertThrows(NullPointerException.class, () -> database.save(1, broken));
        assertEquals(3, database.load(1).orElseThrow().level);
    }

    @Test
    void emptyAndDeletedSlots() {
        assertEquals(Optional.empty(), database.load(2));
        assertEquals(Optional.empty(), database.latestSlot());
        database.save(2, sample(1));
        assertEquals(Optional.of(2), database.latestSlot());
        database.deleteSave(2);
        assertTrue(database.listSaves().isEmpty());
    }

    @Test
    void highscoresAreSorted() {
        database.addHighscore("LOW", 10, 1, 1, Difficulty.EASY);
        database.addHighscore("HIGH", 500, 3, 40, Difficulty.HARD);
        database.addHighscore("MID", 200, 2, 20, Difficulty.NORMAL);
        assertEquals(List.of("HIGH", "MID"), database.getHighscores(2).stream().map(GameDatabase.Highscore::name).toList());
    }

    @Test
    void settingsHaveFallbacks() {
        assertEquals("true", database.getSetting("crt", "true"));
        database.setSetting("crt", false);
        assertEquals("false", database.getSetting("crt", "true"));
    }
}

package com.example.nanonodenexus.storage;

import com.example.nanonodenexus.*;

import java.nio.file.Path;
import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Spielstände, Bestenliste und Einstellungen in SQLite.
 * Fällt die Datenbank aus, bleibt das Spiel spielbar: Lesen liefert dann leere Ergebnisse, Schreiben false.
 */
public class GameDatabase {

    public static final int AUTOSAVE = 0;
    public static final int SLOTS = 3;

    public record Highscore(String name, int score, int level, int kills, Difficulty difficulty, String created) {
    }

    private static final String[] SCHEMA = {
            "CREATE TABLE IF NOT EXISTS setting (key TEXT PRIMARY KEY, value TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS highscore (id INTEGER PRIMARY KEY, name TEXT NOT NULL, score INTEGER NOT NULL,"
                    + " level INTEGER NOT NULL, kills INTEGER NOT NULL, difficulty TEXT NOT NULL,"
                    + " created TEXT NOT NULL DEFAULT (datetime('now', 'localtime')))",
            "CREATE TABLE IF NOT EXISTS savegame (slot INTEGER PRIMARY KEY,"
                    + " created TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),"
                    + " level INTEGER, difficulty TEXT, iron INTEGER, score INTEGER, kills INTEGER, level_kills INTEGER,"
                    + " play_time REAL, clear_view REAL, wave INTEGER, countdown REAL, pending TEXT,"
                    + " player_hp INTEGER, player_max_hp INTEGER, base_x INTEGER, base_y INTEGER,"
                    + " base_hp INTEGER, base_max_hp INTEGER, base_alarmed INTEGER, maze TEXT, cooldowns TEXT)",
            "CREATE TABLE IF NOT EXISTS save_perk (slot INTEGER REFERENCES savegame ON DELETE CASCADE, perk TEXT, amount INTEGER)",
            "CREATE TABLE IF NOT EXISTS save_cache (slot INTEGER REFERENCES savegame ON DELETE CASCADE, x INTEGER, y INTEGER)",
            "CREATE TABLE IF NOT EXISTS save_tower (slot INTEGER REFERENCES savegame ON DELETE CASCADE,"
                    + " type TEXT, x INTEGER, y INTEGER, level INTEGER, hp INTEGER, invested INTEGER, mode TEXT)",
            "CREATE TABLE IF NOT EXISTS save_enemy (slot INTEGER REFERENCES savegame ON DELETE CASCADE,"
                    + " type TEXT, x REAL, y REAL, hp INTEGER, hp_scale REAL)",
            "CREATE TABLE IF NOT EXISTS upgrade (name TEXT PRIMARY KEY, level INTEGER NOT NULL)"
    };
    /** Später hinzugekommene Spalten von savegame. In älteren Spielständen sind sie leer. */
    private static final String[] NEW_COLUMNS = {"stats TEXT", "vex_x INTEGER", "vex_y INTEGER", "vex_hp INTEGER"};

    private Connection connection;

    public GameDatabase(Path file) {
        try {
            connection = DBConnection.connect(file);
            try (Statement statement = connection.createStatement()) {
                for (String table : SCHEMA) statement.execute(table);
            }
            addMissingColumns();
        } catch (SQLException e) {
            report(e);
            connection = null;
        }
    }

    private void addMissingColumns() throws SQLException {
        Set<String> existing = new HashSet<>(query("SELECT name FROM pragma_table_info('savegame')", rs -> rs.getString(1)));
        for (String column : NEW_COLUMNS) {
            if (!existing.contains(column.split(" ")[0])) update("ALTER TABLE savegame ADD COLUMN " + column);
        }
    }

    // --- Einstellungen ---

    public String getSetting(String key, String fallback) {
        return query("SELECT value FROM setting WHERE key = ?", rs -> rs.getString(1), key).stream().findFirst().orElse(fallback);
    }

    public void setSetting(String key, Object value) {
        execute("INSERT OR REPLACE INTO setting (key, value) VALUES (?, ?)", key, String.valueOf(value));
    }

    // --- Schwarzmarkt ---

    public Map<Upgrade, Integer> getUpgrades() {
        Map<Upgrade, Integer> result = new EnumMap<>(Upgrade.class);
        query("SELECT name, level FROM upgrade", rs -> result.put(Upgrade.valueOf(rs.getString(1)), rs.getInt(2)));
        return result;
    }

    /** Ware und Bezahlung in einem Schritt, damit nie nur eines von beiden gespeichert wird. */
    public boolean buyUpgrade(Upgrade upgrade, int level, String chipsKey, int chipsLeft) {
        return transaction(() -> {
            update("INSERT OR REPLACE INTO upgrade VALUES (?, ?)", upgrade.name(), level);
            update("INSERT OR REPLACE INTO setting (key, value) VALUES (?, ?)", chipsKey, String.valueOf(chipsLeft));
        });
    }

    // --- Bestenliste ---

    public void addHighscore(String name, int score, int level, int kills, Difficulty difficulty) {
        execute("INSERT INTO highscore (name, score, level, kills, difficulty) VALUES (?, ?, ?, ?, ?)",
                name, score, level, kills, difficulty.name());
    }

    public List<Highscore> getHighscores(int limit) {
        return query("SELECT name, score, level, kills, difficulty, created FROM highscore ORDER BY score DESC, id LIMIT ?",
                rs -> new Highscore(rs.getString(1), rs.getInt(2), rs.getInt(3), rs.getInt(4),
                        Difficulty.valueOf(rs.getString(5)), rs.getString(6)), limit);
    }

    // --- Spielstände ---

    public List<SaveGame.Info> listSaves() {
        return query("SELECT slot, created, level, wave, score, difficulty FROM savegame ORDER BY slot",
                rs -> new SaveGame.Info(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4), rs.getInt(5),
                        Difficulty.valueOf(rs.getString(6))));
    }

    /** Zuletzt geschriebener Spielstand, egal in welchem Platz. */
    public Optional<Integer> latestSlot() {
        return query("SELECT slot FROM savegame ORDER BY created DESC, slot LIMIT 1", rs -> rs.getInt(1)).stream().findFirst();
    }

    /** Ersetzt den Platz ganz oder gar nicht. */
    public boolean save(int slot, SaveGame s) {
        return transaction(() -> writeSave(slot, s));
    }

    private boolean transaction(Changes changes) {
        if (connection == null) return false;
        try {
            connection.setAutoCommit(false);
            try {
                changes.apply();
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            report(e);
            return false;
        }
    }

    private void writeSave(int slot, SaveGame s) throws SQLException {
        update("DELETE FROM savegame WHERE slot = ?", slot);
        update("INSERT INTO savegame (slot, level, difficulty, iron, score, kills, level_kills, play_time, clear_view, wave,"
                        + " countdown, pending, player_hp, player_max_hp, base_x, base_y, base_hp, base_max_hp, base_alarmed, maze, cooldowns,"
                        + " stats, vex_x, vex_y, vex_hp)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                slot, s.level, s.difficulty.name(), s.iron, s.score, s.kills, s.levelKills, s.playTime, s.clearView, s.wave,
                s.countdown, join(s.pending), s.playerHp, s.playerMaxHp, s.basePos.x(), s.basePos.y(), s.baseHp, s.baseMaxHp,
                s.baseAlarmed ? 1 : 0, s.maze, join(s.cooldowns),
                s.stats, s.vexPos.x(), s.vexPos.y(), s.vexHp);
        for (var perk : s.perks.entrySet()) {
            update("INSERT INTO save_perk VALUES (?, ?, ?)", slot, perk.getKey().name(), perk.getValue());
        }
        for (Point cache : s.caches) update("INSERT INTO save_cache VALUES (?, ?, ?)", slot, cache.x(), cache.y());
        for (SaveGame.TowerState t : s.towers) {
            update("INSERT INTO save_tower VALUES (?, ?, ?, ?, ?, ?, ?, ?)", slot, t.type().name(), t.cell().x(), t.cell().y(),
                    t.level(), t.hp(), t.invested(), t.mode().name());
        }
        for (SaveGame.EnemyState e : s.enemies) {
            update("INSERT INTO save_enemy VALUES (?, ?, ?, ?, ?, ?)", slot, e.type().name(), e.x(), e.y(), e.hp(), e.hpScale());
        }
    }

    public Optional<SaveGame> load(int slot) {
        Optional<SaveGame> save = query("SELECT * FROM savegame WHERE slot = ?", GameDatabase::readSave, slot).stream().findFirst();
        save.ifPresent(s -> {
            query("SELECT perk, amount FROM save_perk WHERE slot = ?",
                    rs -> s.perks.put(Perk.valueOf(rs.getString(1)), rs.getInt(2)), slot);
            s.caches.addAll(query("SELECT x, y FROM save_cache WHERE slot = ?", rs -> new Point(rs.getInt(1), rs.getInt(2)), slot));
            s.towers.addAll(query("SELECT type, x, y, level, hp, invested, mode FROM save_tower WHERE slot = ?",
                    rs -> new SaveGame.TowerState(TowerType.valueOf(rs.getString(1)), new Point(rs.getInt(2), rs.getInt(3)),
                            rs.getInt(4), rs.getInt(5), rs.getInt(6), DefenseTower.TargetMode.valueOf(rs.getString(7))), slot));
            s.enemies.addAll(query("SELECT type, x, y, hp, hp_scale FROM save_enemy WHERE slot = ?",
                    rs -> new SaveGame.EnemyState(EnemyType.valueOf(rs.getString(1)), rs.getDouble(2), rs.getDouble(3),
                            rs.getInt(4), rs.getDouble(5)), slot));
        });
        return save;
    }

    private static SaveGame readSave(ResultSet rs) throws SQLException {
        SaveGame s = new SaveGame();
        s.level = rs.getInt("level");
        s.difficulty = Difficulty.valueOf(rs.getString("difficulty"));
        s.iron = rs.getInt("iron");
        s.score = rs.getInt("score");
        s.kills = rs.getInt("kills");
        s.levelKills = rs.getInt("level_kills");
        s.playTime = rs.getDouble("play_time");
        s.clearView = rs.getDouble("clear_view");
        s.wave = rs.getInt("wave");
        s.countdown = rs.getDouble("countdown");
        s.pending = split(rs.getString("pending")).map(EnemyType::valueOf).toList();
        s.playerHp = rs.getInt("player_hp");
        s.playerMaxHp = rs.getInt("player_max_hp");
        s.basePos = new Point(rs.getInt("base_x"), rs.getInt("base_y"));
        s.baseHp = rs.getInt("base_hp");
        s.baseMaxHp = rs.getInt("base_max_hp");
        s.baseAlarmed = rs.getInt("base_alarmed") == 1;
        s.maze = rs.getString("maze");
        split(rs.getString("cooldowns")).map(Double::valueOf).forEach(s.cooldowns::add);
        s.stats = rs.getString("stats");
        s.vexPos = new Point(rs.getInt("vex_x"), rs.getInt("vex_y"));
        s.vexHp = rs.getInt("vex_hp");
        return s;
    }

    public void deleteSave(int slot) {
        execute("DELETE FROM savegame WHERE slot = ?", slot);
    }

    public void close() {
        try {
            if (connection != null) connection.close();
        } catch (SQLException e) {
            report(e);
        }
    }

    // --- JDBC-Helfer ---

    @FunctionalInterface
    private interface Changes {
        void apply() throws SQLException;
    }

    @FunctionalInterface
    private interface RowReader<T> {
        T read(ResultSet rs) throws SQLException;
    }

    private <T> List<T> query(String sql, RowReader<T> reader, Object... args) {
        List<T> rows = new ArrayList<>();
        if (connection == null) return rows;
        try (PreparedStatement statement = prepare(sql, args); ResultSet rs = statement.executeQuery()) {
            while (rs.next()) rows.add(reader.read(rs));
        } catch (SQLException e) {
            report(e);
        }
        return rows;
    }

    private void execute(String sql, Object... args) {
        if (connection == null) return;
        try {
            update(sql, args);
        } catch (SQLException e) {
            report(e);
        }
    }

    private void update(String sql, Object... args) throws SQLException {
        try (PreparedStatement statement = prepare(sql, args)) {
            statement.executeUpdate();
        }
    }

    private PreparedStatement prepare(String sql, Object... args) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < args.length; i++) statement.setObject(i + 1, args[i]);
        return statement;
    }

    private static String join(Collection<?> values) {
        return values.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private static java.util.stream.Stream<String> split(String values) {
        return values == null || values.isEmpty() ? java.util.stream.Stream.empty() : Arrays.stream(values.split(","));
    }

    private static void report(SQLException e) {
        System.err.println("Database error: " + e.getMessage());
    }
}

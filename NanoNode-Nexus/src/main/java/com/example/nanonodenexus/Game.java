package com.example.nanonodenexus;

import com.example.nanonodenexus.audio.AudioManager;
import com.example.nanonodenexus.data.EnemyBaseData;
import com.example.nanonodenexus.data.LineData;
import com.example.nanonodenexus.data.PlayerData;
import com.example.nanonodenexus.effects.MazeView;
import com.example.nanonodenexus.storage.SaveGame;
import javafx.geometry.Point2D;
import javafx.scene.paint.Color;

import java.util.*;

import static com.almasb.fxgl.dsl.FXGL.getAssetLoader;
import static com.almasb.fxgl.dsl.FXGL.getGameWorld;

/** Spielregeln und Spielstand eines Laufs. Die Darstellung liegt in MainApp und im Paket ui. */
public class Game {

    public static final int CELL = 48;
    public static final int GRID = 20;
    public static final int FIELD = CELL * GRID;

    private static final double START_VIEW = 6;
    static final int CACHES = 5;
    private static final double MAZE_OPENNESS = 0.13;

    public enum State { RUNNING, LEVEL_CLEAR, GAME_OVER }

    /** Kombo zwischen zwei Nachbarn. Der Bonus gehört owner. */
    public record Link(DefenseTower owner, DefenseTower partner, Synergy synergy) {
    }

    private final MainApp app;
    private final Random random = new Random();
    private final Difficulty difficulty;
    private final Map<Perk, Integer> perks = new EnumMap<>(Perk.class);
    private final double[] abilityCooldowns = new double[Ability.values().length];

    private final List<Enemy> enemies = new ArrayList<>();
    private final DefenseTower[][] towers = new DefenseTower[GRID][GRID];
    private final Map<Point, com.almasb.fxgl.entity.Entity> caches = new HashMap<>();

    private List<Link> links = List.of();
    private MissionStats stats = new MissionStats();

    private NexusMaze maze;
    private MazeView mazeView;
    private MazePathfinding pathfinding;
    private WaveDirector director;
    private EnemyBase enemyBase;
    private Player player;
    private Hacker vex;
    private boolean nexusFound;
    private State state = State.RUNNING;

    private int level = 1;
    private int iron;
    private int score;
    private int kills;
    private int levelKills;
    private int combo;
    private double comboTimer;
    private double overclockTimer;
    private double playTime;
    private double clearView = START_VIEW;
    private int mapVersion;

    public Game(MainApp app, Difficulty difficulty) {
        this.app = app;
        this.difficulty = difficulty;
    }

    // --- Levelaufbau ---

    /** Startet das aktuelle Level mit frischem Labyrinth. */
    public void startLevel() {
        clearWorld();
        state = State.RUNNING;
        levelKills = 0;
        clearView = START_VIEW;
        overclockTimer = 0;
        combo = 0;
        Arrays.fill(abilityCooldowns, 0);
        stats = new MissionStats();
        nexusFound = false;
        director = new WaveDirector(random);

        Point basePos;
        int routeLength;
        do {
            maze = new NexusMaze(GRID, GRID, random, MAZE_OPENNESS);
            pathfinding = new MazePathfinding(maze);
            basePos = new Point(random.nextInt(10) + 10, random.nextInt(10) + 10);
            routeLength = pathfinding.findPath(basePos.x(), basePos.y(), 0, 0).size();
        } while (routeLength < 30 || routeLength > 64);

        iron = (int) ((1000 + 350 * (level - 1)) * difficulty.iron) + iron / 4 + 400 * getPerk(Perk.WAR_CHEST)
                + 100 * getUpgrade(Upgrade.START_IRON);

        int hp = player == null ? 0 : player.getHp();
        int maxHp = playerMaxHp();
        // Zwischen den Leveln repariert sich der Kern zu 40 %
        spawnBoard(basePos, baseMaxHp(), baseMaxHp(), level == 1 ? maxHp : Math.min(maxHp, hp + maxHp * 2 / 5), maxHp);
        vex = NNNFactory.spawnVex(Player.CELL);
        placeCaches(basePos);
        app.onLevelStarted();
    }

    public void nextLevel(Perk perk) {
        perks.merge(perk, 1, Integer::sum);
        level++;
        if (perk == Perk.CORE_BOOST) player.setHp(playerMaxHp(), playerMaxHp());
        startLevel();
    }

    private void spawnBoard(Point basePos, int baseHp, int baseMaxHp, int playerHp, int playerMaxHp) {
        mazeView = NNNFactory.spawnMaze(maze, getTheme());
        EnemyBaseData baseData = baseData();
        enemyBase = NNNFactory.spawnEnemyBase(baseData, basePos, baseMaxHp);
        enemyBase.setHp(baseHp, baseMaxHp);
        player = NNNFactory.spawnPlayer(playerData());
        player.setHp(playerHp, playerMaxHp);
        NNNFactory.spawnFog(this);
        mapVersion++;
    }

    private void clearWorld() {
        enemies.clear();
        caches.clear();
        for (DefenseTower[] column : towers) Arrays.fill(column, null);
        links = List.of();
        vex = null;
        List.copyOf(getGameWorld().getEntities()).forEach(com.almasb.fxgl.entity.Entity::removeFromWorld);
    }

    private void placeCaches(Point basePos) {
        while (caches.size() < CACHES) {
            Point cell = new Point(random.nextInt(GRID), random.nextInt(GRID));
            if (cell.x() + cell.y() < 4 || cell.equals(basePos)) continue;
            caches.computeIfAbsent(cell, NNNFactory::spawnCache);
        }
    }

    private static EnemyBaseData baseData() {
        return getAssetLoader().loadJSON("enemyBase/enemyBase.json", EnemyBaseData.class).orElseThrow();
    }

    private static PlayerData playerData() {
        return getAssetLoader().loadJSON("players/player.json", PlayerData.class).orElseThrow();
    }

    private int baseMaxHp() {
        EnemyBaseData data = baseData();
        return (int) ((data.hp() + data.hpPerLevel() * (level - 1)) * difficulty.enemyHp);
    }

    private int playerMaxHp() {
        return playerData().hp() + 150 * getPerk(Perk.CORE_BOOST) + 50 * getUpgrade(Upgrade.CORE);
    }

    // --- Ablauf ---

    public void update(double tpf) {
        if (state != State.RUNNING) return;
        playTime += tpf;
        overclockTimer -= tpf;
        comboTimer -= tpf;
        if (comboTimer <= 0) combo = 0;
        for (int i = 0; i < abilityCooldowns.length; i++) abilityCooldowns[i] = Math.max(0, abilityCooldowns[i] - tpf);

        stats.lowestCorePercent = Math.min(stats.lowestCorePercent, (int) (player.getHpRatio() * 100));
        if (!nexusFound && isBaseVisible()) onNexusFound();
        // Mit dem letzten Nexus versiegt der Nachschub, ab dann zählt nur noch NEURA
        if (isFinalBattle()) return;

        director.update(tpf).ifPresent(type ->
                spawnEnemy(type, basePosition(), WaveDirector.hpScale(level, director.getWave(), difficulty)));
        if (director.isWaveDue()) startWave();
    }

    private Point2D basePosition() {
        return new Point2D(enemyBase.getCell().x() * CELL, enemyBase.getCell().y() * CELL);
    }

    private void onNexusFound() {
        nexusFound = true;
        app.setInfo("NEXUS FOUND", 2);
        AudioManager.play("alarm");
        Campaign.mission(level).ifPresentOrElse(m -> app.radio(m.found()),
                () -> say("VEX", "Nexus located. Build towards it and take it down."));
    }

    private void startWave() {
        director.startNextWave(level);
        boolean boss = WaveDirector.isBossWave(director.getWave());
        if (boss) {
            app.setInfo("WARNING: " + Theme.forLevel(level).boss.data().name().toUpperCase(), 2);
            Campaign.mission(level).ifPresent(m -> app.radio(m.boss()));
        }
        AudioManager.play(boss ? "alarm" : "wave");
    }

    /** Welle vorziehen: gibt Eisen für jede eingesparte Sekunde. */
    public void callNextWave() {
        if (state != State.RUNNING || director.isSpawning() || isFinalBattle()) return;
        int bonus = (int) (director.getCountdown() * 6);
        addIron(bonus);
        if (bonus > 0) app.log("Early call bonus: +" + bonus + " iron");
        startWave();
    }

    public Enemy spawnEnemy(EnemyType type, Point2D position, double hpScale) {
        Enemy enemy = NNNFactory.spawnEnemy(type, position, hpScale);
        enemies.add(enemy);
        return enemy;
    }

    public void onEnemyKilled(Enemy enemy) {
        enemies.remove(enemy);
        if (state != State.RUNNING) return;
        kills++;
        levelKills++;
        combo++;
        comboTimer = 3;

        int reward = (int) (enemy.getData().reward() * (1 + 0.2 * getPerk(Perk.SCRAPPER)));
        addIron(reward);
        score += (int) (enemy.getData().reward() * getComboFactor() * difficulty.score);

        // Je Level etwas mehr Abschüsse, bis der Nebel ganz verschwunden ist
        double killsNeeded = 34 + 5.0 * level;
        clearView = Math.min(GRID, clearView + (GRID - START_VIEW) / killsNeeded * (1 + 0.2 * getPerk(Perk.DEEP_SCAN)));

        if (enemy.getType() == EnemyType.SPLITTER) {
            for (int i = -1; i <= 1; i++) {
                Point2D start = enemy.getEntity().getPosition().add(i * 5, i * 5);
                spawnEnemy(EnemyType.SWARM, start, enemy.getHpScale());
            }
        }
        if (getPerk(Perk.SIPHON) > 0) player.heal(3 * getPerk(Perk.SIPHON));
        if (getPerk(Perk.CHAIN_REACTION) > 0 && !enemy.isHacked()) {
            Point2D c = enemy.getCenter();
            app.getEffects().ring(c.getX(), c.getY(), 6, 1.3 * CELL, Color.web("#ff5a3c"), 0.3, 3);
            damageArea(c, 1.3 * CELL, (20 + 8 * level) * getPerk(Perk.CHAIN_REACTION), enemy);
        }
        if (enemy.getType() == EnemyType.OVERMIND) clearLevel();
        else if (enemy.getType().isBoss()) say("VEX", enemy.getData().name() + " down! That one was personal.");
    }

    public void onBaseAlarm() {
        director.reinforce(EnemyType.RUNNER, 4 + level);
        if (level % 2 == 0) director.reinforce(Theme.forLevel(level).boss, 1);
        app.setInfo("NEXUS LOCKDOWN", 2);
        Campaign.mission(level).ifPresentOrElse(m -> app.radio(m.alarm()),
                () -> say("NEURA", "Nexus below 50%. Emergency units deployed."));
        AudioManager.play("alarm");
    }

    public void onBaseDestroyed() {
        if (state != State.RUNNING) return;
        if (!Campaign.isFinale(level)) {
            clearLevel();
            return;
        }
        app.setInfo("NEURA AWAKENS", 3);
        app.radio(Campaign.overmindLine());
        AudioManager.play("alarm");
        spawnEnemy(EnemyType.OVERMIND, basePosition(), WaveDirector.hpScale(level, director.getWave(), difficulty));
    }

    /** Der letzte Nexus ist gefallen und NEURA steht selbst im Labyrinth. */
    public boolean isFinalBattle() {
        return Campaign.isFinale(level) && !enemyBase.isActive();
    }

    private void clearLevel() {
        state = State.LEVEL_CLEAR;
        int bonus = (int) ((1000 * level + Math.max(0, 2000 - 100 * director.getWave())) * difficulty.score);
        score += bonus;
        addIron(baseData().reward());
        for (Enemy enemy : getEnemies()) enemy.die();
        enemies.clear();
        boolean objectiveMet = isObjectiveMet();
        int chips = chips(4 + 2 * level + (objectiveMet ? 10 : 0) + (Campaign.isFinale(level) ? 60 : 0));
        app.getProgress().addChips(chips);
        app.onLevelCleared(new LevelResult(bonus, chips, objectiveMet));
    }

    public void onPlayerDeath() {
        if (state != State.RUNNING) return;
        state = State.GAME_OVER;
        int chips = chips(level + director.getWave() / 3.0);
        app.getProgress().addChips(chips);
        app.onGameOver(chips);
    }

    /** @param bonus Punkte */
    public record LevelResult(int bonus, int chips, boolean objectiveMet) {
    }

    private int chips(double base) {
        return (int) Math.round(base * difficulty.score * (1 + 0.1 * getUpgrade(Upgrade.SALVAGE)));
    }

    public boolean isObjectiveMet() {
        return Campaign.mission(level).map(m -> m.objective().isMet(this)).orElse(false);
    }

    /** Verletzt alle treffbaren Bots im Umkreis, bis auf den Verursacher. */
    public void damageArea(Point2D center, double radius, int damage, Enemy source) {
        for (Enemy enemy : getEnemies()) {
            if (enemy != source && enemy.isTargetable() && enemy.getCenter().distance(center) <= radius) enemy.hit(damage);
        }
    }

    /** Nächster treffbarer Bot im sichtbaren Bereich oder null. */
    public Enemy nearestEnemy(Point2D from, double range, Entity... except) {
        Enemy best = null;
        for (Enemy enemy : enemies) {
            if (!enemy.isTargetable() || !isVisible(enemy.getCell()) || List.of(except).contains(enemy)) continue;
            double distance = enemy.getCenter().distance(from);
            if (distance <= range && (best == null || distance < best.getCenter().distance(from))) best = enemy;
        }
        return best;
    }

    public void announce(String text) {
        app.setInfo(text, 2);
    }

    public void say(String speaker, String text) {
        app.radio(new LineData(speaker, text));
    }

    // --- Bauen ---

    /** Grund, warum hier nicht gebaut werden kann, oder null, wenn alles passt. */
    public String getBuildProblem(Point cell, TowerType type) {
        if (!maze.isInside(cell.x(), cell.y())) return "";
        if (!app.getProgress().isUnlocked(type)) return "LOCKED";
        if (!isVisible(cell)) return "NO SIGNAL";
        if (getTower(cell.x(), cell.y()) != null || caches.containsKey(cell)
                || cell.equals(Player.CELL) || cell.equals(enemyBase.getCell())) return "OCCUPIED";
        for (Enemy enemy : enemies) {
            if (enemy.getCell().equals(cell)) return "BOT IN THE WAY";
        }
        if (iron < getPrice(type)) return "NEED " + (getPrice(type) - iron) + " IRON";
        return null;
    }

    public DefenseTower build(TowerType type, Point cell) {
        if (state != State.RUNNING || getBuildProblem(cell, type) != null) return null;
        int cost = getPrice(type);
        iron -= cost;
        DefenseTower tower = placeTower(type, cell);
        tower.invest(cost);
        Point2D c = tower.getCenter();
        app.getEffects().ring(c.getX(), c.getY(), 4, 40, type.color(), 0.4, 3);
        app.getEffects().burst(c.getX(), c.getY(), type.color(), 16, 120, 0.5, 4);
        AudioManager.play("build");
        player.command();
        return tower;
    }

    private DefenseTower placeTower(TowerType type, Point cell) {
        DefenseTower tower = NNNFactory.spawnTower(type, cell);
        towers[cell.x()][cell.y()] = tower;
        mapVersion++;
        refreshLinks();
        return tower;
    }

    public boolean upgrade(DefenseTower tower) {
        if (state != State.RUNNING || !tower.isActive() || !tower.canUpgrade() || iron < tower.getUpgradeCost()) {
            AudioManager.play("error");
            return false;
        }
        int cost = tower.getUpgradeCost();
        iron -= cost;
        tower.invest(cost);
        tower.upgrade();
        Point2D c = tower.getCenter();
        app.getEffects().ring(c.getX(), c.getY(), 4, tower.getRange(), tower.getColor(), 0.6, 3);
        app.getEffects().text(c.getX(), c.getY() - 24, "LEVEL " + tower.getLevel(), tower.getColor(), 22);
        AudioManager.play("upgrade");
        return true;
    }

    public void sell(DefenseTower tower) {
        if (state != State.RUNNING || !tower.isActive()) return;
        int value = tower.getSellValue();
        addIron(value);
        Point2D c = tower.getCenter();
        app.getEffects().burst(c.getX(), c.getY(), tower.getColor(), 18, 110, 0.5, 4);
        app.getEffects().text(c.getX(), c.getY() - 10, "+" + value, Color.web("#ffd746"), 20);
        tower.setActive(false);
        tower.getEntity().removeFromWorld();
        removeTower(tower);
        AudioManager.play("sell");
    }

    public void onTowerDestroyed(DefenseTower tower) {
        stats.towersLost++;
        removeTower(tower);
        app.log(tower.getData().name() + " lost.");
    }

    private void removeTower(DefenseTower tower) {
        towers[tower.getCell().x()][tower.getCell().y()] = null;
        mapVersion++;
        refreshLinks();
        app.onTowerRemoved(tower);
    }

    /** Bis zu acht Nachbarn, auch diagonal. */
    public List<DefenseTower> getNeighbors(Point cell) {
        List<DefenseTower> result = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                DefenseTower tower = dx == 0 && dy == 0 ? null : getTower(cell.x() + dx, cell.y() + dy);
                if (tower != null) result.add(tower);
            }
        }
        return result;
    }

    private void refreshLinks() {
        List<Link> found = new ArrayList<>();
        for (DefenseTower tower : getTowers()) {
            Set<Synergy> active = EnumSet.noneOf(Synergy.class);
            for (DefenseTower neighbor : getNeighbors(tower.getCell())) {
                for (Synergy synergy : Synergy.values()) {
                    // Mehrere gleiche Partner bringen nichts extra
                    if (synergy.applies(tower.getType(), neighbor.getType()) && active.add(synergy)) found.add(new Link(tower, neighbor, synergy));
                }
            }
            tower.setSynergies(active);
        }
        links = found;
        stats.mostLinks = Math.max(stats.mostLinks, links.size());
    }

    /** Sammelt einen Datencache ein, falls in der sichtbaren Zelle einer liegt. */
    public boolean collectCache(Point cell) {
        if (state != State.RUNNING || !isVisible(cell) || !caches.containsKey(cell)) return false;
        caches.remove(cell).removeFromWorld();
        stats.caches++;
        int reward = 120 + 40 * level;
        addIron(reward);
        score += 100;
        double x = (cell.x() + 0.5) * CELL;
        double y = (cell.y() + 0.5) * CELL;
        Color gold = Color.web("#ffd746");
        app.getEffects().burst(x, y, gold, 26, 170, 0.7, 4);
        app.getEffects().text(x, y - 12, "DATA CACHE +" + reward, gold, 20);
        AudioManager.play("pickup");
        return true;
    }

    // --- Fähigkeiten ---

    public boolean isReady(Ability ability) {
        return state == State.RUNNING && abilityCooldowns[ability.ordinal()] <= 0;
    }

    public double getCooldownRatio(Ability ability) {
        return Math.min(1, abilityCooldowns[ability.ordinal()] / getCooldown(ability));
    }

    private double getCooldown(Ability ability) {
        return ability.cooldown * Math.pow(0.85, getPerk(Perk.COOLANT)) * (1 - 0.05 * getUpgrade(Upgrade.COOLING));
    }

    private void use(Ability ability) {
        abilityCooldowns[ability.ordinal()] = getCooldown(ability);
        player.command();
    }

    public static final double STRIKE_RADIUS = 1.7 * CELL;

    public int getStrikeDamage() {
        return 260 + 110 * (level - 1);
    }

    public void strike(double x, double y) {
        if (!isReady(Ability.STRIKE)) return;
        use(Ability.STRIKE);
        Color c = Color.web("#ff8228");
        app.getEffects().beam(x, -40, x, y, c, 26, 0.7);
        app.getEffects().explosion(x, y, c, 3.2);
        app.getEffects().ring(x, y, 10, STRIKE_RADIUS, Color.WHITE, 0.4, 5);
        app.getEffects().shake(14);
        AudioManager.play("orbital");
        Point2D center = new Point2D(x, y);
        for (Enemy enemy : getEnemies()) {
            if (enemy.isTargetable() && enemy.getCenter().distance(center) <= STRIKE_RADIUS) enemy.takeDamage(getStrikeDamage());
        }
        if (isBaseVisible() && enemyBase.getCenter().distance(center) <= STRIKE_RADIUS) enemyBase.takeDamage(getStrikeDamage());
    }

    public void freeze() {
        if (!isReady(Ability.FREEZE)) return;
        use(Ability.FREEZE);
        Color c = Color.web("#5ac8ff");
        app.getEffects().ring(CELL / 2.0, CELL / 2.0, 20, FIELD * 1.3, c, 0.9, 10);
        AudioManager.play("freeze");
        for (Enemy enemy : getEnemies()) {
            if (isVisible(enemy.getCell())) enemy.stun(3.5);
        }
    }

    public void overclock() {
        if (!isReady(Ability.OVERCLOCK)) return;
        use(Ability.OVERCLOCK);
        overclockTimer = 7;
        AudioManager.play("overclock");
        for (DefenseTower tower : getTowers()) {
            Point2D c = tower.getCenter();
            app.getEffects().ring(c.getX(), c.getY(), 4, 34, Color.web("#ffd746"), 0.5, 3);
        }
    }

    /** Vex hackt den nächsten Bot. Ohne Ziel in Reichweite passiert nichts. */
    public boolean hack() {
        Enemy target = isReady(Ability.HACK) ? vex.getHackTarget() : null;
        if (target == null) return false;
        use(Ability.HACK);
        stats.hacks++;
        vex.hack(target);
        return true;
    }

    public boolean isOverclocked() {
        return overclockTimer > 0;
    }

    // --- Karte ---

    /** Günstigster Weg zum Operator. Türme zählen als teurer Umweg, sind aber kein festes Hindernis. */
    public List<AStarMazeCell> findRoute(Point from) {
        return pathfinding.findPath(from.x(), from.y(), Player.CELL.x(), Player.CELL.y(), (x, y) -> towers[x][y] == null ? 0 : 9);
    }

    /** Weg für Vex: Türme stören sie nicht. */
    public List<AStarMazeCell> findWalk(Point from, Point to) {
        return pathfinding.findPath(from.x(), from.y(), to.x(), to.y());
    }

    public boolean isVisible(Point cell) {
        return getFogDepth(cell.x(), cell.y()) <= 0;
    }

    /** Wie viele Zellen tief im Nebel eine Zelle liegt, 0 oder weniger heißt sichtbar. Vex bringt ihr eigenes Licht mit. */
    public double getFogDepth(int x, int y) {
        double depth = Math.max(x, y) - Math.floor(clearView) + 1;
        if (vex == null || !vex.isActive()) return depth;
        Point p = vex.getCell();
        return Math.min(depth, Math.ceil(Math.hypot(p.x() - x, p.y() - y) - Hacker.SIGHT));
    }

    /** Zieht rund um eine Zelle Wände hoch oder reißt sie ab. Jede Zelle bleibt erreichbar. */
    public void reshapeMaze(Point center, int radius, int changes) {
        for (int done = 0, tries = 0; done < changes && tries < 200; tries++) {
            Point a = new Point(center.x() + random.nextInt(-radius, radius + 1), center.y() + random.nextInt(-radius, radius + 1));
            Point b = random.nextBoolean() ? new Point(a.x() + 1, a.y()) : new Point(a.x(), a.y() + 1);
            if (!maze.isInside(a.x(), a.y()) || !maze.isInside(b.x(), b.y())) continue;
            boolean wasOpen = maze.isOpen(a.x(), a.y(), b.x(), b.y());
            maze.setWall(a, b, wasOpen);
            if (wasOpen && !maze.isConnected()) {
                maze.setWall(a, b, false);
                continue;
            }
            done++;
            app.getEffects().burst(b.x() * CELL, b.y() * CELL, getTheme().wall, 14, 120, 0.6, 5);
        }
        mapVersion++;
        mazeView.draw(maze, getTheme());
    }

    public boolean isBaseVisible() {
        return enemyBase.isActive() && isVisible(enemyBase.getCell());
    }

    public static Point getCellAt(double x, double y) {
        return new Point((int) Math.floor(x / CELL), (int) Math.floor(y / CELL));
    }

    public DefenseTower getTower(int x, int y) {
        return x < 0 || y < 0 || x >= GRID || y >= GRID ? null : towers[x][y];
    }

    // --- Spielstände ---

    public SaveGame toSaveGame() {
        SaveGame save = new SaveGame();
        save.level = level;
        save.difficulty = difficulty;
        save.iron = iron;
        save.score = score;
        save.kills = kills;
        save.levelKills = levelKills;
        save.playTime = playTime;
        save.clearView = clearView;
        save.wave = director.getWave();
        save.countdown = director.getCountdown();
        save.pending = director.getQueue();
        save.playerHp = player.getHp();
        save.playerMaxHp = player.getMaxHp();
        save.basePos = enemyBase.getCell();
        save.baseHp = enemyBase.getHp();
        save.baseMaxHp = enemyBase.getMaxHp();
        save.baseAlarmed = enemyBase.isAlarmed();
        save.maze = maze.serialize();
        save.stats = stats.serialize();
        save.vexPos = vex.getCell();
        save.vexHp = vex.getHp();
        save.perks.putAll(perks);
        save.caches.addAll(caches.keySet());
        for (int i = 0; i < abilityCooldowns.length; i++) save.cooldowns.add(abilityCooldowns[i]);
        for (DefenseTower t : getTowers()) {
            save.towers.add(new SaveGame.TowerState(t.getType(), t.getCell(), t.getLevel(), t.getHp(), t.getInvested(), t.getTargetMode()));
        }
        for (Enemy e : enemies) {
            Point2D p = e.getEntity().getPosition();
            save.enemies.add(new SaveGame.EnemyState(e.getType(), p.getX(), p.getY(), e.getHp(), e.getHpScale()));
        }
        return save;
    }

    public void restore(SaveGame save) {
        clearWorld();
        level = save.level;
        iron = save.iron;
        score = save.score;
        kills = save.kills;
        levelKills = save.levelKills;
        playTime = save.playTime;
        clearView = save.clearView;
        perks.putAll(save.perks);
        // Ältere Spielstände kennen weniger Fähigkeiten
        for (int i = 0; i < Math.min(abilityCooldowns.length, save.cooldowns.size()); i++) abilityCooldowns[i] = save.cooldowns.get(i);
        director = new WaveDirector(random);
        director.restore(save.wave, save.countdown, save.pending);
        maze = NexusMaze.deserialize(GRID, GRID, save.maze);
        pathfinding = new MazePathfinding(maze);

        spawnBoard(save.basePos, save.baseHp, save.baseMaxHp, save.playerHp, save.playerMaxHp);
        enemyBase.setAlarmed(save.baseAlarmed);
        if (save.baseHp == 0) {
            enemyBase.setActive(false);
            enemyBase.getEntity().removeFromWorld();
        }
        stats = MissionStats.deserialize(save.stats);
        vex = NNNFactory.spawnVex(save.vexPos);
        if (save.stats != null) vex.restore(save.vexHp);
        for (Point cell : save.caches) caches.put(cell, NNNFactory.spawnCache(cell));
        for (SaveGame.TowerState t : save.towers) {
            placeTower(t.type(), t.cell()).restore(t.level(), t.hp(), t.invested(), t.mode());
        }
        for (SaveGame.EnemyState e : save.enemies) {
            Enemy enemy = spawnEnemy(e.type(), new Point2D(e.x(), e.y()), e.hpScale());
            enemy.setHp(e.hp(), enemy.getMaxHp());
        }
        nexusFound = isBaseVisible();
        app.onLevelStarted();
    }

    // --- Zugriff ---

    public void addIron(int amount) {
        iron += amount;
    }

    /** Preis nach Mengenrabatt, auf 5 gerundet. */
    public int price(int cost) {
        return (int) Math.round(cost * Math.pow(0.92, getPerk(Perk.BULK_ORDER)) / 5) * 5;
    }

    public int getPrice(TowerType type) {
        return price(type.data().cost());
    }

    public int getPerk(Perk perk) {
        return perks.getOrDefault(perk, 0);
    }

    /** Gekaufte Stufen aus dem Schwarzmarkt. */
    public int getUpgrade(Upgrade upgrade) {
        return app.getProgress().level(upgrade);
    }

    /** Drei verschiedene Verbesserungen zur Auswahl. */
    public List<Perk> drawPerks() {
        List<Perk> pool = new ArrayList<>(Arrays.stream(Perk.values()).filter(app.getProgress()::isUnlocked).toList());
        Collections.shuffle(pool, random);
        return pool.subList(0, 3);
    }

    public double getComboFactor() {
        return Math.min(3, 1 + combo * 0.1);
    }

    public double getComboRatio() {
        return combo == 0 ? 0 : Math.max(0, comboTimer / 3);
    }

    public double getScanRatio() {
        return (clearView - START_VIEW) / (GRID - START_VIEW);
    }

    public List<Link> getLinks() {
        return links;
    }

    public MissionStats getStats() {
        return stats;
    }

    public Hacker getVex() {
        return vex;
    }

    public double getClearView() {
        return clearView;
    }

    /** Der Boss mit den meisten Lebenspunkten oder null. */
    public Enemy getBoss() {
        return enemies.stream().filter(e -> e.getType().isBoss()).max(Comparator.comparingInt(Entity::getHp)).orElse(null);
    }

    public List<Enemy> getEnemies() {
        return List.copyOf(enemies);
    }

    public List<DefenseTower> getTowers() {
        List<DefenseTower> result = new ArrayList<>();
        for (DefenseTower[] column : towers) {
            for (DefenseTower tower : column) if (tower != null) result.add(tower);
        }
        return result;
    }

    public Theme getTheme() {
        Theme world = app.getProgress().getWorld();
        return world != null ? world : Theme.forLevel(level);
    }

    public NexusMaze getMaze() {
        return maze;
    }

    public WaveDirector getDirector() {
        return director;
    }

    public EnemyBase getEnemyBase() {
        return enemyBase;
    }

    public Player getPlayer() {
        return player;
    }

    public State getState() {
        return state;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public int getLevel() {
        return level;
    }

    public int getIron() {
        return iron;
    }

    public int getScore() {
        return score;
    }

    public int getKills() {
        return kills;
    }

    public double getPlayTime() {
        return playTime;
    }

    public int getMapVersion() {
        return mapVersion;
    }
}

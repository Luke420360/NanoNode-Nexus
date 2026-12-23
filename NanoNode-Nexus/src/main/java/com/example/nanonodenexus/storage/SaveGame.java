package com.example.nanonodenexus.storage;

import com.example.nanonodenexus.*;

import java.util.*;

/** Vollständiger Zustand eines Laufs, so wie er in der Datenbank liegt. */
public class SaveGame {

    public record TowerState(TowerType type, Point cell, int level, int hp, int invested, DefenseTower.TargetMode mode) {
    }

    public record EnemyState(EnemyType type, double x, double y, int hp, double hpScale) {
    }

    /** Kurzfassung für die Liste der Spielstände. */
    public record Info(int slot, String created, int level, int wave, int score, Difficulty difficulty) {
    }

    public int level;
    public Difficulty difficulty;
    public int iron;
    public int score;
    public int kills;
    public int levelKills;
    public double playTime;
    public double clearView;
    public int wave;
    public double countdown;
    public List<EnemyType> pending = List.of();
    public int playerHp;
    public int playerMaxHp;
    public Point basePos;
    public int baseHp;
    public int baseMaxHp;
    public boolean baseAlarmed;
    public String maze;
    /** Zähler für das Nebenziel, siehe MissionStats. */
    public String stats;
    public Point vexPos = Player.CELL;
    /** 0 heißt ausgefallen oder aus einem Spielstand ohne Vex. */
    public int vexHp;
    public final Map<Perk, Integer> perks = new EnumMap<>(Perk.class);
    public final List<Double> cooldowns = new ArrayList<>();
    public final List<Point> caches = new ArrayList<>();
    public final List<TowerState> towers = new ArrayList<>();
    public final List<EnemyState> enemies = new ArrayList<>();
}

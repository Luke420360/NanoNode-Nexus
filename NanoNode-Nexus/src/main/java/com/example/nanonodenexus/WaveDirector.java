package com.example.nanonodenexus;

import java.util.*;

/** Stellt Angriffswellen zusammen und bestimmt, wann welcher Gegner erscheint. */
public class WaveDirector {

    private static final double FIRST_COUNTDOWN = 25;
    private static final double COUNTDOWN = 12;
    /** Alle sechs Wellen kommt der Wächter des Sektors. */
    private static final int BOSS_WAVE = 6;

    private final Random random;
    private final Deque<EnemyType> queue = new ArrayDeque<>();
    /** Schon ausgelost, damit die Vorschau stimmt. Leer, wenn die nächste Welle noch nicht feststeht. */
    private List<EnemyType> upcoming = List.of();
    private int wave;
    private double countdown = FIRST_COUNTDOWN;
    private double spawnTimer;

    public WaveDirector(Random random) {
        this.random = random;
    }

    /** Liefert den nächsten Gegner, falls in diesem Schritt einer erscheinen soll. */
    public Optional<EnemyType> update(double tpf) {
        if (queue.isEmpty()) {
            countdown -= tpf;
            return Optional.empty();
        }
        spawnTimer -= tpf;
        if (spawnTimer > 0) return Optional.empty();
        spawnTimer = Math.max(0.35, 1.15 - 0.05 * wave) * (0.7 + 0.6 * random.nextDouble());
        EnemyType next = queue.poll();
        if (queue.isEmpty()) countdown = COUNTDOWN;
        return Optional.of(next);
    }

    public boolean isWaveDue() {
        return queue.isEmpty() && countdown <= 0;
    }

    public void startNextWave(int level) {
        queue.addAll(getUpcoming(level));
        upcoming = List.of();
        wave++;
        countdown = COUNTDOWN;
        spawnTimer = 0;
    }

    /** Zusammensetzung der nächsten Welle. */
    public List<EnemyType> getUpcoming(int level) {
        if (upcoming.isEmpty()) upcoming = compose(level, wave + 1, random);
        return upcoming;
    }

    /** Fügt Gegner außer der Reihe an, etwa beim Alarm des Nexus. */
    public void reinforce(EnemyType type, int count) {
        for (int i = 0; i < count; i++) queue.addFirst(type);
    }

    public static boolean isBossWave(int wave) {
        return wave % BOSS_WAVE == 0;
    }

    /** Budget je Welle, bezahlt mit dem Gewicht der freigeschalteten Gegner. */
    static List<EnemyType> compose(int level, int wave, Random random) {
        double budget = 5 + 2.0 * wave + 1.6 * (level - 1);
        List<EnemyType> unlocked = Arrays.stream(EnemyType.values()).filter(t -> t.isUnlocked(level, wave)).toList();
        List<EnemyType> result = new ArrayList<>();
        while (budget > 0) {
            EnemyType pick = unlocked.get(random.nextInt(unlocked.size()));
            double weight = pick.data().weight();
            if (weight > budget + 0.5) pick = EnemyType.DRONE;
            budget -= pick.data().weight();
            result.add(pick);
        }
        if (isBossWave(wave)) result.add(result.size() / 2, Theme.forLevel(level).boss);
        return result;
    }

    public static double hpScale(int level, int wave, Difficulty difficulty) {
        int sector = level - 1;
        return (1 + 0.36 * sector + 0.03 * sector * sector) * (1 + 0.13 * Math.max(0, wave - 1)) * difficulty.enemyHp;
    }

    public int getWave() {
        return wave;
    }

    public double getCountdown() {
        return Math.max(0, countdown);
    }

    public boolean isSpawning() {
        return !queue.isEmpty();
    }

    public List<EnemyType> getQueue() {
        return List.copyOf(queue);
    }

    public void restore(int wave, double countdown, List<EnemyType> pending) {
        this.wave = wave;
        this.countdown = countdown;
        upcoming = List.of();
        queue.clear();
        queue.addAll(pending);
    }
}

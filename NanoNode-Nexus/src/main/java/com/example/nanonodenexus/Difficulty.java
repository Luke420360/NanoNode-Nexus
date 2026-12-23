package com.example.nanonodenexus;

public enum Difficulty {
    EASY(0.75, 1.2, 0.7),
    NORMAL(1.0, 1.0, 1.0),
    HARD(1.2, 0.95, 1.5);

    public final double enemyHp;
    public final double iron;
    public final double score;

    Difficulty(double enemyHp, double iron, double score) {
        this.enemyHp = enemyHp;
        this.iron = iron;
        this.score = score;
    }
}

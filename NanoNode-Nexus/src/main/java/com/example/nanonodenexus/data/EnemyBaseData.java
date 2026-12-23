package com.example.nanonodenexus.data;

public record EnemyBaseData(
        int hp,
        int hpPerLevel,
        int reward,
        double interval,
        int damage,
        double range,
        String imageName
) {}

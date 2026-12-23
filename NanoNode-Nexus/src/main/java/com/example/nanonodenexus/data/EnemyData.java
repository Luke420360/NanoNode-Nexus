package com.example.nanonodenexus.data;

/** Basiswerte eines Gegners. Tempo in Pixeln pro Sekunde, weight = Kosten im Wellenbudget. */
public record EnemyData(
        String name,
        String description,
        int hp,
        int reward,
        double moveSpeed,
        int damage,
        int armor,
        double weight,
        double size,
        String color,
        String imageName
) {}

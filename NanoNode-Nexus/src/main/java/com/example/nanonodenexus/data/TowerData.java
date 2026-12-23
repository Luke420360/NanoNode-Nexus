package com.example.nanonodenexus.data;

/** Basiswerte eines Turms auf Stufe 1. Reichweite in Zellen, Intervall in Sekunden. */
public record TowerData(
        String name,
        String description,
        int cost,
        int hp,
        int damage,
        double range,
        double interval,
        String color,
        String imageName
) {}

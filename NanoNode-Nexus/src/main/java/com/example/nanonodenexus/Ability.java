package com.example.nanonodenexus;

/** Aktive Fähigkeiten des Operators. */
public enum Ability {
    STRIKE("Orbital Strike", "Q", 28, "Click a target area"),
    FREEZE("Cryo Pulse", "W", 45, "Freezes all visible bots"),
    OVERCLOCK("Overclock", "E", 55, "Towers fire twice as fast"),
    HACK("Hack", "R", 16, "Vex turns the closest bot against the others");

    public final String title;
    public final String key;
    public final double cooldown;
    public final String description;

    Ability(String title, String key, double cooldown, String description) {
        this.title = title;
        this.key = key;
        this.cooldown = cooldown;
        this.description = description;
    }
}

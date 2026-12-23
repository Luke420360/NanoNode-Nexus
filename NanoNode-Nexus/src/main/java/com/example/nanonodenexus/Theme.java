package com.example.nanonodenexus;

import javafx.scene.paint.Color;

/** Farbwelten. Die ersten fünf gehören zu den Sektoren der Kampagne. */
public enum Theme {
    VIOLET("VIOLET SLUMS", "#2a0a45", "#3f085f", "#b14dff", "#ff3cc8", "#0d0418", EnemyType.TITAN),
    ICE("ICE ARCHIVE", "#06203a", "#0a2f52", "#2fd4ff", "#7c8bff", "#030b18", EnemyType.WARDEN),
    TOXIC("TOXIC FOUNDRY", "#0b2a1e", "#113d29", "#5dff8f", "#e4ff3c", "#03110b", EnemyType.HIVE),
    SUNSET("SUNSET STRIP", "#3a0f33", "#54153c", "#ff7a3c", "#ff3ca0", "#16040f", EnemyType.GLITCH),
    CRIMSON("CRIMSON CORE", "#2e0713", "#470b1b", "#ff3355", "#ffc23c", "#120208", EnemyType.ARCHITECT),
    // Freischaltbare Farbwelten ohne eigenen Sektor
    MATRIX("MATRIX", "#031208", "#06200f", "#2bff6a", "#c8ffd6", "#010603", null),
    NOIR("NOIR", "#15151b", "#202028", "#dfe3f2", "#ff3355", "#08080b", null),
    VAPOR("VAPORWAVE", "#2b1450", "#3d1b63", "#ff8ad8", "#6af2ff", "#120722", null);

    public final String title;
    public final Color floorDark;
    public final Color floorLight;
    public final Color wall;
    public final Color accent;
    public final Color fog;
    /** Wächter des Sektors. */
    public final EnemyType boss;

    Theme(String title, String floorDark, String floorLight, String wall, String accent, String fog, EnemyType boss) {
        this.title = title;
        this.floorDark = Color.web(floorDark);
        this.floorLight = Color.web(floorLight);
        this.wall = Color.web(wall);
        this.accent = Color.web(accent);
        this.fog = Color.web(fog);
        this.boss = boss;
    }

    public static Theme forLevel(int level) {
        return values()[Campaign.sector(level)];
    }
}

package com.example.nanonodenexus;

/** Angebote im Schwarzmarkt. Bezahlt wird mit Daten-Chips, der Besitz gilt für alle Läufe. */
public enum Upgrade {
    START_IRON("Seed Money", "+100 iron at the start of every level", "#ffd746", 5, 15, 10),
    CORE("Hardened Core", "+50 core integrity", "#5dff8f", 5, 15, 10),
    VEX("Vex Training", "+20% damage and integrity for Vex", "#b46eff", 5, 15, 10),
    COOLING("Cryo Loop", "-5% ability cooldowns", "#5ac8ff", 4, 20, 10),
    SALVAGE("Chip Scavenger", "+10% data chips", "#ff8228", 3, 25, 15),
    LASER("Prism Laser", "New tower: a beam that burns hotter over time", "#b46eff", 1, 40, 0),
    BAY("Drone Bay", "New tower: wingmen that hunt bots", "#ffbe50", 1, 60, 0),
    CHAIN_REACTION("Chain Reaction", "New perk: fallen bots explode", "#ff5a3c", 1, 30, 0),
    SIPHON("Nano Siphon", "New perk: kills repair the core", "#5dff8f", 1, 30, 0),
    LINK_AMP("Link Amplifier", "New perk: linked towers hit harder", "#b46eff", 1, 30, 0),
    MATRIX("World: Matrix", "Paints every sector in green code", "#2bff6a", 1, 25, 0),
    NOIR("World: Noir", "Black, white and a drop of red", "#dfe3f2", 1, 25, 0),
    VAPOR("World: Vaporwave", "Pastel dreams on a purple floor", "#ff8ad8", 1, 25, 0);

    public final String title;
    public final String description;
    public final String color;
    public final int maxLevel;
    private final int cost;
    private final int costStep;

    Upgrade(String title, String description, String color, int maxLevel, int cost, int costStep) {
        this.title = title;
        this.description = description;
        this.color = color;
        this.maxLevel = maxLevel;
        this.cost = cost;
        this.costStep = costStep;
    }

    /** @param owned schon gekaufte Stufen */
    public int cost(int owned) {
        return cost + costStep * owned;
    }

    /** Farbwelt hinter diesem Angebot oder null. */
    public Theme world() {
        return switch (this) {
            case MATRIX -> Theme.MATRIX;
            case NOIR -> Theme.NOIR;
            case VAPOR -> Theme.VAPOR;
            default -> null;
        };
    }
}

package com.example.nanonodenexus;

/** Dauerhafte Verbesserungen, von denen nach jedem Level eine gewählt wird. Mehrfach stapelbar. */
public enum Perk {
    OVERVOLT("Overvolt", "+15% tower damage", "#ff3c78"),
    LONG_SIGHT("Long Sight", "+8% tower range", "#5ac8ff"),
    RAPID_FIRE("Rapid Fire", "+12% fire rate", "#ffbe3c"),
    SCRAPPER("Scrapper", "+20% iron from kills", "#beff46"),
    NANO_PLATING("Nano Plating", "+40% tower integrity", "#bec8ff"),
    CORE_BOOST("Core Boost", "+150 core integrity, full repair", "#3cff96"),
    COOLANT("Coolant", "-15% ability cooldowns", "#3ce6ff"),
    BULK_ORDER("Bulk Order", "-8% build and upgrade cost", "#ffd746"),
    WAR_CHEST("War Chest", "+400 iron at level start", "#ff8228"),
    DEEP_SCAN("Deep Scan", "Fog retreats 20% faster", "#965aff"),
    // Erst im Schwarzmarkt freizuschalten
    CHAIN_REACTION("Chain Reaction", "Fallen bots explode and hurt others", "#ff5a3c"),
    SIPHON("Nano Siphon", "Every kill repairs the core by 3", "#5dff8f"),
    LINK_AMP("Link Amplifier", "+15% damage for linked towers", "#b46eff");

    public final String title;
    public final String description;
    public final String color;

    Perk(String title, String description, String color) {
        this.title = title;
        this.description = description;
        this.color = color;
    }
}

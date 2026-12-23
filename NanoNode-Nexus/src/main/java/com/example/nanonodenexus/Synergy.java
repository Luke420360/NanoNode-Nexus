package com.example.nanonodenexus;

import java.util.Arrays;
import java.util.List;

/** Kombos benachbarter Türme. Der Bonus gilt für den ersten Turm, solange der zweite direkt daneben steht, auch diagonal. */
public enum Synergy {
    ARC(TowerType.EMP, TowerType.TESLA, "Arc Rounds", "EMP shots jump to a second bot."),
    CONDUCTOR(TowerType.TESLA, TowerType.CRYO, "Superconductor", "Lightning makes 2 more jumps."),
    SHATTER(TowerType.RAIL, TowerType.CRYO, "Shatter", "Railgun deals 60% more to chilled bots."),
    FROST(TowerType.MORTAR, TowerType.CRYO, "Frost Shells", "Mortar blasts chill everything they hit."),
    UPLINK(TowerType.RAIL, TowerType.EMP, "Uplink", "Railgun fires 25% faster."),
    FOCUS(TowerType.LASER, TowerType.TESLA, "Overcharge", "The laser heats up twice as fast."),
    WINGMEN(TowerType.BAY, TowerType.EMP, "Wingmen", "Drone Bay launches one more drone."),
    /** Gilt für jeden Turm neben einer Repair Node. */
    BULWARK(null, TowerType.REPAIR, "Bulwark", "Takes 35% less damage.");

    public final TowerType owner;
    public final TowerType partner;
    public final String title;
    public final String description;

    Synergy(TowerType owner, TowerType partner, String title, String description) {
        this.owner = owner;
        this.partner = partner;
        this.title = title;
        this.description = description;
    }

    public boolean applies(TowerType tower, TowerType neighbor) {
        return neighbor == partner && (owner == null ? tower != partner : tower == owner);
    }

    /** Alle Kombos, an denen dieser Turmtyp beteiligt ist. */
    public static List<Synergy> of(TowerType type) {
        return Arrays.stream(values()).filter(s -> s.owner == null || s.owner == type || s.partner == type).toList();
    }

    /** Kombos zwischen zwei Nachbarn, egal wem sie nützen. */
    public static List<Synergy> between(TowerType a, TowerType b) {
        return Arrays.stream(values()).filter(s -> s.applies(a, b) || s.applies(b, a)).toList();
    }
}

package com.example.nanonodenexus.storage;

import com.example.nanonodenexus.Perk;
import com.example.nanonodenexus.Theme;
import com.example.nanonodenexus.TowerType;
import com.example.nanonodenexus.Upgrade;

import java.util.Map;

/** Was über alle Läufe hinweg erhalten bleibt: Daten-Chips, Käufe im Schwarzmarkt und die gewählte Farbwelt. */
public class Progress {

    private static final String CHIPS = "chips";
    private static final String WORLD = "world";

    private final GameDatabase database;
    private final Map<Upgrade, Integer> owned;
    private int chips;
    private Theme world;

    public Progress(GameDatabase database) {
        this.database = database;
        this.owned = database.getUpgrades();
        this.chips = Integer.parseInt(database.getSetting(CHIPS, "0"));
        String saved = database.getSetting(WORLD, "");
        this.world = saved.isEmpty() ? null : Theme.valueOf(saved);
    }

    public int getChips() {
        return chips;
    }

    public void addChips(int amount) {
        chips += amount;
        database.setSetting(CHIPS, chips);
    }

    public int level(Upgrade upgrade) {
        return owned.getOrDefault(upgrade, 0);
    }

    public boolean isOwned(Upgrade upgrade) {
        return level(upgrade) > 0;
    }

    public boolean canBuy(Upgrade upgrade) {
        return level(upgrade) < upgrade.maxLevel && chips >= upgrade.cost(level(upgrade));
    }

    public boolean buy(Upgrade upgrade) {
        if (!canBuy(upgrade)) return false;
        int level = level(upgrade);
        if (!database.buyUpgrade(upgrade, level + 1, CHIPS, chips - upgrade.cost(level))) return false;
        chips -= upgrade.cost(level);
        owned.put(upgrade, level + 1);
        return true;
    }

    public boolean isUnlocked(TowerType type) {
        return switch (type) {
            case LASER -> isOwned(Upgrade.LASER);
            case BAY -> isOwned(Upgrade.BAY);
            default -> true;
        };
    }

    public boolean isUnlocked(Perk perk) {
        return switch (perk) {
            case CHAIN_REACTION -> isOwned(Upgrade.CHAIN_REACTION);
            case SIPHON -> isOwned(Upgrade.SIPHON);
            case LINK_AMP -> isOwned(Upgrade.LINK_AMP);
            default -> true;
        };
    }

    /** Gewählte Farbwelt oder null, dann gelten die Farben des Sektors. */
    public Theme getWorld() {
        return world;
    }

    public void setWorld(Theme world) {
        this.world = world;
        database.setSetting(WORLD, world == null ? "" : world.name());
    }
}

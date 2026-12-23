package com.example.nanonodenexus;

import java.util.function.Function;
import java.util.function.Predicate;

/** Nebenziele der Missionen. Wer sie schafft, bekommt zusätzliche Daten-Chips. */
public enum Objective {
    CACHES("Collect all " + Game.CACHES + " data caches", g -> g.getStats().caches >= Game.CACHES,
            g -> g.getStats().caches + "/" + Game.CACHES),
    NO_LOSSES("Lose no more than 2 towers", g -> g.getStats().towersLost <= 2, g -> g.getStats().towersLost + " lost"),
    FAST("Destroy the Nexus before wave 13", g -> g.getDirector().getWave() < 13, g -> "wave " + g.getDirector().getWave()),
    UNTOUCHED("Keep the core above 70%", g -> g.getStats().lowestCorePercent > 70, g -> "lowest " + g.getStats().lowestCorePercent + "%"),
    HACKS("Hack 3 bots with Vex", g -> g.getStats().hacks >= 3, g -> g.getStats().hacks + "/3"),
    LINKS("Have 4 tower links at once", g -> g.getStats().mostLinks >= 4, g -> g.getStats().mostLinks + "/4");

    public final String title;
    private final Predicate<Game> condition;
    private final Function<Game, String> progress;

    Objective(String title, Predicate<Game> condition, Function<Game, String> progress) {
        this.title = title;
        this.condition = condition;
        this.progress = progress;
    }

    public boolean isMet(Game game) {
        return condition.test(game);
    }

    public String progress(Game game) {
        return progress.apply(game);
    }
}

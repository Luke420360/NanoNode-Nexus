package com.example.nanonodenexus;

import java.util.Arrays;
import java.util.stream.Collectors;

/** Zählt innerhalb eines Levels mit, was die Nebenziele brauchen. */
public class MissionStats {

    public int caches;
    public int towersLost;
    public int hacks;
    public int mostLinks;
    public int lowestCorePercent = 100;

    public String serialize() {
        return Arrays.stream(new int[]{caches, towersLost, hacks, mostLinks, lowestCorePercent})
                .mapToObj(String::valueOf).collect(Collectors.joining(","));
    }

    /** Ältere Spielstände haben noch keine Werte, dann beginnt die Zählung neu. */
    public static MissionStats deserialize(String values) {
        MissionStats stats = new MissionStats();
        if (values == null || values.isBlank()) return stats;
        int[] v = Arrays.stream(values.split(",")).mapToInt(Integer::parseInt).toArray();
        stats.caches = v[0];
        stats.towersLost = v[1];
        stats.hacks = v[2];
        stats.mostLinks = v[3];
        stats.lowestCorePercent = v[4];
        return stats;
    }
}

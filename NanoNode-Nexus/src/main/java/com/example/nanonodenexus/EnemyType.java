package com.example.nanonodenexus;

import com.example.nanonodenexus.bosses.*;
import com.example.nanonodenexus.data.EnemyData;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.geometry.Point2D;

import static com.almasb.fxgl.dsl.FXGL.getAssetLoader;

/** Alle Gegnertypen. Die Werte liegen in assets/enemies/*.json. */
public enum EnemyType {
    // Datei, ab Level, ab Welle
    DRONE("enemy", 1, 1),
    RUNNER("runner", 1, 2),
    TANK("tank", 1, 4),
    MEDIC("medic", 2, 2),
    SPLITTER("splitter", 2, 4),
    PHANTOM("phantom", 3, 2),
    /** Entsteht nur aus einem Splitter. */
    SWARM("swarm", Integer.MAX_VALUE, Integer.MAX_VALUE),
    // Bosse, werden vom WaveDirector gezielt eingesetzt
    TITAN("titan", Titan::new),
    WARDEN("warden", Warden::new),
    HIVE("hive", Hive::new),
    GLITCH("glitch", Glitch::new),
    ARCHITECT("architect", Architect::new),
    /** Endgegner, erscheint erst nach dem letzten Nexus. */
    OVERMIND("overmind", Overmind::new);

    /** Baut den passenden Gegner. */
    private interface Constructor {
        Enemy create(EnemyType type, Point2D start, double hpScale, SpriteView view);
    }

    private final String file;
    private final int minLevel;
    private final int minWave;
    private final Constructor constructor;
    private EnemyData data;

    EnemyType(String file, int minLevel, int minWave) {
        this(file, minLevel, minWave, Enemy::new);
    }

    EnemyType(String file, Constructor bossConstructor) {
        this(file, Integer.MAX_VALUE, Integer.MAX_VALUE, bossConstructor);
    }

    EnemyType(String file, int minLevel, int minWave, Constructor constructor) {
        this.file = file;
        this.minLevel = minLevel;
        this.minWave = minWave;
        this.constructor = constructor;
    }

    public Enemy create(Point2D start, double hpScale, SpriteView view) {
        return constructor.create(this, start, hpScale, view);
    }

    public boolean isBoss() {
        return ordinal() >= TITAN.ordinal();
    }

    /** Spätere Level bringen alle früher eingeführten Typen eine Welle eher. */
    public boolean isUnlocked(int level, int wave) {
        return level >= minLevel && wave >= Math.max(1, minWave - (level - minLevel));
    }

    public EnemyData data() {
        if (data == null) {
            data = getAssetLoader().loadJSON("enemies/" + file + ".json", EnemyData.class).orElseThrow();
        }
        return data;
    }
}

package com.example.nanonodenexus;

import com.example.nanonodenexus.data.TowerData;
import com.example.nanonodenexus.towers.*;
import javafx.scene.paint.Color;

import java.util.function.Function;

import static com.almasb.fxgl.dsl.FXGL.getAssetLoader;

/** Alle baubaren Türme. Die Werte liegen in assets/towers/*.json. */
public enum TowerType {
    EMP("tower", DefenseTowerSimple::new),
    CRYO("cryo", CryoTower::new),
    TESLA("tesla", TeslaTower::new),
    MORTAR("mortar", MortarTower::new),
    RAIL("rail", RailTower::new),
    REPAIR("repair", RepairTower::new),
    LASER("laser", LaserTower::new),
    BAY("bay", DroneBay::new);

    private final String file;
    private final Function<Point, DefenseTower> constructor;
    private TowerData data;

    TowerType(String file, Function<Point, DefenseTower> constructor) {
        this.file = file;
        this.constructor = constructor;
    }

    public DefenseTower create(Point position) {
        return constructor.apply(position);
    }

    public TowerData data() {
        if (data == null) {
            data = getAssetLoader().loadJSON("towers/" + file + ".json", TowerData.class).orElseThrow();
        }
        return data;
    }

    public Color color() {
        return Color.web(data().color());
    }
}

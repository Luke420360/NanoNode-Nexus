package com.example.nanonodenexus.ui;

import com.example.nanonodenexus.Campaign;
import com.example.nanonodenexus.Theme;
import com.example.nanonodenexus.data.MissionData;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.text.Text;

/** Kopf der Missionsbesprechung: Titel, Nebenziel und die Route durch die fünf Sektoren. */
public final class CampaignMap {

    private static final double STEP = 104;

    private CampaignMap() {
    }

    public static Node briefing(int level, MissionData mission) {
        Theme sector = Theme.forLevel(level);
        VBox box = Neon.column(24,
                Neon.label(sector.title, 30, sector.wall),
                Neon.heading("MISSION " + level, 26, Neon.MUTED),
                Neon.heading(mission.title().toUpperCase(), 44, sector.wall),
                Neon.label("Bonus goal: " + mission.objective().title, 30, Neon.YELLOW),
                map(level));
        box.setAlignment(Pos.CENTER);
        return box;
    }

    /** @param current laufende Mission, davor gilt alles als geschafft */
    static Node map(int current) {
        Group map = new Group();
        for (int level = 1; level <= Campaign.MISSIONS; level++) {
            Theme sector = Theme.forLevel(level);
            double x = (level - 1) * STEP;
            double y = level % 2 == 0 ? 46 : 0;
            if (level < Campaign.MISSIONS) {
                Line line = new Line(x, y, x + STEP, y == 0 ? 46 : 0);
                line.setStroke(level < current ? sector.wall : Neon.MUTED);
                line.setOpacity(level < current ? 1 : 0.35);
                line.setStrokeWidth(3);
                map.getChildren().add(line);
            }
        }
        for (int level = 1; level <= Campaign.MISSIONS; level++) {
            Theme sector = Theme.forLevel(level);
            double r = level == current ? 26 : 18;
            Polygon node = new Polygon(0, -r, r, 0, 0, r, -r, 0);
            node.setFill(level < current ? sector.wall : level == current ? Color.WHITE : Color.rgb(20, 8, 44));
            node.setStroke(level <= current ? sector.wall : Neon.MUTED);
            node.setStrokeWidth(3);
            if (level == current) node.setEffect(new DropShadow(30, sector.wall));
            node.setTranslateX((level - 1) * STEP);
            node.setTranslateY(level % 2 == 0 ? 46 : 0);
            Text number = Neon.label(String.valueOf(level), 24, level <= current ? Color.rgb(12, 4, 28) : Neon.MUTED);
            number.setTranslateX((level - 1) * STEP - number.getLayoutBounds().getWidth() / 2);
            number.setTranslateY((level % 2 == 0 ? 46 : 0) + 7);
            map.getChildren().addAll(node, number);
        }
        return map;
    }
}

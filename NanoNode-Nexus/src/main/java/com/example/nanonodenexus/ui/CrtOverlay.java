package com.example.nanonodenexus.ui;

import com.almasb.fxgl.dsl.FXGL;
import javafx.scene.Group;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.*;
import javafx.scene.shape.Rectangle;

/** Röhrenmonitor: Bildzeilen und dunkle Ecken über dem ganzen Bild. */
public class CrtOverlay extends Group {

    public CrtOverlay() {
        double width = FXGL.getAppWidth();
        double height = FXGL.getAppHeight();

        WritableImage line = new WritableImage(1, 4);
        for (int y = 0; y < 4; y++) line.getPixelWriter().setColor(0, y, Color.color(0, 0, 0, y < 2 ? 0 : 0.2));
        Rectangle scanlines = new Rectangle(width, height, new ImagePattern(line, 0, 0, 1, 4, false));

        Rectangle vignette = new Rectangle(width, height, new RadialGradient(0, 0, 0.5, 0.5, 0.75, true, CycleMethod.NO_CYCLE,
                new Stop(0.7, Color.TRANSPARENT), new Stop(1, Color.rgb(4, 0, 14, 0.35))));

        getChildren().addAll(scanlines, vignette);
        setMouseTransparent(true);
    }
}

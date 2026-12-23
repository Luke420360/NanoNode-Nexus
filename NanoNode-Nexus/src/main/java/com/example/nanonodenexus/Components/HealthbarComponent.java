package com.example.nanonodenexus.Components;

import com.almasb.fxgl.dsl.components.view.ChildViewComponent;
import com.example.nanonodenexus.Entity;
import com.example.nanonodenexus.Game;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

/** Lebensbalken über einem Objekt, normalerweise erst nach dem ersten Treffer sichtbar. */
public class HealthbarComponent extends ChildViewComponent {

    private static final Color FULL = Color.web("#5dff8f");
    private static final Color EMPTY = Color.web("#ff2d55");

    private final Entity owner;
    private final double width;
    private final boolean alwaysVisible;
    private final Rectangle bar;

    public HealthbarComponent(Entity owner, double width, boolean alwaysVisible) {
        super((Game.CELL - width) / 2, alwaysVisible && width > 50 ? -14 : -5, false);
        this.owner = owner;
        this.width = width;
        this.alwaysVisible = alwaysVisible;

        Rectangle back = new Rectangle(-1, -1, width + 2, 6);
        back.setFill(Color.rgb(8, 2, 20, 0.85));
        bar = new Rectangle(0, 0, width, 4);
        getViewRoot().getChildren().addAll(back, bar);
        getViewRoot().setVisible(alwaysVisible);
    }

    @Override
    public void onUpdate(double tpf) {
        double ratio = owner.getHpRatio();
        getViewRoot().setVisible(alwaysVisible || ratio < 1);
        bar.setWidth(width * ratio);
        bar.setFill(EMPTY.interpolate(FULL, ratio));
    }
}

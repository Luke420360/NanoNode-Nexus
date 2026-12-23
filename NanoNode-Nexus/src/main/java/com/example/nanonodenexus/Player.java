package com.example.nanonodenexus;

import com.almasb.fxgl.dsl.FXGL;
import com.example.nanonodenexus.audio.AudioManager;
import com.example.nanonodenexus.data.PlayerData;
import com.example.nanonodenexus.ui.SpriteView;
import javafx.scene.paint.Color;

/** Der Operator oben links. Fällt er, ist der Lauf vorbei. */
public class Player extends Base {

    public static final Point CELL = new Point(0, 0);

    private final SpriteView view;
    private double poseTimer;
    private double soundTimer;

    protected Player(PlayerData data, SpriteView view) {
        super(CELL, data.hp(), EntityType.PLAYER);
        this.view = view;
    }

    @Override
    public void onAdded() {
        super.onAdded();
        view.setFrame(0);
    }

    @Override
    public void onUpdate(double tpf) {
        view.update(tpf);
        soundTimer -= tpf;
        if (poseTimer > 0) {
            poseTimer -= tpf;
            if (poseTimer <= 0) view.setFrame(0);
        }
    }

    /** Kurze Kommando-Pose beim Bauen und beim Einsatz von Fähigkeiten. */
    public void command() {
        view.setFrame(1);
        poseTimer = 0.45;
    }

    @Override
    protected void onDamaged(int damage) {
        view.flash();
        effects().burst(getCenter().getX(), getCenter().getY(), Color.web("#ff3355"), 14, 150, 0.5, 4);
        effects().shake(7);
        FXGL.<MainApp>getAppCast().getHud().flashDamage();
        if (soundTimer <= 0) {
            AudioManager.play("damage");
            soundTimer = 0.25;
        }
    }

    @Override
    public Color getColor() {
        return Color.web("#3cebff");
    }

    @Override
    protected void onDeath() {
        game().onPlayerDeath();
    }
}

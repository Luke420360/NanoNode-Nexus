package com.example.nanonodenexus.ui;

import com.almasb.fxgl.app.scene.FXGLMenu;
import com.almasb.fxgl.app.scene.MenuType;
import com.almasb.fxgl.dsl.FXGL;
import com.almasb.fxgl.scene.Scene;
import com.example.nanonodenexus.MainApp;
import com.example.nanonodenexus.storage.GameDatabase;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

/** Menü während des Spiels (ESC). */
public class PauseMenu extends FXGLMenu {

    private final StackPane center = new StackPane();

    public PauseMenu() {
        super(MenuType.GAME_MENU);
        center.setPrefSize(getAppWidth(), getAppHeight());
        getContentRoot().getChildren().addAll(new Rectangle(getAppWidth(), getAppHeight(), Color.rgb(8, 2, 20, 0.72)), center);
    }

    private static MainApp app() {
        return FXGL.getAppCast();
    }

    @Override
    public void onEnteredFrom(Scene previous) {
        showHome();
    }

    private void showHome() {
        double w = 340;
        double h = 50;
        VBox menu = Neon.column(14, Neon.heading("PAUSED", 28, Neon.CYAN),
                new Neon.Button("RESUME", w, h, 28, Neon.GREEN, this::fireResume),
                new Neon.Button("SAVE GAME", w, h, 28, Neon.CYAN, () -> show(MenuPages.save(app(), this::showHome))),
                new Neon.Button("LOAD GAME", w, h, 28, Neon.CYAN, () -> show(MenuPages.load(app(), this::showHome))),
                new Neon.Button("RESTART LEVEL", w, h, 28, Neon.YELLOW, () -> app().loadGame(GameDatabase.AUTOSAVE)),
                new Neon.Button("HOW TO PLAY", w, h, 28, Neon.CYAN, () -> show(MenuPages.help(this::showHome))),
                new Neon.Button("SETTINGS", w, h, 28, Neon.CYAN, () -> show(MenuPages.settings(app(), this::showHome))),
                new Neon.Button("MAIN MENU", w, h, 28, Neon.RED, () -> getController().gotoMainMenu()));
        menu.setAlignment(Pos.CENTER);
        VBox.setMargin(menu.getChildren().getFirst(), new javafx.geometry.Insets(0, 0, 16, 0));
        show(Neon.dialog(460, 620, Neon.CYAN, menu));
    }

    private void show(Node page) {
        center.getChildren().setAll(page);
    }
}

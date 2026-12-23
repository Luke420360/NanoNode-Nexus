package com.example.nanonodenexus.ui;

import com.example.nanonodenexus.*;
import com.example.nanonodenexus.audio.AudioManager;
import com.example.nanonodenexus.storage.GameDatabase;
import com.example.nanonodenexus.storage.SaveGame;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Unterseiten, die sich Hauptmenü und Pausenmenü teilen. */
final class MenuPages {

    private static final double WIDTH = 760;
    private static final double HEIGHT = 640;

    private MenuPages() {
    }

    private static StackPane page(String title, Color color, Node content, Runnable back) {
        VBox box = Neon.column(22, Neon.heading(title, 24, color), content, Neon.spacer(),
                new Neon.Button("BACK", 180, 44, 26, color, back));
        box.setAlignment(Pos.TOP_CENTER);
        return Neon.dialog(WIDTH, HEIGHT, color, box);
    }

    static Node settings(MainApp app, Runnable back) {
        WindowManager window = app.getWindow();
        Neon.Button fullscreen = new Neon.Button("", 220, 42, 24, Neon.CYAN, () -> { });
        Runnable refresh = () -> fullscreen.setText(window.isFullscreen() ? "FULLSCREEN: ON" : "FULLSCREEN: OFF");
        fullscreen.setOnMouseClicked(e -> {
            window.toggleFullscreen();
            refresh.run();
        });
        refresh.run();

        HBox sizes = Neon.row(10);
        Map<String, Double> scales = new java.util.LinkedHashMap<>();
        scales.put("SMALL", 0.55);
        scales.put("MEDIUM", 0.75);
        scales.put("LARGE", 1.0);
        scales.forEach((name, scale) -> sizes.getChildren().add(new Neon.Button(name, 110, 42, 24, Neon.CYAN, () -> {
            window.setScale(scale);
            refresh.run();
        })));

        GridPane grid = new GridPane();
        grid.setHgap(30);
        grid.setVgap(24);
        grid.setAlignment(Pos.CENTER);
        grid.addRow(0, caption("Display (F11 or F)"), fullscreen);
        grid.addRow(1, caption("Window size"), sizes);
        grid.addRow(2, caption("Music"), new Neon.Slider(350, AudioManager.getMusicVolume(), Neon.PINK, app::setMusicVolume));
        grid.addRow(3, caption("Sound effects"), new Neon.Slider(350, AudioManager.getSoundVolume(), Neon.PINK, app::setSoundVolume));
        grid.addRow(4, caption("CRT scanlines"), toggle(app.isCrtEnabled(), app::setCrtEnabled));
        grid.addRow(5, caption("Screen shake"), toggle(app.isShakeEnabled(), app::setShakeEnabled));
        Text hint = Neon.label("Drag the window edges for any size in between.", 20, Neon.MUTED);
        VBox content = Neon.column(26, grid, hint);
        content.setAlignment(Pos.CENTER);
        return page("SETTINGS", Neon.CYAN, content, back);
    }

    private static Text caption(String text) {
        return Neon.label(text, 26, Neon.TEXT);
    }

    private static Node toggle(boolean initial, java.util.function.Consumer<Boolean> onChange) {
        boolean[] on = {initial};
        Neon.Button[] button = new Neon.Button[1];
        button[0] = new Neon.Button(initial ? "ON" : "OFF", 110, 38, 24, Neon.PINK, () -> {
            on[0] = !on[0];
            button[0].setText(on[0] ? "ON" : "OFF");
            onChange.accept(on[0]);
        });
        return button[0];
    }

    static Node highscores(GameDatabase database, Runnable back) {
        GridPane grid = new GridPane();
        grid.setHgap(34);
        grid.setVgap(9);
        grid.setAlignment(Pos.CENTER);
        String[] head = {"#", "CALLSIGN", "SCORE", "LVL", "KILLS", "MODE", "DATE"};
        for (int i = 0; i < head.length; i++) grid.add(Neon.label(head[i], 22, Neon.MUTED), i, 0);

        List<GameDatabase.Highscore> scores = database.getHighscores(10);
        for (int i = 0; i < scores.size(); i++) {
            GameDatabase.Highscore s = scores.get(i);
            Color color = i == 0 ? Neon.YELLOW : i < 3 ? Neon.PINK : Neon.TEXT;
            Object[] cells = {i + 1, s.name(), number(s.score()), s.level(), s.kills(), s.difficulty(), s.created().substring(0, 10)};
            for (int c = 0; c < cells.length; c++) grid.add(Neon.label(String.valueOf(cells[c]), 25, color), c, i + 1);
        }
        Node content = scores.isEmpty() ? Neon.label("No runs recorded yet. Be the first.", 28, Neon.TEXT) : grid;
        return page("HALL OF FAME", Neon.YELLOW, content, back);
    }

    static Node load(MainApp app, Runnable back) {
        return slots(app, "LOAD GAME", Neon.GREEN, back, false);
    }

    static Node save(MainApp app, Runnable back) {
        return slots(app, "SAVE GAME", Neon.GREEN, back, true);
    }

    private static Node slots(MainApp app, String title, Color color, Runnable back, boolean saving) {
        VBox list = Neon.column(14);
        list.setAlignment(Pos.CENTER);
        StackPane page = page(title, color, list, back);
        fillSlots(app, list, saving);
        return page;
    }

    private static void fillSlots(MainApp app, VBox list, boolean saving) {
        list.getChildren().clear();
        Map<Integer, SaveGame.Info> saves = app.getDatabase().listSaves().stream()
                .collect(Collectors.toMap(SaveGame.Info::slot, Function.identity()));
        for (int slot = saving ? 1 : GameDatabase.AUTOSAVE; slot <= GameDatabase.SLOTS; slot++) {
            int target = slot;
            SaveGame.Info info = saves.get(slot);
            String name = slot == GameDatabase.AUTOSAVE ? "AUTO" : "SLOT " + slot;
            String details = info == null ? "empty" : "Level %d  Wave %d  %s  %s  %s".formatted(info.level(), info.wave(),
                    number(info.score()), info.difficulty(), info.created().substring(5, 16));
            Neon.Button main = new Neon.Button(name + "   " + details, 590, 58, 25, Neon.GREEN, () -> {
                if (saving) {
                    app.saveGame(target);
                    fillSlots(app, list, true);
                } else {
                    app.loadGame(target);
                }
            });
            main.setEnabled(saving || info != null);
            Neon.Button delete = new Neon.Button("X", 48, 58, 25, Neon.RED, () -> {
                app.getDatabase().deleteSave(target);
                fillSlots(app, list, saving);
            });
            delete.setEnabled(info != null);
            HBox row = Neon.row(10, main, delete);
            row.setAlignment(Pos.CENTER);
            list.getChildren().add(row);
        }
    }

    static Node help(Runnable back) {
        VBox text = Neon.column(9);
        String[][] lines = {
                {"GOAL", "Find the Nexus in the fog and destroy it with your towers."},
                {"FOG", "Every kill pushes the fog back. Build only where you can see."},
                {"IRON", "Kills, data caches and early waves pay for towers and upgrades."},
                {"i", "Point at an i, a tower or an ability. Pause to inspect bots."},
                {"1 - 8", "Pick a tower, then click a cell. Right click cancels."},
                {"CLICK", "Select a tower to upgrade (U), sell (X) or change targeting (T)."},
                {"VEX", "Right click or arrow keys. Vex sees in the fog, R hacks a bot."},
                {"LINKS", "Neighboring towers form combos. The preview shows them."},
                {"Q W E R", "Orbital Strike, Cryo Pulse, Overclock, Hack."},
                {"SPACE", "Pause the action and keep building."},
                {"TAB / N", "Change speed. Call the next wave for bonus iron."},
                {"S / F11", "Save to slot 1. Toggle fullscreen (F works too)."},
                {"ESC", "Menu. Everything also works with the mouse alone."}
        };
        for (String[] line : lines) {
            Text key = Neon.label(line[0], 24, Neon.PINK);
            StackPane keyBox = new StackPane(key);
            keyBox.setAlignment(Pos.CENTER_LEFT);
            keyBox.setMinWidth(100);
            text.getChildren().add(Neon.row(10, keyBox, Neon.label(line[1], 24, Neon.TEXT)));
        }
        return page("HOW TO PLAY", Neon.PINK, text, back);
    }

    static String number(int value) {
        return String.format(Locale.US, "%,d", value);
    }
}

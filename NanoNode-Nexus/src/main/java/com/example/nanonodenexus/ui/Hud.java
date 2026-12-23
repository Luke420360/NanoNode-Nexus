package com.example.nanonodenexus.ui;

import com.almasb.fxgl.dsl.FXGL;
import com.example.nanonodenexus.*;
import com.example.nanonodenexus.data.EnemyData;
import com.example.nanonodenexus.data.LineData;
import com.example.nanonodenexus.data.TowerData;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;

import java.util.*;

/** Anzeige im Spiel: nur das Nötigste, Einzelheiten erscheinen beim Zeigen auf ein i, einen Turm oder eine Fähigkeit. */
public class Hud extends Group {

    public static final int PANEL_WIDTH = 288;
    private static final double INNER = PANEL_WIDTH - 32;
    private static final double MESSAGE_TIME = 6;
    private static final String HEART = "M10 18 L1 9 L1 4 L4 1 L7 1 L10 4 L13 1 L16 1 L19 4 L19 9 Z";
    private static final String INGOT = "M5 3 L15 3 L20 16 L0 16 Z";
    private static final String CORNERS = "M0 6 V0 H6 V2.5 H2.5 V6 Z M12 0 H18 V6 H15.5 V2.5 H12 Z "
            + "M18 12 V18 H12 V15.5 H15.5 V12 Z M6 18 H0 V12 H2.5 V15.5 H6 Z";

    private final MainApp app;
    private final InfoTip tip = new InfoTip();

    // links
    private final Text level = Neon.heading("", 20, Neon.PINK);
    private final Neon.Bar coreBar = new Neon.Bar(INNER - 34, 16, Neon.GREEN);
    private final Neon.Bar vexBar = new Neon.Bar(INNER - 34, 8, Color.web("#b46eff"));
    private final Text iron = Neon.heading("", 22, Neon.YELLOW);
    private final Text combo = Neon.label("", 28, Neon.PINK);
    private final Text wave = Neon.label("", 30, Neon.CYAN);
    private final Text waveState = Neon.label("", 26, Neon.TEXT);
    private final Neon.Button callWave;
    private final HBox forecast = Neon.row(2);
    private List<EnemyType> shownForecast = List.of();
    private final Map<Ability, AbilityButton> abilities = new EnumMap<>(Ability.class);
    private final Rectangle speedMarker = new Rectangle(46, 3, Neon.GREEN);

    // rechts
    private final Map<TowerType, ShopCard> shop = new EnumMap<>(TowerType.class);
    private final Text selectionTitle = Neon.label("", 28, Neon.CYAN);
    private final Neon.Bar towerBar = new Neon.Bar(INNER, 10, Neon.GREEN);
    private final Neon.Button upgrade;
    private final Neon.Button sell;
    private final Neon.Button targeting;
    private final VBox selection;
    private final Text message = Neon.wrapped("", 22, Neon.CYAN, INNER);
    private final ImageView speaker = new ImageView();
    private final HBox messageRow = Neon.row(12, speaker, message);
    private String messageLine = "";
    private double messageAge;

    // Spielfeld
    private final Text info = Neon.heading("", 32, Neon.PINK);
    private final Rectangle damageFlash = new Rectangle(Game.FIELD, Game.FIELD, Neon.RED);
    private final VBox bossBox;
    private final Text bossName = Neon.heading("", 16, Neon.RED);
    private final Neon.Bar bossBar = new Neon.Bar(520, 14, Neon.RED);
    private final Text pausedLabel = Neon.heading("PAUSED", 16, Neon.YELLOW);
    private double infoTimer;

    public Hud(MainApp app) {
        this.app = app;
        callWave = new Neon.Button("CALL WAVE", INNER, 38, 24, Neon.CYAN, () -> app.getGame().callNextWave());
        upgrade = new Neon.Button("", INNER, 38, 24, Neon.GREEN, app::upgradeSelected);
        sell = new Neon.Button("", (INNER - 8) / 2, 36, 22, Neon.RED, app::sellSelected);
        targeting = new Neon.Button("", (INNER - 8) / 2, 36, 22, Neon.CYAN, app::cycleTargeting);
        selection = Neon.column(10, Neon.row(0, selectionTitle, Neon.spacer(), tip.icon(this::selectionInfo)),
                towerBar, upgrade, Neon.row(8, sell, targeting));

        bossBox = Neon.column(6, bossName, bossBar);
        getChildren().addAll(buildField(), buildLeft(), buildRight(), tip);
    }

    // --- Aufbau ---

    private Node buildField() {
        damageFlash.setOpacity(0);
        bossBox.setAlignment(Pos.TOP_CENTER);
        bossBox.setPrefWidth(Game.FIELD);
        bossBox.setTranslateY(18);
        pausedLabel.setTranslateX((Game.FIELD - pausedLabel.getLayoutBounds().getWidth()) / 2);
        pausedLabel.setTranslateY(Game.FIELD - 24);
        Group field = new Group(damageFlash, bossBox, pausedLabel, info);
        field.setTranslateX(PANEL_WIDTH);
        field.setMouseTransparent(true);
        return field;
    }

    private static Pane panel(double x, VBox content) {
        Rectangle back = new Rectangle(PANEL_WIDTH, Game.FIELD, Color.rgb(10, 3, 24));
        Rectangle edge = new Rectangle(x == 0 ? PANEL_WIDTH - 3 : 0, 0, 3, Game.FIELD);
        edge.setFill(Neon.PINK);
        content.setPrefSize(INNER, Game.FIELD - 32);
        content.setLayoutX(16);
        content.setLayoutY(16);
        Pane pane = new Pane(back, edge, content);
        pane.setTranslateX(x);
        return pane;
    }

    private Node buildLeft() {
        HBox abilityRow = Neon.row(8);
        for (Ability ability : Ability.values()) {
            AbilityButton button = new AbilityButton(ability);
            abilities.put(ability, button);
            abilityRow.getChildren().add(button);
        }

        HBox speeds = Neon.row(8);
        String[] labels = {"||", "1x", "2x", "3x"};
        for (int i = 0; i < labels.length; i++) {
            int speed = i;
            speeds.getChildren().add(new Neon.Button(labels[i], 58, 36, 24, Neon.GREEN, () -> app.setSpeed(speed)));
        }
        Pane marker = new Pane(speedMarker);
        marker.setMinHeight(4);

        Neon.Button fullscreen = new Neon.Button(Neon.icon(CORNERS, Neon.CYAN), 52, 40, Neon.CYAN,
                () -> app.getWindow().toggleFullscreen());
        tip.attach(fullscreen, () -> new InfoTip.Content("Fullscreen", Neon.CYAN, "Key F or F11"));
        tip.attach(callWave, () -> new InfoTip.Content("Call wave", Neon.CYAN,
                "Start the next wave early. Every second saved pays bonus iron.\n\nKey N"));
        forecast.setMinHeight(54);
        forecast.setPickOnBounds(true);
        tip.attach(forecast, this::forecastInfo);
        tip.attach(speeds, () -> new InfoTip.Content("Speed", Neon.GREEN, "SPACE pauses, building still works.\nTAB changes the speed."));

        ImageView vexIcon = new ImageView(SpriteView.load("players/vex_0.png"));
        vexIcon.setFitWidth(34);
        vexIcon.setFitHeight(34);
        HBox vexRow = Neon.row(7, vexIcon, vexBar);
        vexRow.setTranslateX(-7);
        vexRow.setPickOnBounds(true);
        tip.attach(vexRow, this::vexInfo);

        VBox content = Neon.column(10,
                Neon.row(0, level, Neon.spacer(), tip.icon(this::missionInfo)), gap(10),
                Neon.row(14, Neon.icon(HEART, Neon.RED), coreBar),
                vexRow, gap(4),
                Neon.row(14, Neon.icon(INGOT, Neon.YELLOW), iron, Neon.spacer(), combo), gap(26),
                Neon.row(0, wave, Neon.spacer(), waveState), callWave, forecast, gap(16),
                abilityRow, gap(26),
                speeds, marker,
                Neon.spacer(), Neon.row(8, new Neon.Button("MENU", INNER - 60, 40, 24, Neon.CYAN, app::openMenu), fullscreen));
        return panel(0, content);
    }

    private Node buildRight() {
        GridPane cards = new GridPane();
        cards.setHgap(8);
        cards.setVgap(8);
        for (TowerType type : TowerType.values()) {
            ShopCard card = new ShopCard(type);
            shop.put(type, card);
            cards.add(card, type.ordinal() % 2, type.ordinal() / 2);
        }
        VBox content = Neon.column(10,
                Neon.row(0, Neon.label("TOWERS", 24, Neon.MUTED), Neon.spacer(), tip.icon(this::towersInfo)),
                cards, gap(16), selection, Neon.spacer(), messageRow);
        return panel(PANEL_WIDTH + Game.FIELD, content);
    }

    private static Region gap(double height) {
        Region region = new Region();
        region.setMinHeight(height);
        return region;
    }

    // --- Aktualisierung je Bild ---

    public void update(Game game, double tpf) {
        level.setText("LEVEL " + game.getLevel());
        coreBar.set(game.getPlayer().getHpRatio());
        coreBar.setColor(healthColor(game.getPlayer().getHpRatio()));
        vexBar.set(game.getVex().getHpRatio());
        iron.setText(MenuPages.number(game.getIron()));
        combo.setText(game.getComboFactor() > 1 ? String.format(Locale.US, "x%.1f", game.getComboFactor()) : "");
        combo.setOpacity(0.35 + 0.65 * game.getComboRatio());

        updateWave(game);
        abilities.forEach((ability, button) -> button.update(game));
        speedMarker.setTranslateX(6 + app.getSpeed() * 66);
        shop.forEach((type, card) -> card.update(game));
        updateSelection(game);
        updateMessage(tpf);
        updateField(game, tpf);
        tip.update(tpf, findPointedBot(game));
    }

    private static Color healthColor(double ratio) {
        return Neon.RED.interpolate(Neon.GREEN, ratio);
    }

    private void updateWave(Game game) {
        WaveDirector director = game.getDirector();
        if (game.isFinalBattle()) {
            wave.setText("FINAL BATTLE");
            waveState.setText("");
            callWave.setEnabled(false);
            forecast.setVisible(false);
            return;
        }
        forecast.setVisible(true);
        wave.setText(director.getWave() == 0 ? "PREPARE" : "WAVE " + director.getWave());
        waveState.setText(director.isSpawning() ? "" : (int) Math.ceil(director.getCountdown()) + "s");
        callWave.setEnabled(!director.isSpawning());

        List<EnemyType> next = director.getUpcoming(game.getLevel());
        if (next == shownForecast) return;
        shownForecast = next;
        forecast.getChildren().clear();
        count(next).forEach((type, amount) -> {
            ImageView icon = new ImageView(SpriteView.load("enemies/" + type.data().imageName() + "_0.png"));
            icon.setFitWidth(34);
            icon.setFitHeight(34);
            VBox box = Neon.column(0, icon, Neon.label(String.valueOf(amount), 20, type.isBoss() ? Neon.RED : Neon.MUTED));
            box.setAlignment(Pos.CENTER);
            forecast.getChildren().add(box);
        });
    }

    private static Map<EnemyType, Integer> count(List<EnemyType> bots) {
        Map<EnemyType, Integer> counts = new EnumMap<>(EnemyType.class);
        for (EnemyType type : bots) counts.merge(type, 1, Integer::sum);
        return counts;
    }

    /** Bot unter dem Mauszeiger, aber nur wenn dort gerade nichts gebaut oder beschossen werden soll. */
    private InfoTip.FieldTarget findPointedBot(Game game) {
        boolean building = app.getSelectedType() != null && app.getSpeed() > 0;
        if (building || app.isStrikeArmed()) return null;
        Point2D mouse = FXGL.getInput().getMousePositionWorld();
        for (Enemy enemy : game.getEnemies()) {
            Point2D center = enemy.getCenter();
            if (!game.isVisible(enemy.getCell()) || center.distance(mouse) > Game.CELL * 0.5 * enemy.getData().size()) continue;
            return new InfoTip.FieldTarget(enemy, center.getX(), center.getY(), () -> botInfo(enemy));
        }
        return null;
    }

    private void updateSelection(Game game) {
        DefenseTower tower = app.getSelectedTower();
        selection.setVisible(tower != null);
        if (tower == null) return;

        selectionTitle.setText(tower.getData().name() + "  L" + tower.getLevel());
        selectionTitle.setFill(tower.getColor());
        towerBar.set(tower.getHpRatio());
        towerBar.setColor(healthColor(tower.getHpRatio()));
        upgrade.setText(tower.canUpgrade() ? "UPGRADE  " + tower.getUpgradeCost() : "MAX LEVEL");
        upgrade.setEnabled(tower.canUpgrade() && game.getIron() >= tower.getUpgradeCost());
        sell.setText("SELL " + tower.getSellValue());
        targeting.setVisible(tower.getType() != TowerType.CRYO && tower.getType() != TowerType.REPAIR
                && tower.getType() != TowerType.BAY);
        targeting.setText(tower.getTargetMode().name());
    }

    // --- Texte der Infofenster ---

    private InfoTip.Content missionInfo() {
        Game game = app.getGame();
        Player player = game.getPlayer();
        int bots = game.getEnemies().size() + game.getDirector().getQueue().size();
        String text = """
                Core %d/%d
                Score %s
                Kills %d
                Bots left %d
                Map scanned %d%%
                Nexus %s
                Difficulty %s
                %s
                Kills in quick succession raise the score multiplier.""".formatted(player.getHp(), player.getMaxHp(),
                MenuPages.number(game.getScore()), game.getKills(), bots, (int) (game.getScanRatio() * 100),
                game.isBaseVisible() ? "located" : "hidden in the fog", game.getDifficulty(),
                Campaign.mission(game.getLevel()).map(m -> "\nBonus goal: " + m.objective().title + "\n("
                        + m.objective().progress(game) + (m.objective().isMet(game) ? ", on track" : "") + ")\n").orElse(""));
        Theme sector = Theme.forLevel(game.getLevel());
        return new InfoTip.Content(Campaign.mission(game.getLevel()).map(m -> m.title()).orElse("Endless Grid"), sector.wall, text);
    }

    private InfoTip.Content vexInfo() {
        Hacker vex = app.getGame().getVex();
        String state = vex.isActive() ? "Integrity " + vex.getHp() + "/" + vex.getMaxHp()
                : "Back in " + (int) Math.ceil(vex.getRespawnTime()) + " s";
        return new InfoTip.Content("Vex", vex.getColor(), state + """


                Right click on the maze sends Vex there, the arrow keys work too.
                Vex lights up the fog, collects caches and shoots close bots. You can build wherever Vex sees.

                R hacks the closest bot. It fights for you, then blows up.""");
    }

    private InfoTip.Content forecastInfo() {
        StringBuilder text = new StringBuilder();
        count(shownForecast).forEach((type, amount) -> text.append(amount).append(" x ").append(type.data().name()).append("\n   ")
                .append(type.data().description()).append('\n'));
        return new InfoTip.Content("Next wave", Neon.CYAN, text.toString().stripTrailing());
    }

    private static InfoTip.Content botInfo(Enemy enemy) {
        EnemyData data = enemy.getData();
        String text = "%s\n\nIntegrity %d/%d\nArmor %d\nDamage %d".formatted(data.description(), enemy.getHp(), enemy.getMaxHp(),
                data.armor(), data.damage());
        return new InfoTip.Content(data.name(), enemy.getColor(), text);
    }

    private InfoTip.Content towersInfo() {
        StringBuilder text = new StringBuilder();
        for (TowerType type : TowerType.values()) {
            text.append(type.ordinal() + 1).append("  ").append(type.data().name()).append("\n   ")
                    .append(type.data().description()).append('\n');
        }
        text.append("\nNeighbors form links with bonus effects. Point at a tower to see them.");
        text.append("\nPick one, then click a cell. Right click cancels.");
        return new InfoTip.Content("Towers", Neon.CYAN, text.toString());
    }

    private InfoTip.Content towerInfo(TowerType type) {
        TowerData data = type.data();
        String text = data.description() + "\n\n" + stats(type, data.damage(), data.range(), data.interval())
                + "\nIntegrity " + data.hp() + links(type)
                + "\n\nKey " + (type.ordinal() + 1)
                + (app.getProgress().isUnlocked(type) ? "" : "\nLocked, get it in the Black Market.");
        return new InfoTip.Content(data.name(), type.color(), text);
    }

    private static String links(TowerType type) {
        StringBuilder text = new StringBuilder("\n\nLinks with neighbors:");
        for (Synergy synergy : Synergy.of(type)) {
            String partner = synergy.owner == null && type == synergy.partner ? "any tower"
                    : (synergy.owner == type || synergy.owner == null ? synergy.partner : synergy.owner).data().name();
            text.append("\n").append(partner).append(": ").append(synergy.description);
        }
        return text.toString();
    }

    private InfoTip.Content selectionInfo() {
        DefenseTower tower = app.getSelectedTower();
        if (tower == null) return new InfoTip.Content("", Neon.MUTED, "");
        StringBuilder active = new StringBuilder(tower.getSynergies().isEmpty() ? "" : "\n");
        for (Synergy synergy : tower.getSynergies()) active.append("\n").append(synergy.title).append(": ").append(synergy.description);
        String text = stats(tower.getType(), tower.getDamage(), tower.getRange() / Game.CELL, tower.getInterval())
                + "\nIntegrity " + tower.getHp() + "/" + tower.getMaxHp() + active + "\n\nU upgrades, X sells, T changes the target.";
        return new InfoTip.Content(tower.getData().name(), tower.getColor(), text);
    }

    private static String stats(TowerType type, int damage, double range, double interval) {
        return String.format(Locale.US, "%s %d\nRange %.1f\nEvery %.2f s",
                type == TowerType.REPAIR ? "Repair" : "Damage", damage, range, interval);
    }

    private void updateField(Game game, double tpf) {
        infoTimer -= tpf;
        info.setOpacity(Math.clamp(infoTimer * 2, 0, 1));
        damageFlash.setOpacity(Math.max(0, damageFlash.getOpacity() - tpf * 0.8));
        pausedLabel.setVisible(app.getSpeed() == 0);

        Enemy boss = game.getBoss();
        bossBox.setVisible(boss != null);
        if (boss != null) {
            bossName.setText(boss.getData().name().toUpperCase());
            bossBar.set(boss.getHpRatio());
        }
    }

    // --- Meldungen ---

    public void setInfo(String text, double duration) {
        info.setText(text);
        info.setTranslateX((Game.FIELD - info.getLayoutBounds().getWidth()) / 2);
        info.setTranslateY(Game.FIELD * 0.36);
        infoTimer = duration;
    }

    public void flashDamage() {
        damageFlash.setOpacity(0.28);
    }

    /** Zeigt eine Meldung für kurze Zeit, eine neue ersetzt die alte. */
    public void log(String line) {
        show(null, line, Neon.CYAN);
    }

    /** Funkspruch mit kleinem Porträt. */
    public void radio(LineData line) {
        show(SpriteView.load(StoryScene.portraitOf(line.speaker())), line.text(), StoryScene.colorOf(line.speaker()).interpolate(Color.WHITE, 0.3));
    }

    private void show(Image portrait, String line, Color color) {
        speaker.setImage(portrait);
        speaker.setManaged(portrait != null);
        speaker.setFitWidth(68);
        speaker.setFitHeight(68);
        message.setWrappingWidth(portrait == null ? INNER : INNER - 80);
        message.setFill(color);
        messageLine = line;
        messageAge = 0;
    }

    private void updateMessage(double tpf) {
        messageAge += tpf;
        message.setText(messageLine.substring(0, (int) Math.min(messageLine.length(), messageAge * 45)));
        // Lange Sätze bleiben länger stehen
        messageRow.setOpacity(Math.clamp(MESSAGE_TIME + messageLine.length() / 45.0 - messageAge, 0, 1));
    }

    // --- Bausteine ---

    private class ShopCard extends Pane {
        private static final double WIDTH = (INNER - 8) / 2;
        private static final double HEIGHT = 92;
        private final TowerType type;
        private final Polygon frame;
        private final Text price = Neon.label("", 25, Neon.YELLOW);

        ShopCard(TowerType type) {
            this.type = type;
            frame = Neon.frame(WIDTH, HEIGHT, 10, Neon.PANEL, type.color());
            ImageView icon = new ImageView(SpriteView.load(type.data().imageName()));
            icon.setFitWidth(72);
            icon.setFitHeight(72);
            icon.setLayoutX((WIDTH - 72) / 2);
            icon.setLayoutY(-2);
            Text key = Neon.label(String.valueOf(type.ordinal() + 1), 20, Neon.MUTED);
            key.setLayoutX(WIDTH - 17);
            key.setLayoutY(20);
            price.setLayoutY(HEIGHT - 9);
            getChildren().addAll(frame, icon, price, key);
            setMinSize(WIDTH, HEIGHT);
            setMaxSize(WIDTH, HEIGHT);
            setOnMousePressed(e -> {
                app.selectType(type);
                e.consume();
            });
            tip.attach(this, () -> towerInfo(type));
        }

        void update(Game game) {
            int cost = game.getPrice(type);
            boolean unlocked = app.getProgress().isUnlocked(type);
            boolean affordable = unlocked && game.getIron() >= cost;
            price.setText(unlocked ? String.valueOf(cost) : "LOCKED");
            price.setLayoutX((WIDTH - price.getLayoutBounds().getWidth()) / 2);
            price.setFill(affordable ? Neon.YELLOW : Neon.RED);
            setOpacity(affordable ? 1 : unlocked ? 0.55 : 0.35);
            boolean active = app.getSelectedType() == type;
            frame.setFill(active ? type.color().deriveColor(0, 1, 0.4, 1) : isHover() ? Color.rgb(38, 18, 74) : Neon.PANEL);
            frame.setStrokeWidth(active ? 3 : 1.5);
        }
    }

    private class AbilityButton extends Pane {
        private static final double SIZE = 58;
        private final Ability ability;
        private final Polygon frame;
        private final Rectangle cover = new Rectangle(SIZE, SIZE, Color.rgb(8, 2, 20, 0.8));
        private final Text state;
        private final Color color;

        AbilityButton(Ability ability) {
            this.ability = ability;
            color = switch (ability) {
                case STRIKE -> Color.web("#ff8228");
                case FREEZE -> Color.web("#5ac8ff");
                case OVERCLOCK -> Neon.YELLOW;
                case HACK -> Color.web("#b46eff");
            };
            frame = Neon.frame(SIZE, SIZE, 10, Neon.PANEL, color);
            Text key = Neon.heading(ability.key, 18, color);
            key.setLayoutX(SIZE / 2 - key.getLayoutBounds().getWidth() / 2);
            key.setLayoutY(SIZE / 2 + 7);
            state = Neon.label("", 17, Neon.TEXT);
            state.setLayoutY(SIZE - 5);
            cover.setMouseTransparent(true);
            getChildren().addAll(frame, key, cover, state);
            setMinSize(SIZE, SIZE);
            setOnMousePressed(e -> {
                app.useAbility(ability);
                e.consume();
            });
            tip.attach(this, () -> new InfoTip.Content(ability.title, color,
                    ability.description + ".\nCooldown " + (int) ability.cooldown + " s\n\nKey " + ability.key));
        }

        void update(Game game) {
            double ratio = game.getCooldownRatio(ability);
            cover.setHeight(SIZE * ratio);
            cover.setY(SIZE * (1 - ratio));
            boolean armed = ability == Ability.STRIKE && app.isStrikeArmed();
            frame.setFill(armed ? color.deriveColor(0, 1, 0.45, 1) : Neon.PANEL);
            state.setText(armed ? "TARGET" : ratio > 0 ? "" : ability == Ability.OVERCLOCK && game.isOverclocked() ? "ACTIVE" : "");
            setOpacity(ability == Ability.HACK && ratio == 0 && game.getVex().getHackTarget() == null ? 0.5 : 1);
            state.setLayoutX(SIZE / 2 - state.getLayoutBounds().getWidth() / 2);
        }
    }
}

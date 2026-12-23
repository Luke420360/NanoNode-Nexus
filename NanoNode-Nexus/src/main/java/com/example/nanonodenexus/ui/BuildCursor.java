package com.example.nanonodenexus.ui;

import com.example.nanonodenexus.*;
import javafx.scene.Group;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Vorschau unter dem Mauszeiger: Turm und Reichweite, Zielkreis oder Rahmen um den gewählten Turm. */
public class BuildCursor extends Group {

    private final Circle range = new Circle();
    private final Rectangle cellFrame = new Rectangle(Game.CELL, Game.CELL);
    private final ImageView ghost = new ImageView();
    private final Text problem = Neon.label("", 20, Neon.RED);
    private final Group links = new Group();
    private final Circle walkGoal = new Circle(9, Color.TRANSPARENT);

    public BuildCursor() {
        setMouseTransparent(true);
        range.setStrokeWidth(2);
        range.getStrokeDashArray().addAll(8.0, 6.0);
        cellFrame.setFill(Color.TRANSPARENT);
        cellFrame.setStrokeWidth(2);
        ghost.setFitWidth(64);
        ghost.setFitHeight(64);
        ghost.setOpacity(0.7);
        walkGoal.setStroke(Color.web("#b46eff"));
        walkGoal.setStrokeWidth(3);
        getChildren().addAll(range, links, cellFrame, ghost, problem, walkGoal);
    }

    /** @param x Mausposition in Weltkoordinaten */
    public void update(MainApp app, double x, double y) {
        Game game = app.getGame();
        boolean inside = x >= 0 && y >= 0 && x < Game.FIELD && y < Game.FIELD;
        Point cell = Game.getCellAt(x, y);
        range.setRadius(0);
        cellFrame.setVisible(false);
        ghost.setVisible(false);
        problem.setText("");
        links.getChildren().clear();
        Point goal = game.getVex().getDestination();
        walkGoal.setVisible(goal != null);
        if (goal != null) {
            walkGoal.setCenterX((goal.x() + 0.5) * Game.CELL);
            walkGoal.setCenterY((goal.y() + 0.5) * Game.CELL);
        }

        if (app.isStrikeArmed() && inside) {
            showRange(x, y, Game.STRIKE_RADIUS, Color.web("#ff8228"));
        } else if (app.getSelectedType() != null && inside && game.getTower(cell.x(), cell.y()) == null) {
            TowerType type = app.getSelectedType();
            String reason = game.getBuildProblem(cell, type);
            Color color = reason == null ? type.color() : Neon.RED;
            double cx = (cell.x() + 0.5) * Game.CELL;
            double cy = (cell.y() + 0.5) * Game.CELL;
            showRange(cx, cy, DefenseTower.rangeOf(type, 1, game), color);
            showFrame(cell, color);
            ghost.setImage(SpriteView.load(type.data().imageName()));
            ghost.setVisible(true);
            ghost.setX(cx - 32);
            ghost.setY(cy - 32);
            if (reason == null) reason = previewLinks(game, cell, type);
            if (reason != null) {
                problem.setText(reason);
                problem.setFill(color);
                double width = problem.getLayoutBounds().getWidth();
                problem.setX(Math.clamp(cx - width / 2, 4, Game.FIELD - width - 4));
                problem.setY(cy > Game.FIELD - 60 ? cy - 34 : cy + 46);
            }
        } else if (app.getSelectedTower() != null) {
            DefenseTower tower = app.getSelectedTower();
            showRange(tower.getCenter().getX(), tower.getCenter().getY(), tower.getRange(), tower.getColor());
            showFrame(tower.getCell(), tower.getColor());
        }
    }

    /** Zeichnet Kombos ein, die an dieser Stelle entstünden, und liefert ihre Namen oder null. */
    private String previewLinks(Game game, Point cell, TowerType type) {
        Set<String> names = new LinkedHashSet<>();
        for (DefenseTower neighbor : game.getNeighbors(cell)) {
            List<Synergy> found = Synergy.between(type, neighbor.getType());
            if (found.isEmpty()) continue;
            found.forEach(synergy -> names.add(synergy.title));
            Line line = new Line((cell.x() + 0.5) * Game.CELL, (cell.y() + 0.5) * Game.CELL, neighbor.getCenter().getX(), neighbor.getCenter().getY());
            line.setStroke(Color.WHITE);
            line.setStrokeWidth(3);
            line.getStrokeDashArray().addAll(4.0, 6.0);
            links.getChildren().add(line);
        }
        return names.isEmpty() ? null : String.join(" + ", names);
    }

    private void showRange(double x, double y, double radius, Color color) {
        range.setCenterX(x);
        range.setCenterY(y);
        range.setRadius(radius);
        range.setStroke(color);
        range.setFill(color.deriveColor(0, 1, 1, 0.1));
    }

    private void showFrame(Point cell, Color color) {
        cellFrame.setX(cell.x() * Game.CELL);
        cellFrame.setY(cell.y() * Game.CELL);
        cellFrame.setStroke(color);
        cellFrame.setVisible(true);
    }
}

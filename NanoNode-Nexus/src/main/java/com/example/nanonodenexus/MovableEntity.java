package com.example.nanonodenexus;

import javafx.geometry.Point2D;

import java.util.ArrayList;
import java.util.List;

/** Objekt, das Zelle für Zelle zum Operator läuft und seinen Weg an die Karte anpasst. */
public abstract class MovableEntity extends Entity {

    private List<Point2D> destination = new ArrayList<>();
    private int knownMapVersion = -1;

    protected MovableEntity(int maxHp, EntityType type) {
        super(maxHp, type);
    }

    /** Greift an, was auf der nächsten Zelle im Weg steht. Liefert false, wenn der Weg frei ist. */
    protected abstract boolean attackBlocker(int cellX, int cellY);

    protected void onMove(Point2D direction) {
    }

    /** Restweg in Zellen, für den Zielmodus "First". */
    public int getRemainingCells() {
        return destination.size();
    }

    /** @param remaining Strecke in Pixeln, die in diesem Schritt zurückgelegt werden darf */
    protected void walk(double remaining) {
        if (knownMapVersion != game().getMapVersion()) findRoute();

        while (!destination.isEmpty()) {
            Point2D myPos = entity.getPosition();
            Point2D dest = destination.getFirst();
            double distance = myPos.distance(dest);

            if (distance > remaining) {
                // Move the enemy towards the next cell
                Point2D direction = dest.subtract(myPos).normalize();
                onMove(direction);
                entity.translate(direction.multiply(remaining));
                return;
            }

            // Cell reached: attack whatever blocks the next one, otherwise keep walking
            entity.setPosition(dest);
            remaining -= distance;
            if (destination.size() > 1 && attackBlocker(cellOf(destination.get(1).getX()), cellOf(destination.get(1).getY()))) return;
            destination.removeFirst();
        }
    }

    /** Springt ein Stück auf dem eigenen Weg voraus, höchstens bis vor den nächsten Turm. */
    protected void blink(int cells) {
        for (int i = 0; i < cells && destination.size() > 5; i++) {
            Point2D next = destination.get(1);
            if (game().getTower(cellOf(next.getX()), cellOf(next.getY())) != null) return;
            destination.removeFirst();
            entity.setPosition(destination.getFirst());
        }
    }

    /** Neuer Weg ab der aktuellen Zelle, sobald ein Turm gebaut oder zerstört wurde. */
    private void findRoute() {
        knownMapVersion = game().getMapVersion();
        List<Point2D> route = new ArrayList<>();
        for (AStarMazeCell cell : game().findRoute(getCell())) {
            route.add(new Point2D(cell.getX() * Game.CELL, cell.getY() * Game.CELL));
        }
        // Schon auf halbem Weg zur nächsten Zelle: nicht erst zur Mitte zurücklaufen
        if (route.size() > 1) {
            Point2D next = route.get(1);
            boolean between = entity.getPosition().distance(next) < Game.CELL
                    && game().getTower(cellOf(next.getX()), cellOf(next.getY())) == null;
            if (between) route.removeFirst();
        }
        destination = route;
    }

    private static int cellOf(double position) {
        return (int) (position / Game.CELL);
    }
}

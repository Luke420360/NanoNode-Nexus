package com.example.nanonodenexus;

/** Unbewegliches Objekt, das fest auf einer Zelle steht. */
public abstract class Base extends Entity {

    private final Point cell;

    protected Base(Point cell, int maxHp, EntityType type) {
        super(maxHp, type);
        this.cell = cell;
    }

    @Override
    public void onAdded() {
        entity.setPosition(cell.x() * Game.CELL, cell.y() * Game.CELL);
    }

    @Override
    public Point getCell() {
        return cell;
    }
}

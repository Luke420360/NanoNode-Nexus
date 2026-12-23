package com.example.nanonodenexus;

import java.util.Objects;

/** Knoten der A*-Suche. */
public class AStarMazeCell {
    private final int x;
    private final int y;
    private int gCost;
    private int hCost;
    private AStarMazeCell parent;

    public AStarMazeCell(int x, int y) {
        this.x = x;
        this.y = y;
        this.gCost = Integer.MAX_VALUE; // Initialize with maximum value
        this.hCost = 0; // Will be set during pathfinding
        this.parent = null;
    }

    public int getGCost() {
        return gCost;
    }

    public void setGCost(int gCost) {
        this.gCost = gCost;
    }

    public int getHCost() {
        return hCost;
    }

    public void setHCost(int hCost) {
        this.hCost = hCost;
    }

    public int getFCost() {
        return gCost + hCost;
    }

    public AStarMazeCell getParent() {
        return parent;
    }

    public void setParent(AStarMazeCell parent) {
        this.parent = parent;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof AStarMazeCell other && x == other.x && y == other.y;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }
}

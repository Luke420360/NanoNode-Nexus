package com.example.nanonodenexus;

import java.util.*;
import java.util.function.ToIntBiFunction;

/** A*-Wegsuche im Labyrinth. */
public class MazePathfinding {

    private static final int[][] DIRECTIONS = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    private final NexusMaze maze;

    public MazePathfinding(NexusMaze maze) {
        this.maze = maze;
    }

    public List<AStarMazeCell> findPath(int x1, int y1, int x2, int y2) {
        return findPath(x1, y1, x2, y2, (x, y) -> 0);
    }

    /**
     * Sucht den günstigsten Weg. Jeder Schritt kostet 1, dazu kommen die Zusatzkosten der
     * betretenen Zelle. So weichen Gegner Türmen aus, solange der Umweg nicht zu lang ist.
     *
     * @return Zellen von Start bis Ziel, beide eingeschlossen, oder eine leere Liste
     */
    public List<AStarMazeCell> findPath(int x1, int y1, int x2, int y2, ToIntBiFunction<Integer, Integer> extraCost) {
        AStarMazeCell[][] cells = new AStarMazeCell[maze.getWidth()][maze.getHeight()];
        boolean[][] closed = new boolean[maze.getWidth()][maze.getHeight()];
        PriorityQueue<AStarMazeCell> openSet = new PriorityQueue<>(Comparator.comparingInt(AStarMazeCell::getFCost));

        AStarMazeCell start = new AStarMazeCell(x1, y1);
        start.setGCost(0);
        start.setHCost(heuristic(x1, y1, x2, y2));
        cells[x1][y1] = start;
        openSet.add(start);

        while (!openSet.isEmpty()) {
            AStarMazeCell current = openSet.poll();
            int x = current.getX();
            int y = current.getY();
            if (x == x2 && y == y2) return reconstructPath(current);
            if (closed[x][y]) continue;
            closed[x][y] = true;

            for (int[] d : DIRECTIONS) {
                int nx = x + d[0];
                int ny = y + d[1];
                if (!maze.isOpen(x, y, nx, ny) || closed[nx][ny]) continue;

                int cost = current.getGCost() + 1 + extraCost.applyAsInt(nx, ny);
                if (cells[nx][ny] != null && cells[nx][ny].getGCost() <= cost) continue;

                // Immer ein neuer Knoten: die PriorityQueue sortiert geänderte Knoten nicht um
                AStarMazeCell neighbor = new AStarMazeCell(nx, ny);
                neighbor.setGCost(cost);
                neighbor.setHCost(heuristic(nx, ny, x2, y2));
                neighbor.setParent(current);
                cells[nx][ny] = neighbor;
                openSet.add(neighbor);
            }
        }

        // No path has been found, return an empty list
        return Collections.emptyList();
    }

    private List<AStarMazeCell> reconstructPath(AStarMazeCell target) {
        LinkedList<AStarMazeCell> path = new LinkedList<>();
        for (AStarMazeCell cell = target; cell != null; cell = cell.getParent()) path.addFirst(cell);
        return new ArrayList<>(path);
    }

    private int heuristic(int x1, int y1, int x2, int y2) {
        return Math.abs(x1 - x2) + Math.abs(y1 - y2);
    }
}

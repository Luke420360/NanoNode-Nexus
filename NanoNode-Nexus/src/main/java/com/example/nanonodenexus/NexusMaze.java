package com.example.nanonodenexus;

import java.util.*;

/**
 * Zufälliges Labyrinth. Erst entsteht ein perfektes Labyrinth per Tiefensuche,
 * danach fallen einige Wände weg, damit es mehrere Wege zur Spielerbasis gibt.
 */
public class NexusMaze {

    private final int width;
    private final int height;
    /** Wand an der linken bzw. oberen Kante einer Zelle, Index [x][y]. */
    private final boolean[][] leftWall;
    private final boolean[][] topWall;

    public NexusMaze(int width, int height, Random random, double openness) {
        this(width, height);
        for (int x = 0; x < width; x++) {
            Arrays.fill(leftWall[x], true);
            Arrays.fill(topWall[x], true);
        }
        carve(random);
        openLoops(random, openness);
    }

    private NexusMaze(int width, int height) {
        this.width = width;
        this.height = height;
        this.leftWall = new boolean[width][height];
        this.topWall = new boolean[width][height];
    }

    private void carve(Random random) {
        boolean[][] visited = new boolean[width][height];
        Deque<Point> stack = new ArrayDeque<>();
        stack.push(new Point(0, 0));
        visited[0][0] = true;

        while (!stack.isEmpty()) {
            Point cell = stack.peek();
            List<Point> options = new ArrayList<>();
            for (int[] d : new int[][]{{0, -1}, {1, 0}, {0, 1}, {-1, 0}}) {
                int x = cell.x() + d[0];
                int y = cell.y() + d[1];
                if (isInside(x, y) && !visited[x][y]) options.add(new Point(x, y));
            }
            if (options.isEmpty()) {
                stack.pop();
                continue;
            }
            Point next = options.get(random.nextInt(options.size()));
            removeWall(cell, next);
            visited[next.x()][next.y()] = true;
            stack.push(next);
        }
    }

    private void openLoops(Random random, double openness) {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (x > 0 && random.nextDouble() < openness) leftWall[x][y] = false;
                if (y > 0 && random.nextDouble() < openness) topWall[x][y] = false;
            }
        }
    }

    private void removeWall(Point a, Point b) {
        if (a.x() != b.x()) leftWall[Math.max(a.x(), b.x())][a.y()] = false;
        else topWall[a.x()][Math.max(a.y(), b.y())] = false;
    }

    public boolean isInside(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    public boolean hasLeftWall(int x, int y) {
        return leftWall[x][y];
    }

    public boolean hasTopWall(int x, int y) {
        return topWall[x][y];
    }

    /** Ob man von einer Zelle direkt in die benachbarte Zelle laufen kann. */
    public boolean isOpen(int x1, int y1, int x2, int y2) {
        if (!isInside(x1, y1) || !isInside(x2, y2)) return false;
        if (Math.abs(x1 - x2) + Math.abs(y1 - y2) != 1) return false;
        return x1 != x2 ? !leftWall[Math.max(x1, x2)][y1] : !topWall[x1][Math.max(y1, y2)];
    }

    /** Setzt oder entfernt die Wand zwischen zwei Nachbarzellen. */
    public void setWall(Point a, Point b, boolean wall) {
        if (a.x() != b.x()) leftWall[Math.max(a.x(), b.x())][a.y()] = wall;
        else topWall[a.x()][Math.max(a.y(), b.y())] = wall;
    }

    /** Ob jede Zelle von jeder anderen aus erreichbar ist. */
    public boolean isConnected() {
        boolean[][] visited = new boolean[width][height];
        Deque<Point> open = new ArrayDeque<>(List.of(new Point(0, 0)));
        visited[0][0] = true;
        int count = 0;
        while (!open.isEmpty()) {
            Point cell = open.pop();
            count++;
            for (int[] d : new int[][]{{0, -1}, {1, 0}, {0, 1}, {-1, 0}}) {
                int x = cell.x() + d[0];
                int y = cell.y() + d[1];
                if (!isOpen(cell.x(), cell.y(), x, y) || visited[x][y]) continue;
                visited[x][y] = true;
                open.push(new Point(x, y));
            }
        }
        return count == width * height;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    /** Speicherformat: eine Ziffer je Zelle, 1 = linke Wand, 2 = obere Wand, 3 = beide. */
    public String serialize() {
        StringBuilder sb = new StringBuilder(width * height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                sb.append((leftWall[x][y] ? 1 : 0) + (topWall[x][y] ? 2 : 0));
            }
        }
        return sb.toString();
    }

    public static NexusMaze deserialize(int width, int height, String cells) {
        if (cells.length() != width * height) {
            throw new IllegalArgumentException("Maze needs " + width * height + " cells, got " + cells.length());
        }
        NexusMaze maze = new NexusMaze(width, height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int walls = cells.charAt(y * width + x) - '0';
                maze.leftWall[x][y] = (walls & 1) != 0;
                maze.topWall[x][y] = (walls & 2) != 0;
            }
        }
        return maze;
    }
}

package com.example.nanonodenexus;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class MazePathfindingTest {

    private static final int SIZE = Game.GRID;

    @RepeatedTest(20)
    void everyCellReachesTheOperator() {
        NexusMaze maze = new NexusMaze(SIZE, SIZE, new Random(), 0);
        MazePathfinding pathfinding = new MazePathfinding(maze);
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                List<AStarMazeCell> path = pathfinding.findPath(x, y, 0, 0);
                assertFalse(path.isEmpty(), "no path from " + x + "," + y);
                assertPathIsWalkable(maze, path);
                assertEquals(x, path.getFirst().getX());
                assertEquals(y, path.getFirst().getY());
                assertEquals(new AStarMazeCell(0, 0), path.getLast());
            }
        }
    }

    private static void assertPathIsWalkable(NexusMaze maze, List<AStarMazeCell> path) {
        for (int i = 1; i < path.size(); i++) {
            AStarMazeCell a = path.get(i - 1);
            AStarMazeCell b = path.get(i);
            assertTrue(maze.isOpen(a.getX(), a.getY(), b.getX(), b.getY()), "wall between steps " + (i - 1) + " and " + i);
        }
    }

    @Test
    void openMazeGivesTheShortestPath() {
        NexusMaze maze = new NexusMaze(SIZE, SIZE, new Random(1), 1);
        assertEquals(12 + 7 + 1, new MazePathfinding(maze).findPath(12, 7, 0, 0).size());
    }

    @Test
    void towersAreAvoidedOnlyWhileTheDetourIsCheap() {
        NexusMaze open = NexusMaze.deserialize(3, 2, "000000");
        List<AStarMazeCell> around = new MazePathfinding(open).findPath(2, 0, 0, 0, (x, y) -> x == 1 && y == 0 ? 9 : 0);
        assertFalse(around.contains(new AStarMazeCell(1, 0)), "should walk around the tower");
        assertEquals(5, around.size());

        // Zweite Zeile komplett abgetrennt: der einzige Weg führt durch den Turm
        NexusMaze corridor = NexusMaze.deserialize(3, 2, "000222");
        List<AStarMazeCell> through = new MazePathfinding(corridor).findPath(2, 0, 0, 0, (x, y) -> x == 1 && y == 0 ? 9 : 0);
        assertTrue(through.contains(new AStarMazeCell(1, 0)), "should attack the tower");
    }

    @Test
    void unreachableTargetGivesAnEmptyPath() {
        NexusMaze split = NexusMaze.deserialize(2, 1, "01");
        assertTrue(new MazePathfinding(split).findPath(1, 0, 0, 0).isEmpty());
    }

    @Test
    void mazeSurvivesSerialization() {
        NexusMaze maze = new NexusMaze(SIZE, SIZE, new Random(5), 0.13);
        assertEquals(maze.serialize(), NexusMaze.deserialize(SIZE, SIZE, maze.serialize()).serialize());
        assertThrows(IllegalArgumentException.class, () -> NexusMaze.deserialize(SIZE, SIZE, "123"));
    }
}

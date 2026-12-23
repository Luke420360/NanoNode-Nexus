package com.example.nanonodenexus;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class WaveDirectorTest {

    @Test
    void restoredDirectorContinuesWithSavedQueue() {
        WaveDirector director = new WaveDirector(new Random(1));
        director.restore(3, 5, List.of(EnemyType.RUNNER, EnemyType.TANK));
        assertTrue(director.isSpawning());
        assertEquals(EnemyType.RUNNER, director.update(1).orElseThrow());
        assertEquals(List.of(EnemyType.TANK), director.getQueue());
        assertEquals(3, director.getWave());
    }

    @Test
    void everySixthWaveBringsABoss() {
        assertFalse(WaveDirector.isBossWave(5));
        assertTrue(WaveDirector.isBossWave(6));
        assertTrue(WaveDirector.isBossWave(12));
    }
}

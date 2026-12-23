package com.example.nanonodenexus.audio;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class MixerTest {

    private static short[] tone(int frames, int value) {
        short[] samples = new short[frames * 2];
        Arrays.fill(samples, (short) value);
        return samples;
    }

    private static int[] mix(Mixer mixer, int blocks) {
        int[] result = new int[blocks * Mixer.BLOCK * 2];
        byte[] bytes = new byte[Mixer.BLOCK * 4];
        for (int b = 0; b < blocks; b++) {
            mixer.mix(bytes);
            for (int i = 0; i < bytes.length / 2; i++) {
                result[b * Mixer.BLOCK * 2 + i] = (short) (bytes[i * 2] & 0xff | bytes[i * 2 + 1] << 8);
            }
        }
        return result;
    }

    private static void assertLoopLength(String track, int bpm, int bars) throws IOException {
        try (InputStream in = MixerTest.class.getResourceAsStream("/assets/music/" + track + ".wav")) {
            short[] samples = WavFile.read(in);
            assertEquals(Math.round(bars * 4 * 60.0 / bpm * Mixer.RATE), samples.length / 2);
        }
    }

    @Test
    void tracksHaveExactLoopLength() throws IOException {
        assertLoopLength("menu", 88, 16);
        assertLoopLength("game", 112, 32);
        assertLoopLength("boss", 138, 24);
    }

    @Test
    void musicKeepsPlayingPastTheLoopEnd() {
        Mixer mixer = new Mixer();
        mixer.setMusicVolume(0.5);
        mixer.setTrack(tone(700, 10_000));
        mix(mixer, 110);
        int[] output = mix(mixer, 5000);
        assertTrue(Arrays.stream(output).allMatch(v -> Math.abs(v - 5000) <= 1));
    }

    @Test
    void quickTrackChangesEndOnTheLastOne() {
        Mixer mixer = new Mixer();
        mixer.setMusicVolume(1);
        short[] game = tone(900, 4000);
        short[] boss = tone(500, 8000);
        for (int i = 0; i < 20; i++) {
            mixer.setTrack(i % 2 == 0 ? boss : game);
            mix(mixer, 7);
        }
        mix(mixer, 110);
        assertTrue(Arrays.stream(mix(mixer, 10)).allMatch(v -> Math.abs(v - 4000) <= 1));
    }

    @Test
    void pauseSilencesAndResumes() {
        Mixer mixer = new Mixer();
        mixer.setMusicVolume(1);
        mixer.setTrack(tone(900, 4000));
        mix(mixer, 110);
        mixer.setPaused(true);
        mix(mixer, 1);
        assertTrue(Arrays.stream(mix(mixer, 5)).allMatch(v -> v == 0));
        mixer.setPaused(false);
        mix(mixer, 1);
        assertTrue(Arrays.stream(mix(mixer, 5)).allMatch(v -> Math.abs(v - 4000) <= 1));
    }
}

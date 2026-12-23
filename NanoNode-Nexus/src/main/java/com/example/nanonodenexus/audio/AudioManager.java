package com.example.nanonodenexus.audio;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Musik mit Überblendung und Soundeffekte. Fehlt ein Audiogerät, bleibt das Spiel einfach stumm. */
public final class AudioManager {

    /** So oft pro Sekunde darf derselbe Effekt höchstens starten, sonst wird es Lärm. */
    private static final long MIN_GAP_NANOS = 70_000_000;
    private static final String[] TRACKS = {"menu", "game", "boss", "finale"};

    private static final Map<String, short[]> SOUNDS = new HashMap<>();
    private static final Map<String, Long> LAST_PLAYED = new HashMap<>();
    /** Titel werden vorab im Hintergrund gelesen, damit der Wechsel mitten im Spiel nicht hakt. */
    private static final Map<String, CompletableFuture<short[]>> MUSIC = new HashMap<>();
    private static final Mixer MIXER = new Mixer();
    private static volatile String currentTrack = "";
    private static double musicVolume;
    private static double soundVolume;

    static {
        for (String track : TRACKS) {
            MUSIC.put(track, CompletableFuture.supplyAsync(() -> load("music/" + track + ".wav")));
        }
        setMusicVolume(0.5);
        setSoundVolume(0.6);
        Thread thread = new Thread(MIXER, "Audio Mixer");
        thread.setDaemon(true);
        thread.setPriority(Thread.MAX_PRIORITY);
        thread.start();
    }

    private AudioManager() {
    }

    public static void play(String name) {
        if (soundVolume <= 0) return;
        long now = System.nanoTime();
        Long last = LAST_PLAYED.get(name);
        if (last != null && now - last < MIN_GAP_NANOS) return;
        LAST_PLAYED.put(name, now);

        short[] samples = SOUNDS.computeIfAbsent(name, key -> load("sounds/" + key + ".wav"));
        if (samples.length > 0) MIXER.play(samples);
    }

    /** Blendet zu einem anderen Titel über. Läuft er schon, passiert nichts. */
    public static void music(String track) {
        if (track.equals(currentTrack)) return;
        currentTrack = track;
        MUSIC.get(track).thenAccept(samples -> {
            // Bis der Titel gelesen ist, kann schon wieder ein anderer gewünscht sein
            if (track.equals(currentTrack)) MIXER.setTrack(samples.length > 0 ? samples : null);
        });
    }

    private static short[] load(String path) {
        try (InputStream in = AudioManager.class.getResourceAsStream("/assets/" + path)) {
            if (in == null) throw new IOException("file is missing");
            return WavFile.read(in);
        } catch (IOException | RuntimeException e) {
            System.err.println("Cannot load " + path + ": " + e.getMessage());
            return new short[0];
        }
    }

    public static void setPaused(boolean paused) {
        MIXER.setPaused(paused);
    }

    public static double getMusicVolume() {
        return musicVolume;
    }

    public static void setMusicVolume(double volume) {
        musicVolume = volume;
        MIXER.setMusicVolume(volume);
    }

    public static double getSoundVolume() {
        return soundVolume;
    }

    public static void setSoundVolume(double volume) {
        soundVolume = volume;
        MIXER.setSoundVolume(volume);
    }
}

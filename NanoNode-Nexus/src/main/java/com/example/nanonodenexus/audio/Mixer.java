package com.example.nanonodenexus.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Mischt Musik und Effekte auf einem eigenen Thread in einen einzigen Ausgang. Der bleibt durchgehend offen, deshalb
 * reißt der Ton weder beim Titelwechsel noch am Schleifenende ab, und ein stockendes Bild stört ihn nicht.
 */
final class Mixer implements Runnable {

    static final int RATE = 44_100;
    /** Bilder je Durchgang, rund 12 ms. */
    static final int BLOCK = 512;
    /** Vorrat im Ausgang, rund 90 ms: genug gegen Aussetzer, kurz genug für Effekte. */
    private static final int BUFFER = 8 * BLOCK;
    private static final int MAX_VOICES = 24;
    private static final float FADE_SECONDS = 1.2f;
    private static final float FADE_STEP = BLOCK / (FADE_SECONDS * RATE);
    private static final long RETRY_MILLIS = 3000;

    private final Queue<short[]> started = new ConcurrentLinkedQueue<>();
    private final List<Voice> voices = new ArrayList<>();
    private final List<Track> tracks = new ArrayList<>();
    private final float[] sum = new float[BLOCK * 2];

    private volatile short[] wantedTrack;
    private volatile float musicVolume;
    private volatile float soundVolume;
    private volatile boolean paused;
    private volatile boolean open;
    private float musicGain;

    private static class Voice {
        final short[] samples;
        int position;

        Voice(short[] samples) {
            this.samples = samples;
        }
    }

    private static class Track extends Voice {
        float fade;

        Track(short[] samples) {
            super(samples);
        }
    }

    // --- Steuerung, von jedem Thread aus ---

    void play(short[] samples) {
        if (open) started.add(samples);
    }

    /** Blendet zu diesem Titel über, null blendet aus. */
    void setTrack(short[] samples) {
        wantedTrack = samples;
    }

    void setMusicVolume(double volume) {
        musicVolume = (float) volume;
    }

    void setSoundVolume(double volume) {
        soundVolume = (float) volume;
    }

    void setPaused(boolean paused) {
        this.paused = paused;
    }

    // --- Ausgabe ---

    @Override
    public void run() {
        AudioFormat format = new AudioFormat(RATE, 16, 2, true, false);
        boolean reported = false;
        while (!Thread.currentThread().isInterrupted()) {
            try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
                line.open(format, BUFFER * format.getFrameSize());
                line.start();
                open = true;
                reported = false;
                byte[] bytes = new byte[BLOCK * format.getFrameSize()];
                do {
                    mix(bytes);
                } while (line.write(bytes, 0, bytes.length) == bytes.length);
            } catch (LineUnavailableException | RuntimeException e) {
                if (!reported) System.err.println("No audio output, trying again: " + e.getMessage());
                reported = true;
            }
            // Gerät weg oder nie da gewesen: still weiterspielen und regelmäßig neu versuchen
            open = false;
            started.clear();
            try {
                Thread.sleep(RETRY_MILLIS);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    /** Berechnet den nächsten Block als 16-Bit-Stereo, Little Endian. */
    void mix(byte[] target) {
        java.util.Arrays.fill(sum, 0);
        mixMusic();
        mixSounds();
        for (int i = 0; i < sum.length; i++) {
            int value = Math.round(limit(sum[i]) * Short.MAX_VALUE);
            target[i * 2] = (byte) value;
            target[i * 2 + 1] = (byte) (value >> 8);
        }
    }

    private void mixMusic() {
        short[] wanted = wantedTrack;
        if (wanted != null && tracks.stream().noneMatch(t -> t.samples == wanted)) tracks.add(new Track(wanted));

        // Die Lautstärke gleitet über den Block, Sprünge würden knacken
        float gainFrom = musicGain;
        float gainTo = paused ? 0 : musicVolume;
        musicGain = gainTo;
        if (paused && gainFrom == 0) return;

        for (Track track : tracks) {
            float from = track.fade;
            track.fade = Math.clamp(from + (track.samples == wanted ? FADE_STEP : -FADE_STEP), 0, 1);
            float start = from * gainFrom / Short.MAX_VALUE;
            float slope = (track.fade * gainTo / Short.MAX_VALUE - start) / BLOCK;
            for (int i = 0; i < BLOCK; i++) {
                float gain = start + slope * i;
                sum[i * 2] += track.samples[track.position] * gain;
                sum[i * 2 + 1] += track.samples[track.position + 1] * gain;
                track.position += 2;
                if (track.position >= track.samples.length) track.position = 0;
            }
        }
        tracks.removeIf(t -> t.fade == 0 && t.samples != wanted);
    }

    private void mixSounds() {
        for (short[] next = started.poll(); next != null; next = started.poll()) voices.add(new Voice(next));
        while (voices.size() > MAX_VOICES) voices.removeFirst();

        float gain = soundVolume / Short.MAX_VALUE;
        for (Voice voice : voices) {
            int count = Math.min(sum.length, voice.samples.length - voice.position);
            for (int i = 0; i < count; i++) sum[i] += voice.samples[voice.position + i] * gain;
            voice.position += count;
        }
        voices.removeIf(v -> v.position >= v.samples.length);
    }

    /** Fängt Spitzen weich ab, wenn vieles gleichzeitig klingt. */
    private static float limit(float value) {
        float size = Math.abs(value);
        if (size <= 0.8f) return value;
        return Math.copySign(0.8f + 0.2f * (float) Math.tanh((size - 0.8f) / 0.2f), value);
    }
}

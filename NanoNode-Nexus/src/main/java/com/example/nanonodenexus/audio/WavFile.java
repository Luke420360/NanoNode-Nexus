package com.example.nanonodenexus.audio;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Liest WAV-Dateien in den Speicher: Effekte als PCM, Musik als IMA-ADPCM. Das ist so klein wie MP3, setzt aber keine
 * Stille an Anfang und Ende, deshalb laufen Schleifen nahtlos.
 */
final class WavFile {

    private static final int PCM = 1;
    private static final int IMA_ADPCM = 0x11;

    private static final int[] INDEX_STEP = {-1, -1, -1, -1, 2, 4, 6, 8};
    private static final int[] STEPS = {
            7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97,
            107, 118, 130, 143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796,
            876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428,
            4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350,
            22385, 24623, 27086, 29794, 32767};

    private WavFile() {
    }

    /** Liefert 16-Bit-Stereo, links und rechts im Wechsel. */
    static short[] read(InputStream in) throws IOException {
        ByteBuffer file = ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
        int format = 0;
        int channels = 0;
        int blockSize = 0;
        int frames = Integer.MAX_VALUE;
        file.position(12);
        while (file.remaining() >= 8) {
            byte[] id = new byte[4];
            file.get(id);
            int size = file.getInt();
            int start = file.position();
            switch (new String(id, StandardCharsets.US_ASCII)) {
                case "fmt " -> {
                    format = file.getShort(start);
                    channels = file.getShort(start + 2);
                    blockSize = file.getShort(start + 12) & 0xffff;
                }
                // Echte Länge ohne den aufgefüllten letzten Block
                case "fact" -> frames = file.getInt(start);
                case "data" -> {
                    ByteBuffer data = file.slice(start, Math.min(size, file.capacity() - start)).order(ByteOrder.LITTLE_ENDIAN);
                    if (format == PCM) return readPcm(data, channels);
                    if (format == IMA_ADPCM && channels == 2) return readAdpcm(data, blockSize, frames);
                    throw new IOException("Unsupported WAV format " + format);
                }
                default -> { }
            }
            file.position(Math.min(file.capacity(), start + size + (size & 1)));
        }
        throw new IOException("WAV file without data");
    }

    private static short[] readPcm(ByteBuffer data, int channels) {
        short[] samples = new short[data.remaining() / 2 / channels * 2];
        for (int i = 0; i < samples.length; i += 2) {
            samples[i] = data.getShort();
            samples[i + 1] = channels == 2 ? data.getShort() : samples[i];
        }
        return samples;
    }

    /** Jeder Block beginnt je Kanal mit Startwert und Schrittweite, danach folgen je Kanal abwechselnd acht Werte zu 4 Bit. */
    private static short[] readAdpcm(ByteBuffer data, int blockSize, int maxFrames) {
        int framesPerBlock = blockSize - 7;
        int blocks = data.remaining() / blockSize;
        int frames = Math.min(blocks * framesPerBlock, maxFrames);
        short[] samples = new short[frames * 2];
        for (int block = 0; block < blocks; block++) {
            int offset = block * blockSize;
            for (int channel = 0; channel < 2; channel++) {
                int value = data.getShort(offset + channel * 4);
                int index = data.get(offset + channel * 4 + 2);
                int frame = block * framesPerBlock;
                if (frame < frames) samples[frame * 2 + channel] = (short) value;

                for (int i = 0; i < framesPerBlock - 1; i++) {
                    int packed = data.get(offset + 8 + (i / 8) * 8 + channel * 4 + i % 8 / 2);
                    int code = i % 2 == 0 ? packed & 15 : packed >> 4 & 15;
                    int step = STEPS[index];
                    int delta = step >> 3;
                    if ((code & 4) != 0) delta += step;
                    if ((code & 2) != 0) delta += step >> 1;
                    if ((code & 1) != 0) delta += step >> 2;
                    value = Math.clamp(value + ((code & 8) != 0 ? -delta : delta), Short.MIN_VALUE, Short.MAX_VALUE);
                    index = Math.clamp(index + INDEX_STEP[code & 7], 0, STEPS.length - 1);
                    if (++frame < frames) samples[frame * 2 + channel] = (short) value;
                }
            }
        }
        return samples;
    }
}

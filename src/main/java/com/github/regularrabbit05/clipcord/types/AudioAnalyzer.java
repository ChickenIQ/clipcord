package com.github.regularrabbit05.clipcord.types;

import java.util.Arrays;

public class AudioAnalyzer {
    private final int clip, channels, depth, rate;

    protected long readSample(byte[] buffer, int offset) {
        if (depth == 1) return (buffer[offset] & 0xFF) - 128;
        final int shift = 64 - (depth * 8);
        long value = 0;

        for (int b = 0; b < depth; b++) value |= (long) (buffer[offset + b] & 0xFF) << (8 * (depth - 1 - b));
        return (value << shift) >> shift;
    }

    protected boolean isSilentFrame(byte[] buffer, int frameOffset) {
        for (int ch = 0; ch < channels; ch++) if (readSample(buffer, frameOffset + (ch * depth)) != 0) return false;
        return true;
    }

    public AudioAnalyzer(int clip, int channels, int depth, int rate) {
        if (clip <= 0) throw new IllegalArgumentException("Max volume must be positive");
        if (channels <= 0) throw new IllegalArgumentException("Must have at least 1 channel");
        if (depth <= 0) throw new IllegalArgumentException("Must have at least 1 byte of depth");
        if (rate <= 0) throw new IllegalArgumentException("Must have at least 1 hertz of sample rate");

        this.clip = clip;
        this.channels = channels;
        this.depth = depth;
        this.rate = rate;
    }

    // Gets the amount of bytes per second
    public int getByteRate() {
        return channels * depth * rate;
    }

    // Measure the average volume of a given buffer
    @SuppressWarnings("IntegerDivisionInFloatingPointContext")
    public boolean measure(byte[] buffer) {
        if (buffer == null || buffer.length < depth) return false;
        double sumOfSquares = 0.0;
        for (int i = 0; i <= buffer.length - depth; i += depth) {
            long sample = readSample(buffer, i);
            sumOfSquares += (double) sample * sample;
        }
        return Math.sqrt(sumOfSquares / (buffer.length / depth)) > clip;
    }

    // Count the length of a buffer
    public int seconds(byte[] buffer) {
        return buffer.length / getByteRate();
    }

    // Remove starting silence in a buffer
    public byte[] trimSilence(byte[] buffer) {
        if (buffer == null || buffer.length == 0) return new byte[0];
        final int frameSize = channels * depth;
        int startOffset = 0;
        while (startOffset + frameSize <= buffer.length && isSilentFrame(buffer, startOffset)) startOffset += frameSize;
        if (startOffset >= buffer.length) return new byte[0];
        return Arrays.copyOfRange(buffer, startOffset, buffer.length);
    }

    // Generates a 64-step Waveform of the buffer
    public byte[] generateWaveform(byte[] buffer) {
        final int buckets = 64;
        byte[] waveform = new byte[buckets];
        if (buffer == null || buffer.length < depth) return waveform;
        final int totalSamples = buffer.length / depth;
        final double samplesPerBucket = (double) totalSamples / buckets;
        final double maxAmplitude = (1L << (depth * 8 - 1)) - 1;
        for (int i = 0; i < buckets; i++) {
            int startSample = (int) (i * samplesPerBucket);
            int endSample = (int) ((i + 1) * samplesPerBucket);
            if (endSample <= startSample) endSample = Math.min(startSample + 1, totalSamples);
            double sumOfSquares = 0.0;
            int count = 0;
            for (int s = startSample; s < endSample; s++) {
                long sample = readSample(buffer, s * depth);
                sumOfSquares += (double) sample * sample;
                count++;
            }
            if (count > 0) {
                double rms = Math.sqrt(sumOfSquares / count);
                int normalized = (int) Math.min(255, Math.round((rms / maxAmplitude) * 255.0));
                waveform[i] = (byte) normalized;
            }
        }
        return waveform;
    }
}

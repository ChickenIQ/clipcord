package com.github.regularrabbit05.clipcord.types;

import java.util.Arrays;

public class AudioRingBuffer {
    private final byte[] buffer;
    private int index = 0;

    // Buffer that wraps around
    public AudioRingBuffer(final int maxLen) {
        if (maxLen <= 0) throw new IllegalArgumentException("Ring Buffer size is negative or empty");
        this.buffer = new byte[maxLen];
        flush();
    }

    // Returns true when buffer wraps around
    public boolean push(final byte[] input) {
        if (input == null || input.length == 0) return false;

        synchronized (buffer) {
            final int maxLen = buffer.length;
            final int inLen = input.length;
            final boolean overrun = (index + inLen) >= maxLen;
            int srcPos = Math.max(0, inLen - maxLen);

            while (srcPos < inLen) {
                final int chunk = Math.min(inLen - srcPos, maxLen - index);
                System.arraycopy(input, srcPos, buffer, index, chunk);
                index = (index + chunk) % maxLen;
                srcPos += chunk;
            }
            return overrun;
        }
    }

    // Returns whole buffer (aligned to oldest = [0])
    public byte[] getBuffer() {
        synchronized (buffer) {
            final int maxLen = buffer.length;
            final byte[] aligned = new byte[maxLen];
            final int firstChunk = maxLen - index;

            System.arraycopy(buffer, index, aligned, 0, firstChunk);
            if (index > 0) System.arraycopy(buffer, 0, aligned, firstChunk, index);
            return aligned;
        }
    }

    // Returns "amount" bytes (aligned to oldest = [0])
    public byte[] getBytes(final int amount) {
        if (amount <= 0) throw new IllegalArgumentException("Amount cannot be negative or null");

        synchronized (buffer) {
            final int maxLen = buffer.length;
            if (amount >= maxLen) return getBuffer();

            final byte[] result = new byte[amount];
            final int start = (index - amount + maxLen) % maxLen;
            final int firstChunk = Math.min(amount, maxLen - start);

            System.arraycopy(buffer, start, result, 0, firstChunk);
            if (firstChunk < amount) System.arraycopy(buffer, 0, result, firstChunk, amount - firstChunk);
            return result;
        }
    }

    // Aligns the internal buffer to oldest = [0] and leaves space at the end amounting to "discard" bytes (oldest = buffer - discard)
    // Next call to push will return true if "discard" amount of bytes have been pushed since align() call
    public void align(final int discard) {
        if (discard < 0) throw new IllegalArgumentException("Discard size cannot be negative");

        synchronized (buffer) {
            final int maxLen = buffer.length;
            if (discard >= maxLen) {
                flush();
                return;
            }

            final int keep = maxLen - discard;
            final int start = (index + discard) % maxLen;

            if (start != 0) {
                final byte[] temp = new byte[keep];
                final int firstChunk = Math.min(keep, maxLen - start);
                System.arraycopy(buffer, start, temp, 0, firstChunk);
                if (firstChunk < keep) System.arraycopy(buffer, 0, temp, firstChunk, keep - firstChunk);
                System.arraycopy(temp, 0, buffer, 0, keep);
            }
            Arrays.fill(buffer, keep, maxLen, (byte) 0);
            index = keep % maxLen;
        }
    }

    // Clears the buffer and fills it with empty frames
    public void flush() {
        synchronized (buffer) {
            Arrays.fill(buffer, (byte) 0);
            index = 0;
        }
    }
}

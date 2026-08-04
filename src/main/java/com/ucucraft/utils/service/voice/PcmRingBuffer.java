package com.ucucraft.utils.service.voice;

public final class PcmRingBuffer {

    private final short[] buffer;
    private long totalWritten;

    public PcmRingBuffer(int capacitySamples) {
        this.buffer = new short[Math.max(2, capacitySamples)];
    }

    public void write(short[] samples) {
        int cap = buffer.length;
        for (short sample : samples) {
            buffer[(int) (totalWritten % cap)] = sample;
            totalWritten++;
        }
    }

    public long totalWritten() {
        return totalWritten;
    }

    public int capacity() {
        return buffer.length;
    }

    /** Linear-interpolated read at a fractional absolute sample position. */
    public double readInterpolated(double position) {
        int cap = buffer.length;
        long floorIndex = (long) Math.floor(position);
        double frac = position - floorIndex;
        short a = buffer[(int) (((floorIndex % cap) + cap) % cap)];
        short b = buffer[(int) ((((floorIndex + 1) % cap) + cap) % cap)];
        return a + (b - a) * frac;
    }
}

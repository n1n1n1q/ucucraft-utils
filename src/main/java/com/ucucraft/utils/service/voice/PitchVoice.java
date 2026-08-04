package com.ucucraft.utils.service.voice;

/**
 * Real-time pitch shift by resampling a shared PCM ring buffer at a fixed rate.
 * No formant/PSOLA correction (matches the offline preview script). The read
 * pointer is clamped to the writer's valid window each sample, so a sustained
 * rate mismatch causes an occasional small jump instead of reading stale or
 * unwritten buffer data.
 */
public final class PitchVoice {

    private final PcmRingBuffer ring;
    private final double rate;
    private double readPos = -1;

    public PitchVoice(PcmRingBuffer ring, double semitones) {
        this.ring = ring;
        this.rate = Math.pow(2.0, semitones / 12.0);
    }

    public short next() {
        long written = ring.totalWritten();
        int cap = ring.capacity();
        if (readPos < 0) {
            readPos = Math.max(0, written - 1);
        }
        double minPos = written - cap + 8;
        double maxPos = written - 1;
        if (readPos < minPos || readPos > maxPos) {
            readPos = Math.max(minPos, 0);
        }
        double value = ring.readInterpolated(readPos);
        readPos += rate;
        if (value > Short.MAX_VALUE) value = Short.MAX_VALUE;
        if (value < Short.MIN_VALUE) value = Short.MIN_VALUE;
        return (short) value;
    }
}

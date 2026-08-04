package com.ucucraft.utils.service.voice;

public final class DelayLine {

    private final float[] buffer;
    private final float feedback;
    private int pos;

    public DelayLine(int delaySamples, float feedback) {
        this.buffer = new float[Math.max(1, delaySamples)];
        this.feedback = feedback;
    }

    public double process(double input) {
        float delayed = buffer[pos];
        buffer[pos] = (float) (input + delayed * feedback);
        pos = (pos + 1) % buffer.length;
        return input + delayed * feedback;
    }
}

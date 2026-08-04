package com.ucucraft.utils.service.voice;

public final class OnePoleFilter {

    private final double alpha;
    private final boolean highPass;
    private double prevIn;
    private double prevOut;

    private OnePoleFilter(double alpha, boolean highPass) {
        this.alpha = alpha;
        this.highPass = highPass;
    }

    public static OnePoleFilter highPass(double cutoffHz, int sampleRate) {
        double rc = 1.0 / (2 * Math.PI * cutoffHz);
        double dt = 1.0 / sampleRate;
        return new OnePoleFilter(rc / (rc + dt), true);
    }

    public static OnePoleFilter lowPass(double cutoffHz, int sampleRate) {
        double rc = 1.0 / (2 * Math.PI * cutoffHz);
        double dt = 1.0 / sampleRate;
        return new OnePoleFilter(dt / (rc + dt), false);
    }

    public double process(double input) {
        double output = highPass
                ? alpha * (prevOut + input - prevIn)
                : prevOut + alpha * (input - prevOut);
        prevIn = input;
        prevOut = output;
        return output;
    }
}

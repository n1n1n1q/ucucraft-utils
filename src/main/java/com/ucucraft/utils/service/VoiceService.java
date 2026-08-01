package com.ucucraft.utils.service;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VoiceService {

    private static final int SAMPLE_RATE = 48000;
    private static final double TWO_PI = Math.PI * 2.0;

    private final Set<UUID> invisible = ConcurrentHashMap.newKeySet();
    private volatile boolean active;
    private volatile boolean registered;
    private volatile boolean debug;
    private volatile double drive = 3.0;
    private volatile double modFrequency = 40.0;
    private volatile int bitCrush;

    public void configure(double drive, double modFrequency, int bitCrush) {
        this.drive = drive;
        this.modFrequency = modFrequency;
        this.bitCrush = bitCrush;
    }

    public boolean isDebug() {
        return debug;
    }

    public void setDebug(boolean debug) {
        this.debug = debug;
    }

    public String describe() {
        return "drive=" + drive + " modulation-frequency=" + modFrequency + " bit-crush=" + bitCrush;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isRegistered() {
        return registered;
    }

    public void setRegistered(boolean registered) {
        this.registered = registered;
    }

    public void setInvisible(UUID id, boolean value) {
        if (value) {
            invisible.add(id);
        } else {
            invisible.remove(id);
        }
    }

    public boolean isInvisible(UUID id) {
        return invisible.contains(id);
    }

    public void clearInvisible() {
        invisible.clear();
    }

    public void distort(short[] samples, long startSample) {
        double d = drive;
        double mf = modFrequency;
        int crush = bitCrush;
        for (int i = 0; i < samples.length; i++) {
            double v = samples[i] * d;
            if (mf > 0) {
                double t = ((startSample + i) % SAMPLE_RATE) / (double) SAMPLE_RATE;
                v *= Math.sin(TWO_PI * mf * t);
            }
            if (crush > 1) {
                v = Math.round(v / crush) * (double) crush;
            }
            if (v > Short.MAX_VALUE) {
                v = Short.MAX_VALUE;
            } else if (v < Short.MIN_VALUE) {
                v = Short.MIN_VALUE;
            }
            samples[i] = (short) v;
        }
    }
}

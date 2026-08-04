package com.ucucraft.utils.service;

import com.ucucraft.utils.service.voice.PlayerVoiceState;
import com.ucucraft.utils.service.voice.VoicePreset;
import com.ucucraft.utils.service.voice.VoicePresetParams;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public final class VoiceService {

    private static final int SAMPLE_RATE = 48000;
    private static final double TWO_PI = Math.PI * 2.0;

    private final Set<UUID> invisible = ConcurrentHashMap.newKeySet();
    private final Map<UUID, PlayerVoiceState> states = new ConcurrentHashMap<>();

    private volatile boolean active;
    private volatile boolean registered;
    private volatile boolean debug;
    private volatile VoicePreset preset = VoicePreset.CUSTOM;
    private volatile VoicePresetParams params = VoicePresetParams.defaults();

    public void configure(VoicePreset preset, VoicePresetParams params) {
        this.preset = preset;
        this.params = params;
    }

    /** Drops all per-player DSP state; call after (re)configuring so new state matches the active preset. */
    public void resetStates() {
        states.clear();
    }

    public boolean isDebug() {
        return debug;
    }

    public void setDebug(boolean debug) {
        this.debug = debug;
    }

    public String describe() {
        return "preset=" + preset.name().toLowerCase();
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

    public void clearState(UUID id) {
        states.remove(id);
    }

    public void distort(UUID id, short[] samples, long startSample) {
        VoicePreset activePreset = preset;
        VoicePresetParams p = params;
        PlayerVoiceState state = states.computeIfAbsent(id,
                k -> PlayerVoiceState.create(activePreset, p, SAMPLE_RATE));

        switch (activePreset) {
            case ROBOT -> applyRobot(samples, startSample, p);
            case DEMON -> applyDemon(samples, state, p);
            case CHIPMUNK -> applyChipmunk(samples, state);
            case GHOST -> applyGhost(samples, startSample, state, p);
            case RADIO -> applyRadio(samples, state, p);
            case ALIEN -> applyAlien(samples, startSample, p);
            case INSECTOID -> applyInsectoid(samples, startSample, p);
            default -> applyCustom(samples, startSample, p);
        }
    }

    private void applyCustom(short[] samples, long startSample, VoicePresetParams p) {
        double drive = p.customDrive;
        double mf = p.customModFrequency;
        int crush = p.customBitCrush;
        for (int i = 0; i < samples.length; i++) {
            double v = samples[i] * drive;
            if (mf > 0) {
                double t = ((startSample + i) % SAMPLE_RATE) / (double) SAMPLE_RATE;
                v *= Math.sin(TWO_PI * mf * t);
            }
            if (crush > 1) {
                v = Math.round(v / crush) * (double) crush;
            }
            samples[i] = clampShort(v);
        }
    }

    private void applyRobot(short[] samples, long startSample, VoicePresetParams p) {
        int crush = Math.max(1, p.robotBitCrush);
        for (int i = 0; i < samples.length; i++) {
            double t = ((startSample + i) % SAMPLE_RATE) / (double) SAMPLE_RATE;
            double v = samples[i] * Math.sin(TWO_PI * p.robotRingHz * t);
            v = Math.round(v / crush) * (double) crush;
            samples[i] = clampShort(v);
        }
    }

    private void applyAlien(short[] samples, long startSample, VoicePresetParams p) {
        for (int i = 0; i < samples.length; i++) {
            double t = ((startSample + i) % SAMPLE_RATE) / (double) SAMPLE_RATE;
            double v = samples[i] * Math.sin(TWO_PI * p.alienRingHz * t);
            samples[i] = clampShort(v);
        }
    }

    private void applyInsectoid(short[] samples, long startSample, VoicePresetParams p) {
        double[] freqs = p.insectoidRingHz;
        for (int i = 0; i < samples.length; i++) {
            double t = ((startSample + i) % SAMPLE_RATE) / (double) SAMPLE_RATE;
            double carrier = 0;
            for (double f : freqs) carrier += Math.sin(TWO_PI * f * t);
            carrier /= freqs.length;
            samples[i] = clampShort(samples[i] * carrier);
        }
    }

    private void applyChipmunk(short[] samples, PlayerVoiceState state) {
        state.pitchRing.write(samples);
        for (int i = 0; i < samples.length; i++) {
            samples[i] = state.pitchA.next();
        }
    }

    private void applyDemon(short[] samples, PlayerVoiceState state, VoicePresetParams p) {
        state.pitchRing.write(samples);
        double mixSub = p.demonSubMix;
        double mixMain = 1.0 - mixSub;
        double drive = p.demonGrowlDrive;
        for (int i = 0; i < samples.length; i++) {
            double main = state.pitchA.next();
            double sub = state.pitchB.next();
            double mixed = main * mixMain + sub * mixSub;
            double clipped = Math.tanh((mixed / Short.MAX_VALUE) * drive) * Short.MAX_VALUE;
            samples[i] = clampShort(clipped);
        }
    }

    private void applyGhost(short[] samples, long startSample, PlayerVoiceState state, VoicePresetParams p) {
        state.pitchRing.write(samples);
        double depth = p.ghostTremoloDepth;
        for (int i = 0; i < samples.length; i++) {
            double shifted = state.pitchA.next();
            double t = ((startSample + i) % SAMPLE_RATE) / (double) SAMPLE_RATE;
            double lfo = (1 - depth) + depth * Math.sin(TWO_PI * p.ghostTremoloHz * t);
            double echoed = state.ghostDelay.process(shifted * lfo);
            samples[i] = clampShort(echoed);
        }
    }

    private void applyRadio(short[] samples, PlayerVoiceState state, VoicePresetParams p) {
        int crush = Math.max(1, p.radioBitCrush);
        double noiseLevel = p.radioNoiseLevel * Short.MAX_VALUE;
        for (int i = 0; i < samples.length; i++) {
            double v = state.radioHighPass.process(samples[i]);
            v = state.radioLowPass.process(v);
            v += ThreadLocalRandom.current().nextGaussian() * noiseLevel;
            v = Math.round(v / crush) * (double) crush;
            samples[i] = clampShort(v);
        }
    }

    private static short clampShort(double v) {
        if (v > Short.MAX_VALUE) return Short.MAX_VALUE;
        if (v < Short.MIN_VALUE) return Short.MIN_VALUE;
        return (short) v;
    }
}

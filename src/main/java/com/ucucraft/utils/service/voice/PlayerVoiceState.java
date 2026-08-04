package com.ucucraft.utils.service.voice;

/** Per-player, per-preset mutable DSP state (pitch-shift buffers, filters, delay lines). */
public final class PlayerVoiceState {

    public final PcmRingBuffer pitchRing;
    public final PitchVoice pitchA;
    public final PitchVoice pitchB;
    public final OnePoleFilter radioHighPass;
    public final OnePoleFilter radioLowPass;
    public final DelayLine ghostDelay;

    private PlayerVoiceState(PcmRingBuffer pitchRing, PitchVoice pitchA, PitchVoice pitchB,
                              OnePoleFilter radioHighPass, OnePoleFilter radioLowPass,
                              DelayLine ghostDelay) {
        this.pitchRing = pitchRing;
        this.pitchA = pitchA;
        this.pitchB = pitchB;
        this.radioHighPass = radioHighPass;
        this.radioLowPass = radioLowPass;
        this.ghostDelay = ghostDelay;
    }

    public static PlayerVoiceState create(VoicePreset preset, VoicePresetParams p, int sampleRate) {
        PcmRingBuffer ring = null;
        PitchVoice a = null;
        PitchVoice b = null;
        OnePoleFilter hp = null;
        OnePoleFilter lp = null;
        DelayLine delay = null;
        int ringCapacity = sampleRate * 2;

        switch (preset) {
            case DEMON -> {
                ring = new PcmRingBuffer(ringCapacity);
                a = new PitchVoice(ring, p.demonSemitones);
                b = new PitchVoice(ring, p.demonSubSemitones);
            }
            case CHIPMUNK -> {
                ring = new PcmRingBuffer(ringCapacity);
                a = new PitchVoice(ring, p.chipmunkSemitones);
            }
            case GHOST -> {
                ring = new PcmRingBuffer(ringCapacity);
                a = new PitchVoice(ring, p.ghostSemitones);
                int delaySamples = Math.max(1, p.ghostDelayMs * sampleRate / 1000);
                delay = new DelayLine(delaySamples, (float) p.ghostFeedback);
            }
            case RADIO -> {
                hp = OnePoleFilter.highPass(p.radioLowHz, sampleRate);
                lp = OnePoleFilter.lowPass(p.radioHighHz, sampleRate);
            }
            default -> {
                // ROBOT, ALIEN, INSECTOID, CUSTOM are stateless (pure per-sample formulas).
            }
        }

        return new PlayerVoiceState(ring, a, b, hp, lp, delay);
    }
}

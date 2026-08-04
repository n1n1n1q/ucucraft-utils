package com.ucucraft.utils.service.voice;

import org.bukkit.configuration.ConfigurationSection;

import java.util.List;

public final class VoicePresetParams {

    public final double customDrive;
    public final double customModFrequency;
    public final int customBitCrush;

    public final double robotRingHz;
    public final int robotBitCrush;

    public final double demonSemitones;
    public final double demonSubSemitones;
    public final double demonSubMix;
    public final double demonGrowlDrive;

    public final double chipmunkSemitones;

    public final double ghostSemitones;
    public final double ghostTremoloHz;
    public final double ghostTremoloDepth;
    public final int ghostDelayMs;
    public final double ghostFeedback;

    public final double radioLowHz;
    public final double radioHighHz;
    public final double radioNoiseLevel;
    public final int radioBitCrush;

    public final double alienRingHz;

    public final double[] insectoidRingHz;

    private VoicePresetParams(Builder b) {
        this.customDrive = b.customDrive;
        this.customModFrequency = b.customModFrequency;
        this.customBitCrush = b.customBitCrush;
        this.robotRingHz = b.robotRingHz;
        this.robotBitCrush = b.robotBitCrush;
        this.demonSemitones = b.demonSemitones;
        this.demonSubSemitones = b.demonSubSemitones;
        this.demonSubMix = b.demonSubMix;
        this.demonGrowlDrive = b.demonGrowlDrive;
        this.chipmunkSemitones = b.chipmunkSemitones;
        this.ghostSemitones = b.ghostSemitones;
        this.ghostTremoloHz = b.ghostTremoloHz;
        this.ghostTremoloDepth = b.ghostTremoloDepth;
        this.ghostDelayMs = b.ghostDelayMs;
        this.ghostFeedback = b.ghostFeedback;
        this.radioLowHz = b.radioLowHz;
        this.radioHighHz = b.radioHighHz;
        this.radioNoiseLevel = b.radioNoiseLevel;
        this.radioBitCrush = b.radioBitCrush;
        this.alienRingHz = b.alienRingHz;
        this.insectoidRingHz = b.insectoidRingHz;
    }

    public static VoicePresetParams defaults() {
        return new VoicePresetParams(new Builder());
    }

    public static VoicePresetParams fromConfig(ConfigurationSection root) {
        Builder b = new Builder();

        ConfigurationSection s = section(root, "custom");
        b.customDrive = s.getDouble("drive", b.customDrive);
        b.customModFrequency = s.getDouble("modulation-frequency", b.customModFrequency);
        b.customBitCrush = s.getInt("bit-crush", b.customBitCrush);

        s = section(root, "robot");
        b.robotRingHz = s.getDouble("ring-frequency", b.robotRingHz);
        b.robotBitCrush = s.getInt("bit-crush", b.robotBitCrush);

        s = section(root, "demon");
        b.demonSemitones = s.getDouble("pitch-semitones", b.demonSemitones);
        b.demonSubSemitones = s.getDouble("sub-octave-semitones", b.demonSubSemitones);
        b.demonSubMix = s.getDouble("sub-octave-mix", b.demonSubMix);
        b.demonGrowlDrive = s.getDouble("growl-drive", b.demonGrowlDrive);

        s = section(root, "chipmunk");
        b.chipmunkSemitones = s.getDouble("pitch-semitones", b.chipmunkSemitones);

        s = section(root, "ghost");
        b.ghostSemitones = s.getDouble("pitch-semitones", b.ghostSemitones);
        b.ghostTremoloHz = s.getDouble("tremolo-frequency", b.ghostTremoloHz);
        b.ghostTremoloDepth = s.getDouble("tremolo-depth", b.ghostTremoloDepth);
        b.ghostDelayMs = s.getInt("delay-ms", b.ghostDelayMs);
        b.ghostFeedback = s.getDouble("delay-feedback", b.ghostFeedback);

        s = section(root, "radio");
        b.radioLowHz = s.getDouble("low-cut-hz", b.radioLowHz);
        b.radioHighHz = s.getDouble("high-cut-hz", b.radioHighHz);
        b.radioNoiseLevel = s.getDouble("noise-level", b.radioNoiseLevel);
        b.radioBitCrush = s.getInt("bit-crush", b.radioBitCrush);

        s = section(root, "alien");
        b.alienRingHz = s.getDouble("ring-frequency", b.alienRingHz);

        s = section(root, "insectoid");
        List<Double> freqs = s.getDoubleList("ring-frequencies");
        if (!freqs.isEmpty()) {
            b.insectoidRingHz = freqs.stream().mapToDouble(Double::doubleValue).toArray();
        }

        return new VoicePresetParams(b);
    }

    private static ConfigurationSection section(ConfigurationSection root, String name) {
        ConfigurationSection s = root.getConfigurationSection(name);
        return s != null ? s : root.createSection(name);
    }

    private static final class Builder {
        double customDrive = 3.0;
        double customModFrequency = 40.0;
        int customBitCrush = 0;

        double robotRingHz = 60.0;
        int robotBitCrush = 256;

        double demonSemitones = -7.0;
        double demonSubSemitones = -12.0;
        double demonSubMix = 0.3;
        double demonGrowlDrive = 3.0;

        double chipmunkSemitones = 10.0;

        double ghostSemitones = -2.0;
        double ghostTremoloHz = 5.0;
        double ghostTremoloDepth = 0.5;
        int ghostDelayMs = 200;
        double ghostFeedback = 0.3;

        double radioLowHz = 300.0;
        double radioHighHz = 3000.0;
        double radioNoiseLevel = 0.01;
        int radioBitCrush = 256;

        double alienRingHz = 250.0;

        double[] insectoidRingHz = {90.0, 93.0, 97.0};
    }
}

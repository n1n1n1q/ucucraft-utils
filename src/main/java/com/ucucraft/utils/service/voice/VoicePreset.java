package com.ucucraft.utils.service.voice;

import java.util.Locale;

public enum VoicePreset {
    CUSTOM,
    ROBOT,
    DEMON,
    CHIPMUNK,
    GHOST,
    RADIO,
    ALIEN,
    INSECTOID;

    public static VoicePreset parse(String name, VoicePreset fallback) {
        if (name == null) return fallback;
        try {
            return VoicePreset.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}

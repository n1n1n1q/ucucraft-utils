package com.ucucraft.utils.service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CombatTagService {

    private final Map<UUID, Long> tags = new ConcurrentHashMap<>();

    public void tag(UUID player, long seconds) {
        tags.put(player, System.currentTimeMillis() + seconds * 1000L);
    }

    public boolean isTagged(UUID player) {
        Long until = tags.get(player);
        if (until == null) return false;
        if (until < System.currentTimeMillis()) {
            tags.remove(player);
            return false;
        }
        return true;
    }

    public long remainingSeconds(UUID player) {
        Long until = tags.get(player);
        if (until == null) return 0;
        long remaining = until - System.currentTimeMillis();
        return remaining <= 0 ? 0 : (remaining + 999) / 1000L;
    }

    public void clear(UUID player) {
        tags.remove(player);
    }
}

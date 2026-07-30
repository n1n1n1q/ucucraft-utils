package com.ucucraft.utils.util;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;

public final class Enchants {

    private Enchants() {
    }

    public static Enchantment byKey(String key) {
        NamespacedKey namespaced = key.contains(":")
                ? NamespacedKey.fromString(key.toLowerCase())
                : NamespacedKey.minecraft(key.toLowerCase());
        if (namespaced == null) return null;
        return RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.ENCHANTMENT)
                .get(namespaced);
    }

    public static String keyOf(Enchantment enchantment) {
        return enchantment.getKey().toString();
    }
}

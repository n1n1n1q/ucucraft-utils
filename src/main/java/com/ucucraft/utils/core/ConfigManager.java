package com.ucucraft.utils.core;

import com.ucucraft.utils.UcucraftUtils;
import org.bukkit.configuration.file.FileConfiguration;

public final class ConfigManager {

    private final UcucraftUtils plugin;
    private FileConfiguration config;

    public ConfigManager(UcucraftUtils plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }

    public FileConfiguration raw() {
        return config;
    }

    public boolean moduleEnabled(String id) {
        return config.getBoolean(id + ".enabled", false);
    }
}

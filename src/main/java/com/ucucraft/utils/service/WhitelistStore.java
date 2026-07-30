package com.ucucraft.utils.service;

import com.ucucraft.utils.UcucraftUtils;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class WhitelistStore {

    private final UcucraftUtils plugin;
    private final File file;
    private FileConfiguration data;

    public WhitelistStore(UcucraftUtils plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "whitelist.yml");
    }

    public void load() {
        if (!file.exists()) {
            plugin.getDataFolder().mkdirs();
            try {
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Could not create whitelist.yml: " + e.getMessage());
            }
        }
        data = YamlConfiguration.loadConfiguration(file);
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save whitelist.yml: " + e.getMessage());
        }
    }

    public List<String> list(UUID owner) {
        return data.getStringList(owner.toString());
    }

    public boolean add(UUID owner, UUID target) {
        List<String> current = new ArrayList<>(list(owner));
        if (current.contains(target.toString())) return false;
        current.add(target.toString());
        data.set(owner.toString(), current);
        save();
        return true;
    }

    public boolean remove(UUID owner, UUID target) {
        List<String> current = new ArrayList<>(list(owner));
        if (!current.remove(target.toString())) return false;
        data.set(owner.toString(), current);
        save();
        return true;
    }

    public boolean whitelisted(UUID owner, UUID target) {
        return list(owner).contains(target.toString());
    }

    public boolean mutual(UUID a, UUID b) {
        return whitelisted(a, b) && whitelisted(b, a);
    }
}

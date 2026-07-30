package com.ucucraft.utils.core;

import com.ucucraft.utils.UcucraftUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;

public abstract class AbstractModule implements Module, Listener {

    protected final UcucraftUtils plugin;

    protected AbstractModule(UcucraftUtils plugin) {
        this.plugin = plugin;
    }

    protected void registerListener() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    protected ConfigurationSection config() {
        ConfigurationSection section = plugin.configs().raw().getConfigurationSection(id());
        return section != null ? section : plugin.configs().raw().createSection(id());
    }

    @Override
    public void onDisable() {
        HandlerList.unregisterAll(this);
    }
}

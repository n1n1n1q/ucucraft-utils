package com.ucucraft.utils.core;

import com.ucucraft.utils.UcucraftUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class ModuleManager {

    private final UcucraftUtils plugin;
    private final List<Supplier<Module>> factories = new ArrayList<>();
    private final List<Module> active = new ArrayList<>();

    public ModuleManager(UcucraftUtils plugin) {
        this.plugin = plugin;
    }

    public void register(Supplier<Module> factory) {
        factories.add(factory);
    }

    public void enableAll() {
        for (Supplier<Module> factory : factories) {
            Module module = factory.get();
            if (plugin.configs().moduleEnabled(module.id())) {
                try {
                    module.onEnable();
                    active.add(module);
                } catch (Exception e) {
                    plugin.getLogger().severe("Failed to enable module '" + module.id() + "': " + e.getMessage());
                }
            } else {
                plugin.getLogger().info("Module '" + module.id()
                        + "' is disabled (missing or false '" + module.id() + ".enabled' in config.yml).");
            }
        }
        plugin.getLogger().info("Enabled " + active.size() + " module(s).");
    }

    public <T extends Module> T module(Class<T> type) {
        for (Module module : active) {
            if (type.isInstance(module)) return type.cast(module);
        }
        return null;
    }

    public void disableAll() {
        for (Module module : active) {
            try {
                module.onDisable();
            } catch (Exception e) {
                plugin.getLogger().warning("Error disabling module '" + module.id() + "': " + e.getMessage());
            }
        }
        active.clear();
    }

    public void reload() {
        disableAll();
        plugin.configs().load();
        plugin.lang().load(plugin.configs().raw().getString("language", "en"));
        enableAll();
    }
}

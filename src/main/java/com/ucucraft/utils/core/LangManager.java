package com.ucucraft.utils.core;

import com.ucucraft.utils.UcucraftUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class LangManager {

    private final UcucraftUtils plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private FileConfiguration lang;
    private FileConfiguration fallback;
    private String prefix = "";

    public LangManager(UcucraftUtils plugin) {
        this.plugin = plugin;
    }

    public void load(String locale) {
        saveDefaultLocales();
        this.fallback = bundled("en");
        FileConfiguration loaded = loadFile(locale);
        this.lang = loaded != null ? loaded : fallback;
        updateFromBundled(locale);
        this.prefix = raw("prefix");
    }

    /** Adds keys missing from the server copy of a bundled language file; edited values are kept. */
    private void updateFromBundled(String locale) {
        File f = new File(plugin.getDataFolder(), "lang/" + locale + ".yml");
        FileConfiguration bundled = bundled(locale);
        if (!f.exists() || bundled == null || !(lang instanceof YamlConfiguration yaml)) return;
        yaml.setDefaults(bundled);
        yaml.options().copyDefaults(true);
        try {
            yaml.save(f);
        } catch (java.io.IOException e) {
            plugin.getLogger().warning("Could not update " + f + ": " + e.getMessage());
        }
    }

    private FileConfiguration bundled(String locale) {
        InputStream in = plugin.getResource("lang/" + locale + ".yml");
        return in == null ? null : YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
    }

    private void saveDefaultLocales() {
        File dir = new File(plugin.getDataFolder(), "lang");
        if (!dir.exists()) dir.mkdirs();
        for (String l : new String[]{"en", "uk"}) {
            File f = new File(dir, l + ".yml");
            if (!f.exists()) plugin.saveResource("lang/" + l + ".yml", false);
        }
    }

    private FileConfiguration loadFile(String locale) {
        File f = new File(plugin.getDataFolder(), "lang/" + locale + ".yml");
        if (f.exists()) return YamlConfiguration.loadConfiguration(f);
        InputStream in = plugin.getResource("lang/" + locale + ".yml");
        if (in != null) {
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return null;
    }

    private String raw(String key) {
        String value = lang != null ? lang.getString(key) : null;
        if (value == null && fallback != null) value = fallback.getString(key);
        return value != null ? value : key;
    }

    public Component msg(String key, TagResolver... placeholders) {
        return mm.deserialize(raw("prefix") + raw(key), placeholders);
    }

    public Component plain(String key, TagResolver... placeholders) {
        return mm.deserialize(raw(key), placeholders);
    }

    public String rawString(String key) {
        return raw(key);
    }

    public static TagResolver ph(String key, String value) {
        return Placeholder.unparsed(key, value);
    }

    public MiniMessage mm() {
        return mm;
    }
}

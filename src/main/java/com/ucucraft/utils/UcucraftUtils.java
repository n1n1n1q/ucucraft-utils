package com.ucucraft.utils;

import com.ucucraft.utils.command.PvpWhitelistCommand;
import com.ucucraft.utils.command.UUtilsCommand;
import com.ucucraft.utils.core.ConfigManager;
import com.ucucraft.utils.core.LangManager;
import com.ucucraft.utils.core.ModuleManager;
import com.ucucraft.utils.modules.CombatLogoutModule;
import com.ucucraft.utils.modules.EasyGappleModule;
import com.ucucraft.utils.modules.EnchantmentLimitModule;
import com.ucucraft.utils.modules.ExplosiveLimitModule;
import com.ucucraft.utils.modules.InvisKillModule;
import com.ucucraft.utils.modules.MaceLimitModule;
import com.ucucraft.utils.modules.PearlCooldownModule;
import com.ucucraft.utils.modules.RespawnProtectionModule;
import com.ucucraft.utils.modules.TotemLimitModule;
import com.ucucraft.utils.modules.VoiceInvisModule;
import com.ucucraft.utils.service.CombatTagService;
import com.ucucraft.utils.service.VoiceService;
import com.ucucraft.utils.service.WhitelistStore;
import org.bukkit.plugin.java.JavaPlugin;

public final class UcucraftUtils extends JavaPlugin {

    private ConfigManager configManager;
    private LangManager langManager;
    private ModuleManager moduleManager;
    private CombatTagService combatTagService;
    private WhitelistStore whitelistStore;
    private VoiceService voiceService;

    @Override
    public void onEnable() {
        configManager = new ConfigManager(this);
        configManager.load();

        langManager = new LangManager(this);
        langManager.load(configManager.raw().getString("language", "en"));

        whitelistStore = new WhitelistStore(this);
        whitelistStore.load();
        combatTagService = new CombatTagService();
        voiceService = new VoiceService();

        moduleManager = new ModuleManager(this);
        registerModules();
        moduleManager.enableAll();

        getCommand("uutils").setExecutor(new UUtilsCommand(this));
        getCommand("pvpwl").setExecutor(new PvpWhitelistCommand(this));
    }

    @Override
    public void onDisable() {
        if (moduleManager != null) moduleManager.disableAll();
    }

    private void registerModules() {
        moduleManager.register(() -> new EnchantmentLimitModule(this));
        moduleManager.register(() -> new ExplosiveLimitModule(this));
        moduleManager.register(() -> new EasyGappleModule(this));
        moduleManager.register(() -> new TotemLimitModule(this));
        moduleManager.register(() -> new RespawnProtectionModule(this));
        moduleManager.register(() -> new MaceLimitModule(this));
        moduleManager.register(() -> new PearlCooldownModule(this));
        moduleManager.register(() -> new CombatLogoutModule(this));
        moduleManager.register(() -> new InvisKillModule(this));
        moduleManager.register(() -> new VoiceInvisModule(this));
    }

    public ConfigManager configs() {
        return configManager;
    }

    public LangManager lang() {
        return langManager;
    }

    public ModuleManager modules() {
        return moduleManager;
    }

    public CombatTagService combatTags() {
        return combatTagService;
    }

    public WhitelistStore whitelist() {
        return whitelistStore;
    }

    public VoiceService voice() {
        return voiceService;
    }
}

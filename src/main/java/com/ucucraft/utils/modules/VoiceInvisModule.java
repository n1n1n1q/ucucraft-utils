package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import com.ucucraft.utils.modules.voice.VoiceIntegration;
import com.ucucraft.utils.service.VoiceService;
import com.ucucraft.utils.service.voice.VoicePreset;
import com.ucucraft.utils.service.voice.VoicePresetParams;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

public final class VoiceInvisModule extends AbstractModule {

    private BukkitTask pollTask;

    public VoiceInvisModule(UcucraftUtils plugin) {
        super(plugin);
    }

    @Override
    public String id() {
        return "voice-invis";
    }

    @Override
    public void onEnable() {
        VoiceService voice = plugin.voice();
        VoicePreset preset = VoicePreset.parse(config().getString("preset", "custom"), VoicePreset.CUSTOM);
        VoicePresetParams params = VoicePresetParams.fromConfig(config());
        voice.configure(preset, params);
        voice.resetStates();
        voice.setDebug(config().getBoolean("debug", false));
        plugin.getLogger().info("[voice-invis] Enabling. " + voice.describe()
                + " debug=" + voice.isDebug());

        if (plugin.getServer().getPluginManager().getPlugin("voicechat") == null) {
            plugin.getLogger().warning("[voice-invis] Simple Voice Chat plugin ('voicechat') NOT found; "
                    + "feature is INACTIVE. Installed plugins that look related: " + relatedPlugins());
            return;
        }
        plugin.getLogger().info("[voice-invis] Simple Voice Chat plugin detected.");

        if (!voice.isRegistered()) {
            if (!VoiceIntegration.register(plugin)) {
                plugin.getLogger().warning("[voice-invis] BukkitVoicechatService unavailable; feature INACTIVE.");
                return;
            }
            voice.setRegistered(true);
            plugin.getLogger().info("[voice-invis] Registered voicechat plugin integration.");
        } else {
            plugin.getLogger().info("[voice-invis] Integration already registered (reload); reusing it.");
        }

        registerListener();
        pollTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::syncInvisible, 0L, 10L);
        voice.setActive(true);
        plugin.getLogger().info("[voice-invis] ACTIVE. Invisible speakers will have distorted voices.");
    }

    private String relatedPlugins() {
        StringBuilder sb = new StringBuilder();
        for (org.bukkit.plugin.Plugin p : plugin.getServer().getPluginManager().getPlugins()) {
            if (p.getName().toLowerCase().contains("voice")) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(p.getName());
            }
        }
        return sb.length() == 0 ? "(none)" : sb.toString();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (pollTask != null) {
            pollTask.cancel();
            pollTask = null;
        }
        plugin.voice().setActive(false);
        plugin.voice().clearInvisible();
    }

    private void syncInvisible() {
        VoiceService voice = plugin.voice();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            boolean invisible = player.isInvisible()
                    || player.hasPotionEffect(PotionEffectType.INVISIBILITY);
            voice.setInvisible(player.getUniqueId(), invisible);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.voice().setInvisible(event.getPlayer().getUniqueId(), false);
    }
}

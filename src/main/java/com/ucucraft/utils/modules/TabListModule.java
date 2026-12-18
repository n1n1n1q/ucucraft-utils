package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.Locale;

/** The tab list: the server's TPS and the viewer's ping below it, and each player's ping beside their name. */
public final class TabListModule extends AbstractModule {

    private BukkitTask task;
    private boolean pingInNames;

    public TabListModule(UcucraftUtils plugin) {
        super(plugin);
    }

    @Override
    public String id() {
        return "tab-list";
    }

    @Override
    public void onEnable() {
        pingInNames = config().getBoolean("ping-in-names", true);
        long period = Math.max(1, config().getInt("update-seconds", 2)) * 20L;
        registerListener();
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::updateAll, 20L, period);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (task != null) task.cancel();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            player.sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
            player.playerListName(null);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // The ping is not measured yet at join; the next round fills it in.
        update(event.getPlayer(), tps());
    }

    private void updateAll() {
        Component tps = tps();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            update(player, tps);
        }
    }

    private void update(Player player, Component tps) {
        Component ping = ping(player);
        player.sendPlayerListHeaderAndFooter(
                plugin.lang().plain("tab-list.header"),
                plugin.lang().plain("tab-list.footer", Placeholder.component("tps", tps), Placeholder.component("ping", ping)));
        if (pingInNames) {
            player.playerListName(plugin.lang().plain("tab-list.name",
                    Placeholder.component("name", player.name()), Placeholder.component("ping", ping)));
        }
    }

    /** The one-minute average, green from 18, yellow from 15, red below. */
    private Component tps() {
        double tps = Math.min(20.0, plugin.getServer().getTPS()[0]);
        NamedTextColor colour = tps >= 18 ? NamedTextColor.GREEN : tps >= 15 ? NamedTextColor.YELLOW : NamedTextColor.RED;
        return Component.text(String.format(Locale.ROOT, "%.1f", tps), colour);
    }

    /** Milliseconds, green under 80, yellow under 150, red above. */
    private Component ping(Player player) {
        int ms = Math.max(0, player.getPing());
        NamedTextColor colour = ms < 80 ? NamedTextColor.GREEN : ms < 150 ? NamedTextColor.YELLOW : NamedTextColor.RED;
        return Component.text(plugin.lang().rawString("tab-list.ms").replace("<ms>", Integer.toString(ms)), colour);
    }
}

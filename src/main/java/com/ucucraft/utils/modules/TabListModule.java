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

/**
 * The tab list: the server's TPS and the viewer's ping below it. Each entry reads
 * {@code [Country] Name ☾ 42 ms}: the country tag, the name in the colour of the player's social
 * rating tier and the away mark come from Countries when it runs; the ping is optional.
 */
public final class TabListModule extends AbstractModule {

    private BukkitTask task;
    private boolean pingInNames;
    private boolean countries;
    private CountriesTab countriesTab;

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
        countries = config().getBoolean("countries", true);
        countriesTab = null;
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
        Component country = Component.empty();
        Component afk = Component.empty();
        Component name = Component.text(player.getName());
        CountriesTab tab = countries();
        if (tab != null) {
            try {
                String countryName = tab.country(player);
                if (countryName != null) {
                    country = plugin.lang().plain("tab-list.country", Placeholder.unparsed("country", countryName));
                }
                var colour = tab.ratingColour(player);
                if (colour != null) name = name.color(colour);
                if (tab.afk(player)) afk = plugin.lang().plain("tab-list.afk");
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Countries lookup for the tab list failed: " + e);
                countriesTab = null;
            }
        }
        if (tab == null && !pingInNames) {
            player.playerListName(null);
            return;
        }
        player.playerListName(plugin.lang().plain("tab-list.player",
                Placeholder.component("country", country),
                Placeholder.component("name", name),
                Placeholder.component("afk", afk),
                Placeholder.component("ping", pingInNames ? Component.space().append(ping) : Component.empty())));
    }

    /** The Countries lookups, found again after Countries reloads; null without Countries. */
    private CountriesTab countries() {
        if (!countries || !plugin.getServer().getPluginManager().isPluginEnabled("Countries")) {
            countriesTab = null;
            return null;
        }
        if (countriesTab == null) {
            try {
                countriesTab = CountriesTab.find();
            } catch (LinkageError e) {
                countries = false;
                plugin.getLogger().warning("Countries API not usable for the tab list: " + e);
            }
        }
        return countriesTab;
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

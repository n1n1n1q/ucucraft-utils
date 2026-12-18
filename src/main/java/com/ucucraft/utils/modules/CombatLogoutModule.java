package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import com.ucucraft.utils.core.LangManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import com.ucucraft.utils.util.ActionBars;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CombatLogoutModule extends AbstractModule {

    private final Map<UUID, BukkitTask> actionBarTasks = new ConcurrentHashMap<>();
    private long combatSeconds;
    private boolean friendlyFireMutual;
    private long actionBarRefreshTicks;
    private long expiredDisplayTicks;

    public CombatLogoutModule(UcucraftUtils plugin) {
        super(plugin);
    }

    @Override
    public String id() {
        return "combat-logout";
    }

    @Override
    public void onEnable() {
        combatSeconds = config().getLong("combat-seconds", 15);
        friendlyFireMutual = config().getBoolean("friendly-fire-mutual", true);
        actionBarRefreshTicks = Math.max(1, config().getLong("action-bar-refresh", 10));
        expiredDisplayTicks = Math.max(0, config().getLong("expired-display-seconds", 3)) * 20;
        registerListener();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        actionBarTasks.values().forEach(BukkitTask::cancel);
        actionBarTasks.clear();
    }

    private Player attacker(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) return player;
        if (event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player damager = attacker(event);
        if (damager == null || damager.equals(victim)) return;

        if (friendlyFireMutual
                && plugin.whitelist().mutual(victim.getUniqueId(), damager.getUniqueId())) {
            return;
        }

        tag(victim);
        tag(damager);
    }

    public long combatSeconds() {
        return combatSeconds;
    }

    private void tag(Player player) {
        tag(player, combatSeconds);
    }

    public void tag(Player player, long seconds) {
        UUID id = player.getUniqueId();
        plugin.combatTags().tag(id, seconds);
        stopActionBar(id);
        actionBarTasks.put(id, plugin.getServer().getScheduler()
                .runTaskTimer(plugin, () -> tick(player), 0L, actionBarRefreshTicks));
    }

    private void stopActionBar(UUID id) {
        BukkitTask task = actionBarTasks.remove(id);
        if (task != null) task.cancel();
    }

    private void tick(Player player) {
        UUID id = player.getUniqueId();
        long remaining = plugin.combatTags().remainingSeconds(id);
        if (remaining > 0) {
            ActionBars.send(plugin, player, plugin.lang().plain("combat-logout.action-bar",
                    LangManager.ph("seconds", String.valueOf(remaining))));
            return;
        }
        stopActionBar(id);
        ActionBars.send(plugin, player, plugin.lang().plain("combat-logout.expired"));
        if (expiredDisplayTicks > 0) {
            actionBarTasks.put(id, plugin.getServer().getScheduler()
                    .runTaskLater(plugin, () -> {
                        actionBarTasks.remove(id);
                        ActionBars.clear(plugin, player);
                    }, expiredDisplayTicks));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        UUID id = event.getEntity().getUniqueId();
        plugin.combatTags().clear(id);
        stopActionBar(id);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        stopActionBar(player.getUniqueId());
        if (!plugin.combatTags().isTagged(player.getUniqueId())) return;
        plugin.combatTags().clear(player.getUniqueId());
        if (player.isDead() || player.getHealth() <= 0) return;

        Location location = player.getLocation();
        PlayerInventory inventory = player.getInventory();
        for (ItemStack item : inventory.getContents()) {
            if (item != null && !item.getType().isAir()) {
                location.getWorld().dropItemNaturally(location, item);
            }
        }
        location.getWorld().spawn(location, org.bukkit.entity.ExperienceOrb.class)
                .setExperience(player.getTotalExperience());

        inventory.clear();
        player.setTotalExperience(0);
        player.setLevel(0);
        player.setExp(0);
        player.setHealth(0);

        Bukkit.broadcast(plugin.lang().plain("combat-logout.death",
                LangManager.ph("player", player.getName())));
    }
}

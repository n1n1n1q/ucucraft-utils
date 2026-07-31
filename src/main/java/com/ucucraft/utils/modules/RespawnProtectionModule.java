package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import com.ucucraft.utils.core.LangManager;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class RespawnProtectionModule extends AbstractModule {

    private final Map<UUID, Location> respawnPoints = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitTask> expiryTasks = new ConcurrentHashMap<>();
    private double radius;
    private long durationTicks;

    public RespawnProtectionModule(UcucraftUtils plugin) {
        super(plugin);
    }

    @Override
    public String id() {
        return "respawn-protection";
    }

    @Override
    public void onEnable() {
        radius = config().getDouble("radius", 16.0);
        durationTicks = Math.max(0, config().getLong("duration", 30)) * 20;
        registerListener();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        expiryTasks.values().forEach(BukkitTask::cancel);
        expiryTasks.clear();
        respawnPoints.clear();
    }

    private boolean wearingArmor(Player player) {
        for (ItemStack piece : player.getInventory().getArmorContents()) {
            if (piece != null && !piece.getType().isAir()) return true;
        }
        return false;
    }

    private void expire(Player player) {
        UUID id = player.getUniqueId();
        if (respawnPoints.remove(id) != null) {
            BukkitTask task = expiryTasks.remove(id);
            if (task != null) task.cancel();
            player.sendMessage(plugin.lang().msg("respawn-protection.expired"));
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        respawnPoints.put(id, event.getRespawnLocation());
        player.sendMessage(plugin.lang().msg("respawn-protection.enabled",
                LangManager.ph("seconds", String.valueOf(durationTicks / 20))));
        if (durationTicks > 0) {
            BukkitTask old = expiryTasks.remove(id);
            if (old != null) old.cancel();
            expiryTasks.put(id, plugin.getServer().getScheduler()
                    .runTaskLater(plugin, () -> expire(player), durationTicks));
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Location center = respawnPoints.get(player.getUniqueId());
        if (center == null) return;
        if (wearingArmor(player)) {
            expire(player);
            return;
        }
        if (center.getWorld() == null
                || !player.getWorld().equals(center.getWorld())
                || player.getLocation().distanceSquared(center) > radius * radius) {
            expire(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player attacker = resolveAttacker(event);
        if (attacker == null) return;
        if (respawnPoints.containsKey(victim.getUniqueId())
                || respawnPoints.containsKey(attacker.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    private Player resolveAttacker(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) return player;
        if (event.getDamager() instanceof org.bukkit.entity.Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        respawnPoints.remove(id);
        BukkitTask task = expiryTasks.remove(id);
        if (task != null) task.cancel();
    }
}

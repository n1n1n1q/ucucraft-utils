package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class RespawnProtectionModule extends AbstractModule {

    private final Set<UUID> protectedPlayers = ConcurrentHashMap.newKeySet();
    private double radius;
    private boolean useWorldSpawn;
    private String spawnWorld;
    private double spawnX;
    private double spawnY;
    private double spawnZ;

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
        useWorldSpawn = config().getBoolean("spawn.use-world-spawn", true);
        spawnWorld = config().getString("spawn.world", "world");
        spawnX = config().getDouble("spawn.x", 0);
        spawnY = config().getDouble("spawn.y", 64);
        spawnZ = config().getDouble("spawn.z", 0);
        registerListener();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        protectedPlayers.clear();
    }

    private Location spawnPoint(Player player) {
        if (useWorldSpawn) return player.getWorld().getSpawnLocation();
        World world = plugin.getServer().getWorld(spawnWorld);
        if (world == null) world = player.getWorld();
        return new Location(world, spawnX, spawnY, spawnZ);
    }

    private boolean wearingArmor(Player player) {
        for (ItemStack piece : player.getInventory().getArmorContents()) {
            if (piece != null && !piece.getType().isAir()) return true;
        }
        return false;
    }

    private void expire(Player player) {
        if (protectedPlayers.remove(player.getUniqueId())) {
            player.sendMessage(plugin.lang().msg("respawn-protection.expired"));
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        protectedPlayers.add(player.getUniqueId());
        player.sendMessage(plugin.lang().msg("respawn-protection.enabled"));
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!protectedPlayers.contains(player.getUniqueId())) return;
        if (wearingArmor(player)) {
            expire(player);
            return;
        }
        Location spawn = spawnPoint(player);
        if (!player.getWorld().equals(spawn.getWorld())
                || player.getLocation().distanceSquared(spawn) > radius * radius) {
            expire(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player attacker = resolveAttacker(event);
        if (attacker == null) return;
        if (protectedPlayers.contains(victim.getUniqueId())
                || protectedPlayers.contains(attacker.getUniqueId())) {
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
        protectedPlayers.remove(event.getPlayer().getUniqueId());
    }
}

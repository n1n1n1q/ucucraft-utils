package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import com.ucucraft.utils.core.LangManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public final class CombatLogoutModule extends AbstractModule {

    private long combatSeconds;
    private boolean friendlyFireMutual;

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
        registerListener();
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

    private void tag(Player player) {
        boolean wasTagged = plugin.combatTags().isTagged(player.getUniqueId());
        plugin.combatTags().tag(player.getUniqueId(), combatSeconds);
        if (!wasTagged) {
            player.sendMessage(plugin.lang().msg("combat-logout.tagged",
                    LangManager.ph("seconds", String.valueOf(combatSeconds))));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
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

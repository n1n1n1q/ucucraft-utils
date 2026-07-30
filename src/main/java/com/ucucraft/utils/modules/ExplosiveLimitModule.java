package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public final class ExplosiveLimitModule extends AbstractModule {

    private enum Mode {OFF, LIMIT, VANILLA}

    private Mode crystal;
    private Mode bed;
    private Mode anchor;
    private Mode tntMinecart;
    private double crystalMax;
    private double bedMax;
    private double anchorMax;
    private double tntMax;

    public ExplosiveLimitModule(UcucraftUtils plugin) {
        super(plugin);
    }

    @Override
    public String id() {
        return "explosive-limit";
    }

    @Override
    public void onEnable() {
        crystal = mode("crystals", Mode.OFF);
        bed = mode("beds", Mode.OFF);
        anchor = mode("anchors", Mode.OFF);
        tntMinecart = mode("tnt-minecarts", Mode.VANILLA);
        crystalMax = config().getDouble("crystals.max-damage", 0);
        bedMax = config().getDouble("beds.max-damage", 0);
        anchorMax = config().getDouble("anchors.max-damage", 0);
        tntMax = config().getDouble("tnt-minecarts.max-damage", 0);
        registerListener();
    }

    private Mode mode(String key, Mode def) {
        try {
            return Mode.valueOf(config().getString(key + ".mode", def.name()).toUpperCase());
        } catch (IllegalArgumentException e) {
            return def;
        }
    }

    private void apply(EntityDamageEvent event, Mode mode, double max) {
        if (mode == Mode.OFF) {
            event.setCancelled(true);
        } else if (mode == Mode.LIMIT && event.getDamage() > max) {
            event.setDamage(max);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof EnderCrystal) {
            apply(event, crystal, crystalMax);
        } else if (event.getDamager() instanceof ExplosiveMinecart) {
            apply(event, tntMinecart, tntMax);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplosion(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.BLOCK_EXPLOSION) return;
        if (!(event.getEntity() instanceof Player)) return;
        Mode strict = strictest(bed, anchor);
        if (strict == null) return;
        double max = Math.min(
                bed == Mode.LIMIT ? bedMax : Double.MAX_VALUE,
                anchor == Mode.LIMIT ? anchorMax : Double.MAX_VALUE);
        apply(event, strict, max);
    }

    private Mode strictest(Mode a, Mode b) {
        if (a == Mode.OFF || b == Mode.OFF) return Mode.OFF;
        if (a == Mode.LIMIT || b == Mode.LIMIT) return Mode.LIMIT;
        return null;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        Block block = event.getClickedBlock();
        World.Environment env = block.getWorld().getEnvironment();

        if (bed == Mode.OFF && Tag.BEDS.isTagged(block.getType()) && env != World.Environment.NORMAL) {
            event.setCancelled(true);
        } else if (anchor == Mode.OFF && block.getType() == Material.RESPAWN_ANCHOR
                && env != World.Environment.NETHER) {
            event.setCancelled(true);
        }
    }
}

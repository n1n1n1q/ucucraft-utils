package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import org.bukkit.Material;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

public final class PearlCooldownModule extends AbstractModule {

    private int cooldownTicks;

    public PearlCooldownModule(UcucraftUtils plugin) {
        super(plugin);
    }

    @Override
    public String id() {
        return "pearl-cooldown";
    }

    @Override
    public void onEnable() {
        cooldownTicks = Math.max(0, config().getInt("seconds", 10)) * 20;
        registerListener();
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getItem() == null || event.getItem().getType() != Material.ENDER_PEARL) return;
        if (event.getHand() != EquipmentSlot.HAND && event.getHand() != EquipmentSlot.OFF_HAND) return;

        Player player = event.getPlayer();
        if (player.getCooldown(Material.ENDER_PEARL) > 0) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onLaunch(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof EnderPearl pearl)) return;
        if (pearl.getShooter() instanceof Player player && cooldownTicks > 0) {
            // Apply next tick so it overrides the vanilla ender pearl cooldown set after this event.
            plugin.getServer().getScheduler().runTask(plugin,
                    () -> player.setCooldown(Material.ENDER_PEARL, cooldownTicks));
        }
    }
}

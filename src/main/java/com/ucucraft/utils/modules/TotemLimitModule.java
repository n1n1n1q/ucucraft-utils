package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import com.ucucraft.utils.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public final class TotemLimitModule extends AbstractModule {

    private int max;

    public TotemLimitModule(UcucraftUtils plugin) {
        super(plugin);
    }

    @Override
    public String id() {
        return "totem-limit";
    }

    @Override
    public void onEnable() {
        max = Math.max(1, config().getInt("max", 1));
        registerListener();
    }

    private void enforceLater(Player player) {
        plugin.getServer().getScheduler().runTask(plugin, () -> enforce(player));
    }

    private void enforce(Player player) {
        PlayerInventory inventory = player.getInventory();
        int total = Items.count(inventory, Material.TOTEM_OF_UNDYING);
        if (total <= max) return;

        int toRemove = total - max;
        for (int slot = 0; slot < inventory.getSize() && toRemove > 0; slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item == null || item.getType() != Material.TOTEM_OF_UNDYING) continue;
            int take = Math.min(toRemove, item.getAmount());
            item.setAmount(item.getAmount() - take);
            toRemove -= take;
            player.getWorld().dropItemNaturally(player.getLocation(),
                    new ItemStack(Material.TOTEM_OF_UNDYING, take));
        }
        player.sendMessage(plugin.lang().msg("totem-limit.limit-reached",
                com.ucucraft.utils.core.LangManager.ph("max", String.valueOf(max))));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) enforceLater(player);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player) enforceLater(player);
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player
                && event.getItem().getItemStack().getType() == Material.TOTEM_OF_UNDYING) {
            enforceLater(player);
        }
    }
}

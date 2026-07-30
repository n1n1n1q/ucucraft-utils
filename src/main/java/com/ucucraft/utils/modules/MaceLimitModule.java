package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import com.ucucraft.utils.core.LangManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;

public final class MaceLimitModule extends AbstractModule {

    private File dataFile;
    private FileConfiguration data;

    public MaceLimitModule(UcucraftUtils plugin) {
        super(plugin);
    }

    @Override
    public String id() {
        return "mace-limit";
    }

    @Override
    public void onEnable() {
        dataFile = new File(plugin.getDataFolder(), "data.yml");
        data = YamlConfiguration.loadConfiguration(dataFile);
        registerListener();
    }

    private boolean crafted() {
        return data.getBoolean("mace-crafted", false);
    }

    private void markCrafted() {
        data.set("mace-crafted", true);
        try {
            data.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save data.yml: " + e.getMessage());
        }
    }

    @EventHandler
    public void onPrepare(PrepareItemCraftEvent event) {
        if (event.getRecipe() == null) return;
        if (event.getInventory().getResult() != null
                && event.getInventory().getResult().getType() == Material.MACE
                && crafted()) {
            event.getInventory().setResult(new ItemStack(Material.AIR));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        ItemStack result = event.getCurrentItem();
        if (result == null || result.getType() != Material.MACE) return;
        if (crafted()) {
            event.setCancelled(true);
            return;
        }
        if (event.getWhoClicked() instanceof Player player) {
            markCrafted();
            Bukkit.broadcast(plugin.lang().plain("mace-limit.crafted",
                    LangManager.ph("player", player.getName())));
        }
    }
}

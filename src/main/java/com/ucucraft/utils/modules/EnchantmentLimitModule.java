package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import com.ucucraft.utils.util.Enchants;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.VillagerAcquireTradeEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.Map;

public final class EnchantmentLimitModule extends AbstractModule {

    private final Map<Enchantment, Integer> limits = new HashMap<>();
    private boolean scanOnPickup;

    public EnchantmentLimitModule(UcucraftUtils plugin) {
        super(plugin);
    }

    @Override
    public String id() {
        return "enchantment-limit";
    }

    @Override
    public void onEnable() {
        limits.clear();
        ConfigurationSection section = config().getConfigurationSection("enchantments");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                Enchantment enchantment = Enchants.byKey(key);
                if (enchantment == null) {
                    plugin.getLogger().warning("[enchantment-limit] Unknown enchantment: " + key);
                    continue;
                }
                boolean banned = section.getBoolean(key + ".banned", false);
                int max = section.getInt(key + ".max-level", -1);
                limits.put(enchantment, banned ? 0 : max);
            }
        }
        scanOnPickup = config().getBoolean("scan-on-pickup", true);
        registerListener();
    }

    private boolean sanitize(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        boolean changed = false;

        if (meta instanceof EnchantmentStorageMeta storage) {
            for (Map.Entry<Enchantment, Integer> e : new HashMap<>(storage.getStoredEnchants()).entrySet()) {
                Integer max = limits.get(e.getKey());
                if (max == null) continue;
                if (max <= 0) {
                    storage.removeStoredEnchant(e.getKey());
                    changed = true;
                } else if (e.getValue() > max) {
                    storage.removeStoredEnchant(e.getKey());
                    storage.addStoredEnchant(e.getKey(), max, true);
                    changed = true;
                }
            }
        }

        for (Map.Entry<Enchantment, Integer> e : new HashMap<>(meta.getEnchants()).entrySet()) {
            Integer max = limits.get(e.getKey());
            if (max == null) continue;
            if (max <= 0) {
                meta.removeEnchant(e.getKey());
                changed = true;
            } else if (e.getValue() > max) {
                meta.removeEnchant(e.getKey());
                meta.addEnchant(e.getKey(), max, true);
                changed = true;
            }
        }

        if (changed) item.setItemMeta(meta);
        return changed;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent event) {
        for (Map.Entry<Enchantment, Integer> e : new HashMap<>(event.getEnchantsToAdd()).entrySet()) {
            Integer max = limits.get(e.getKey());
            if (max == null) continue;
            if (max <= 0) {
                event.getEnchantsToAdd().remove(e.getKey());
            } else if (e.getValue() > max) {
                event.getEnchantsToAdd().put(e.getKey(), max);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAnvil(PrepareAnvilEvent event) {
        ItemStack result = event.getResult();
        if (sanitize(result)) event.setResult(result);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLoot(LootGenerateEvent event) {
        event.getLoot().forEach(this::sanitize);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onCraft(CraftItemEvent event) {
        ItemStack result = event.getCurrentItem();
        if (sanitize(result)) event.setCurrentItem(result);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTrade(VillagerAcquireTradeEvent event) {
        ItemStack result = event.getRecipe().getResult();
        if (sanitize(result)) {
            org.bukkit.inventory.MerchantRecipe old = event.getRecipe();
            org.bukkit.inventory.MerchantRecipe fresh = new org.bukkit.inventory.MerchantRecipe(
                    result, old.getUses(), old.getMaxUses(), old.hasExperienceReward(),
                    old.getVillagerExperience(), old.getPriceMultiplier());
            fresh.setIngredients(old.getIngredients());
            event.setRecipe(fresh);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (scanOnPickup) sanitize(event.getItem().getItemStack());
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (scanOnPickup) sanitize(event.getCurrentItem());
    }
}

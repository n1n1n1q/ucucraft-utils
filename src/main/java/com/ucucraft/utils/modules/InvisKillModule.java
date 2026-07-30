package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import com.ucucraft.utils.core.LangManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

public final class InvisKillModule extends AbstractModule {

    public InvisKillModule(UcucraftUtils plugin) {
        super(plugin);
    }

    @Override
    public String id() {
        return "invis-kill";
    }

    @Override
    public void onEnable() {
        registerListener();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || !killer.hasPotionEffect(PotionEffectType.INVISIBILITY)) return;

        Component hiddenName = Component.text(killer.getName()).decorate(TextDecoration.OBFUSCATED);
        Component hiddenWeapon = Component.text(weaponName(killer.getInventory().getItemInMainHand()))
                .decorate(TextDecoration.OBFUSCATED);

        event.deathMessage(plugin.lang().plain("invis-kill.death",
                LangManager.ph("victim", victim.getName()),
                Placeholder.component("killer", hiddenName),
                Placeholder.component("weapon", hiddenWeapon)));
    }

    private String weaponName(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return plugin.lang().rawString("invis-kill.fists");
        }
        String[] parts = item.getType().getKey().getKey().split("_");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (builder.length() > 0) builder.append(' ');
            builder.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return builder.toString();
    }
}

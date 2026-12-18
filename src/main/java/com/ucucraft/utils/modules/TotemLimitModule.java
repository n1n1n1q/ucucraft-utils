package com.ucucraft.utils.modules;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.AbstractModule;
import com.ucucraft.utils.core.LangManager;
import com.ucucraft.utils.util.Items;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class TotemLimitModule extends AbstractModule {

    private enum Overflow {DROP, DELETE, IGNORE}

    private static final Material TOTEM = Material.TOTEM_OF_UNDYING;
    private static final int OFFHAND_SLOT = 40;

    private final Map<UUID, Long> lastMessage = new HashMap<>();
    private final Set<UUID> enforcing = new HashSet<>();

    private int max;
    private long messageCooldownMs;
    private Overflow overflow;
    private String bypassPermission;

    public TotemLimitModule(UcucraftUtils plugin) {
        super(plugin);
    }

    @Override
    public String id() {
        return "totem-limit";
    }

    @Override
    public void onEnable() {
        max = Math.max(0, config().getInt("max", 1));
        messageCooldownMs = Math.max(0, config().getLong("message-cooldown", 3)) * 1000L;
        overflow = overflow(config().getString("overflow", "DROP"));
        bypassPermission = config().getString("bypass-permission", "ucucraft.utils.totem-limit.bypass");
        registerListener();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        lastMessage.clear();
        enforcing.clear();
    }

    private Overflow overflow(String value) {
        try {
            return Overflow.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return Overflow.DROP;
        }
    }

    private boolean exempt(Player player) {
        return !bypassPermission.isEmpty() && player.hasPermission(bypassPermission);
    }

    private int totems(ItemStack item) {
        return item != null && item.getType() == TOTEM ? item.getAmount() : 0;
    }

    private int carried(Player player) {
        return Items.count(player.getInventory(), TOTEM);
    }

    private int room(Player player) {
        return max - carried(player);
    }

    private void notifyLimit(Player player) {
        long now = System.currentTimeMillis();
        Long last = lastMessage.get(player.getUniqueId());
        if (last != null && now - last < messageCooldownMs) return;
        lastMessage.put(player.getUniqueId(), now);
        player.sendMessage(plugin.lang().msg("totem-limit.limit-reached",
                LangManager.ph("max", String.valueOf(max))));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAttemptPickup(PlayerAttemptPickupItemEvent event) {
        ItemStack ground = event.getItem().getItemStack();
        if (ground.getType() != TOTEM) return;

        Player player = event.getPlayer();
        if (exempt(player)) return;

        int room = room(player);
        if (room >= ground.getAmount()) return;

        event.setCancelled(true);
        event.setFlyAtPlayer(false);

        if (room > 0) {
            ItemStack accepted = ground.clone();
            accepted.setAmount(room);
            int taken = room;
            for (ItemStack rejected : player.getInventory().addItem(accepted).values()) {
                taken -= rejected.getAmount();
            }
            if (taken > 0) {
                ground.setAmount(ground.getAmount() - taken);
                event.getItem().setItemStack(ground);
            }
        }
        notifyLimit(player);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || exempt(player)) return;
        int incoming = incoming(event, player.getInventory());
        if (incoming <= 0 || incoming <= room(player)) return;
        event.setCancelled(true);
        notifyLimit(player);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || exempt(player)) return;

        InventoryView view = event.getView();
        int top = view.getTopInventory().getSize();
        int incoming = 0;
        for (Map.Entry<Integer, ItemStack> entry : event.getNewItems().entrySet()) {
            if (entry.getKey() < top) continue;
            incoming += totems(entry.getValue()) - totems(view.getItem(entry.getKey()));
        }
        if (incoming <= 0 || incoming <= room(player)) return;
        event.setCancelled(true);
        notifyLimit(player);
    }

    private int incoming(InventoryClickEvent event, PlayerInventory inventory) {
        boolean ownInventory = event.getRawSlot() >= event.getView().getTopInventory().getSize();
        ItemStack current = event.getCurrentItem();

        return switch (event.getAction()) {
            case MOVE_TO_OTHER_INVENTORY -> ownInventory ? 0 : totems(current);
            case PLACE_ALL, PLACE_SOME, SWAP_WITH_CURSOR ->
                    ownInventory ? totems(event.getCursor()) - totems(current) : 0;
            case PLACE_ONE -> ownInventory ? Math.min(1, totems(event.getCursor())) : 0;
            case HOTBAR_SWAP, HOTBAR_MOVE_AND_READD -> {
                if (ownInventory) yield 0;
                int button = event.getHotbarButton();
                ItemStack swapped = button >= 0 ? inventory.getItem(button) : inventory.getItemInOffHand();
                yield totems(current) - totems(swapped);
            }
            default -> 0;
        };
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        enforceLater(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onSlotChange(PlayerInventorySlotChangeEvent event) {
        if (event.getNewItemStack().getType() != TOTEM) return;
        enforceLater(event.getPlayer());
    }

    private void enforceLater(Player player) {
        if (overflow == Overflow.IGNORE || exempt(player)) return;
        UUID id = player.getUniqueId();
        if (!enforcing.add(id)) return;
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            try {
                enforceOverflow(player);
            } finally {
                enforcing.remove(id);
            }
        });
    }

    private void enforceOverflow(Player player) {
        PlayerInventory inventory = player.getInventory();
        int excess = carried(player) - max;
        if (excess <= 0) return;

        for (int slot : removalOrder(inventory)) {
            if (excess <= 0) break;
            ItemStack item = inventory.getItem(slot);
            if (item == null || item.getType() != TOTEM) continue;

            int take = Math.min(excess, item.getAmount());
            excess -= take;
            ItemStack keep = item.clone();
            keep.setAmount(item.getAmount() - take);
            inventory.setItem(slot, keep.getAmount() > 0 ? keep : null);

            if (overflow == Overflow.DROP) {
                ItemStack dropped = item.clone();
                dropped.setAmount(take);
                player.getWorld().dropItem(player.getLocation(), dropped);
            }
        }
        player.sendMessage(plugin.lang().msg("totem-limit.overflow-" + overflow.name().toLowerCase(),
                LangManager.ph("max", String.valueOf(max))));
    }

    private List<Integer> removalOrder(PlayerInventory inventory) {
        List<Integer> order = new ArrayList<>();
        for (int slot = 35; slot >= 9; slot--) order.add(slot);
        int held = inventory.getHeldItemSlot();
        for (int slot = 8; slot >= 0; slot--) {
            if (slot != held) order.add(slot);
        }
        order.add(held);
        order.add(OFFHAND_SLOT);
        return order;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastMessage.remove(event.getPlayer().getUniqueId());
        enforcing.remove(event.getPlayer().getUniqueId());
    }
}

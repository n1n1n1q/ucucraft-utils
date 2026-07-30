package com.ucucraft.utils.command;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.LangManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class PvpWhitelistCommand implements CommandExecutor, TabCompleter {

    private final UcucraftUtils plugin;

    public PvpWhitelistCommand(UcucraftUtils plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.lang().msg("common.players-only"));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(plugin.lang().msg("pvp-whitelist.usage"));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "add" -> modify(player, args, true);
            case "remove" -> modify(player, args, false);
            case "list" -> list(player);
            default -> sender.sendMessage(plugin.lang().msg("pvp-whitelist.usage"));
        }
        return true;
    }

    private void modify(Player player, String[] args, boolean add) {
        if (args.length < 2) {
            player.sendMessage(plugin.lang().msg("pvp-whitelist.usage"));
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(args[1]);
        if (target == null || target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage(plugin.lang().msg("pvp-whitelist.unknown-player",
                    LangManager.ph("player", args[1])));
            return;
        }
        boolean changed = add
                ? plugin.whitelist().add(player.getUniqueId(), target.getUniqueId())
                : plugin.whitelist().remove(player.getUniqueId(), target.getUniqueId());
        String key = add
                ? (changed ? "pvp-whitelist.added" : "pvp-whitelist.already-added")
                : (changed ? "pvp-whitelist.removed" : "pvp-whitelist.not-added");
        player.sendMessage(plugin.lang().msg(key, LangManager.ph("player", args[1])));
    }

    private void list(Player player) {
        List<String> names = new ArrayList<>();
        for (String id : plugin.whitelist().list(player.getUniqueId())) {
            OfflinePlayer offline = Bukkit.getOfflinePlayer(UUID.fromString(id));
            names.add(offline.getName() != null ? offline.getName() : id);
        }
        player.sendMessage(plugin.lang().msg("pvp-whitelist.list",
                LangManager.ph("players", names.isEmpty() ? "-" : String.join(", ", names))));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) return List.of("add", "remove", "list");
        if (args.length == 2 && !args[0].equalsIgnoreCase("list")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        }
        return List.of();
    }
}

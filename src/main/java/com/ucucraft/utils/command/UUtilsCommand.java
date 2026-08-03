package com.ucucraft.utils.command;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.core.LangManager;
import com.ucucraft.utils.modules.CombatLogoutModule;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class UUtilsCommand implements CommandExecutor, TabCompleter {

    private final UcucraftUtils plugin;

    public UUtilsCommand(UcucraftUtils plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("ucucraftutils.admin")) {
            sender.sendMessage(plugin.lang().msg("common.no-permission"));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(plugin.lang().msg("common.usage-uutils"));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                plugin.modules().reload();
                sender.sendMessage(plugin.lang().msg("common.reloaded"));
            }
            case "combat" -> combat(sender, args);
            default -> sender.sendMessage(plugin.lang().msg("common.usage-uutils"));
        }
        return true;
    }

    private void combat(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(plugin.lang().msg("combat-logout.usage"));
            return;
        }
        CombatLogoutModule module = plugin.modules().module(CombatLogoutModule.class);
        if (module == null) {
            sender.sendMessage(plugin.lang().msg("common.module-disabled",
                    LangManager.ph("module", "combat-logout")));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(plugin.lang().msg("common.unknown-player",
                    LangManager.ph("player", args[1])));
            return;
        }

        long seconds = module.combatSeconds();
        if (args.length >= 3) {
            try {
                seconds = Math.max(0, Long.parseLong(args[2]));
            } catch (NumberFormatException e) {
                sender.sendMessage(plugin.lang().msg("common.not-a-number",
                        LangManager.ph("value", args[2])));
                return;
            }
        }

        module.tag(target, seconds);
        sender.sendMessage(plugin.lang().msg("combat-logout.tag-applied",
                LangManager.ph("player", target.getName()),
                LangManager.ph("seconds", String.valueOf(seconds))));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("ucucraftutils.admin")) return List.of();
        if (args.length == 1) return List.of("reload", "combat");
        if (args.length == 2 && args[0].equalsIgnoreCase("combat")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("combat")) {
            return List.of("0", "10", "30", "60");
        }
        return List.of();
    }
}

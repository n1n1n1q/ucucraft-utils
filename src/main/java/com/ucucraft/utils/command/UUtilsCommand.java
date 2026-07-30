package com.ucucraft.utils.command;

import com.ucucraft.utils.UcucraftUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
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
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("ucucraftutils.admin")) {
                sender.sendMessage(plugin.lang().msg("common.no-permission"));
                return true;
            }
            plugin.modules().reload();
            sender.sendMessage(plugin.lang().msg("common.reloaded"));
            return true;
        }
        sender.sendMessage(plugin.lang().msg("common.usage-reload"));
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, @NotNull String[] args) {
        return args.length == 1 ? List.of("reload") : List.of();
    }
}

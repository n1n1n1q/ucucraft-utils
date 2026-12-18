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

import java.util.Arrays;
import java.util.List;

/** /utils help|pvp|combat|reload. pvp is for players; combat and reload are admin. */
public final class UtilsCommand implements CommandExecutor, TabCompleter {

    static final String USE = "ucucraft.utils.use";
    static final String ADMIN = "ucucraft.utils.admin";
    private final UcucraftUtils plugin;
    private final PvpWhitelistCommand pvp;

    public UtilsCommand(UcucraftUtils plugin) {
        this.plugin = plugin;
        this.pvp = new PvpWhitelistCommand(plugin);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        String sub = args.length == 0 ? "help" : args[0].toLowerCase();
        if (sub.equals("help")) {
            help(sender);
            return true;
        }
        if (sub.equals("pvp")) {
            if (!sender.hasPermission(USE)) sender.sendMessage(plugin.lang().msg("common.no-permission"));
            else pvp.run(sender, Arrays.copyOfRange(args, 1, args.length));
            return true;
        }
        if (!sender.hasPermission(ADMIN)) {
            sender.sendMessage(plugin.lang().msg("common.no-permission"));
            return true;
        }
        switch (sub) {
            case "reload" -> {
                plugin.modules().reload();
                sender.sendMessage(plugin.lang().msg("common.reloaded"));
            }
            case "combat" -> combat(sender, args);
            default -> sender.sendMessage(plugin.lang().msg("common.usage"));
        }
        return true;
    }

    private void help(CommandSender sender) {
        sender.sendMessage(plugin.lang().msg("help.header"));
        sender.sendMessage(plugin.lang().plain("help.pvp"));
        if (!sender.hasPermission(ADMIN)) return;
        sender.sendMessage(plugin.lang().plain("help.combat"));
        sender.sendMessage(plugin.lang().plain("help.reload"));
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
        if (args.length >= 1 && args[0].equalsIgnoreCase("pvp")) {
            return sender.hasPermission(USE) ? pvp.complete(Arrays.copyOfRange(args, 1, args.length)) : List.of();
        }
        if (args.length == 1) {
            List<String> subs = sender.hasPermission(ADMIN) ? List.of("help", "pvp", "combat", "reload") : List.of("help", "pvp");
            return subs.stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        if (!sender.hasPermission(ADMIN)) return List.of();
        if (args.length == 2 && args[0].equalsIgnoreCase("combat")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("combat")) {
            return List.of("0", "10", "30", "60");
        }
        return List.of();
    }
}

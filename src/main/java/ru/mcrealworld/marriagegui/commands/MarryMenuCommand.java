package ru.mcrealworld.marriagegui.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.mcrealworld.marriagegui.MCRWMarriageGUI;
import ru.mcrealworld.marriagegui.gui.MenuFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MarryMenuCommand implements CommandExecutor, TabCompleter {

    private final MCRWMarriageGUI plugin;

    public MarryMenuCommand(MCRWMarriageGUI plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Команда доступна только игрокам.");
                return true;
            }
            MenuFactory.openMainMenu(plugin, player);
            return true;
        }

        String sub = args[0].toLowerCase();

        // Обработка кликабельных кнопок в диалоге с NPC
        if (sender instanceof Player player) {
            if (sub.equals("npcaccept")) {
                plugin.getCeremonyManager().handleResponse(player, true);
                return true;
            }
            if (sub.equals("npcdecline")) {
                plugin.getCeremonyManager().handleResponse(player, false);
                return true;
            }
        }

        if (!sender.hasPermission("marriagegui.admin")) {
            plugin.getMessageManager().send(sender, "msg.no-permission");
            return true;
        }

        switch (sub) {
            case "reload" -> {
                plugin.reloadAll();
                plugin.getMessageManager().send(sender, "msg.reloaded");
            }
            case "setchurch" -> {
                if (!(sender instanceof Player player)) return true;
                if (args.length < 2) {
                    sender.sendMessage("§eИспользование: /" + label + " setchurch <id> [название]");
                    return true;
                }
                String id = args[1];
                String name = args.length >= 3
                        ? String.join(" ", Arrays.copyOfRange(args, 2, args.length))
                        : id;
                plugin.getChurchManager().setChurch(id, name, player.getLocation());
                plugin.getMessageManager().send(player, "msg.church-created", name, id);
            }
            case "delchurch" -> {
                if (args.length < 2) {
                    sender.sendMessage("§eИспользование: /" + label + " delchurch <id>");
                    return true;
                }
                String id = args[1];
                if (plugin.getChurchManager().deleteChurch(id)) {
                    plugin.getMessageManager().send(sender, "msg.church-deleted", id);
                } else {
                    plugin.getMessageManager().send(sender, "msg.church-not-found");
                }
            }
            default -> sender.sendMessage("§eИспользование: /" + label + " [reload|setchurch|delchurch]");
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("marriagegui.admin")) {
            return List.of();
        }
        if (args.length == 1) {
            return List.of("reload", "setchurch", "delchurch");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("delchurch")) {
            return new ArrayList<>(plugin.getChurchManager().getChurches().stream().map(c -> c.id()).toList());
        }
        return List.of();
    }
}

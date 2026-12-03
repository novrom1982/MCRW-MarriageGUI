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
import ru.mcrealworld.marriagegui.managers.ChurchManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MarryMenuCommand implements CommandExecutor, TabCompleter {

    private final MCRWMarriageGUI plugin;

    public MarryMenuCommand(MCRWMarriageGUI plugin) {
        this.plugin = plugin;
    }

    private boolean canManageChurches(CommandSender sender) {
        if (sender.hasPermission("marriagegui.admin")) {
            return true;
        }
        if (sender instanceof Player player && plugin.getConfig().getBoolean("churches.priest-only", true)) {
            return plugin.getMarriageMaster().getPlayerData(player).isPriest();
        }
        return false;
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

        switch (sub) {
            case "reload" -> {
                if (!sender.hasPermission("marriagegui.admin")) {
                    plugin.getMessageManager().send(sender, "msg.no-permission");
                    return true;
                }
                plugin.reloadAll();
                plugin.getMessageManager().send(sender, "msg.reloaded");
            }
            case "setchurch" -> {
                if (!(sender instanceof Player player)) return true;
                if (!canManageChurches(player)) {
                    String key = plugin.getConfig().getBoolean("churches.priest-only", true)
                            ? "msg.priest-only-church"
                            : "msg.no-permission";
                    plugin.getMessageManager().send(player, key);
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("§eИспользование: /" + label + " setchurch <id> [название]");
                    return true;
                }
                String id = args[1];
                ChurchManager.Church existing = plugin.getChurchManager().getChurch(id);
                if (existing != null && !existing.isOwner(player)) {
                    plugin.getMessageManager().send(player, "msg.not-church-owner", existing.ownerName());
                    return true;
                }

                String name = args.length >= 3
                        ? String.join(" ", Arrays.copyOfRange(args, 2, args.length))
                        : id;
                plugin.getChurchManager().setChurch(id, name, player.getLocation(), player);
                plugin.getMessageManager().send(player, "msg.church-created", name, id);
            }
            case "delchurch" -> {
                if (!canManageChurches(sender)) {
                    String key = plugin.getConfig().getBoolean("churches.priest-only", true)
                            ? "msg.priest-only-church"
                            : "msg.no-permission";
                    plugin.getMessageManager().send(sender, key);
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("§eИспользование: /" + label + " delchurch <id>");
                    return true;
                }
                String id = args[1];
                ChurchManager.Church existing = plugin.getChurchManager().getChurch(id);
                if (existing == null) {
                    plugin.getMessageManager().send(sender, "msg.church-not-found");
                    return true;
                }
                if (!existing.isOwner(sender)) {
                    plugin.getMessageManager().send(sender, "msg.not-church-owner", existing.ownerName());
                    return true;
                }
                plugin.getChurchManager().deleteChurch(id);
                plugin.getMessageManager().send(sender, "msg.church-deleted", id);
            }
            default -> sender.sendMessage("§eИспользование: /" + label + " [reload|setchurch|delchurch]");
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        boolean isAdmin = sender.hasPermission("marriagegui.admin");
        boolean canChurches = canManageChurches(sender);

        if (!isAdmin && !canChurches) {
            return List.of();
        }
        if (args.length == 1) {
            List<String> subs = new ArrayList<>();
            if (canChurches) {
                subs.add("setchurch");
                subs.add("delchurch");
            }
            if (isAdmin) {
                subs.add("reload");
            }
            return subs;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("delchurch") && canChurches) {
            return new ArrayList<>(plugin.getChurchManager().getChurches().stream()
                    .filter(c -> c.isOwner(sender))
                    .map(ChurchManager.Church::id)
                    .toList());
        }
        return List.of();
    }
}

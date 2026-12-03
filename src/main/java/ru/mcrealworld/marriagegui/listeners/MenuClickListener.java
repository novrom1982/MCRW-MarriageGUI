package ru.mcrealworld.marriagegui.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import ru.mcrealworld.marriagegui.MCRWMarriageGUI;
import ru.mcrealworld.marriagegui.gui.MenuFactory;
import ru.mcrealworld.marriagegui.gui.MenuHolder;
import ru.mcrealworld.marriagegui.managers.ChurchManager;

public class MenuClickListener implements Listener {

    private final MCRWMarriageGUI plugin;

    public MenuClickListener(MCRWMarriageGUI plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof MenuHolder holder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        ItemMeta meta = clicked.getItemMeta();
        String action = meta.getPersistentDataContainer().get(MenuFactory.ACTION_KEY, PersistentDataType.STRING);
        if (action == null) return;

        String data = meta.getPersistentDataContainer().get(MenuFactory.DATA_KEY, PersistentDataType.STRING);

        switch (action) {
            case "OPEN_COUPLES" -> MenuFactory.openCouplesMenu(plugin, player, 0);
            case "OPEN_CHURCHES" -> MenuFactory.openChurchesMenu(plugin, player);
            case "OPEN_PRIESTS" -> MenuFactory.openPriestsMenu(plugin, player);
            case "OPEN_DIVORCE" -> MenuFactory.openDivorceConfirmMenu(plugin, player);
            case "BACK_MAIN" -> MenuFactory.openMainMenu(plugin, player);
            case "PREV_PAGE" -> MenuFactory.openCouplesMenu(plugin, player, holder.getPage() - 1);
            case "NEXT_PAGE" -> MenuFactory.openCouplesMenu(plugin, player, holder.getPage() + 1);
            case "PROPOSE_INFO" -> {
                player.closeInventory();
                plugin.getMessageManager().send(player, "msg.enter-partner-name");
            }
            case "CMD_TP" -> {
                player.closeInventory();
                player.performCommand("marry tp");
            }
            case "CMD_BACKPACK" -> {
                player.closeInventory();
                player.performCommand("marry backpack");
            }
            case "OPEN_COLOR_PICKER" -> MenuFactory.openColorPickerMenu(plugin, player);
            case "SET_COLOR" -> {
                player.closeInventory();
                if (data != null) {
                    player.performCommand("marry setcolor " + data);
                }
            }
            case "CMD_GIFT" -> {
                player.closeInventory();
                player.performCommand("marry gift");
            }
            case "CMD_HOME" -> {
                player.closeInventory();
                if (event.getClick() == ClickType.RIGHT) {
                    player.performCommand("marry sethome");
                } else {
                    player.performCommand("marry home");
                }
            }
            case "CMD_CHAT" -> {
                player.closeInventory();
                player.performCommand("marry chat");
            }
            case "CONFIRM_DIVORCE_YES" -> {
                player.closeInventory();
                var mp = plugin.getMarriageMaster().getPlayerData(player);
                if (!mp.isMarried() || mp.getMarriageData() == null) {
                    return;
                }
                var eco = plugin.getEconomyManager();
                double divorceCost = eco.getDivorceCost();
                if (eco.isEnabled() && divorceCost > 0) {
                    if (!eco.withdraw(player, divorceCost)) {
                        plugin.getMessageManager().send(player, "msg.not-enough-money", eco.format(divorceCost));
                        return;
                    }
                    plugin.getMessageManager().send(player, "msg.money-withdrawn", eco.format(divorceCost));
                }
                mp.getMarriageData().divorce();
            }
            case "TP_CHURCH" -> {
                player.closeInventory();
                if (!player.hasPermission("marriagegui.church.tp")) {
                    plugin.getMessageManager().send(player, "msg.no-permission");
                    return;
                }
                if (data == null) return;
                ChurchManager.Church church = plugin.getChurchManager().getChurch(data);
                if (church == null) {
                    plugin.getMessageManager().send(player, "msg.church-not-found");
                    return;
                }
                player.teleportAsync(church.location()).thenAccept(success -> {
                    if (success) {
                        plugin.getMessageManager().send(player, "msg.welcoming-church", church.name());
                    }
                });
            }
        }
    }
}

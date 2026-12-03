package ru.mcrealworld.marriagegui.gui;

import at.pcgamingfreaks.MarriageMaster.Bukkit.API.Marriage;
import at.pcgamingfreaks.MarriageMaster.Bukkit.API.MarriagePlayer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import ru.mcrealworld.marriagegui.MCRWMarriageGUI;
import ru.mcrealworld.marriagegui.managers.ChurchManager;
import ru.mcrealworld.marriagegui.managers.MessageManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class MenuFactory {

    public static final NamespacedKey ACTION_KEY = new NamespacedKey("mcrwmarriagegui", "action");
    public static final NamespacedKey DATA_KEY = new NamespacedKey("mcrwmarriagegui", "data");
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("dd.MM.yyyy HH:mm");

    public static void openMainMenu(MCRWMarriageGUI plugin, Player player) {
        MessageManager msg = plugin.getMessageManager();
        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.MAIN, 0);
        Inventory inv = Bukkit.createInventory(holder, 45, msg.getComponent("gui.marry-menu-title"));
        holder.setInventory(inv);

        fillBorders(plugin, inv);

        MarriagePlayer mp = plugin.getMarriageMaster().getPlayerData(player);
        int totalCouples = plugin.getMarriageMaster().getMarriages().size();
        int totalChurches = plugin.getChurchManager().getChurches().size();
        long onlinePriests = Bukkit.getOnlinePlayers().stream()
                .filter(p -> plugin.getMarriageMaster().getPlayerData(p).isPriest())
                .count();

        // Верхний ряд: информация и списки
        inv.setItem(11, createItem(Material.BOOK,
                msg.getComponent("gui.btn-couples-name"),
                msg.getComponentList("gui.btn-couples-lore", totalCouples),
                "OPEN_COUPLES", null));

        inv.setItem(15, createItem(Material.BELL,
                msg.getComponent("gui.btn-churches-name"),
                msg.getComponentList("gui.btn-churches-lore", totalChurches),
                "OPEN_CHURCHES", null));

        inv.setItem(31, createItem(Material.ENCHANTED_BOOK,
                msg.getComponent("gui.btn-priests-name"),
                msg.getComponentList("gui.btn-priests-lore", onlinePriests),
                "OPEN_PRIESTS", null));

        if (mp.isMarried() && mp.getMarriageData() != null) {
            Marriage marriage = mp.getMarriageData();
            MarriagePlayer partner = marriage.getPartner(mp);
            String partnerName = partner != null ? partner.getName() : "Неизвестно";
            String dateStr = marriage.getWeddingDate() != null ? DATE_FORMAT.format(marriage.getWeddingDate()) : "—";
            String priestName = resolvePriestName(msg, marriage);
            String surname = marriage.getSurname() != null && !marriage.getSurname().isEmpty() ? marriage.getSurname() : "Нет";

            // Слот 13: Карточка супруга
            ItemStack head = createHead(partner != null ? Bukkit.getOfflinePlayer(partner.getUUID()) : null,
                    msg.getComponent("gui.status-married-name", partnerName),
                    msg.getComponentList("gui.status-married-lore", dateStr, priestName, surname));
            inv.setItem(13, head);

            // Средний ряд (слоты 19..25): действия супругов
            inv.setItem(19, createItem(Material.ENDER_PEARL,
                    msg.getComponent("gui.action-tp-name"),
                    msg.getComponentList("gui.action-tp-lore"),
                    "CMD_TP", null));

            if (plugin.getConfig().getBoolean("gui.show-backpack", true)) {
                inv.setItem(20, createItem(Material.BUNDLE,
                        msg.getComponent("gui.action-backpack-name"),
                        msg.getComponentList("gui.action-backpack-lore"),
                        "CMD_BACKPACK", null));
            }

            inv.setItem(21, createItem(Material.MAGENTA_DYE,
                    msg.getComponent("gui.action-color-name"),
                    msg.getComponentList("gui.action-color-lore"),
                    "OPEN_COLOR_PICKER", null));

            inv.setItem(22, createItem(Material.CHEST,
                    msg.getComponent("gui.action-gift-name"),
                    msg.getComponentList("gui.action-gift-lore"),
                    "CMD_GIFT", null));

            inv.setItem(23, createItem(Material.RED_BED,
                    msg.getComponent("gui.action-home-name"),
                    msg.getComponentList("gui.action-home-lore"),
                    "CMD_HOME", null));

            inv.setItem(24, createItem(Material.PAPER,
                    msg.getComponent("gui.action-chat-name"),
                    msg.getComponentList("gui.action-chat-lore"),
                    "CMD_CHAT", null));

            inv.setItem(25, createItem(Material.BARRIER,
                    msg.getComponent("gui.action-divorce-name"),
                    msg.getComponentList("gui.action-divorce-lore"),
                    "OPEN_DIVORCE", null));
        } else {
            // Слот 13: Для холостых игроков
            inv.setItem(13, createItem(Material.GOLDEN_APPLE,
                    msg.getComponent("gui.btn-propose-name"),
                    msg.getComponentList("gui.btn-propose-lore"),
                    "PROPOSE_INFO", null));
        }

        player.openInventory(inv);
    }

    public static void openCouplesMenu(MCRWMarriageGUI plugin, Player player, int page) {
        MessageManager msg = plugin.getMessageManager();
        List<Marriage> marriages = new ArrayList<>(plugin.getMarriageMaster().getMarriages());
        int pageSize = 28;
        int maxPage = Math.max(0, (marriages.size() - 1) / pageSize);
        int currentPage = Math.max(0, Math.min(page, maxPage));

        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.COUPLES, currentPage);
        Inventory inv = Bukkit.createInventory(holder, 54, msg.getComponent("gui.couples-list-title", currentPage + 1));
        holder.setInventory(inv);

        fillBorders(plugin, inv);

        int[] innerSlots = {
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                37, 38, 39, 40, 41, 42, 43
        };

        int start = currentPage * pageSize;
        for (int i = 0; i < innerSlots.length && (start + i) < marriages.size(); i++) {
            Marriage m = marriages.get(start + i);
            String p1Name = m.getPartner1() != null ? m.getPartner1().getName() : "?";
            String p2Name = m.getPartner2() != null ? m.getPartner2().getName() : "?";
            String dateStr = m.getWeddingDate() != null ? DATE_FORMAT.format(m.getWeddingDate()) : "—";
            String priestName = resolvePriestName(msg, m);
            String surname = m.getSurname() != null && !m.getSurname().isEmpty() ? m.getSurname() : "Нет";

            OfflinePlayer owner = m.getPartner1() != null ? Bukkit.getOfflinePlayer(m.getPartner1().getUUID()) : null;
            inv.setItem(innerSlots[i], createHead(owner,
                    msg.getComponent("gui.couple-item-name", p1Name, p2Name),
                    msg.getComponentList("gui.couple-item-lore", dateStr, priestName, surname)));
        }

        addNavigation(plugin, inv, currentPage, maxPage);
        player.openInventory(inv);
    }
    public static void openChurchesMenu(MCRWMarriageGUI plugin, Player player) {
        MessageManager msg = plugin.getMessageManager();
        Collection<ChurchManager.Church> churches = plugin.getChurchManager().getChurches();

        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.CHURCHES, 0);
        Inventory inv = Bukkit.createInventory(holder, 45, msg.getComponent("gui.churches-list-title"));
        holder.setInventory(inv);

        fillBorders(plugin, inv);

        int[] slots = {
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34
        };

        int idx = 0;
        for (ChurchManager.Church church : churches) {
            if (idx >= slots.length) break;
            int x = church.location().getBlockX();
            int y = church.location().getBlockY();
            int z = church.location().getBlockZ();
            String world = church.location().getWorld().getName();

            inv.setItem(slots[idx++], createItem(church.icon(),
                    msg.getComponent("gui.church-item-name", church.name()),
                    msg.getComponentList("gui.church-item-lore", world, x, y, z),
                    "TP_CHURCH", church.id()));
        }

        inv.setItem(40, createItem(Material.ARROW, msg.getComponent("page.back"), List.of(), "BACK_MAIN", null));
        player.openInventory(inv);
    }

    public static void openPriestsMenu(MCRWMarriageGUI plugin, Player player) {
        MessageManager msg = plugin.getMessageManager();
        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.PRIESTS, 0);
        Inventory inv = Bukkit.createInventory(holder, 45, msg.getComponent("gui.priests-list-title"));
        holder.setInventory(inv);

        fillBorders(plugin, inv);

        int[] slots = {
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25
        };

        int idx = 0;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (idx >= slots.length) break;
            if (plugin.getMarriageMaster().getPlayerData(online).isPriest()) {
                inv.setItem(slots[idx++], createHead(online,
                        msg.getComponent("gui.priest-item-name", online.getName()),
                        msg.getComponentList("gui.priest-item-lore")));
            }
        }

        inv.setItem(40, createItem(Material.ARROW, msg.getComponent("page.back"), List.of(), "BACK_MAIN", null));
        player.openInventory(inv);
    }

    public static void openDivorceConfirmMenu(MCRWMarriageGUI plugin, Player player) {
        MessageManager msg = plugin.getMessageManager();
        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.DIVORCE_CONFIRM, 0);
        Inventory inv = Bukkit.createInventory(holder, 27, msg.getComponent("gui.divorce-confirm-title"));
        holder.setInventory(inv);

        fillBorders(plugin, inv);

        inv.setItem(11, createItem(Material.RED_CONCRETE,
                msg.getComponent("gui.confirm-yes-name"),
                msg.getComponentList("gui.confirm-yes-lore", plugin.getEconomyManager().format(plugin.getEconomyManager().getDivorceCost())),
                "CONFIRM_DIVORCE_YES", null));

        inv.setItem(15, createItem(Material.LIME_CONCRETE,
                msg.getComponent("gui.confirm-no-name"),
                msg.getComponentList("gui.confirm-no-lore"),
                "BACK_MAIN", null));

        player.openInventory(inv);
    }

    private static void addNavigation(MCRWMarriageGUI plugin, Inventory inv, int currentPage, int maxPage) {
        MessageManager msg = plugin.getMessageManager();
        if (currentPage > 0) {
            inv.setItem(48, createItem(Material.SPECTRAL_ARROW, msg.getComponent("page.prev-page"), List.of(), "PREV_PAGE", null));
        }
        inv.setItem(49, createItem(Material.ARROW, msg.getComponent("page.back"), List.of(), "BACK_MAIN", null));
        if (currentPage < maxPage) {
            inv.setItem(50, createItem(Material.SPECTRAL_ARROW, msg.getComponent("page.next-page"), List.of(), "NEXT_PAGE", null));
        }
    }

    private static void fillBorders(MCRWMarriageGUI plugin, Inventory inv) {
        String matName = plugin.getConfig().getString("gui.filler-material", "PINK_STAINED_GLASS_PANE");
        Material mat = Material.matchMaterial(matName);
        if (mat == null) mat = Material.PINK_STAINED_GLASS_PANE;

        ItemStack glass = new ItemStack(mat);
        ItemMeta meta = glass.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.empty());
            glass.setItemMeta(meta);
        }

        int size = inv.getSize();
        for (int i = 0; i < size; i++) {
            int row = i / 9;
            int col = i % 9;
            if (row == 0 || row == (size / 9) - 1 || col == 0 || col == 8) {
                inv.setItem(i, glass);
            }
        }
    }

    private static ItemStack createItem(Material material, Component name, List<Component> lore, String action, String data) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(name);
            meta.lore(lore);
            if (action != null) {
                meta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, action);
            }
            if (data != null) {
                meta.getPersistentDataContainer().set(DATA_KEY, PersistentDataType.STRING, data);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private static ItemStack createHead(OfflinePlayer owner, Component name, List<Component> lore) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta != null) {
            if (owner != null) {
                meta.setOwningPlayer(owner);
            }
            meta.displayName(name);
            meta.lore(lore);
            head.setItemMeta(meta);
        }
        return head;
    }

    public static void openColorPickerMenu(MCRWMarriageGUI plugin, Player player) {
        MessageManager msg = plugin.getMessageManager();
        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.COLOR_PICKER, 0);
        Inventory inv = Bukkit.createInventory(holder, 36, msg.getComponent("gui.color-picker-title"));
        holder.setInventory(inv);

        fillBorders(plugin, inv);

        record ColorOption(Material mat, String colorCode) {}
        List<ColorOption> colors = List.of(
                new ColorOption(Material.RED_DYE, "RED"),
                new ColorOption(Material.PINK_DYE, "LIGHT_PURPLE"),
                new ColorOption(Material.PURPLE_DYE, "DARK_PURPLE"),
                new ColorOption(Material.ORANGE_DYE, "GOLD"),
                new ColorOption(Material.YELLOW_DYE, "YELLOW"),
                new ColorOption(Material.LIME_DYE, "GREEN"),
                new ColorOption(Material.GREEN_DYE, "DARK_GREEN"),
                new ColorOption(Material.LIGHT_BLUE_DYE, "AQUA"),
                new ColorOption(Material.CYAN_DYE, "DARK_AQUA"),
                new ColorOption(Material.BLUE_DYE, "BLUE"),
                new ColorOption(Material.LAPIS_LAZULI, "DARK_BLUE"),
                new ColorOption(Material.WHITE_DYE, "WHITE"),
                new ColorOption(Material.LIGHT_GRAY_DYE, "GRAY"),
                new ColorOption(Material.GRAY_DYE, "DARK_GRAY")
        );

        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
        var legacy = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacyAmpersand();

        for (int i = 0; i < colors.size() && i < slots.length; i++) {
            ColorOption opt = colors.get(i);
            String title = msg.getRaw("gui.colors." + opt.colorCode());
            inv.setItem(slots[i], createItem(opt.mat(),
                    legacy.deserialize(title + " ❤"),
                    msg.getComponentList("gui.color-item-lore"),
                    "SET_COLOR", opt.colorCode()));
        }

        inv.setItem(31, createItem(Material.ARROW, msg.getComponent("page.back"), List.of(), "BACK_MAIN", null));
        player.openInventory(inv);
    }

    private static String resolvePriestName(MessageManager msg, Marriage marriage) {
        if (marriage.getPriest() == null) {
            return msg.getRaw("gui.priest-npc-name");
        }
        String pName = marriage.getPriest().getName();
        if (pName == null || pName.isEmpty() || pName.equalsIgnoreCase("CONSOLE")) {
            return msg.getRaw("gui.priest-npc-name");
        }
        String p1 = marriage.getPartner1() != null ? marriage.getPartner1().getName() : "";
        String p2 = marriage.getPartner2() != null ? marriage.getPartner2().getName() : "";
        if (pName.equalsIgnoreCase(p1) || pName.equalsIgnoreCase(p2)) {
            return msg.getRaw("gui.priest-npc-name");
        }
        return pName;
    }
}

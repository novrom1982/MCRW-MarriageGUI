package ru.mcrealworld.marriagegui.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

public class MenuHolder implements InventoryHolder {

    public enum MenuType {
        MAIN,
        COUPLES,
        CHURCHES,
        PRIESTS,
        DIVORCE_CONFIRM,
        COLOR_PICKER
    }

    private final MenuType type;
    private final int page;
    private Inventory inventory;

    public MenuHolder(MenuType type, int page) {
        this.type = type;
        this.page = page;
    }

    public MenuType getType() {
        return type;
    }

    public int getPage() {
        return page;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}

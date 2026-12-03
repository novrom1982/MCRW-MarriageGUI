package ru.mcrealworld.marriagegui.managers;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import ru.mcrealworld.marriagegui.MCRWMarriageGUI;

public class EconomyManager {

    private final MCRWMarriageGUI plugin;
    private Economy economy;

    public EconomyManager(MCRWMarriageGUI plugin) {
        this.plugin = plugin;
        setupEconomy();
    }

    private void setupEconomy() {
        if (!plugin.getConfig().getBoolean("economy.enabled", true)) {
            return;
        }
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            plugin.getLogger().warning("Vault не найден! Экономика в MCRW-MarriageGUI отключена.");
            return;
        }
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            plugin.getLogger().warning("Провайдер экономики Vault не найден! Экономика отключена.");
            return;
        }
        this.economy = rsp.getProvider();
        plugin.getLogger().info("Экономика Vault успешно подключена (" + economy.getName() + ").");
    }

    public boolean isEnabled() {
        return economy != null && plugin.getConfig().getBoolean("economy.enabled", true);
    }

    public double getMarryCost() {
        return plugin.getConfig().getDouble("economy.marry-cost", 1000.0);
    }

    public double getDivorceCost() {
        return plugin.getConfig().getDouble("economy.divorce-cost", 2000.0);
    }

    public String getMarryPayerMode() {
        return plugin.getConfig().getString("economy.marry-payer", "initiator").toLowerCase();
    }

    public boolean has(Player player, double amount) {
        if (!isEnabled() || amount <= 0) return true;
        return economy.has(player, amount);
    }

    public boolean withdraw(Player player, double amount) {
        if (!isEnabled() || amount <= 0) return true;
        EconomyResponse response = economy.withdrawPlayer(player, amount);
        return response.transactionSuccess();
    }

    public String format(double amount) {
        if (economy != null) {
            return economy.format(amount);
        }
        return String.valueOf((int) amount);
    }
}

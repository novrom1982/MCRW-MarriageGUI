package ru.mcrealworld.marriagegui.managers;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServiceRegisterEvent;
import org.bukkit.plugin.RegisteredServiceProvider;
import ru.mcrealworld.marriagegui.MCRWMarriageGUI;

public class EconomyManager implements Listener {

    private final MCRWMarriageGUI plugin;
    private Economy economy;

    public EconomyManager(MCRWMarriageGUI plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
        setupEconomy(false);
        Bukkit.getScheduler().runTaskLater(plugin, () -> setupEconomy(true), 20L);
    }

    @EventHandler
    public void onServiceRegister(ServiceRegisterEvent event) {
        if (this.economy == null && event.getProvider().getService() == Economy.class) {
            setupEconomy(false);
        }
    }

    private void setupEconomy(boolean logWarning) {
        if (this.economy != null) return;
        if (!plugin.getConfig().getBoolean("economy.enabled", true)) {
            return;
        }
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            if (logWarning) {
                plugin.getLogger().warning("Vault не найден! Экономика в MCRW-MarriageGUI отключена.");
            }
            return;
        }
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            if (logWarning) {
                plugin.getLogger().warning("Провайдер экономики Vault не найден! Экономика отключена.");
            }
            return;
        }
        this.economy = rsp.getProvider();
        plugin.getLogger().info("Экономика Vault успешно подключена (" + economy.getName() + ").");
    }

    public boolean isEnabled() {
        if (!plugin.getConfig().getBoolean("economy.enabled", true)) {
            return false;
        }
        if (economy == null) {
            setupEconomy(false);
        }
        return economy != null;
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
        if (isEnabled()) {
            return economy.format(amount);
        }
        return String.valueOf((int) amount);
    }
}

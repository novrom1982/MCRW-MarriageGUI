package ru.mcrealworld.marriagegui;

import at.pcgamingfreaks.MarriageMaster.Bukkit.API.MarriageMasterPlugin;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import ru.mcrealworld.marriagegui.commands.MarryMenuCommand;
import ru.mcrealworld.marriagegui.listeners.CitizensPriestListener;
import ru.mcrealworld.marriagegui.listeners.MenuClickListener;
import ru.mcrealworld.marriagegui.managers.CeremonyManager;
import ru.mcrealworld.marriagegui.managers.ChurchManager;
import ru.mcrealworld.marriagegui.managers.MessageManager;
import ru.mcrealworld.marriagegui.managers.EconomyManager;

public final class MCRWMarriageGUI extends JavaPlugin {

    private MarriageMasterPlugin marriageMaster;
    private MessageManager messageManager;
    private ChurchManager churchManager;
    private CeremonyManager ceremonyManager;
    private EconomyManager economyManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        Plugin mmPlugin = Bukkit.getPluginManager().getPlugin("MarriageMaster");
        if (!(mmPlugin instanceof MarriageMasterPlugin api)) {
            getLogger().severe("MarriageMaster не найден! Отключение MCRW-MarriageGUI...");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        this.marriageMaster = api;

        this.messageManager = new MessageManager(this);
        this.churchManager = new ChurchManager(this);
        this.economyManager = new EconomyManager(this);
        this.ceremonyManager = new CeremonyManager(this);

        MarryMenuCommand cmd = new MarryMenuCommand(this);
        if (getCommand("marrymenu") != null) {
            getCommand("marrymenu").setExecutor(cmd);
            getCommand("marrymenu").setTabCompleter(cmd);
        }

        Bukkit.getPluginManager().registerEvents(new MenuClickListener(this), this);

        if (Bukkit.getPluginManager().isPluginEnabled("Citizens")) {
            Bukkit.getPluginManager().registerEvents(new CitizensPriestListener(this), this);
            getLogger().info("Интеграция с Citizens успешно подключена.");
        } else {
            getLogger().warning("Citizens не найден. Взаимодействие с NPC-священниками отключено.");
        }

        getLogger().info("MCRW-MarriageGUI успешно запущен!");
    }

    @Override
    public void onDisable() {
        if (ceremonyManager != null) {
            ceremonyManager.clearAll();
        }
    }

    public void reloadAll() {
        reloadConfig();
        messageManager.reload();
        churchManager.reload();
    }

    public MarriageMasterPlugin getMarriageMaster() {
        return marriageMaster;
    }

    public MessageManager getMessageManager() {
        return messageManager;
    }

    public ChurchManager getChurchManager() {
        return churchManager;
    }

    public EconomyManager getEconomyManager() { return economyManager;
    }

    public CeremonyManager getCeremonyManager() {
        return ceremonyManager;
    }
}

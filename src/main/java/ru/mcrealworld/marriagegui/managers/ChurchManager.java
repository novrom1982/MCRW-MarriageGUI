package ru.mcrealworld.marriagegui.managers;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import ru.mcrealworld.marriagegui.MCRWMarriageGUI;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class ChurchManager {

    public record Church(String id, String name, Material icon, Location location, UUID ownerUuid, String ownerName) {
        public boolean isOwner(CommandSender sender) {
            if (sender.hasPermission("marriagegui.admin")) {
                return true;
            }
            if (sender instanceof Player player && ownerUuid != null) {
                return ownerUuid.equals(player.getUniqueId());
            }
            return false;
        }
    }

    private final MCRWMarriageGUI plugin;
    private final File file;
    private FileConfiguration config;
    private final Map<String, Church> churches = new LinkedHashMap<>();

    public ChurchManager(MCRWMarriageGUI plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "churches.yml");
        reload();
    }

    public void reload() {
        if (!file.exists()) {
            plugin.saveResource("churches.yml", false);
        }
        this.config = YamlConfiguration.loadConfiguration(file);
        churches.clear();

        ConfigurationSection section = config.getConfigurationSection("churches");
        if (section == null) return;

        for (String id : section.getKeys(false)) {
            ConfigurationSection cSec = section.getConfigurationSection(id);
            if (cSec == null) continue;

            String name = cSec.getString("name", id);
            String iconName = cSec.getString("icon", "BELL");
            Material icon = Material.matchMaterial(iconName);
            if (icon == null) icon = Material.BELL;

            String worldName = cSec.getString("world", "world");
            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                plugin.getLogger().warning("Мир '" + worldName + "' для церкви '" + id + "' не загружен!");
                continue;
            }

            double x = cSec.getDouble("x");
            double y = cSec.getDouble("y");
            double z = cSec.getDouble("z");
            float yaw = (float) cSec.getDouble("yaw");
            float pitch = (float) cSec.getDouble("pitch");

            UUID ownerUuid = null;
            String rawUuid = cSec.getString("owner-uuid");
            if (rawUuid != null && !rawUuid.isEmpty()) {
                try {
                    ownerUuid = UUID.fromString(rawUuid);
                } catch (IllegalArgumentException ignored) {
                }
            }
            String ownerName = cSec.getString("owner-name", "Server");

            churches.put(id.toLowerCase(), new Church(
                    id.toLowerCase(), name, icon,
                    new Location(world, x, y, z, yaw, pitch),
                    ownerUuid, ownerName
            ));
        }
    }

    public void setChurch(String id, String name, Location loc, Player creator) {
        String key = id.toLowerCase();
        String path = "churches." + key;
        config.set(path + ".name", name);
        if (!config.contains(path + ".icon")) {
            config.set(path + ".icon", "BELL");
        }
        config.set(path + ".world", loc.getWorld().getName());
        config.set(path + ".x", Math.round(loc.getX() * 100.0) / 100.0);
        config.set(path + ".y", Math.round(loc.getY() * 100.0) / 100.0);
        config.set(path + ".z", Math.round(loc.getZ() * 100.0) / 100.0);
        config.set(path + ".yaw", Math.round(loc.getYaw() * 100.0) / 100.0);
        config.set(path + ".pitch", Math.round(loc.getPitch() * 100.0) / 100.0);

        if (creator != null) {
            config.set(path + ".owner-uuid", creator.getUniqueId().toString());
            config.set(path + ".owner-name", creator.getName());
        }

        save();
        reload();
    }

    public boolean deleteChurch(String id) {
        String key = id.toLowerCase();
        if (!churches.containsKey(key)) return false;
        config.set("churches." + key, null);
        save();
        reload();
        return true;
    }

    public Church getChurch(String id) {
        return churches.get(id.toLowerCase());
    }

    public Collection<Church> getChurches() {
        return churches.values();
    }

    private void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Не удалось сохранить churches.yml: " + e.getMessage());
        }
    }
}

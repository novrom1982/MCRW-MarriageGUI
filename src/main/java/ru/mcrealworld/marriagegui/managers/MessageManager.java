package ru.mcrealworld.marriagegui.managers;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import ru.mcrealworld.marriagegui.MCRWMarriageGUI;

import java.io.File;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;

public class MessageManager {

    private final MCRWMarriageGUI plugin;
    private final File file;
    private FileConfiguration config;
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    public MessageManager(MCRWMarriageGUI plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "messages.yml");
        reload();
    }

    public void reload() {
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        this.config = YamlConfiguration.loadConfiguration(file);
    }

    public String getRaw(String path, Object... args) {
        String str = config.getString(path, "&cMissing key: " + path);
        if (args != null && args.length > 0) {
            for (int i = 0; i < args.length; i++) {
                str = str.replace("{" + i + "}", String.valueOf(args[i]));
            }
        }
        return str;
    }

    public Component getComponent(String path, Object... args) {
        return LEGACY.deserialize(getRaw(path, args));
    }

    public List<Component> getComponentList(String path, Object... args) {
        List<String> rawList = config.getStringList(path);
        List<Component> result = new ArrayList<>(rawList.size());
        for (String line : rawList) {
            if (args != null && args.length > 0) {
                for (int i = 0; i < args.length; i++) {
                    line = line.replace("{" + i + "}", String.valueOf(args[i]));
                }
            }
            result.add(LEGACY.deserialize(line));
        }
        return result;
    }

    public void send(CommandSender sender, String path, Object... args) {
        String prefix = config.getString("prefix", "");
        String msg = getRaw(path, args);
        sender.sendMessage(LEGACY.deserialize(prefix + msg));
    }
}

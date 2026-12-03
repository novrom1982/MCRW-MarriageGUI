package ru.mcrealworld.marriagegui.managers;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import ru.mcrealworld.marriagegui.MCRWMarriageGUI;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class MessageManager {

    private final MCRWMarriageGUI plugin;
    private FileConfiguration config;
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();
    private static final List<String> BUNDLED_LANGS = List.of("ru_RU", "en_US");

    public MessageManager(MCRWMarriageGUI plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File langDir = new File(plugin.getDataFolder(), "lang");
        if (!langDir.exists()) {
            langDir.mkdirs();
        }

        // Выгружаем стандартные языковые файлы, если их ещё нет
        for (String code : BUNDLED_LANGS) {
            File target = new File(langDir, code + ".yml");
            if (!target.exists()) {
                plugin.saveResource("lang/" + code + ".yml", false);
            }
        }

        String selectedLang = plugin.getConfig().getString("language", "ru_RU");
        File activeFile = new File(langDir, selectedLang + ".yml");

        if (!activeFile.exists()) {
            plugin.getLogger().warning("Языковой файл lang/" + selectedLang + ".yml не найден! Используется ru_RU.yml.");
            activeFile = new File(langDir, "ru_RU.yml");
        }

        this.config = YamlConfiguration.loadConfiguration(activeFile);

        // Fallback на встроенный ru_RU.yml из JAR, если в файле не хватает ключей
        InputStream defStream = plugin.getResource("lang/ru_RU.yml");
        if (defStream != null) {
            YamlConfiguration defConfig = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(defStream, StandardCharsets.UTF_8)
            );
            this.config.setDefaults(defConfig);
        }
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

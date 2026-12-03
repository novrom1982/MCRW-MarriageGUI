package ru.mcrealworld.marriagegui.listeners;

import net.citizensnpcs.api.event.NPCRightClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import ru.mcrealworld.marriagegui.MCRWMarriageGUI;
import ru.mcrealworld.marriagegui.gui.MenuFactory;

public class CitizensPriestListener implements Listener {

    private final MCRWMarriageGUI plugin;

    public CitizensPriestListener(MCRWMarriageGUI plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onNpcRightClick(NPCRightClickEvent event) {
        String targetName = plugin.getConfig().getString("npc.priest-name", "-Priest-");
        String strippedNpcName = PlainTextComponentSerializer.plainText()
                .serialize(LegacyComponentSerializer.legacySection().deserialize(event.getNPC().getName()));

        if (!strippedNpcName.equalsIgnoreCase(targetName)) {
            return;
        }

        Player clicker = event.getClicker();
        double radius = plugin.getConfig().getDouble("npc.ceremony-radius", 5.0);

        // Ищем второго ближайшего игрока рядом с NPC (не NPC Citizens!)
        Player partner = null;
        double closestDistSq = radius * radius;

        for (Entity entity : event.getNPC().getEntity().getNearbyEntities(radius, radius, radius)) {
            if (entity instanceof Player candidate
                    && !candidate.equals(clicker)
                    && !candidate.hasMetadata("NPC")) {
                double distSq = candidate.getLocation().distanceSquared(event.getNPC().getEntity().getLocation());
                if (distSq < closestDistSq) {
                    closestDistSq = distSq;
                    partner = candidate;
                }
            }
        }

        // Если игрок подошёл один — открываем главное меню браков
        if (partner == null) {
            MenuFactory.openMainMenu(plugin, clicker);
            return;
        }

        // Если подошли вдвоём — запускаем церемонию
        plugin.getCeremonyManager().startCeremony(clicker, partner, strippedNpcName);
    }
}

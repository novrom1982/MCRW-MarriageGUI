package ru.mcrealworld.marriagegui.managers;

import at.pcgamingfreaks.MarriageMaster.Bukkit.API.MarriageManager;
import at.pcgamingfreaks.MarriageMaster.Bukkit.API.MarriagePlayer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import ru.mcrealworld.marriagegui.MCRWMarriageGUI;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CeremonyManager {

    private static class CeremonySession {
        final UUID player1;
        final UUID player2;
        final String priestName;
        boolean p1Accepted = false;
        boolean p2Accepted = false;
        BukkitTask timeoutTask;

        CeremonySession(UUID player1, UUID player2, String priestName) {
            this.player1 = player1;
            this.player2 = player2;
            this.priestName = priestName;
        }
    }

    private final MCRWMarriageGUI plugin;
    private final Map<UUID, CeremonySession> activeSessions = new HashMap<>();

    public CeremonyManager(MCRWMarriageGUI plugin) {
        this.plugin = plugin;
    }

    public boolean isInCeremony(UUID uuid) {
        return activeSessions.containsKey(uuid);
    }

    public void startCeremony(Player p1, Player p2, String priestName) {
        MessageManager msg = plugin.getMessageManager();

        // 1. Проверка прав marry.user у обоих игроков
        if (!p1.hasPermission("marry.user")) {
            msg.send(p1, "msg.no-permission");
            return;
        }
        if (!p2.hasPermission("marry.user")) {
            msg.send(p1, "msg.partner-no-permission", p2.getName());
            msg.send(p2, "msg.no-permission");
            return;
        }

        // 2. Проверка отсутствия брака (без многожёнства)
        MarriageManager mm = plugin.getMarriageMaster().getMarriageManager();
        MarriagePlayer mp1 = plugin.getMarriageMaster().getPlayerData(p1);
        MarriagePlayer mp2 = plugin.getMarriageMaster().getPlayerData(p2);

        if (mp1.isMarried()) {
            msg.send(p1, "msg.already-married");
            return;
        }
        if (mp2.isMarried()) {
            msg.send(p1, "msg.partner-already-married", p2.getName());
            msg.send(p2, "msg.already-married");
            return;
        }

        // 3. Проверка, не участвуют ли уже в церемонии
        if (isInCeremony(p1.getUniqueId()) || isInCeremony(p2.getUniqueId())) {
            msg.send(p1, "msg.already-in-ceremony");
            return;
        }

        CeremonySession session = new CeremonySession(p1.getUniqueId(), p2.getUniqueId(), priestName);
        activeSessions.put(p1.getUniqueId(), session);
        activeSessions.put(p2.getUniqueId(), session);

        msg.send(p1, "msg.ceremony-started", priestName, p1.getName(), p2.getName());
        msg.send(p2, "msg.ceremony-started", priestName, p1.getName(), p2.getName());

        sendConsentPrompt(p1, p2.getName());
        sendConsentPrompt(p2, p1.getName());

        long timeoutTicks = plugin.getConfig().getLong("npc.request-timeout", 30L) * 20L;
        session.timeoutTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (activeSessions.remove(p1.getUniqueId()) != null) {
                activeSessions.remove(p2.getUniqueId());
                if (p1.isOnline()) msg.send(p1, "msg.timeout-marriage");
                if (p2.isOnline()) msg.send(p2, "msg.timeout-marriage");
            }
        }, timeoutTicks);
        
        // 4. Проверка баланса Vault до начала церемонии
        EconomyManager eco = plugin.getEconomyManager();
        double cost = eco.getMarryCost();
        if (eco.isEnabled() && cost > 0) {
            if ("both".equals(eco.getMarryPayerMode())) {
                if (!eco.has(p1, cost)) {
                    msg.send(p1, "msg.not-enough-money", eco.format(cost));
                    return;
                }
                if (!eco.has(p2, cost)) {
                    msg.send(p1, "msg.partner-not-enough-money", p2.getName(), eco.format(cost));
                    msg.send(p2, "msg.not-enough-money", eco.format(cost));
                    return;
                }
            } else {
                if (!eco.has(p1, cost)) {
                    msg.send(p1, "msg.not-enough-money", eco.format(cost));
                    return;
                }
            }
        }
    }

    private void sendConsentPrompt(Player target, String partnerName) {
        MessageManager msg = plugin.getMessageManager();
        msg.send(target, "msg.consent-marry-request", partnerName);

        Component acceptBtn = msg.getComponent("msg.accept-player")
                .clickEvent(ClickEvent.runCommand("/marrymenu npcaccept"));
        Component declineBtn = msg.getComponent("msg.decline-player")
                .clickEvent(ClickEvent.runCommand("/marrymenu npcdecline"));

        target.sendMessage(acceptBtn.append(Component.text("   ")).append(declineBtn));
    }

    public void handleResponse(Player player, boolean accepted) {
        CeremonySession session = activeSessions.get(player.getUniqueId());
        if (session == null) return;

        MessageManager msg = plugin.getMessageManager();
        Player p1 = Bukkit.getPlayer(session.player1);
        Player p2 = Bukkit.getPlayer(session.player2);

        if (!accepted) {
            cancelSession(session);
            msg.send(player, "msg.decline-marriage");
            Player other = player.getUniqueId().equals(session.player1) ? p2 : p1;
            if (other != null && other.isOnline()) {
                msg.send(other, "msg.partner-refused-marriage", player.getName());
            }
            return;
        }

        if (player.getUniqueId().equals(session.player1)) {
            if (session.p1Accepted) return;
            session.p1Accepted = true;
        } else {
            if (session.p2Accepted) return;
            session.p2Accepted = true;
        }

        msg.send(player, "msg.accept-marriage");

        if (session.p1Accepted && session.p2Accepted) {
            cancelSession(session);
            if (p1 == null || p2 == null || !p1.isOnline() || !p2.isOnline()) return;

            MarriagePlayer mp1 = plugin.getMarriageMaster().getPlayerData(p1);
            MarriagePlayer mp2 = plugin.getMarriageMaster().getPlayerData(p2);

            // Повторная проверка перед записью
            if (mp1.isMarried() || mp2.isMarried()) return;

            EconomyManager eco = plugin.getEconomyManager();
            double cost = eco.getMarryCost();
            if (eco.isEnabled() && cost > 0) {
                if ("both".equals(eco.getMarryPayerMode())) {
                    if (!eco.has(p1, cost) || !eco.has(p2, cost)) {
                        msg.send(p1, "msg.not-enough-money", eco.format(cost));
                        msg.send(p2, "msg.not-enough-money", eco.format(cost));
                        return;
                    }
                    eco.withdraw(p1, cost);
                    eco.withdraw(p2, cost);
                    msg.send(p1, "msg.money-withdrawn", eco.format(cost));
                    msg.send(p2, "msg.money-withdrawn", eco.format(cost));
                } else {
                    if (!eco.withdraw(p1, cost)) {
                        msg.send(p1, "msg.not-enough-money", eco.format(cost));
                        return;
                    }
                    msg.send(p1, "msg.money-withdrawn", eco.format(cost));
                }
            }

            // Регистрация брака через MarriageMaster API (без живого священника)
            plugin.getMarriageMaster().getMarriageManager().marry(mp1, mp2);

            msg.send(p1, "msg.marriage-success", p1.getName(), p2.getName());
            msg.send(p2, "msg.marriage-success", p1.getName(), p2.getName());

            playWeddingEffects(p1);
            playWeddingEffects(p2);
        }
    }

    private void playWeddingEffects(Player player) {
        if (plugin.getConfig().getBoolean("npc.effects.particles", true)) {
            player.getWorld().spawnParticle(Particle.HEART, player.getLocation().add(0, 2.0, 0), 15, 0.5, 0.5, 0.5);
        }
        String soundName = plugin.getConfig().getString("npc.effects.sound", "ENTITY_PLAYER_LEVELUP");
        try {
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        } catch (IllegalArgumentException ignored) {
        }
    }

    private void cancelSession(CeremonySession session) {
        if (session.timeoutTask != null) {
            session.timeoutTask.cancel();
        }
        activeSessions.remove(session.player1);
        activeSessions.remove(session.player2);
    }

    public void clearAll() {
        activeSessions.values().forEach(s -> {
            if (s.timeoutTask != null) s.timeoutTask.cancel();
        });
        activeSessions.clear();
    }
}

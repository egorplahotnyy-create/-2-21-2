package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.world.GameMode;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * AutoDuel: каждые N секунд выбирает случайного игрока из списка онлайн и отправляет ему заявку
 * командой /duel ник. Недавно выбранные игроки не повторяются, пока есть другие.
 * Друзья из белого списка (.wl) пропускаются. Минимальный интервал 3 секунды.
 */
public final class AutoDuel {
    public static final int[] INTERVALS = {3, 5, 8, 12, 20, 30};
    private static final Random RANDOM = new Random();
    private static final ArrayDeque<String> RECENT = new ArrayDeque<>();
    private static int timer;

    public static void tick(MinecraftClient mc) {
        ClientPlayNetworkHandler net = mc.getNetworkHandler();
        if (!Module.AUTO_DUEL.enabled || mc.player == null || net == null) {
            timer = 0;
            return;
        }
        if (timer > 0) {
            timer--;
            return;
        }
        List<String> names = candidates(mc, net);
        if (names.isEmpty()) {
            timer = 40;
            return;
        }
        List<String> pool = new ArrayList<>(names);
        pool.removeAll(RECENT);
        if (pool.isEmpty()) pool = names;
        String nick = pool.get(RANDOM.nextInt(pool.size()));
        net.sendChatCommand(Config.duelCommand + " " + nick);

        RECENT.add(nick);
        while (RECENT.size() > Math.min(8, Math.max(1, names.size() / 2))) RECENT.poll();
        timer = Math.max(3, Config.autoDuelSeconds) * 20;
    }

    private static List<String> candidates(MinecraftClient mc, ClientPlayNetworkHandler net) {
        String self = mc.player.getName().getString();
        List<String> names = new ArrayList<>();
        for (PlayerListEntry e : net.getPlayerList()) {
            String nick = Tab.nick(e);
            if (nick.isEmpty() || nick.equalsIgnoreCase(self) || Config.isWhitelisted(nick)) continue;
            if (e.getGameMode() == GameMode.SPECTATOR) continue;
            names.add(nick);
        }
        return names;
    }

    public static void nextInterval() {
        int i = 0;
        while (i < INTERVALS.length && INTERVALS[i] <= Config.autoDuelSeconds) i++;
        Config.autoDuelSeconds = INTERVALS[i % INTERVALS.length];
    }
}

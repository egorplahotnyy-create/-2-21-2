package dev.visualclient;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AutoFriend: когда в чат приходит сообщение о заявке в друзья, отправляет /friend accept ник
 * (команда меняется через .tpyes cmd). Ник берётся из сообщения: первое слово, совпадающее с игроком в табе.
 * В ванильном Minecraft друзей нет, поэтому работает только на серверах с плагином друзей, где заявка приходит текстом.
 */
public final class AutoFriend {
    private static final Pattern REQUEST = Pattern.compile(
            "заявк|запрос.{0,20}друз|хочет.{0,20}друз|friend\\s*request|wants to be (your )?friend|добавить вас в друзья",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern WORD = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static final Set<String> accepted = new LinkedHashSet<>();
    private static long lastSend;
    private static boolean wasEnabled;

    public static void init() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) onMessage(message);
        });
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null) {
            wasEnabled = false;
            return;
        }
        if (Module.AUTO_FRIEND.enabled != wasEnabled) {
            wasEnabled = Module.AUTO_FRIEND.enabled;
            mc.player.sendMessage(Text.literal("§b[" + Brand.tag() + "]§r AutoFriend: "
                    + (wasEnabled ? "§aON §7(/" + Config.friendCommand + " <ник>)" : "§cOFF")), false);
        }
    }

    private static void onMessage(Text message) {
        if (!Module.AUTO_FRIEND.enabled) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayNetworkHandler net = mc.getNetworkHandler();
        if (mc.player == null || net == null) return;
        String text = message.getString();
        if (!REQUEST.matcher(text).find()) return;

        String self = mc.getSession().getUsername();
        Set<String> online = new LinkedHashSet<>();
        for (PlayerListEntry e : net.getPlayerList()) {
            String n = Tab.nick(e);
            if (n != null && !n.isEmpty()) online.add(n.toLowerCase(Locale.ROOT));
        }
        Matcher m = WORD.matcher(text);
        String nick = null;
        while (m.find()) {
            String w = m.group();
            if (!w.equalsIgnoreCase(self) && online.contains(w.toLowerCase(Locale.ROOT))) {
                nick = w;
                break;
            }
        }
        if (nick == null) return;
        long now = System.currentTimeMillis();
        if (now - lastSend < 1000) return;
        lastSend = now;
        accepted.add(nick);
        net.sendChatCommand(Config.friendCommand + " " + nick);
    }

    public static Set<String> getPending() {
        return new LinkedHashSet<>(accepted);
    }

    public static void clearPending() {
        accepted.clear();
    }
}

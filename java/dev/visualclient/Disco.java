package dev.visualclient;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.Perspective;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Танец .disco. Друзья с модом узнают о нём из скрытого личного сообщения. */
public final class Disco {
    private static final long LENGTH = 30_000;
    private static final Pattern MARK = Pattern.compile("jvdisco:([A-Za-z0-9_]{1,16}):([01])");
    private static final Map<String, Long> DANCING = new HashMap<>();
    private static Perspective before;

    public static void init() {
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> read(message.getString()));
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, time) -> read(message.getString()));
    }

    private static boolean read(String text) {
        Matcher m = MARK.matcher(text);
        if (!m.find()) return true;
        if (Config.isWhitelisted(m.group(1))) set(m.group(1), m.group(2).equals("1"));
        return false;
    }

    private static void set(String nick, boolean on) {
        if (on) DANCING.put(nick.toLowerCase(Locale.ROOT), System.currentTimeMillis() + LENGTH);
        else DANCING.remove(nick.toLowerCase(Locale.ROOT));
    }

    public static boolean isDancing(String nick) {
        return DANCING.getOrDefault(nick.toLowerCase(Locale.ROOT), 0L) > System.currentTimeMillis();
    }

    public static void toggle() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.getNetworkHandler() == null) return;
        String me = mc.getSession().getUsername();
        boolean on = !isDancing(me);
        set(me, on);
        if (on) {
            before = mc.options.getPerspective();
            mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
        } else if (before != null) {
            mc.options.setPerspective(before);
            before = null;
        }
        // Не больше 5 сообщений, чтобы сервер не кикнул за спам
        Config.whitelist().stream()
                .filter(n -> mc.getNetworkHandler().getPlayerListEntry(n) != null)
                .limit(5)
                .forEach(n -> mc.getNetworkHandler().sendChatCommand("msg " + n + " jvdisco:" + me + ":" + (on ? 1 : 0)));
    }

    public static void render(DrawContext ctx, MinecraftClient mc) {
        String me = mc.getSession().getUsername();
        if (isDancing(me)) {
            Ui.ctext(ctx, mc.textRenderer, "Эмоция - Я тебя могну", ctx.getScaledWindowWidth() / 2, 40, Config.accent());
        } else if (before != null) {
            mc.options.setPerspective(before);
            before = null;
        }
    }
}

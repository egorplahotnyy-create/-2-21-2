package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.GameMode;

/**
 * gm1: настоящий креатив. В одиночной игре режим меняется напрямую на встроенном сервере,
 * на сервере отправляется /gamemode (нужны права оператора). Если за ~2 секунды режим не сменился,
 * прав нет: включается запасной визуальный полёт (сервер о нём не знает).
 * При выключении возвращается прежний режим.
 */
public final class Gm1 {
    public static final float[] SPEEDS = {0.05f, 0.1f, 0.2f, 0.4f, 0.7f, 1.0f};
    private static boolean wasOn;
    private static boolean visual;
    private static GameMode previous;
    private static int pending;

    public static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null) {
            wasOn = false;
            visual = false;
            pending = 0;
            previous = null;
            return;
        }
        PlayerAbilities ab = p.getAbilities();
        GameMode cur = mc.interactionManager.getCurrentGameMode();
        if (Module.GM1.enabled) {
            if (!wasOn) {
                wasOn = true;
                visual = false;
                previous = cur == GameMode.CREATIVE ? GameMode.SURVIVAL : cur;
                if (cur != GameMode.CREATIVE) {
                    request(mc, GameMode.CREATIVE);
                    pending = 40;
                }
            }
            if (cur == GameMode.CREATIVE) {
                pending = 0;
                visual = false;
            } else if (pending > 0 && --pending == 0) {
                visual = false;
                p.sendMessage(net.minecraft.text.Text.literal("§b[" + Brand.tag() + "]§r "
                        + "Сервер не подтвердил Creative. Нужны права оператора; визуальная подмена отключена."), false);
            }
            if (cur == GameMode.CREATIVE) ab.setFlySpeed(Config.gm1Speed);
        } else if (wasOn) {
            wasOn = false;
            pending = 0;
            ab.setFlySpeed(0.05f);
            if (cur == GameMode.CREATIVE && previous != null && previous != GameMode.CREATIVE) {
                request(mc, previous);
            } else if (visual && !p.isCreative() && !p.isSpectator()) {
                ab.allowFlying = false;
                ab.flying = false;
            }
            visual = false;
        }
    }

    /** Меняет режим игры: напрямую в одиночке, иначе командой. */
    public static void request(MinecraftClient mc, GameMode mode) {
        if (mc.player == null) return;
        var server = mc.getServer();
        if (server != null) {
            ServerPlayerEntity sp = server.getPlayerManager().getPlayer(mc.player.getUuid());
            if (sp != null) {
                server.execute(() -> sp.changeGameMode(mode));
                return;
            }
        }
        if (mc.getNetworkHandler() != null) mc.getNetworkHandler().sendChatCommand("gamemode " + mode.getId());
    }

    public static void nextSpeed() {
        int i = 0;
        while (i < SPEEDS.length && SPEEDS[i] <= Config.gm1Speed + 0.001f) i++;
        Config.setGm1Speed(SPEEDS[i % SPEEDS.length]);
    }

    /** Панель сверху по центру: режим, состояние полёта и скорость. */
    public static void render(DrawContext ctx, MinecraftClient mc) {
        if (!Module.GM1.enabled || mc.player == null) return;
        boolean real = mc.interactionManager != null && mc.interactionManager.getCurrentGameMode() == GameMode.CREATIVE;
        String title = real ? "GM1  CREATIVE" : visual ? "GM1  визуальный" : "GM1  нет прав / запрос";
        boolean flying = mc.player.getAbilities().flying;
        String state = flying ? "Полёт: ON" : "Полёт: двойной прыжок";
        String speed = String.format(java.util.Locale.ROOT, "Скорость x%.1f", Config.gm1Speed / 0.05f);
        int w = Math.max(mc.textRenderer.getWidth(title), Math.max(mc.textRenderer.getWidth(state),
                mc.textRenderer.getWidth(speed))) + 20;
        int h = 44;
        int x = (ctx.getScaledWindowWidth() - w) / 2, y = 4;
        Ui.panel(ctx, x, y, w, h);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, title, x + w / 2, y + 6, real ? Config.accent() : 0xFFFFD35A);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, state, x + w / 2, y + 18, flying ? 0xFF55E080 : 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, speed, x + w / 2, y + 29, 0xFFB4B4C0);
    }
}

package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerAbilities;

/**
 * Freecam: визуальный полёт без смены гейммода на сервере.
 * Включается биндом — персонаж зависает в воздухе и может летать
 * WASD + Space/Shift (вверх/вниз), скорость настраивается.
 * Сервер об этом не знает — это чисто клиентский визуал.
 */
public final class Freecam {
    public static final float[] SPEEDS = {0.1f, 0.2f, 0.4f, 0.7f, 1.0f, 2.0f};
    private static boolean wasOn;
    private static double prevX, prevY, prevZ;
    private static float prevYaw, prevPitch;
    private static boolean wasFlying;
    private static boolean wasSprinting;

    public static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) {
            wasOn = false;
            return;
        }
        PlayerAbilities ab = p.getAbilities();

        if (Module.FREECAM.enabled) {
            if (!wasOn) {
                wasOn = true;
                // сохраняем состояние перед включением
                prevX = p.getX();
                prevY = p.getY();
                prevZ = p.getZ();
                prevYaw = p.getYaw();
                prevPitch = p.getPitch();
                wasFlying = ab.flying;
                wasSprinting = p.isSprinting();

                // включаем клиентский полёт
                ab.allowFlying = true;
                ab.flying = true;
                p.setSprinting(false);
            }
            ab.setFlySpeed(Config.freecamSpeed);
            // отключаем гравитацию визуально
            p.setVelocity(0, 0, 0);
            p.fallDistance = 0;
            p.setOnGround(false);
        } else if (wasOn) {
            wasOn = false;
            // восстанавливаем — сервер сам скорректирует позицию
            ab.allowFlying = wasFlying;
            ab.flying = wasFlying;
            ab.setFlySpeed(0.05f);
            p.setSprinting(wasSprinting);
        }
    }

    public static void nextSpeed() {
        int i = 0;
        while (i < SPEEDS.length && SPEEDS[i] <= Config.freecamSpeed + 0.001f) i++;
        Config.setFreecamSpeed(SPEEDS[i % SPEEDS.length]);
    }

    /** Панель сверху по центру: режим и скорость. */
    public static void render(DrawContext ctx, MinecraftClient mc) {
        if (!Module.FREECAM.enabled || mc.player == null) return;
        String title = "FREECAM  визуальный полёт";
        boolean flying = mc.player.getAbilities().flying;
        String state = flying ? "Полёт: ON (WASD + Space/Shift)" : "Полёт: OFF";
        String speed = String.format(java.util.Locale.ROOT, "Скорость x%.1f", Config.freecamSpeed / 0.1f);
        int w = Math.max(mc.textRenderer.getWidth(title), Math.max(mc.textRenderer.getWidth(state),
                mc.textRenderer.getWidth(speed))) + 20;
        int h = 44;
        int x = (ctx.getScaledWindowWidth() - w) / 2, y = 4;
        Ui.panel(ctx, x, y, w, h);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, title, x + w / 2, y + 6, 0xFFFFD35A);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, state, x + w / 2, y + 18, flying ? 0xFF55E080 : 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, speed, x + w / 2, y + 29, 0xFFB4B4C0);
    }
}
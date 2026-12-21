package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;

import java.util.Locale;

/** Двухстрочная панель из плашек: клиент, ник, FPS, время / координаты, пинг, TPS, скорость. */
public final class HudBar {
    private static final int BG = 0xD8101018, WHITE = 0xFFE8E8F0, GREY = 0xFF9A9AAC, ICON = 0xFF8C9EFF;
    private static final int H = 14, GAP = 2;
    private static final long START = System.currentTimeMillis();

    // Иконки 7x7
    private static final String[] USER = {"..###..", ".#####.", "..###..", ".......", ".#####.", "#######", "#######"};
    private static final String[] CHART = {"#......", "#.....#", "#....#.", "#.#.#..", "##.#...", "#......", "#######"};
    private static final String[] CLOCK = {"..###..", ".#.#.#.", "#..#..#", "#..##.#", "#.....#", ".#...#.", "..###.."};
    private static final String[] SPARK = {"...#...", "...#...", "..###..", "#######", "..###..", "...#...", "...#..."};
    private static final String[] COMPASS = {"..###..", ".#...#.", "#...#.#", "#..#..#", "#.#...#", ".#...#.", "..###.."};
    private static final String[] BARS = {"......#", "......#", "....#.#", "....#.#", "..#.#.#", "..#.#.#", "#.#.#.#"};
    private static final String[] TICKS = {"####...", "....#..", "###..#.", "...#..#", "##..#.#", "..#.#.#", "#.#.#.#"};
    private static final String[] SPEED = {".......", "###....", ".######", "..#####", "....##.", "...##..", "......."};

    private static double lastX, lastZ;
    private static int lastAge = -1;
    private static float bps;

    public static void render(DrawContext ctx, MinecraftClient mc, Module m, int x, int y) {
        ClientPlayerEntity p = mc.player;
        int age = p.age;
        if (lastAge < 0 || age < lastAge) {
            lastX = p.getX();
            lastZ = p.getZ();
            lastAge = age;
            bps = 0;
        } else if (age > lastAge) {
            double dx = p.getX() - lastX, dz = p.getZ() - lastZ;
            bps = (float) (Math.sqrt(dx * dx + dz * dz) * 20.0 / (age - lastAge));
            lastX = p.getX();
            lastZ = p.getZ();
            lastAge = age;
        }

        PlayerListEntry pe = mc.getNetworkHandler() == null ? null
                : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
        long s = (System.currentTimeMillis() - START) / 1000;

        int cx = x;
        // Верхний ряд
        cx = chip(ctx, mc, cx, y, null, "J", "Premium");
        cx = chip(ctx, mc, cx, y, USER, null, p.getName().getString());
        cx = chip(ctx, mc, cx, y, CHART, null, mc.getCurrentFps() + " Fps");
        cx = chip(ctx, mc, cx, y, CLOCK, null,
                String.format(Locale.ROOT, "%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60));
        int top = cx - GAP - x;

        // Нижний ряд
        int y2 = y + H + GAP;
        cx = chip(ctx, mc, x, y2, SPARK, null, null);
        cx = chip(ctx, mc, cx, y2, COMPASS, null, p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ());
        cx = chip(ctx, mc, cx, y2, BARS, null, (pe == null ? 0 : pe.getLatency()) + " Ping");
        cx = chip(ctx, mc, cx, y2, TICKS, null, Math.round(Tps.get()) + " Ticks");
        cx = chip(ctx, mc, cx, y2, SPEED, null, String.format(Locale.ROOT, "%.1f Bps", bps));

        m.width = Math.max(top, cx - GAP - x);
        m.height = H * 2 + GAP;
    }

    /** Одна плашка: иконка или логотип плюс текст. Возвращает x следующей. */
    private static int chip(DrawContext ctx, MinecraftClient mc, int x, int y, String[] icon, String logo, String text) {
        int lead = icon != null ? 7 : Ui.btw(mc.textRenderer, logo);
        int sep = logo != null ? 9 : 4;
        int w = 5 + lead + (text == null ? 0 : sep + Ui.tw(mc.textRenderer, text)) + 5;
        Ui.rrect(ctx, x, y, w, H, 4, BG);
        if (icon != null) {
            for (int r = 0; r < 7; r++) {
                for (int c = 0; c < 7; c++) {
                    if (icon[r].charAt(c) == '#') ctx.fill(x + 5 + c, y + 3 + r, x + 6 + c, y + 4 + r, ICON);
                }
            }
        } else {
            Ui.btext(ctx, mc.textRenderer, logo, x + 5, y + 3, ICON);
            ctx.fill(x + 9 + lead, y + 3, x + 10 + lead, y + H - 3, 0x40FFFFFF);
        }
        if (text != null) Ui.text(ctx, mc.textRenderer, text, x + 5 + lead + sep, y + 3, logo != null ? GREY : WHITE);
        return x + w + GAP;
    }
}

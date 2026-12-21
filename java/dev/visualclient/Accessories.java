package dev.visualclient;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Аксессуары: крылья из частиц и свои текстуры меча, тотема и брони (встроенные ресурспаки). */
public final class Accessories {
    public static final String[] KINDS = {"wings", "sword", "totem", "armor"};
    public static final String[] TITLES = {"Крылья", "Меч", "Тотем", "Броня"};
    public static final String[][] IDS = {
            {"angel", "demon", "butterfly"}, {"ruby", "ice", "amethyst"},
            {"angel", "demon", "cat"}, {"neon", "gold", "sakura"}};
    private static final int[] WING_COLORS = {0xF5F5FF, 0xD21E32, 0xB464FF};
    private static final String[] SHAPE = {
            "..........XX", "......XXXXXX", "...XXXXXXXXX", "XXXXXXXXXXX.",
            "XXXXXXXXX...", ".XXX.XXX....", ".XX..XX.....", ".X.........."};
    private static Set<String> requested;
    private static int tick;
    /** Фаза взмаха: копится по тикам, поэтому смена темпа не даёт рывков. */
    private static double phase;
    private static final int[] WING_TIPS = {0x8FD8FF, 0x4A0610, 0xFF7AD0};

    public static void init() {
        var mod = FabricLoader.getInstance().getModContainer("visualclient").orElseThrow();
        for (int k = 1; k < KINDS.length; k++) {
            for (String id : IDS[k]) {
                String name = "acc_" + KINDS[k] + "_" + id;
                ResourceManagerHelper.registerBuiltinResourcePack(Identifier.of("visualclient", name), mod,
                        Text.literal("Jude: " + TITLES[k] + " " + id), ResourcePackActivationType.NORMAL);
            }
        }
        ClientTickEvents.END_CLIENT_TICK.register(Accessories::tick);
    }

    private static void tick(MinecraftClient mc) {
        // Паки меняются только вне меню: перезагрузка ресурсов идёт один раз после выбора.
        if (mc.currentScreen == null && mc.getOverlay() == null) applyPacks(mc);
        if (mc.player == null || mc.isPaused()) return;
        tick++;
        int wings = Config.accessories[0];
        if (!Module.ACCESSORIES.enabled || wings == 0 || mc.options.getPerspective().isFirstPerson()) return;
        wings(mc, wings - 1);
    }

    private static void wings(MinecraftClient mc, int style) {
        var p = mc.player;
        var v = p.getVelocity();
        // Темп и размах: в полёте чаще и шире, на бегу быстрее, стоя спокойно.
        boolean air = !p.isOnGround();
        boolean run = v.horizontalLengthSquared() > 0.01;
        double speed = air ? 0.55 : run ? 0.35 : 0.14;
        if (style == 2) speed *= 1.5; // бабочка машет чаще
        double power = air ? 0.75 : run ? 0.5 : 0.3;
        phase += speed;

        double yaw = Math.toRadians(p.bodyYaw);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double top = p.getY() + (p.isSneaking() ? 1.3 : 1.6);
        for (int row = 0; row < SHAPE.length; row++) {
            for (int i = 0; i < SHAPE[row].length(); i++) {
                if (SHAPE[row].charAt(i) != 'X') continue;
                double t = i / 11.0;
                double length = 0.1 + i * 0.1;
                // Кончики отстают от основания: по крылу идёт волна.
                double beat = Math.sin(phase - t * 1.3);
                double fold = 0.45 + beat * power;
                double out = 0.08 + length * Math.cos(fold);
                double back = 0.22 + length * Math.max(-0.15, Math.sin(fold));
                double lift = Math.cos(phase - t * 1.3) * power * t * 0.45;
                DustParticleEffect dust = new DustParticleEffect(
                        mix(WING_COLORS[style], WING_TIPS[style], t), 0.6f);
                for (int side = -1; side <= 1; side += 2) {
                    var particle = mc.particleManager.addParticle(dust,
                            p.getX() + rx * out * side - fx * back, top - row * 0.11 + lift,
                            p.getZ() + rz * out * side - fz * back, 0, 0, 0);
                    if (particle == null) continue;
                    // Короткая жизнь: нет размазанного следа. Скорость игрока, чтобы крылья не отставали.
                    particle.setMaxAge(2);
                    particle.setVelocity(v.x, p.isOnGround() ? 0 : v.y, v.z);
                }
            }
        }
    }

    private static int mix(int a, int b, double t) {
        int r = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 0xFF, to = b >> shift & 0xFF;
            r |= (int) Math.round(from + (to - from) * t) << shift;
        }
        return r;
    }

    /** Включает паки выбранных вариантов и выключает остальные наши. */
    private static void applyPacks(MinecraftClient mc) {
        ResourcePackManager manager = mc.getResourcePackManager();
        Set<String> wanted = new LinkedHashSet<>();
        if (Module.ACCESSORIES.enabled) {
            for (int k = 1; k < KINDS.length; k++) {
                int choice = Config.accessories[k];
                if (choice == 0) continue;
                String name = "acc_" + KINDS[k] + "_" + IDS[k][choice - 1];
                manager.getIds().stream().filter(id -> id.endsWith(name)).findFirst().ifPresent(wanted::add);
            }
        }
        if (wanted.equals(requested)) return;
        requested = wanted;
        List<String> enabled = new ArrayList<>(manager.getEnabledIds());
        List<String> next = new ArrayList<>(enabled);
        next.removeIf(id -> id.contains("visualclient") && id.contains("acc_"));
        next.addAll(wanted);
        if (new LinkedHashSet<>(next).equals(new LinkedHashSet<>(enabled))) return;
        manager.setEnabledProfiles(next);
        mc.options.refreshResourcePacks(manager);
    }
}

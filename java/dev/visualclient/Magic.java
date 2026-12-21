package dev.visualclient;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Переливающиеся визуалы в цветах темы. Видны только на этом клиенте. */
public final class Magic {
    private static final long WAVE_MS = 700;
    private record Wave(Vec3d pos, long start) { }
    private static final List<Wave> WAVES = new ArrayList<>();
    private static int tick;
    private static final long MARK_MS = 3000;
    private static LivingEntity marked;
    private static long markedAt;

    public static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && Module.HIT_WAVE.enabled) {
                WAVES.add(new Wave(new Vec3d(entity.getX(), entity.getY() + entity.getHeight() * 0.5, entity.getZ()),
                        System.currentTimeMillis()));
            }
            if (world.isClient() && entity instanceof LivingEntity living) {
                marked = living;
                markedAt = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(Magic::tick);
    }

    /** Частицы вокруг игрока: только в F5, чтобы не закрывать обзор. */
    private static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.isPaused()) return;
        tick++;
        if (mc.options.getPerspective().isFirstPerson()) return;
        if (Module.HELIX.enabled) {
            for (int strand = 0; strand < 2; strand++) {
                for (int k = 0; k < 3; k++) {
                    double h = ((tick + k * 16) % 48) / 48.0;
                    double a = h * Math.PI * 4 + strand * Math.PI;
                    double r = 0.75 - h * 0.25;
                    spawn(mc, Math.cos(a) * r, h * 2.2, Math.sin(a) * r, (float) h, 0.8f, 8);
                }
            }
        }
        if (Module.GALAXY.enabled && tick % 2 == 0) {
            for (int arm = 0; arm < 3; arm++) {
                for (int i = 1; i <= 10; i++) {
                    double r = i * 0.16;
                    double a = tick * 0.08 + arm * Math.PI * 2 / 3 + i * 0.32;
                    spawn(mc, Math.cos(a) * r, 0.08, Math.sin(a) * r, i / 10f, 0.7f, 3);
                }
            }
        }
        if (Module.ORBIT.enabled) {
            for (int i = 0; i < 3; i++) {
                double a = tick * 0.17 + i * Math.PI * 2 / 3;
                double y = 1.0 + Math.sin(a + i * 2.1) * 0.6;
                spawn(mc, Math.cos(a) * 1.1, y, Math.sin(a) * 1.1, i / 2f, 1.4f, 10);
            }
        }
    }

    private static void spawn(MinecraftClient mc, double dx, double dy, double dz, float color, float size, int life) {
        var p = mc.player;
        var particle = mc.particleManager.addParticle(new DustParticleEffect(Config.grad(color) & 0xFFFFFF, size),
                p.getX() + dx, p.getY() + dy, p.getZ() + dz, 0, 0, 0);
        if (particle != null) particle.setMaxAge(life);
    }

    /** Метка на последней ударенной цели: 3 секунды, в конце плавно гаснет. За стенами не видна. */
    private static void mark(DrawContext ctx, MinecraftClient mc, Trajectory.Cam cam, float tp, long now) {
        if (marked == null) return;
        long age = now - markedAt;
        if (age > MARK_MS || !marked.isAlive() || mc.world == null || mc.world.getEntityById(marked.getId()) != marked) {
            marked = null;
            return;
        }
        if (!mc.player.canSee(marked)) return;
        float alpha = Math.min(1f, (MARK_MS - age) / 500f);
        double time = now % 100000L / 1000.0;
        Vec3d base = marked.getLerpedPos(tp);
        if (Module.TARGET_DIAMOND.enabled) diamond(ctx, cam, base.add(0, marked.getHeight() * 0.55, 0), age, time, alpha);
        if (Module.TARGET_WIND.enabled) wind(ctx, cam, base, marked.getWidth(), marked.getHeight(), time, alpha);
    }

    private static void diamond(DrawContext ctx, Trajectory.Cam cam, Vec3d center, long age, double time, float alpha) {
        double[] c = cam.project(center);
        double[] up = cam.project(center.add(0, 0.55, 0));
        if (c == null || up == null) return;
        // Размер зависит от расстояния; в момент удара ромбик «прыгает» внутрь из большого.
        double pop = 1.0 + Math.max(0, 1.0 - age / 220.0) * 0.8;
        double size = Math.max(6, Math.min(60, Math.abs(c[1] - up[1]))) * pop;
        for (int layer = 0; layer < 2; layer++) {
            double r = size * (layer == 0 ? 1.0 : 0.55);
            double turn = time * (layer == 0 ? 2.0 : -3.0);
            double[][] p = new double[4][];
            for (int i = 0; i < 4; i++) {
                double a = turn + i * Math.PI / 2;
                p[i] = new double[]{c[0] + Math.cos(a) * r, c[1] + Math.sin(a) * r};
            }
            int color = Config.grad(layer);
            for (int i = 0; i < 4; i++) {
                double[] q = p[(i + 1) % 4];
                Trajectory.line(ctx, p[i], q, 4f, Ui.fade(color, 0.25f * alpha));
                Trajectory.line(ctx, p[i], q, 1.4f, Ui.fade(color, alpha));
            }
        }
    }

    /** Пять воздушных потоков: дуги поднимаются по спирали, хвост тает. */
    private static void wind(DrawContext ctx, Trajectory.Cam cam, Vec3d base, double width, double height,
                             double time, float alpha) {
        for (int stream = 0; stream < 5; stream++) {
            double rise = (time * 0.55 + stream / 5.0) % 1.0;
            double fadeEdge = Math.sin(rise * Math.PI);
            double radius = width * (0.8 + rise * 0.6);
            double[] prev = null;
            for (int i = 0; i <= 18; i++) {
                double t = i / 18.0;
                double a = time * 7.0 + stream * 2.4 - t * 2.6;
                double y = rise * height + Math.sin(a * 0.5) * 0.12 - t * 0.18;
                double[] cur = cam.project(base.add(Math.cos(a) * radius, y, Math.sin(a) * radius));
                if (prev != null && cur != null) {
                    int color = Ui.mix(0xFFFFFFFF, Config.grad((float) rise), 0.35f);
                    Trajectory.line(ctx, prev, cur, (float) (2.4 * (1 - t) + 0.4),
                            Ui.fade(color, (float) (alpha * fadeEdge * (1 - t) * 0.85)));
                }
                prev = cur;
            }
        }
    }

    /** Кольца на экране: кольцо на цели и волна от удара. Только от первого лица. */
    public static void render(DrawContext ctx, MinecraftClient mc, RenderTickCounter counter) {
        long now = System.currentTimeMillis();
        WAVES.removeIf(w -> now - w.start > WAVE_MS);
        if (mc.player == null || !mc.options.getPerspective().isFirstPerson()) return;
        float tp = counter.getTickProgress(true);
        Trajectory.Cam cam = new Trajectory.Cam(mc, ctx, tp);
        mark(ctx, mc, cam, tp, now);

        if (Module.TARGET_RING.enabled && mc.targetedEntity instanceof LivingEntity target && target.isAlive()) {
            double time = now % 100000L / 1000.0;
            Vec3d base = target.getLerpedPos(tp);
            double radius = target.getWidth() * 0.9;
            // Кольцо ходит вверх и вниз, за ним тянется затухающий след.
            for (int i = 7; i >= 0; i--) {
                double h = (Math.sin((time - i * 0.045) * 3.0) * 0.5 + 0.5) * target.getHeight();
                int color = Config.grad(i / 7f);
                Trajectory.ring(ctx, cam, base.add(0, h, 0), radius, i == 0 ? 2.2f : 1.4f,
                        Ui.fade(color, i == 0 ? 1f : 0.45f - i * 0.05f));
            }
        }
        if (Module.HIT_WAVE.enabled) {
            for (Wave w : WAVES) {
                float t = (now - w.start) / (float) WAVE_MS;
                double grow = 1 - Math.pow(1 - t, 3);
                Trajectory.ring(ctx, cam, w.pos, 0.3 + grow * 1.6, 3f * (1 - t) + 0.5f,
                        Ui.fade(Config.grad(t), 1f - t));
                Trajectory.ring(ctx, cam, w.pos, 0.2 + grow * 1.0, 1f, Ui.fade(0xFFFFFFFF, 0.7f * (1 - t)));
            }
        }
    }
}

package dev.visualclient;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;

/** Визуальные партиклы: видны только на этом клиенте. */
public final class Fx {
    private static boolean ground = true;
    private static net.minecraft.entity.LivingEntity last;
    private static int lastTicks, tick;

    private static void extra(MinecraftClient mc, net.minecraft.client.network.ClientPlayerEntity p) {
        Object[][] list = {
                {Module.FLAME, ParticleTypes.FLAME, 0},
                {Module.SOUL, ParticleTypes.SOUL_FIRE_FLAME, 0},
                {Module.SNOWTRAIL, ParticleTypes.SNOWFLAKE, 0},
                {Module.HEARTS, ParticleTypes.HEART, 2},
                {Module.NOTES, ParticleTypes.NOTE, 1},
                {Module.CHERRY, ParticleTypes.CHERRY_LEAVES, 2},
                {Module.PORTAL_FX, ParticleTypes.PORTAL, 2},
                {Module.ENCHANT_FX, ParticleTypes.ENCHANT, 2},
                {Module.SPARKS, ParticleTypes.ELECTRIC_SPARK, 1},
                {Module.GLOW_FX, ParticleTypes.GLOW, 2},
                {Module.TOTEM_FX, ParticleTypes.TOTEM_OF_UNDYING, 1},
                {Module.CRIT_FX, ParticleTypes.CRIT, 0},
                {Module.CLOUDS, ParticleTypes.CLOUD, 0},
                {Module.SMOKE_FX, ParticleTypes.SMOKE, 0},
                {Module.EMERALD, ParticleTypes.HAPPY_VILLAGER, 0},
                {Module.LAVA_FX, ParticleTypes.LAVA, 2},
                {Module.ASH_FX, ParticleTypes.WHITE_ASH, 2},
                {Module.SCULK, ParticleTypes.SCULK_SOUL, 2},
                {Module.NAUTILUS_FX, ParticleTypes.NAUTILUS, 2},
                {Module.SPORES, ParticleTypes.SPORE_BLOSSOM_AIR, 2},
                {Module.CANDLE, ParticleTypes.SMALL_FLAME, 1},
                {Module.COPPER, ParticleTypes.WAX_OFF, 1},
        };
        for (Object[] f : list) {
            if (!((Module) f[0]).enabled) continue;
            var type = (net.minecraft.particle.ParticleEffect) f[1];
            int shape = (Integer) f[2];
            double a = tick * 0.3;
            if (shape == 0) {
                if (p.getVelocity().horizontalLengthSquared() > 0.005) {
                    mc.particleManager.addParticle(type, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
                }
            } else if (shape == 1) {
                mc.particleManager.addParticle(type, p.getX() + Math.cos(a) * 0.8, p.getY() + 1.6,
                        p.getZ() + Math.sin(a) * 0.8, 0, 0, 0);
            } else if (tick % 4 == 0) {
                mc.particleManager.addParticle(type, p.getX() + (Math.random() - 0.5) * 3,
                        p.getY() + Math.random() * 2.5, p.getZ() + (Math.random() - 0.5) * 3, 0, 0, 0);
            }
        }
    }

    public static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (world.isClient() && entity instanceof net.minecraft.entity.LivingEntity le) {
                last = le;
                lastTicks = 100;
            }
            if (world.isClient() && Module.HIT_FX.enabled) {
                for (int i = 0; i < 20; i++) {
                    mc.particleManager.addParticle(ParticleTypes.END_ROD, entity.getX(), entity.getY() + entity.getHeight() / 2, entity.getZ(),
                            (Math.random() - 0.5) * 0.4, (Math.random() - 0.5) * 0.4, (Math.random() - 0.5) * 0.4);
                }
            }
            return ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.isPaused()) return;
            if (Module.JUMP_CIRCLE.enabled && ground && !p.isOnGround() && p.getVelocity().y > 0) {
                for (int i = 0; i < 36; i++) {
                    double a = i * Math.PI / 18;
                    mc.particleManager.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.1, p.getZ(),
                            Math.cos(a) * 0.18, 0, Math.sin(a) * 0.18);
                }
            }
            ground = p.isOnGround();
            tick++;
            extra(mc, p);
            Season.tick(mc, p, tick);
            double a = tick * 0.35;
            if (Module.HALO.enabled) {
                for (int i = 0; i < 2; i++) {
                    mc.particleManager.addParticle(ParticleTypes.WAX_ON, p.getX() + Math.cos(a + i * Math.PI) * 0.4,
                            p.getY() + p.getHeight() + 0.25, p.getZ() + Math.sin(a + i * Math.PI) * 0.4, 0, 0, 0);
                }
            }
            if (Module.AURA.enabled) {
                mc.particleManager.addParticle(ParticleTypes.END_ROD, p.getX() + Math.cos(a) * 0.9,
                        p.getY() + 1 + Math.sin(a * 0.4) * 0.8, p.getZ() + Math.sin(a) * 0.9, 0, 0, 0);
            }
            if (Module.FIREFLIES.enabled && tick % 3 == 0) {
                mc.particleManager.addParticle(ParticleTypes.WAX_ON, p.getX() + (Math.random() - 0.5) * 12,
                        p.getY() + Math.random() * 4, p.getZ() + (Math.random() - 0.5) * 12, 0, 0.02, 0);
            }
            if (last != null && --lastTicks > 0 && last.isDead()) {
                if (Module.KILL_FX.enabled) {
                    for (int i = 0; i < 60; i++) {
                        mc.particleManager.addParticle(ParticleTypes.FIREWORK, last.getX(), last.getY() + 1, last.getZ(),
                                (Math.random() - 0.5) * 0.5, Math.random() * 0.5, (Math.random() - 0.5) * 0.5);
                    }
                }
                last = null;
            }
            if (Module.TRAIL.enabled && p.getVelocity().horizontalLengthSquared() > 0.005) {
                mc.particleManager.addParticle(ParticleTypes.WITCH, p.getX(), p.getY() + 0.2, p.getZ(), 0, 0, 0);
            }
        });
    }
}

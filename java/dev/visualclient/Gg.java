package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/**
 * Gg: сама наводится на ближайшего игрока в зоне удара и бьёт. Камера не поворачивается:
 * направление уходит на сервер отдельным пакетом, затем сразу отправляется настоящий взгляд.
 * Игроки из белого списка (.wl) пропускаются.
 */
public final class Gg {
    private static int cooldown;

    public static void tick(MinecraftClient mc) {
        if (cooldown > 0) cooldown--;
        if (!Module.GG.enabled || mc.player == null || mc.world == null || mc.interactionManager == null
                || mc.currentScreen != null) return;
        ClientPlayerEntity me = mc.player;
        ClientPlayNetworkHandler net = mc.getNetworkHandler();
        if (net == null || !me.isAlive() || me.isSpectator() || me.hasVehicle()) return;
        if (cooldown > 0 || me.getAttackCooldownProgress(0.5f) < 0.95f) return;

        PlayerEntity target = pick(mc, me);
        if (target == null) return;

        // Точка чуть ниже уровня глаз цели: туда обычно и целится игрок.
        Vec3d aim = new Vec3d(target.getX(), target.getY() + target.getHeight() * 0.75, target.getZ());
        float[] a = Killer.angles(me, aim);
        net.sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(a[0], a[1], me.isOnGround(), me.horizontalCollision));
        mc.interactionManager.attackEntity(me, target);
        me.swingHand(Hand.MAIN_HAND);
        // Возвращаем серверу настоящий взгляд, камера на экране при этом и не менялась.
        net.sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(me.getYaw(), me.getPitch(), me.isOnGround(), me.horizontalCollision));
        cooldown = 2;
    }

    private static PlayerEntity pick(MinecraftClient mc, ClientPlayerEntity me) {
        PlayerEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (!Killer.isTarget(me, p)) continue;
            double d = Crit.reach(me, p);
            if (d <= Crit.REACH && d < bestDist && me.canSee(p)) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }
}

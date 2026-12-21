package dev.visualclient.mixin;

import dev.visualclient.Disco;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
public class DanceMixin {
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V", at = @At("TAIL"))
    private void visualclient$dance(PlayerEntityRenderState state, CallbackInfo ci) {
        var world = MinecraftClient.getInstance().world;
        if (world == null || !(world.getEntityById(state.id) instanceof PlayerEntity p)
                || !Disco.isDancing(p.getName().getString())) return;
        PlayerEntityModel model = (PlayerEntityModel) (Object) this;
        // Один мах длится около 0,95 с: рука проходит перед грудью и уходит вниз в сторону
        double t = (System.currentTimeMillis() % 950) / 950.0 * Math.PI * 2;
        float c = (float) Math.cos(t), n = (float) Math.sin(t);
        model.rightArm.pitch = -0.75f - 0.55f * c;
        model.rightArm.yaw = -0.15f - 0.7f * c;
        model.rightArm.roll = 0.2f + 0.2f * n;
        model.leftArm.pitch = 0.1f * n;
        model.leftArm.yaw = 0f;
        model.leftArm.roll = -0.12f;
        model.body.yaw = -0.18f * c;
        model.head.roll = 0.08f * n;
        model.rightLeg.pitch = -0.2f * Math.max(0f, n);
        model.rightLeg.roll = 0.1f * Math.max(0f, n);
        model.leftLeg.pitch = -0.2f * Math.max(0f, -n);
        model.leftLeg.roll = -0.1f * Math.max(0f, -n);
    }
}

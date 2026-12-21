package dev.visualclient.mixin;

import dev.visualclient.Module;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class AspectMixin {
    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"), require = 0)
    private void visualclient$stretch(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        if (Module.ASPECT.enabled) cir.getReturnValue().scaleLocal(0.8f, 1f, 1f);
    }
}

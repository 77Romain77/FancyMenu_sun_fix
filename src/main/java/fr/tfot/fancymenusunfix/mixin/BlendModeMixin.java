package fr.tfot.fancymenusunfix.mixin;

import com.mojang.blaze3d.shaders.BlendMode;
import fr.tfot.fancymenusunfix.ClientEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlendMode.class)
public abstract class BlendModeMixin {
    @Shadow private static BlendMode lastApplied;
    @Shadow public abstract boolean isOpaque();

    @Inject(method = "apply", at = @At("HEAD"))
    private void tfot$forceBlendState(CallbackInfo ci) {
        if (ClientEvents.shouldForceShaderBlend(isOpaque())) {
            lastApplied = null;
            ClientEvents.countShaderApply();
        }
    }
}

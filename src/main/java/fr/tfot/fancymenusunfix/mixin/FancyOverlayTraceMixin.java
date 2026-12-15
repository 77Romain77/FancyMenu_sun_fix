package fr.tfot.fancymenusunfix.mixin;

import fr.tfot.fancymenusunfix.RenderTrace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "de.keksuccino.fancymenu.util.rendering.ui.screen.ScreenOverlayHandler", remap = false)
public abstract class FancyOverlayTraceMixin {
    @Inject(method = "renderAll", at = @At("HEAD"), require = 0)
    private void tfot$before0(CallbackInfo ci) {
        if (RenderTrace.isActive()) RenderTrace.enter("FM.overlay.renderAll");
    }

    @Inject(method = "renderAll", at = @At("RETURN"), require = 0)
    private void tfot$after0(CallbackInfo ci) {
        if (RenderTrace.isActive()) RenderTrace.exit("FM.overlay.renderAll");
    }

}

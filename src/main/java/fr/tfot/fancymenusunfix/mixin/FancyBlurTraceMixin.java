package fr.tfot.fancymenusunfix.mixin;

import fr.tfot.fancymenusunfix.RenderTrace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "de.keksuccino.fancymenu.util.rendering.GuiBlurPasses", remap = false)
public abstract class FancyBlurTraceMixin {
    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private static void tfot$before0(CallbackInfo ci) {
        if (RenderTrace.isActive()) RenderTrace.enter("FM.blur.render");
    }

    @Inject(method = "render", at = @At("RETURN"), require = 0)
    private static void tfot$after0(CallbackInfo ci) {
        if (RenderTrace.isActive()) RenderTrace.exit("FM.blur.render");
    }

    @Inject(method = "releaseIfIdle", at = @At("HEAD"), require = 0)
    private static void tfot$before1(CallbackInfo ci) {
        if (RenderTrace.isActive()) RenderTrace.enter("FM.blur.releaseIfIdle");
    }

    @Inject(method = "releaseIfIdle", at = @At("RETURN"), require = 0)
    private static void tfot$after1(CallbackInfo ci) {
        if (RenderTrace.isActive()) RenderTrace.exit("FM.blur.releaseIfIdle");
    }

}

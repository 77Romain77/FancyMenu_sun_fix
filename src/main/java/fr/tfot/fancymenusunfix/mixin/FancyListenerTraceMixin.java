package fr.tfot.fancymenusunfix.mixin;

import fr.tfot.fancymenusunfix.RenderTrace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "de.keksuccino.fancymenu.util.event.acara.EventHandler$ListenerContainer", remap = false)
public abstract class FancyListenerTraceMixin {
    @Shadow protected String listenerParentClassName;
    @Shadow protected String listenerMethodName;

    private String tfot$label(Object event) {
        return "FM.listener " + event.getClass().getName() + " " + listenerParentClassName + "#" + listenerMethodName;
    }

    @Inject(method = "notifyListener", at = @At("HEAD"), require = 0)
    private void tfot$beforeListener(@Coerce Object event, CallbackInfo ci) {
        if (RenderTrace.isActive()) RenderTrace.enter(tfot$label(event));
    }

    @Inject(method = "notifyListener", at = @At("RETURN"), require = 0)
    private void tfot$afterListener(@Coerce Object event, CallbackInfo ci) {
        if (RenderTrace.isActive()) RenderTrace.exit(tfot$label(event));
    }
}

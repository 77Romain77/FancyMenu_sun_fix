package fr.tfot.fancymenusunfix.mixin;

import fr.tfot.fancymenusunfix.RenderTrace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

@Mixin(value = Screen.class, priority = 900)
public abstract class ScreenTraceMixin {
    @Inject(method = "renderWithTooltip", at = @At("HEAD"))
    private void tfot$before(GuiGraphics graphics, int x, int y, float partial, CallbackInfo ci) {
        if (RenderTrace.isActive()) RenderTrace.enter("MC.screen " + this.getClass().getName());
    }

    @Inject(method = "renderWithTooltip", at = @At("RETURN"))
    private void tfot$after(GuiGraphics graphics, int x, int y, float partial, CallbackInfo ci) {
        if (RenderTrace.isActive()) RenderTrace.exit("MC.screen " + this.getClass().getName());
    }
}

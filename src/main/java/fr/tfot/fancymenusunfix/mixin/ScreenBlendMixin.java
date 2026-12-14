package fr.tfot.fancymenusunfix.mixin;

import fr.tfot.fancymenusunfix.ClientEvents;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Screen.class, priority = 900)
public abstract class ScreenBlendMixin {
    @Inject(method = "renderWithTooltip", at = @At("HEAD"))
    private void tfot$beginBlendScope(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ClientEvents.beginScreenBlend((Screen) (Object) this);
    }

    @Inject(method = "renderWithTooltip", at = @At("RETURN"))
    private void tfot$endBlendScope(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ClientEvents.endScreenBlend((Screen) (Object) this);
    }
}

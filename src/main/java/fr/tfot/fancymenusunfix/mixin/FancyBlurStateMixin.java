package fr.tfot.fancymenusunfix.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import fr.tfot.fancymenusunfix.BlurStateGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * The same target and callback-only signature were validated by the trace build
 * on FancyMenu 3.11.2. Snapshot after GuiGraphics.flush(), before the blur
 * changes GL state. Restore on every normal return, including early exits.
 */
@Pseudo
@Mixin(targets = "de.keksuccino.fancymenu.util.rendering.GuiBlurPasses", remap = false)
public abstract class FancyBlurStateMixin {
    @Unique
    private static final List<Object> tfot$blurStates = new ArrayList<>(2);

    @Inject(method = "render", at = @At("HEAD"), require = 1)
    private static void tfot$captureBlurState(CallbackInfo ci) {
        if (!RenderSystem.isOnRenderThread()) return;
        // A null marker keeps nested calls balanced if capture fails.
        tfot$blurStates.add(BlurStateGuard.capture());
    }

    @Inject(method = "render", at = @At("RETURN"), require = 1)
    private static void tfot$restoreBlurState(CallbackInfo ci) {
        if (!RenderSystem.isOnRenderThread() || tfot$blurStates.isEmpty()) return;
        Object state = tfot$blurStates.remove(tfot$blurStates.size() - 1);
        BlurStateGuard.restore(state);
    }
}

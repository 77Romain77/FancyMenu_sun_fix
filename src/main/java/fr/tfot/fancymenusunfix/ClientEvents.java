package fr.tfot.fancymenusunfix;

import com.mojang.blaze3d.shaders.BlendMode;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;

@Mod.EventBusSubscriber(modid = FancyMenuSunFix.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientEvents {
    private static Field lastAppliedField;
    private static boolean cacheLookupAttempted;

    private ClientEvents() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenRendered(ScreenEvent.Render.Post event) {
        // Preserve the CACHE_ONLY behavior validated in 0.1.1.
        if (Minecraft.getInstance().level == null || !RenderSystem.isOnRenderThread()
                || !ModList.get().isLoaded("fancymenu")) {
            return;
        }

        Field field = blendCacheField();
        if (field == null) {
            return;
        }

        try {
            // Let Minecraft reapply the correct blend mode on the next draw.
            field.set(null, null);
        } catch (IllegalAccessException | RuntimeException exception) {
            // Fail safely once rather than retrying a broken reflective write every frame.
            lastAppliedField = null;
            warnCache(exception);
        }
    }

    private static Field blendCacheField() {
        if (!cacheLookupAttempted) {
            cacheLookupAttempted = true;
            try {
                lastAppliedField = ObfuscationReflectionHelper.findField(BlendMode.class, "f_85499_");
            } catch (RuntimeException exception) {
                warnCache(exception);
            }
        }
        return lastAppliedField;
    }

    private static void warnCache(Exception exception) {
        FancyMenuSunFix.LOGGER.warn("[FancyMenu Sun Fix] Cannot access BlendMode.lastApplied; cache fix unavailable", exception);
    }
}

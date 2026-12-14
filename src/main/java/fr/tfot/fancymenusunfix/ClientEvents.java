package fr.tfot.fancymenusunfix;

import com.mojang.blaze3d.shaders.BlendMode;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;

import java.lang.reflect.Field;
import java.util.Arrays;

@Mod.EventBusSubscriber(modid = FancyMenuSunFix.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientEvents {
    private static ClientLevel pendingLevel;
    private static Field lastAppliedField;
    private static boolean cacheLookupAttempted;
    private static boolean cacheWarningLogged;

    private ClientEvents() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (!(event.getNewScreen() instanceof PauseScreen)
                || !ModList.get().isLoaded("fancymenu")
                || FixConfig.MODE.get() == FixConfig.Mode.OFF
                || !FixConfig.DIAGNOSTICS.get()) {
            return;
        }
        if (Minecraft.getInstance().level != null && RenderSystem.isOnRenderThread()) {
            logState("before-pause");
        }
    }

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        if (!(event.getScreen() instanceof PauseScreen)) {
            return;
        }
        if (!ModList.get().isLoaded("fancymenu") || FixConfig.MODE.get() == FixConfig.Mode.OFF) {
            return;
        }
        // Do not change GL state while another screen may still be rendering.
        pendingLevel = Minecraft.getInstance().level;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        // Normal gameplay: just a null check. No GL calls, allocations or reflection.
        if (pendingLevel == null || event.phase != TickEvent.Phase.START) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != pendingLevel) {
            pendingLevel = null;
            return;
        }
        if (minecraft.screen != null || !RenderSystem.isOnRenderThread()) {
            return;
        }
        pendingLevel = null; // one shot per return to gameplay

        FixConfig.Mode mode = FixConfig.MODE.get();
        if (mode == FixConfig.Mode.OFF) {
            return;
        }
        boolean diagnostics = FixConfig.DIAGNOSTICS.get();
        if (diagnostics) {
            logState("after-pause/before-fix (" + mode + ")");
        }
        if (mode == FixConfig.Mode.BLEND_RESET || mode == FixConfig.Mode.BLEND_AND_COLOR_RESET) {
            // Use RenderSystem rather than raw GL writes to keep GlStateManager's cache
            // consistent. Force a transition in case another mod bypassed that cache.
            RenderSystem.enableBlend();
            RenderSystem.disableBlend();
            RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
            RenderSystem.blendFuncSeparate(GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE, GL11.GL_ZERO);
            RenderSystem.defaultBlendFunc();
        }
        if (mode == FixConfig.Mode.BLEND_AND_COLOR_RESET) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        if (mode != FixConfig.Mode.DIAGNOSTIC_ONLY) {
            invalidateBlendCache();
        }
        if (diagnostics) {
            logState("after-fix (" + mode + ")");
        }
    }

    private static Field blendCacheField() {
        if (!cacheLookupAttempted) {
            cacheLookupAttempted = true;
            try {
                // Forge remaps the SRG field name in the development environment.
                lastAppliedField = ObfuscationReflectionHelper.findField(BlendMode.class, "f_85499_");
            } catch (RuntimeException exception) {
                warnCache(exception);
            }
        }
        return lastAppliedField;
    }

    private static void invalidateBlendCache() {
        Field field = blendCacheField();
        if (field == null) {
            return;
        }
        try {
            field.set(null, null);
        } catch (IllegalAccessException | RuntimeException exception) {
            warnCache(exception);
        }
    }

    private static void warnCache(Exception exception) {
        if (!cacheWarningLogged) {
            cacheWarningLogged = true;
            FancyMenuSunFix.LOGGER.warn("[FancyMenu Sun Fix] Cannot access BlendMode.lastApplied; cache fix unavailable", exception);
        }
    }

    private static String describeBlendCache() {
        Field field = blendCacheField();
        if (field == null) {
            return "unavailable";
        }
        try {
            BlendMode cached = (BlendMode) field.get(null);
            if (cached == null) {
                return "null";
            }
            return "opaque=" + cached.isOpaque() + ",hash=" + cached.hashCode();
        } catch (IllegalAccessException | RuntimeException exception) {
            warnCache(exception);
            return "unavailable";
        }
    }

    private static void logState(String phase) {
        // Diagnostic reads occur only at pause transitions, never each frame.
        FancyMenuSunFix.LOGGER.info(
                "[FancyMenu Sun Fix] {} blend={} eqRgb=0x{} eqAlpha=0x{} rgb=0x{}/0x{} alpha=0x{}/0x{} depthTest={} depthWrite={} shaderColor={} cache={}",
                phase,
                GL11.glIsEnabled(GL11.GL_BLEND),
                hex(GL20.GL_BLEND_EQUATION_RGB), hex(GL20.GL_BLEND_EQUATION_ALPHA),
                hex(GL14.GL_BLEND_SRC_RGB), hex(GL14.GL_BLEND_DST_RGB),
                hex(GL14.GL_BLEND_SRC_ALPHA), hex(GL14.GL_BLEND_DST_ALPHA),
                GL11.glIsEnabled(GL11.GL_DEPTH_TEST), GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK),
                Arrays.toString(RenderSystem.getShaderColor()), describeBlendCache());
    }

    private static String hex(int parameter) {
        return Integer.toHexString(GL11.glGetInteger(parameter));
    }
}

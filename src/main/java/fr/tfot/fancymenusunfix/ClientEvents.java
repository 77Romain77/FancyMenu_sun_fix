package fr.tfot.fancymenusunfix;

import com.mojang.blaze3d.shaders.BlendMode;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.Arrays;

@Mod.EventBusSubscriber(modid = FancyMenuSunFix.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientEvents {
    private static Field lastAppliedField;
    private static boolean cacheLookupAttempted;
    private static boolean diagnosticsLogged;

    private ClientEvents() {}

    private static boolean isCurrentWorldScreen(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.screen == screen && RenderSystem.isOnRenderThread()
                && ModList.get().isLoaded("fancymenu");
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        diagnosticsLogged = false;
    }

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        diagnosticsLogged = false;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScreenPre(ScreenEvent.Render.Pre event) {
        if (isCurrentWorldScreen(event.getScreen()) && TestConfig.MODE.get() == TestConfig.Mode.PRE_POST_CACHE) {
            invalidateBlendCache();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenRendered(ScreenEvent.Render.Post event) {
        if (!isCurrentWorldScreen(event.getScreen())) return;

        TestConfig.Mode mode = TestConfig.MODE.get();
        if (mode == TestConfig.Mode.OFF) return;

        boolean log = TestConfig.DIAGNOSTICS.get() && !diagnosticsLogged;
        if (log) {
            diagnosticsLogged = true;
            logState("before " + mode + " " + event.getScreen().getClass().getName());
        }

        // Match the explicit GUI buffer submission performed by FancyMenu's new blur path.
        if (mode == TestConfig.Mode.FLUSH || mode == TestConfig.Mode.MASKS
                || mode == TestConfig.Mode.FRAMEBUFFER || mode == TestConfig.Mode.FULL_RESET) {
            event.getGuiGraphics().flush();
        }

        if (mode == TestConfig.Mode.FRAMEBUFFER || mode == TestConfig.Mode.FULL_RESET) {
            // Only for the active top-level in-world screen, never a nested PiP screen.
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        }

        if (mode == TestConfig.Mode.MASKS || mode == TestConfig.Mode.FULL_RESET) {
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.depthMask(true);
            RenderSystem.disableScissor();
        }

        if (mode == TestConfig.Mode.FULL_RESET) {
            // Mirror the relevant end state of the visible FancyMenu blur pass without drawing a blur.
            RenderSystem.disableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.blendEquation(GL14.GL_FUNC_ADD);
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }

        invalidateBlendCache();
        if (log) logState("after " + mode);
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

    private static void invalidateBlendCache() {
        Field field = blendCacheField();
        if (field == null) return;
        try {
            field.set(null, null);
        } catch (IllegalAccessException | RuntimeException exception) {
            lastAppliedField = null;
            warnCache(exception);
        }
    }

    private static void warnCache(Exception exception) {
        FancyMenuSunFix.LOGGER.warn("[FancyMenu Sun Fix] Cannot access BlendMode.lastApplied; cache fix unavailable", exception);
    }

    private static void logState(String phase) {
        int[] viewport = new int[4];
        int[] scissor = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, scissor);
        String colorMask;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer mask = stack.malloc(4);
            GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, mask);
            colorMask = "" + mask.get(0) + mask.get(1) + mask.get(2) + mask.get(3);
        }
        FancyMenuSunFix.LOGGER.info(
            "[FancyMenu Sun Fix] {} drawFbo={} readFbo={} viewport={} scissorEnabled={} scissor={} colorMask={} depthTest={} depthWrite={} depthFunc=0x{} blend={} rgb=0x{}/0x{} alpha=0x{}/0x{} shaderColor={}",
            phase, GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING), GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING),
            Arrays.toString(viewport), GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), Arrays.toString(scissor), colorMask,
            GL11.glIsEnabled(GL11.GL_DEPTH_TEST), GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK), hex(GL11.GL_DEPTH_FUNC),
            GL11.glIsEnabled(GL11.GL_BLEND), hex(GL14.GL_BLEND_SRC_RGB), hex(GL14.GL_BLEND_DST_RGB),
            hex(GL14.GL_BLEND_SRC_ALPHA), hex(GL14.GL_BLEND_DST_ALPHA), Arrays.toString(RenderSystem.getShaderColor()));
    }

    private static String hex(int parameter) {
        return Integer.toHexString(GL11.glGetInteger(parameter));
    }
}

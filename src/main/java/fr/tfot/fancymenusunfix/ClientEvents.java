package fr.tfot.fancymenusunfix;

import com.mojang.blaze3d.shaders.BlendMode;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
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
    private static int previousHover = -1;
    private static int hoverSamples;
    private static boolean previousWorldScreen;
    private static boolean boundaryFrame;
    private static boolean forceShaderBlend;
    private static boolean nonOpaqueOnly;
    private static boolean screenBlendActive;
    private static Screen scopedScreen;
    private static boolean scopeLogged;
    private static int scopedApplyCount;
    private static boolean frameDiagnosticLogged;
    private static int shaderApplyCount;
    private static final Component PROBE_TEXT = Component.literal("TFOT");

    private ClientEvents() {}

    private static boolean isCurrentWorldScreen(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.screen == screen && RenderSystem.isOnRenderThread()
                && ModList.get().isLoaded("fancymenu");
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        diagnosticsLogged = false;
        previousHover = -1;
        hoverSamples = 0;
        frameDiagnosticLogged = false;
        scopeLogged = false;
    }

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        diagnosticsLogged = false;
        previousHover = -1;
        hoverSamples = 0;
        frameDiagnosticLogged = false;
        scopeLogged = false;
    }

    // The mixin reads this cheap flag, never config or GL state, on the hot path.
    public static boolean shouldForceShaderBlend(boolean opaque) {
        return screenBlendActive || (forceShaderBlend && (!nonOpaqueOnly || !opaque));
    }

    public static void beginScreenBlend(Screen screen) {
        if (!isCurrentWorldScreen(screen) || TestConfig.MODE.get() != TestConfig.Mode.SCREEN_SHADER_BLEND) return;
        if (scopedScreen != null) return;
        scopedScreen = screen;
        scopedApplyCount = 0;
        screenBlendActive = true;
        invalidateBlendCache();
    }

    public static void endScreenBlend(Screen screen) {
        if (scopedScreen != screen) return;
        screenBlendActive = false;
        scopedScreen = null;
        invalidateBlendCache();
        if (TestConfig.DIAGNOSTICS.get() && !scopeLogged) {
            scopeLogged = true;
            FancyMenuSunFix.LOGGER.info("[FancyMenu Sun Fix] screen-only mode={} screen={} shaderApplyCount={}",
                    TestConfig.MODE.get(), screen.getClass().getName(), scopedApplyCount);
        }
    }

    public static void countShaderApply() {
        shaderApplyCount++;
        if (screenBlendActive) scopedApplyCount++;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            forceShaderBlend = false;
            nonOpaqueOnly = false;
            screenBlendActive = false;
            scopedScreen = null;
            boundaryFrame = false;
            Minecraft mc = Minecraft.getInstance();
            boolean worldScreen = mc.level != null && mc.screen != null;
            boolean relevant = mc.level != null && (worldScreen || previousWorldScreen);
            previousWorldScreen = worldScreen;
            if (!relevant || !RenderSystem.isOnRenderThread() || !ModList.get().isLoaded("fancymenu")) return;
            TestConfig.Mode mode = TestConfig.MODE.get();
            if (mode != TestConfig.Mode.FRAME_BOUNDARY && mode != TestConfig.Mode.SHADER_BLEND
                    && mode != TestConfig.Mode.NON_OPAQUE_BLEND) return;
            boundaryFrame = true;
            forceShaderBlend = mode == TestConfig.Mode.SHADER_BLEND || mode == TestConfig.Mode.NON_OPAQUE_BLEND;
            nonOpaqueOnly = mode == TestConfig.Mode.NON_OPAQUE_BLEND;
            shaderApplyCount = 0;
            invalidateBlendCache();
        } else {
            if (boundaryFrame) {
                invalidateBlendCache();
                if (TestConfig.DIAGNOSTICS.get() && !frameDiagnosticLogged) {
                    frameDiagnosticLogged = true;
                    FancyMenuSunFix.LOGGER.info("[FancyMenu Sun Fix] frame mode={} shaderApplyCount={}",
                            TestConfig.MODE.get(), shaderApplyCount);
                }
            }
            forceShaderBlend = false;
            boundaryFrame = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScreenPre(ScreenEvent.Render.Pre event) {
        if (!isCurrentWorldScreen(event.getScreen())) return;
        TestConfig.Mode mode = TestConfig.MODE.get();
        if (mode == TestConfig.Mode.PRE_POST_CACHE || mode == TestConfig.Mode.VERTEX_CACHE) {
            invalidateBlendCache();
        }
        if (mode == TestConfig.Mode.VERTEX_CACHE) BufferUploader.invalidate();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenRendered(ScreenEvent.Render.Post event) {
        if (!isCurrentWorldScreen(event.getScreen())) return;

        TestConfig.Mode mode = TestConfig.MODE.get();
        if (mode == TestConfig.Mode.OFF) return;

        int hover = -1;
        if (TestConfig.DIAGNOSTICS.get() && event.getScreen() instanceof AbstractContainerScreen<?> container) {
            Slot slot = container.getSlotUnderMouse();
            hover = slot == null ? 0 : (slot.hasItem() ? 2 : 1);
        }
        boolean hoverChanged = hover >= 0 && hover != previousHover && hoverSamples < 24;
        previousHover = hover;
        if (hoverChanged) hoverSamples++;
        boolean log = TestConfig.DIAGNOSTICS.get() && (!diagnosticsLogged || hoverChanged);
        String hoverLabel = hover == 2 ? "item" : hover == 1 ? "empty" : hover == 0 ? "outside" : "n/a";
        if (log) {
            diagnosticsLogged = true;
            logState("before " + mode + " " + event.getScreen().getClass().getName() + " hover=" + hoverLabel);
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

        if (mode == TestConfig.Mode.VERTEX_CACHE) {
            BufferUploader.invalidate();
        }
        if (mode == TestConfig.Mode.TOOLTIP_PROBE || mode == TestConfig.Mode.TEXT_PROBE) {
            renderOffscreenProbe(event.getGuiGraphics(), mode);
        }
        invalidateBlendCache();
        if (log) logState("after " + mode + " hover=" + hoverLabel);
    }

    // Test only: exercise the normal GUI draw path without putting pixels on screen.
    private static void renderOffscreenProbe(GuiGraphics graphics, TestConfig.Mode mode) {
        Minecraft mc = Minecraft.getInstance();
        graphics.flush();
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(-2.0 * graphics.guiWidth() - 256, -2.0 * graphics.guiHeight() - 256, 0.0);
            if (mode == TestConfig.Mode.TOOLTIP_PROBE) {
                graphics.renderTooltip(mc.font, PROBE_TEXT, 0, 0);
            } else {
                graphics.drawString(mc.font, ".", 0, 0, 0xFFFFFFFF, false);
            }
            graphics.flush();
        } finally {
            graphics.pose().popPose();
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
            "[FancyMenu Sun Fix] {} drawFbo={} readFbo={} viewport={} scissorEnabled={} scissor={} colorMask={} depthTest={} depthWrite={} depthFunc=0x{} blend={} rgb=0x{}/0x{} alpha=0x{}/0x{} shaderColor={} shader={} program={} vao={} arrayBuffer={} elementBuffer={} activeTexture=0x{} boundTexture={} shaderTexture0={} cull={} blendEq=0x{}/0x{}",
            phase, GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING), GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING),
            Arrays.toString(viewport), GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), Arrays.toString(scissor), colorMask,
            GL11.glIsEnabled(GL11.GL_DEPTH_TEST), GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK), hex(GL11.GL_DEPTH_FUNC),
            GL11.glIsEnabled(GL11.GL_BLEND), hex(GL14.GL_BLEND_SRC_RGB), hex(GL14.GL_BLEND_DST_RGB),
            hex(GL14.GL_BLEND_SRC_ALPHA), hex(GL14.GL_BLEND_DST_ALPHA), Arrays.toString(RenderSystem.getShaderColor()),
            RenderSystem.getShader() == null ? "null" : RenderSystem.getShader().getName(),
            GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM), GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING),
            GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING), GL11.glGetInteger(GL15.GL_ELEMENT_ARRAY_BUFFER_BINDING),
            hex(GL13.GL_ACTIVE_TEXTURE), GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D), RenderSystem.getShaderTexture(0),
            GL11.glIsEnabled(GL11.GL_CULL_FACE), hex(GL20.GL_BLEND_EQUATION_RGB), hex(GL20.GL_BLEND_EQUATION_ALPHA));
    }

    private static String hex(int parameter) {
        return Integer.toHexString(GL11.glGetInteger(parameter));
    }
}

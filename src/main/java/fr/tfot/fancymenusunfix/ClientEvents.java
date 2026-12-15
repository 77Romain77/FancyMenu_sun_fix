package fr.tfot.fancymenusunfix;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = FancyMenuSunFix.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientEvents {
    private static Screen previousScreen;
    private static int samplesForScreen;
    private static int automaticSamples;
    private static long nextSample;
    private static boolean manualRequested;
    private static boolean hadWorld;

    private ClientEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void frameStart(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        RenderTrace.abort();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !RenderSystem.isOnRenderThread() || !ModList.get().isLoaded("fancymenu")) {
            previousScreen = null;
            hadWorld = false;
            manualRequested = false;
            return;
        }
        Screen screen = mc.screen;
        boolean changed = screen != previousScreen;
        boolean closed = hadWorld && previousScreen != null && screen == null;
        previousScreen = screen;
        hadWorld = true;
        long now = System.nanoTime();
        if (changed) {
            samplesForScreen = 0;
            nextSample = now;
        }
        if (manualRequested) {
            manualRequested = false;
            RenderTrace.start(screen, "F8");
        } else if (automaticSamples < 60 && closed) {
            automaticSamples++;
            RenderTrace.start(null, "after-close");
        } else if (automaticSamples < 60 && screen != null && samplesForScreen < 3 && now >= nextSample) {
            samplesForScreen++;
            automaticSamples++;
            nextSample = now + (samplesForScreen == 1 ? 700_000_000L : 1_800_000_000L);
            RenderTrace.start(screen, "automatic-" + samplesForScreen);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void frameEnd(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END) RenderTrace.finish();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void requestCapture(ScreenEvent.KeyPressed.Pre event) {
        if (event.getKeyCode() == GLFW.GLFW_KEY_F8 && Minecraft.getInstance().level != null) {
            manualRequested = true;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void levelStage(RenderLevelStageEvent event) {
        if (!RenderTrace.isActive()) return;
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) RenderTrace.point("forge.afterSky");
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) RenderTrace.point("forge.afterLevel");
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void screenPre(ScreenEvent.Render.Pre event) {
        if (RenderTrace.isActive()) RenderTrace.point("forge.screenPre " + event.getScreen().getClass().getName());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void screenPost(ScreenEvent.Render.Post event) {
        if (RenderTrace.isActive()) RenderTrace.point("forge.screenPost " + event.getScreen().getClass().getName());
    }
}

package fr.tfot.fancymenusunfix;

import com.mojang.blaze3d.shaders.BlendMode;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;

public final class RenderTrace {
    private static final String PREFIX = "[FM Render Trace]";
    private static final int MAX_PAIRS = 140;
    private static final Deque<Scope> SCOPES = new ArrayDeque<>();
    private static final Map<String, Integer> HOOKS = new LinkedHashMap<>();
    private static Field cacheField;
    private static boolean cacheLookupAttempted;
    private static boolean active;
    private static boolean failed;
    private static int sequence;
    private static int pairs;
    private static int omitted;

    private RenderTrace() {}

    public static boolean isActive() {
        return active && RenderSystem.isOnRenderThread();
    }

    public static void start(Screen screen, String reason) {
        if (failed || !RenderSystem.isOnRenderThread()) return;
        SCOPES.clear();
        HOOKS.clear();
        pairs = 0;
        omitted = 0;
        sequence++;
        active = true;
        FancyMenuSunFix.LOGGER.info("{} BEGIN sample={} reason={} screen={} {}", PREFIX, sequence, reason,
                screen == null ? "none" : screen.getClass().getName(), options());
        point("frame.start");
    }

    public static void finish() {
        if (!isActive()) return;
        point("frame.end");
        FancyMenuSunFix.LOGGER.info("{} END sample={} hooks={} omittedPairs={} unclosedScopes={}",
                PREFIX, sequence, HOOKS, omitted, SCOPES.size());
        SCOPES.clear();
        active = false;
    }

    public static void abort() {
        active = false;
        SCOPES.clear();
    }

    public static void point(String label) {
        if (!isActive()) return;
        try {
            FancyMenuSunFix.LOGGER.info("{} sample={} POINT {} {}", PREFIX, sequence, label, snapshot());
        } catch (RuntimeException | LinkageError e) {
            fail(e);
        }
    }

    public static void enter(String label) {
        if (!isActive()) return;
        try {
            HOOKS.merge(label, 1, Integer::sum);
            boolean record = pairs++ < MAX_PAIRS;
            if (!record) omitted++;
            SCOPES.push(new Scope(label, record ? snapshot() : null));
        } catch (RuntimeException | LinkageError e) {
            fail(e);
        }
    }

    public static void exit(String label) {
        if (!isActive()) return;
        try {
            if (SCOPES.isEmpty() || !SCOPES.peek().label().equals(label)) {
                FancyMenuSunFix.LOGGER.warn("{} sample={} unmatched exit {} stackDepth={}", PREFIX, sequence, label, SCOPES.size());
                return;
            }
            Scope scope = SCOPES.pop();
            if (scope.before() == null) return;
            Map<String, String> after = snapshot();
            Map<String, String> diff = new LinkedHashMap<>();
            for (Map.Entry<String, String> value : after.entrySet()) {
                String old = scope.before().get(value.getKey());
                if (!value.getValue().equals(old)) diff.put(value.getKey(), old + " -> " + value.getValue());
            }
            FancyMenuSunFix.LOGGER.info("{} sample={} SCOPE depth={} {} changes={}", PREFIX, sequence,
                    SCOPES.size(), label, diff.isEmpty() ? "none" : diff);
        } catch (RuntimeException | LinkageError e) {
            fail(e);
        }
    }

    private static void fail(Throwable e) {
        if (!failed) FancyMenuSunFix.LOGGER.warn("{} Diagnostic disabled after a read failure", PREFIX, e);
        failed = true;
        abort();
    }

    private static String options() {
        try {
            Class<?> type = Class.forName("de.keksuccino.fancymenu.FancyMenu", false, RenderTrace.class.getClassLoader());
            Object options = type.getMethod("getOptions").invoke(null);
            Map<String, Object> values = new LinkedHashMap<>();
            for (String name : new String[]{"modpackMode", "showCustomizationOverlay", "enableUiBlur", "useMinecraftFont", "seamlessWorldLoading"}) {
                Object option = options.getClass().getField(name).get(options);
                values.put(name, option.getClass().getMethod("getValue").invoke(option));
            }
            return values.toString();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return "options=unavailable(" + e.getClass().getSimpleName() + ")";
        }
    }

    private static String cache() {
        try {
            if (!cacheLookupAttempted) {
                cacheLookupAttempted = true;
                cacheField = ObfuscationReflectionHelper.findField(BlendMode.class, "f_85499_");
            }
            if (cacheField == null) return "unavailable";
            BlendMode mode = (BlendMode) cacheField.get(null);
            return mode == null ? "null" : "opaque=" + mode.isOpaque() + ",hash=" + mode.hashCode()
                    + ",id=" + System.identityHashCode(mode);
        } catch (ReflectiveOperationException | RuntimeException e) {
            cacheField = null;
            return "unavailable";
        }
    }

    private static Map<String, String> snapshot() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("blend", Boolean.toString(GL11.glIsEnabled(GL11.GL_BLEND)));
        m.put("rgb", hex(GL14.GL_BLEND_SRC_RGB) + "/" + hex(GL14.GL_BLEND_DST_RGB));
        m.put("alpha", hex(GL14.GL_BLEND_SRC_ALPHA) + "/" + hex(GL14.GL_BLEND_DST_ALPHA));
        m.put("equation", hex(GL20.GL_BLEND_EQUATION_RGB) + "/" + hex(GL20.GL_BLEND_EQUATION_ALPHA));
        m.put("blendCache", cache());
        m.put("depth", GL11.glIsEnabled(GL11.GL_DEPTH_TEST) + "/" + GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK) + "/" + hex(GL11.GL_DEPTH_FUNC));
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer mask = stack.malloc(4);
            GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, mask);
            m.put("colorMask", "" + mask.get(0) + mask.get(1) + mask.get(2) + mask.get(3));
        }
        m.put("fbo", GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING) + "/" + GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING));
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        m.put("viewport", Arrays.toString(viewport));
        boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        int[] box = new int[4];
        if (scissor) GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, box);
        m.put("scissor", scissor ? Arrays.toString(box) : "off");
        m.put("cull", Boolean.toString(GL11.glIsEnabled(GL11.GL_CULL_FACE)));
        m.put("shaderColor", Arrays.toString(RenderSystem.getShaderColor()));
        m.put("shader", RenderSystem.getShader() == null ? "null" : RenderSystem.getShader().getName());
        m.put("program", Integer.toString(GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM)));
        m.put("texture", hex(GL13.GL_ACTIVE_TEXTURE) + "/" + GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D) + "/" + RenderSystem.getShaderTexture(0));
        m.put("buffers", GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING) + "/" + GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING) + "/" + GL11.glGetInteger(GL15.GL_ELEMENT_ARRAY_BUFFER_BINDING));
        return m;
    }

    private static String hex(int parameter) {
        return "0x" + Integer.toHexString(GL11.glGetInteger(parameter));
    }

    private record Scope(String label, Map<String, String> before) {}
}

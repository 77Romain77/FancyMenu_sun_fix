package fr.tfot.fancymenusunfix;

import com.mojang.blaze3d.systems.RenderSystem;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Reuse FancyMenu's own render-state snapshot. No compile-time dependency on
 * FancyMenu and no independent cache invalidation or GL state manipulation.
 * The handles are resolved once, on the first actual blur pass.
 */
public final class BlurStateGuard {
    private static MethodHandle captureHandle;
    private static MethodHandle restoreHandle;
    private static boolean initialized;
    private static boolean disabled;
    private static boolean reported;

    private BlurStateGuard() {}

    private static void initialize() throws ReflectiveOperationException {
        ClassLoader loader = BlurStateGuard.class.getClassLoader();
        Class<?> utils = Class.forName("de.keksuccino.fancymenu.util.rendering.RenderingUtils", false, loader);
        Class<?> snapshot = Class.forName(utils.getName() + "$RenderStateSnapshot", false, loader);
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        MethodHandle capture = lookup.findStatic(utils, "captureRenderState", MethodType.methodType(snapshot));
        MethodHandle restore = lookup.findVirtual(snapshot, "restore", MethodType.methodType(void.class));
        captureHandle = capture.asType(MethodType.methodType(Object.class));
        restoreHandle = restore.asType(MethodType.methodType(void.class, Object.class));
        initialized = true;
    }

    public static Object capture() {
        if (disabled || !RenderSystem.isOnRenderThread()) return null;
        try {
            if (!initialized) initialize();
            return (Object) captureHandle.invokeExact();
        } catch (Throwable failure) {
            handleFailure("capture", failure);
            return null;
        }
    }

    public static void restore(Object snapshot) {
        if (snapshot == null) return;
        try {
            restoreHandle.invokeExact(snapshot);
            if (!reported) {
                reported = true;
                FancyMenuSunFix.LOGGER.info("[FancyMenu Sun Fix] Scoped blur state restoration active (FancyMenu RenderStateSnapshot).");
            }
        } catch (Throwable failure) {
            handleFailure("restore", failure);
        }
    }

    private static void handleFailure(String phase, Throwable failure) {
        // Do not swallow VM-level errors.
        if (failure instanceof VirtualMachineError fatal) throw fatal;
        if (failure instanceof ThreadDeath fatal) throw fatal;
        if (!disabled) {
            disabled = true;
            FancyMenuSunFix.LOGGER.error("[FancyMenu Sun Fix] Could not {} FancyMenu blur state; guard disabled for this session.", phase, failure);
        }
    }
}

# FancyMenu Sun Fix - scoped blur restoration

Version 1.0.1-test.5. Minecraft 1.20.1 / Forge 47.4.x. Client only.
Test target: FancyMenu 3.11.2, source commit c9099f6075fb3c0593af9f700e27b6ffd90f5fc5.

## Why this change

The read-only diagnostic build reproduced black squares around the sun when the Escape menu background blur was enabled in TFOT, with modpack mode enabled and external shader packs disabled. Disabling only that background blur removed the observed issue. Traces showed that GuiBlurPasses.render changes blend enablement, the cached BlendMode, depth state and the selected shader. The previous global cache resets also introduced rendering regressions, so none of them are retained.

## Implementation

A single pseudo mixin targets FancyMenu's GuiBlurPasses.render, using the same HEAD/RETURN callback signatures validated by the diagnostic build. GuiBlurRenderer has already flushed the GUI before this call. On entry, capture the existing FancyMenu RenderingUtils.RenderStateSnapshot. On normal return, call its restore method. The snapshot restores the actual blend state and the saved BlendMode cache together, plus the other state covered by FancyMenu's own snapshot. No independent BlendMode writes, extra draws, shader modifications, Forge render event subscribers or config are present. Cached method handles avoid a hard compile-time dependency on FancyMenu.

The guard runs only for actual FancyMenu blur pass calls (including tint-only composites), not per world frame or per shader. It has the cost of FancyMenu's existing snapshot, including GL reads and texture-unit state capture. No benchmark or in-game fix validation has been performed. The snapshot has the same coverage limitations as FancyMenu's original helper, and HEAD/RETURN does not restore if the blur method exits by throwing. This is a targeted test build, not a production release.

If snapshot lookup or invocation fails, the guard logs an error and stops capturing for the session. If the target method signature changes, the required injection is intended to fail rather than silently claim compatibility. Only 3.11.2 is the current validation target.

## Test

Replace any earlier FancyMenu_sun_fix JAR with this one. No config file is necessary.
Enable the Escape menu background blur again. Set modpack_mode=true, keep enable_ui_blur=false, use_minecraft_font=false, and external shader packs off. Open Escape, close it, open chat and inventory, hover items and check sun/moon, shadows and black bands. Confirm that the blur itself remains visually correct. Then test with shaders and admin overlay enabled as appropriate.

The first successful restoration logs: [FancyMenu Sun Fix] Scoped blur state restoration active (FancyMenu RenderStateSnapshot).

The previous diagnostic and experimental branches remain unchanged.

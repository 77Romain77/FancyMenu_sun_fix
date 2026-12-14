# FancyMenu Sun Fix - GUI state experiment

This branch is experimental. Main remains at 1.0.0. The previous CACHE_ONLY workaround fixes the sun/moon but black bands remain during pause, chat and empty-slot hover.

Install only on a test client. Remove all previous versions of this mod. Keep the affected FancyMenu version, modpack mode enabled, UI blur and shader packs disabled. No need to remove other mods.

Configuration: `config/fancymenu_sun_fix-test-client.toml`.

```toml
[fix]
    mode = "FULL_RESET"
    diagnostics = true
```

All active modes retain blend cache invalidation after rendering the current in-world screen.

- FULL_RESET: flush, bind the main framebuffer, restore masks/scissor, blend/depth/shader color.
- FLUSH: flush GUI buffers before cache invalidation.
- MASKS: FLUSH plus color/depth masks and scissor reset.
- FRAMEBUFFER: FLUSH plus main framebuffer and viewport rebind.
- PRE_POST_CACHE: invalidate the blend cache before and after the screen.
- CACHE_ONLY: reference mode (with current-screen guard).
- OFF: no correction.

Test FULL_RESET first. If it works, isolate the minimum necessary change using FLUSH, MASKS and FRAMEBUFFER. If it does not, try PRE_POST_CACHE and send the log lines tagged [FancyMenu Sun Fix]. Diagnostics are logged once per screen, not per frame. No GPU readback in normal play; turn diagnostics off when not testing.

This is inspired by the end state and explicit GUI flush in FancyMenu's November 7 blur rewrite (upstream commit 97bd34e1943db6110b44e4e2484ec51d7de2d9b7), not a proven fix. It does not render blur, copy textures or draw additional geometry. Experimental state changes are limited to the active in-world screen and can affect later drawing; test before deployment.

Build: Java 17, Gradle 8.8, `gradle clean build`. GitHub Actions uploads the jar.

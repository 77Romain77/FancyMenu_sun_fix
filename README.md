# FancyMenu Sun Fix - GUI state experiment

This branch is experimental. Main remains at 1.0.0. The previous CACHE_ONLY workaround fixes the sun/moon but black bands remain during pause, chat and empty-slot hover.

Install only on a test client. Remove all previous versions of this mod. Keep the affected FancyMenu version, modpack mode enabled, UI blur and shader packs disabled. No need to remove other mods.

Configuration: `config/fancymenu_sun_fix-test-client.toml`.

```toml
[fix]
    mode = "SCREEN_SHADER_BLEND"
    diagnostics = true
```

All active modes retain blend cache invalidation after rendering the current in-world screen.

- FULL_RESET: flush, bind the main framebuffer, restore masks/scissor, blend/depth/shader color.
- FLUSH: flush GUI buffers before cache invalidation.
- MASKS: FLUSH plus color/depth masks and scissor reset.
- FRAMEBUFFER: FLUSH plus main framebuffer and viewport rebind.
- PRE_POST_CACHE: invalidate the blend cache before and after the screen.
- CACHE_ONLY: reference mode (with current-screen guard).
- VERTEX_CACHE: invalidate BlendMode and BufferUploader caches before and after GUI rendering.
- TOOLTIP_PROBE: render a vanilla component tooltip offscreen, then invalidate the blend cache. Diagnostic only; not a production fix.
- TEXT_PROBE: same experiment with text only (no tooltip background).
- FRAME_BOUNDARY: invalidate BlendMode at render tick START and END, including the first frame after closing a world screen.
- SHADER_BLEND: same boundary behavior, plus a Mixin that clears BlendMode.lastApplied immediately before each apply in relevant frames.
- OFF: no correction.

FULL_RESET and PRE_POST_CACHE did not fix the remaining black bands. Test TOOLTIP_PROBE first because hovering a populated slot removes the artifacts. If it works, try TEXT_PROBE and VERTEX_CACHE to narrow down the relevant operation. If it fails, test VERTEX_CACHE separately. Logs compare outside/empty/item hover transitions (up to 24 per screen), with GL program, VAO, buffer and texture bindings. The original modes remain available. Disable diagnostics outside testing. Offscreen probes add drawing work and are not intended for deployment. Existing config files retain their saved mode; set it explicitly.

This is inspired by the end state and explicit GUI flush in FancyMenu's November 7 blur rewrite (upstream commit 97bd34e1943db6110b44e4e2484ec51d7de2d9b7), not a proven fix. It does not render blur, copy textures or draw additional geometry. Experimental state changes are limited to the active in-world screen and can affect later drawing; test before deployment.

Build: Java 17, Gradle 8.8, `gradle clean build`. GitHub Actions uploads the jar.

## Test 3

TOOLTIP_PROBE and VERTEX_CACHE did not fix the bands. Test SHADER_BLEND first, then FRAME_BOUNDARY if it works to isolate whether the per-apply hook is necessary. A frame diagnostic reports how often the hook ran. These are experiments, not production recommendations: forcing blend application can change rendering that relies on manually set blend state. The mixin takes only a flag branch outside affected frames. No offscreen drawing in either new mode. Main remains untouched.

## Test 4

SHADER_BLEND removed bands but reintroduced sun/item transparency artifacts. FRAME_BOUNDARY retained the sun fix but not the bands. SCREEN_SHADER_BLEND scopes the previous successful per-apply experiment to the active in-world Screen.renderWithTooltip call, preserving the original post-screen cache invalidation and excluding world rendering. NON_OPAQUE_BLEND instead retains the frame-wide experiment but never forcibly invalidates immediately before opaque shader modes. Both are experimental; neither has been validated in game. The screen hook resets at frame boundaries as a fallback. No extra geometry or tooltip rendering in the new modes. Test SCREEN_SHADER_BLEND first; if bands persist, test NON_OPAQUE_BLEND. Existing configs need an explicit mode update.

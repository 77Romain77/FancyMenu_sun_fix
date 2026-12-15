# FancyMenu Sun Fix

Client-side compatibility fix for FancyMenu's GUI blur on Minecraft 1.20.1 (Forge).

## Installation

- Validated with FancyMenu 3.11.2, Forge 47.4.20 and the TFOT modpack, with and without shader packs.
- Download `FancyMenu_sun_fix-1.0.1.jar` from [GitHub Actions](https://github.com/77Romain77/FancyMenu_sun_fix/actions).
- Place the JAR in the client mods folder and remove any previous version of this addon.
- No configuration or server-side installation is required. Old `fancymenu_sun_fix-client.toml` and `fancymenu_sun_fix-test-client.toml` files are no longer used and can be removed.

## Problem and solution

The TFOT modpack exhibited black squares around the sun and moon after opening a FancyMenu pause screen with background blur enabled, particularly in modpack mode. Disabling the background blur removed the observed issue. The regression was reproduced after the FancyMenu 3.10.0 blur rewrite; traces on 3.11.2 identified changes to blend state, the cached BlendMode, depth state and the selected shader across `GuiBlurPasses.render()`.

The fix uses one targeted Mixin to capture FancyMenu's existing `RenderingUtils.RenderStateSnapshot` immediately before `GuiBlurPasses.render()` and restore it on every normal return. The new blur pipeline remains unchanged, while the actual blend state and saved BlendMode cache are restored together with the other state covered by FancyMenu's snapshot. Cached method handles avoid a hard compile-time dependency on FancyMenu.

No global blend-cache invalidation, shader overrides, artificial draws, render-event subscribers or experimental configuration modes remain. The implementation is identical to the validated 1.0.1-test.5 build.

Upstream reference: [GUI blur rewrite](https://github.com/Keksuccino/FancyMenu/commit/97bd34e1943db6110b44e4e2484ec51d7de2d9b7).

## Performance and compatibility

The guard executes only when FancyMenu invokes its blur/composite pass, including tint-only composites. It does not run on normal world frames without such a pass. State capture includes OpenGL reads and texture-unit state capture; the overhead during blur rendering has not been benchmarked.

The implementation relies on the state coverage of FancyMenu's own snapshot. HEAD/RETURN hooks do not restore state if the target throws. If snapshot lookup or invocation fails, the guard logs an error and disables further captures for that session. A changed target method may cause the required injection to fail. Compatibility with FancyMenu versions other than 3.11.2 is not established; revalidate after upstream updates.

The first successful restoration logs once:

```text
[FancyMenu Sun Fix] Scoped blur state restoration active (FancyMenu RenderStateSnapshot).
```

Remove the addon when an upstream fix has been confirmed on your modpack.

## Building

Java 17, Gradle 8.8 and ForgeGradle 6:

```sh
gradle --no-daemon clean build
```

The reobfuscated JAR is produced in `build/libs/`.

## Changelog

### 1.0.1

- Replace the previous global blend-cache workaround with scoped restoration around FancyMenu's blur renderer.
- Preserve FancyMenu's existing blur algorithm and user settings.
- Remove experimental diagnostic code and configuration modes from the stable build.
- Validated visually in TFOT with shader packs enabled and disabled.

### 1.0.0

- Initial workaround for the celestial rendering issue, superseded by 1.0.1.

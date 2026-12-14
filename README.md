# FancyMenu Sun Fix

Experimental TFOT client-only compatibility mod for Minecraft 1.20.1 / Forge 47 / Java 17.

## Problem

With FancyMenu 3.10.0 and later, opening the pause menu in the TFOT modpack can leave a black square around the sun and moon and dark item rendering. FancyMenu 3.9.14 works. The inventory, active shader packs, or the visible FancyMenu customization bar with UI blur can hide the problem. Modpack mode makes the blur workaround ineffective.

Version 0.1.0 restored rendering on closing PauseScreen, including in CACHE_ONLY mode. Version 0.1.1 extends cache invalidation to the end of every in-world screen render. The exact upstream call responsible is not yet confirmed.

## Installation and test

1. Download the reobfuscated JAR from the GitHub Actions build artifact (or build it locally).
2. Put it in the affected **client** mods folder. No server installation is needed.
3. Keep FancyMenu in modpack mode, disable UI blur and shader packs, enter a world and open/close Escape.
4. Check the sun, moon and items while the menu is still open, then after closing it. Test other screens and repeat with shaders enabled.
5. If the bug remains, send the lines containing `[FancyMenu Sun Fix]` from `logs/latest.log`.

FancyMenu itself is not bundled. The mod is inert if FancyMenu is absent. Use only on affected FancyMenu versions; there is no version gate because Forge metadata may not reliably identify the exact FancyMenu release.

## Configuration

`config/fancymenu_sun_fix-client.toml`, generated on first client launch:

```toml
[fix]
    mode = "CACHE_ONLY"
    diagnostics = false
```

- `OFF`: disable the workaround.
- `DIAGNOSTIC_ONLY`: record state without correcting it, useful for baseline logs.
- `CACHE_ONLY` (default): invalidate only Minecraft's cached BlendMode.
- `BLEND_RESET`: normalize blending and invalidate the BlendMode cache.
- `BLEND_AND_COLOR_RESET`: additionally restore white shader color if necessary.

Existing configs keep their values; set CACHE_ONLY explicitly when upgrading. Enable diagnostics for testing if needed. Other reset modes remain experimental and perform additional OpenGL changes after each screen render.

## Performance / scope

Uses Forge ScreenEvent.Render.Post with LOWEST priority rather than Mixins. No render-tick handler or OpenGL calls in normal gameplay. In CACHE_ONLY mode the only correction is a cached reflective field write after each rendered in-world screen frame, allowing the next world render to reapply blending. Diagnostic GL reads are limited to the first render of each screen. A frame already drawn cannot be repaired retroactively. Later rendering by other mods may still change state.

Compatibility with Oculus, Embeddium and the full TFOT modpack must be verified in-game. Remove this mod once the upstream problem is fixed.

## Build

Java 17, Gradle 8.8:

```sh
gradle clean build
```

The JAR is in `build/libs/`. The GitHub Actions workflow builds and uploads the reobfuscated JAR. No third-party FancyMenu code is bundled.

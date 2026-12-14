# FancyMenu Sun Fix

Experimental TFOT client-only compatibility mod for Minecraft 1.20.1 / Forge 47 / Java 17.

## Problem

With FancyMenu 3.10.0 and later, opening the pause menu in the TFOT modpack can leave a black square around the sun and moon and dark item rendering. FancyMenu 3.9.14 works. The inventory, active shader packs, or the visible FancyMenu customization bar with UI blur can hide the problem. Modpack mode makes the blur workaround ineffective.

The exact underlying cause is not yet confirmed. This is a targeted experiment, not an upstream fix.

## Installation and test

1. Download the reobfuscated JAR from the GitHub Actions build artifact (or build it locally).
2. Put it in the affected **client** mods folder. No server installation is needed.
3. Keep FancyMenu in modpack mode, disable UI blur and shader packs, enter a world and open/close Escape.
4. Check the sun, moon and items. Test again with shaders and inventory open/close.
5. If the bug remains, send the lines containing `[FancyMenu Sun Fix]` from `logs/latest.log`.

FancyMenu itself is not bundled. The mod is inert if FancyMenu is absent. Use only on affected FancyMenu versions; there is no version gate because Forge metadata may not reliably identify the exact FancyMenu release.

## Configuration

`config/fancymenu_sun_fix-client.toml`, generated on first client launch:

```toml
[fix]
    mode = "BLEND_RESET"
    diagnostics = true
```

- `OFF`: disable the workaround.
- `DIAGNOSTIC_ONLY`: record state without correcting it, useful for baseline logs.
- `CACHE_ONLY`: invalidate only Minecraft's cached BlendMode.
- `BLEND_RESET` (default): normalize blending and invalidate the BlendMode cache.
- `BLEND_AND_COLOR_RESET`: additionally restore white shader color if necessary.

Change one mode at a time, restart the client and repeat the same test. If the fix succeeds, try CACHE_ONLY to isolate the minimum necessary change, then disable diagnostics for distribution.

## Performance / scope

Uses Forge client events rather than Mixins. The regular render-tick handler immediately returns unless a pause menu has closed. No continuous OpenGL state polling, network packets, or world rendering hooks. Diagnostic GL reads occur only at pause transitions. The experimental fix runs once on the next gameplay frame, not during the menu's render pass. It does not repair rendering while the pause menu is still open.

Compatibility with Oculus, Embeddium and the full TFOT modpack must be verified in-game. Remove this mod once the upstream problem is fixed.

## Build

Java 17, Gradle 8.8:

```sh
gradle clean build
```

The JAR is in `build/libs/`. The GitHub Actions workflow builds and uploads the reobfuscated JAR. No third-party FancyMenu code is bundled.

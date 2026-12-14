# FancyMenu Sun Fix

Lightweight client-side compatibility workaround for Minecraft 1.20.1 / Forge 47 / Java 17+.

## Problem

With FancyMenu 3.10.0 and later, opening the pause menu in the TFOT modpack can leave a black square around the sun and moon and dark item rendering. FancyMenu 3.9.14 works. The inventory, active shader packs, or the visible FancyMenu customization bar with UI blur can hide the problem. Modpack mode makes the blur workaround ineffective.

The CACHE_ONLY mode of 0.1.1 was validated visually in TFOT with FancyMenu 3.11.2. Version 1.0.0 retains that mechanism and removes the experimental modes and diagnostic code. The exact upstream call responsible is not yet confirmed.

## Installation

1. Download the reobfuscated JAR from the GitHub Actions build artifact (or build it locally).
2. Replace any previous FancyMenu Sun Fix JAR in the **client** mods folder. No server installation is needed.
3. No configuration is required. The old `config/fancymenu_sun_fix-client.toml` is no longer read and may be deleted manually.

FancyMenu is not bundled. The fix is inactive without FancyMenu. Install it only on affected versions; remove it once the upstream problem is fixed.

## Implementation and performance

A single Forge `ScreenEvent.Render.Post` subscriber at LOWEST priority invalidates Minecraft's `BlendMode.lastApplied` cache after each rendered in-world screen frame. This lets Minecraft reapply blending on the next draw. The field is resolved once using Forge's remapping-aware reflection helper.

No render-tick handler, Mixins, direct OpenGL calls, diagnostic polling, configuration, extra dependencies or networking. There is no correction during normal gameplay without a screen. Minecraft may reapply blending on the following draw; the overhead has not been benchmarked. On reflection failure, the fix becomes inactive and logs one warning.

## Verification

The 0.1.1 mechanism was tested in the TFOT modpack, including the pause menu and creative inventory, with and without shaders. Retest the final 1.0.0 JAR before general deployment. This is a compatibility workaround, not a confirmed upstream source fix.

## Build

Java 17, Gradle 8.8:

```sh
gradle clean build
```

The GitHub Actions workflow builds and uploads the reobfuscated JAR from `build/libs/`.

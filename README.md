# FancyMenu Sun Fix - diagnostic build

Minecraft 1.20.1 / Forge 47.4.x / FancyMenu 3.11.2. Client only.

This branch replaces every earlier workaround with read-only rendering diagnostics. It does not write OpenGL state, invalidate caches, draw tooltips, flush buffers, or override options. There is no configuration file.

## Test

1. Replace the previous FancyMenu_sun_fix JAR (do not keep both). Keep your usual modpack and FancyMenu 3.11.2.
2. With shaders off, enter the world with modpack_mode=true. Open Escape, chat and inventory; leave each open for about three seconds. Close each. Optionally press F8 in an affected screen to request an extra sampled frame.
3. Repeat with modpack_mode=false, keeping other settings unchanged. If changing the mode requires restarting, keep both latest.log files.
4. Send latest.log. Note which screens show sun squares, bands, or black items.

Trace lines begin with [FM Render Trace]. Automatic sampling is limited to 3 frames per screen instance and one frame after closing, with a session cap of 60 automatic frames. F8 can request more. Normal gameplay is not sampled. Each frame has at most 140 paired scopes; the summary reports hook counts, omitted pairs and unclosed scopes. Point snapshots show GL state and the Minecraft blend cache identity/opacity. Scope snapshots report changes, not necessarily incorrect changes. A changed state may be valid. GL reads can synchronize rendering and affect timing, so this is not a production mod.

FancyMenu hooks use pseudo mixins with optional injections so missing targets do not force a crash. Check the END hook summary before interpreting missing observations. The source targets were checked against commit c9099f6075fb3c0593af9f700e27b6ffd90f5fc5. No runtime validation is claimed before actual testing.

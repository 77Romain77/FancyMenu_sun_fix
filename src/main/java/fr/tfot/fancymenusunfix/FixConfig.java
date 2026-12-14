package fr.tfot.fancymenusunfix;

import net.minecraftforge.common.ForgeConfigSpec;

final class FixConfig {
    enum Mode {
        OFF,
        DIAGNOSTIC_ONLY,
        CACHE_ONLY,
        BLEND_RESET,
        BLEND_AND_COLOR_RESET
    }

    static final ForgeConfigSpec SPEC;
    static final ForgeConfigSpec.EnumValue<Mode> MODE;
    static final ForgeConfigSpec.BooleanValue DIAGNOSTICS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("fix");
        MODE = builder.comment(
                "Experimental workaround, only when returning from PauseScreen with FancyMenu loaded.",
                "OFF: no action. DIAGNOSTIC_ONLY: log state without changing it.",
                "CACHE_ONLY: invalidate Minecraft's BlendMode cache.",
                "BLEND_RESET: reset blending and invalidate the cache.",
                "BLEND_AND_COLOR_RESET: also reset shader color to white.")
            .defineEnum("mode", Mode.BLEND_RESET);
        DIAGNOSTICS = builder.comment(
                "Log OpenGL state once before opening pause and once before/after the correction.",
                "Turn off after testing; no GL queries are made when false.")
            .define("diagnostics", true);
        builder.pop();
        SPEC = builder.build();
    }

    private FixConfig() {}
}

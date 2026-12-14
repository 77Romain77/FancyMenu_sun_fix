package fr.tfot.fancymenusunfix;

import net.minecraftforge.common.ForgeConfigSpec;

final class TestConfig {
    enum Mode {
        OFF, CACHE_ONLY, PRE_POST_CACHE, FLUSH, MASKS, FRAMEBUFFER, FULL_RESET, VERTEX_CACHE, TOOLTIP_PROBE, TEXT_PROBE, FRAME_BOUNDARY, SHADER_BLEND, SCREEN_SHADER_BLEND, NON_OPAQUE_BLEND
    }

    static final ForgeConfigSpec SPEC;
    static final ForgeConfigSpec.EnumValue<Mode> MODE;
    static final ForgeConfigSpec.BooleanValue DIAGNOSTICS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("fix");
        MODE = builder.comment("Experimental modes; all except OFF retain the validated blend cache invalidation.",
            "FLUSH submits GUI buffers; MASKS also resets write masks and scissor; FRAMEBUFFER also rebinds the main target.",
            "FULL_RESET combines these and restores the blend/depth/color end state of the blur pass.",
            "PRE_POST_CACHE tests invalidation before and after the screen without other GL operations.",
            "VERTEX_CACHE also invalidates BufferUploader before and after GUI rendering.",
            "TOOLTIP_PROBE and TEXT_PROBE exercise offscreen vanilla tooltip or text rendering for diagnosis only.",
            "FRAME_BOUNDARY invalidates the blend cache at render tick start and end.",
            "SHADER_BLEND additionally invalidates before every BlendMode.apply in affected frames.",
            "SCREEN_SHADER_BLEND limits forcing to the active screen renderWithTooltip call.",
            "NON_OPAQUE_BLEND forces only non-opaque shader blend modes, preserving manual blending around opaque shaders.")
            .defineEnum("mode", Mode.SCREEN_SHADER_BLEND);
        DIAGNOSTICS = builder.comment("Log state per screen and up to 24 slot hover changes per screen.")
            .define("diagnostics", true);
        builder.pop();
        SPEC = builder.build();
    }

    private TestConfig() {}
}

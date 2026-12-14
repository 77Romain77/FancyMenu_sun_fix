package fr.tfot.fancymenusunfix;

import net.minecraftforge.common.ForgeConfigSpec;

final class TestConfig {
    enum Mode {
        OFF, CACHE_ONLY, PRE_POST_CACHE, FLUSH, MASKS, FRAMEBUFFER, FULL_RESET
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
            "PRE_POST_CACHE tests invalidation before and after the screen without other GL operations.")
            .defineEnum("mode", Mode.FULL_RESET);
        DIAGNOSTICS = builder.comment("Log graphics state once per screen, before/after the experiment.")
            .define("diagnostics", true);
        builder.pop();
        SPEC = builder.build();
    }

    private TestConfig() {}
}

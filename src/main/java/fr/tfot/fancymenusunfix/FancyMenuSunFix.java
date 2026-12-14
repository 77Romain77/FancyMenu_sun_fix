package fr.tfot.fancymenusunfix;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(FancyMenuSunFix.MOD_ID)
public final class FancyMenuSunFix {
    public static final String MOD_ID = "fancymenu_sun_fix";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FancyMenuSunFix() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, TestConfig.SPEC, "fancymenu_sun_fix-test-client.toml");
    }
}

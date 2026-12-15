package fr.tfot.fancymenusunfix;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(FancyMenuSunFix.MOD_ID)
public final class FancyMenuSunFix {
    public static final String MOD_ID = "fancymenu_sun_fix";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FancyMenuSunFix() {
        LOGGER.info("[FM Render Trace] Diagnostic only: no blend cache writes, state resets, or extra rendering.");
    }
}

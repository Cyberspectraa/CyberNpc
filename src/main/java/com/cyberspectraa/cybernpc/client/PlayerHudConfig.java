package com.cyberspectraa.cybernpc.client;

import com.cyberspectraa.cybernpc.config.CyberLifeConfig;
import net.minecraftforge.common.ForgeConfigSpec;

/** Compatibility aliases; the shared config owns all definitions. */
public final class PlayerHudConfig {
    public static final ForgeConfigSpec SPEC = CyberLifeConfig.SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLED = CyberLifeConfig.HUD_ENABLED;
    public static final ForgeConfigSpec.BooleanValue REPLACE_VANILLA = CyberLifeConfig.HUD_REPLACE;
    public static final ForgeConfigSpec.BooleanValue CHARACTER_PREVIEW = CyberLifeConfig.HUD_PREVIEW;
    public static final ForgeConfigSpec.IntValue X_OFFSET = CyberLifeConfig.HUD_X;
    public static final ForgeConfigSpec.IntValue Y_OFFSET = CyberLifeConfig.HUD_Y;
    private PlayerHudConfig() {}
}

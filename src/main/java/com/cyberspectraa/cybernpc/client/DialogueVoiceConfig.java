package com.cyberspectraa.cybernpc.client;

import com.cyberspectraa.cybernpc.config.CyberLifeConfig;
import net.minecraftforge.common.ForgeConfigSpec;

/** Compatibility aliases; values are local presentation preferences. */
public final class DialogueVoiceConfig {
    public enum Profile { LOW, HIGH, OFF }
    public static final ForgeConfigSpec SPEC = CyberLifeConfig.SPEC;
    public static final ForgeConfigSpec.EnumValue<Profile> PLAYER_VOICE = CyberLifeConfig.PLAYER_VOICE;
    public static final ForgeConfigSpec.DoubleValue PLAYER_VOLUME = CyberLifeConfig.PLAYER_VOLUME;
    private DialogueVoiceConfig() {}
}

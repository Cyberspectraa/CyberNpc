package com.cyberspectraa.cybernpc.client.render;

import net.minecraft.resources.ResourceLocation;

/** Shared pixel fragments for the in-world tear and its cinematic passage. */
public final class RiftVisualStyle {
    public static final ResourceLocation FRAGMENT =
            new ResourceLocation("cybernpc", "textures/block/rift_fragment.png");

    private RiftVisualStyle() {}

    public static int fragmentColor(int index) {
        return switch (Math.floorMod(index, 3)) {
            case 0 -> 0x53D6FF;
            case 1 -> 0x9A48FF;
            default -> 0xCE6AFF;
        };
    }
}

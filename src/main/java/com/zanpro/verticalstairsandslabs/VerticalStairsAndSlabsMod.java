package com.zanpro.verticalstairsandslabs;

import net.fabricmc.api.ModInitializer;

public class VerticalStairsAndSlabsMod implements ModInitializer {
    public static final String MOD_ID = "verticalstairsandslabs";

    @Override
    public void onInitialize() {
        ModBlocks.initialize();
    }
}

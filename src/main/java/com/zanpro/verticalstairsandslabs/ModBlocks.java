package com.zanpro.verticalstairsandslabs;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public final class ModBlocks {
    public static final Map<String, Block> VERTICAL_SLABS = new LinkedHashMap<>();
    public static final Map<String, Block> VERTICAL_STAIRS = new LinkedHashMap<>();
    private static final List<Block> CREATIVE_TAB_BLOCKS = new ArrayList<>();

    private ModBlocks() {
    }

    public static void initialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register((ModifyOutput)creativeTab -> {
            for (Block block : CREATIVE_TAB_BLOCKS) {
                creativeTab.accept(block.asItem());
            }
        });
    }

    private static Block vanillaBlock(String name) {
        Block block = (Block)BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("minecraft", name));
        if (block != null && block != Blocks.AIR) {
            return block;
        } else {
            throw new IllegalStateException("Missing vanilla block: minecraft:" + name);
        }
    }

    private static void registerFamily(String baseName, Block sourceBlock, boolean hasStairs) {
        Block slab = register("vertical_" + baseName + "_slab", VerticalSlabBlock::new, copiedSettings(sourceBlock), true);
        VERTICAL_SLABS.put(baseName, slab);
        CREATIVE_TAB_BLOCKS.add(slab);
        if (hasStairs) {
            Block stairs = register("vertical_" + baseName + "_stairs", VerticalStairsBlock::new, copiedSettings(sourceBlock), true);
            VERTICAL_STAIRS.put(baseName, stairs);
            CREATIVE_TAB_BLOCKS.add(stairs);
        }
    }

    private static Properties copiedSettings(Block sourceBlock) {
        return Properties.ofFullCopy(sourceBlock);
    }

    private static <T extends Block> T register(String name, Function<Properties, T> blockFactory, Properties settings, boolean shouldRegisterItem) {
        ResourceKey<Block> blockKey = keyOfBlock(name);
        T block = (T)blockFactory.apply(settings.setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
        if (shouldRegisterItem) {
            ResourceKey<Item> itemKey = keyOfItem(name);
            BlockItem blockItem = new BlockItem(block, new net.minecraft.world.item.Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
            Registry.register(BuiltInRegistries.ITEM, itemKey, blockItem);
        }

        return block;
    }

    private static ResourceKey<Block> keyOfBlock(String name) {
        return ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("verticalstairsandslabs", name));
    }

    private static ResourceKey<Item> keyOfItem(String name) {
        return ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("verticalstairsandslabs", name));
    }

    static {
        registerFamily("oak", Blocks.OAK_PLANKS, true);
        registerFamily("spruce", Blocks.SPRUCE_PLANKS, true);
        registerFamily("birch", Blocks.BIRCH_PLANKS, true);
        registerFamily("jungle", Blocks.JUNGLE_PLANKS, true);
        registerFamily("acacia", Blocks.ACACIA_PLANKS, true);
        registerFamily("dark_oak", Blocks.DARK_OAK_PLANKS, true);
        registerFamily("mangrove", Blocks.MANGROVE_PLANKS, true);
        registerFamily("cherry", Blocks.CHERRY_PLANKS, true);
        registerFamily("pale_oak", Blocks.PALE_OAK_PLANKS, true);
        registerFamily("poplar", Blocks.POPLAR_PLANKS, true);
        registerFamily("bamboo", Blocks.BAMBOO_PLANKS, true);
        registerFamily("bamboo_mosaic", Blocks.BAMBOO_MOSAIC, true);
        registerFamily("crimson", Blocks.CRIMSON_PLANKS, true);
        registerFamily("warped", Blocks.WARPED_PLANKS, true);
        registerFamily("stone", Blocks.STONE, true);
        registerFamily("smooth_stone", Blocks.SMOOTH_STONE, false);
        registerFamily("granite", Blocks.GRANITE, true);
        registerFamily("polished_granite", Blocks.POLISHED_GRANITE, true);
        registerFamily("diorite", Blocks.DIORITE, true);
        registerFamily("polished_diorite", Blocks.POLISHED_DIORITE, true);
        registerFamily("andesite", Blocks.ANDESITE, true);
        registerFamily("polished_andesite", Blocks.POLISHED_ANDESITE, true);
        registerFamily("cobblestone", Blocks.COBBLESTONE, true);
        registerFamily("mossy_cobblestone", Blocks.MOSSY_COBBLESTONE, true);
        registerFamily("stone_brick", Blocks.STONE_BRICKS, true);
        registerFamily("mossy_stone_brick", Blocks.MOSSY_STONE_BRICKS, true);
        registerFamily("brick", Blocks.BRICKS, true);
        registerFamily("resin_brick", Blocks.RESIN_BRICKS, true);
        registerFamily("mud_brick", Blocks.MUD_BRICKS, true);
        registerFamily("end_stone_brick", Blocks.END_STONE_BRICKS, true);
        registerFamily("nether_brick", Blocks.NETHER_BRICKS, true);
        registerFamily("red_nether_brick", Blocks.RED_NETHER_BRICKS, true);
        registerFamily("sandstone", Blocks.SANDSTONE, true);
        registerFamily("cut_sandstone", Blocks.CUT_SANDSTONE, false);
        registerFamily("smooth_sandstone", Blocks.SMOOTH_SANDSTONE, true);
        registerFamily("red_sandstone", Blocks.RED_SANDSTONE, true);
        registerFamily("cut_red_sandstone", Blocks.CUT_RED_SANDSTONE, false);
        registerFamily("smooth_red_sandstone", Blocks.SMOOTH_RED_SANDSTONE, true);
        registerFamily("quartz", Blocks.QUARTZ_BLOCK, true);
        registerFamily("smooth_quartz", Blocks.SMOOTH_QUARTZ, true);
        registerFamily("purpur", Blocks.PURPUR_BLOCK, true);
        registerFamily("prismarine", Blocks.PRISMARINE, true);
        registerFamily("prismarine_brick", Blocks.PRISMARINE_BRICKS, true);
        registerFamily("dark_prismarine", Blocks.DARK_PRISMARINE, true);
        registerFamily("blackstone", Blocks.BLACKSTONE, true);
        registerFamily("polished_blackstone", Blocks.POLISHED_BLACKSTONE, true);
        registerFamily("polished_blackstone_brick", Blocks.POLISHED_BLACKSTONE_BRICKS, true);
        registerFamily("cobbled_deepslate", Blocks.COBBLED_DEEPSLATE, true);
        registerFamily("polished_deepslate", Blocks.POLISHED_DEEPSLATE, true);
        registerFamily("deepslate_brick", Blocks.DEEPSLATE_BRICKS, true);
        registerFamily("deepslate_tile", Blocks.DEEPSLATE_TILES, true);
        registerFamily("tuff", Blocks.TUFF, true);
        registerFamily("polished_tuff", Blocks.POLISHED_TUFF, true);
        registerFamily("tuff_brick", Blocks.TUFF_BRICKS, true);
        registerFamily("cinnabar", Blocks.CINNABAR, true);
        registerFamily("polished_cinnabar", Blocks.POLISHED_CINNABAR, true);
        registerFamily("cinnabar_brick", Blocks.CINNABAR_BRICKS, true);
        registerFamily("sulfur", Blocks.SULFUR, true);
        registerFamily("polished_sulfur", Blocks.POLISHED_SULFUR, true);
        registerFamily("sulfur_brick", Blocks.SULFUR_BRICKS, true);
        // Added in Minecraft 26.4
        registerFamily("calcite", Blocks.CALCITE, true);
        registerFamily("polished_calcite", Blocks.POLISHED_CALCITE, true);
        registerFamily("polished_calcite_brick", Blocks.POLISHED_CALCITE_BRICKS, true);
        registerFamily("packed_ice_brick", Blocks.PACKED_ICE_BRICKS, true);
        registerFamily("snow_brick", Blocks.SNOW_BRICKS, true);
        registerFamily("cut_copper", vanillaBlock("cut_copper"), true);
        registerFamily("exposed_cut_copper", vanillaBlock("exposed_cut_copper"), true);
        registerFamily("weathered_cut_copper", vanillaBlock("weathered_cut_copper"), true);
        registerFamily("oxidized_cut_copper", vanillaBlock("oxidized_cut_copper"), true);
        registerFamily("waxed_cut_copper", vanillaBlock("waxed_cut_copper"), true);
        registerFamily("waxed_exposed_cut_copper", vanillaBlock("waxed_exposed_cut_copper"), true);
        registerFamily("waxed_weathered_cut_copper", vanillaBlock("waxed_weathered_cut_copper"), true);
        registerFamily("waxed_oxidized_cut_copper", vanillaBlock("waxed_oxidized_cut_copper"), true);
        registerFamily("black_concrete", vanillaBlock("black_concrete"), true);
        registerFamily("black_wool", vanillaBlock("black_wool"), true);
        registerFamily("blue_concrete", vanillaBlock("blue_concrete"), true);
        registerFamily("blue_wool", vanillaBlock("blue_wool"), true);
        registerFamily("brown_concrete", vanillaBlock("brown_concrete"), true);
        registerFamily("brown_wool", vanillaBlock("brown_wool"), true);
        registerFamily("cyan_concrete", vanillaBlock("cyan_concrete"), true);
        registerFamily("cyan_wool", vanillaBlock("cyan_wool"), true);
        registerFamily("gray_concrete", vanillaBlock("gray_concrete"), true);
        registerFamily("gray_wool", vanillaBlock("gray_wool"), true);
        registerFamily("green_concrete", vanillaBlock("green_concrete"), true);
        registerFamily("green_wool", vanillaBlock("green_wool"), true);
        registerFamily("light_blue_concrete", vanillaBlock("light_blue_concrete"), true);
        registerFamily("light_blue_wool", vanillaBlock("light_blue_wool"), true);
        registerFamily("light_gray_concrete", vanillaBlock("light_gray_concrete"), true);
        registerFamily("light_gray_wool", vanillaBlock("light_gray_wool"), true);
        registerFamily("lime_concrete", vanillaBlock("lime_concrete"), true);
        registerFamily("lime_wool", vanillaBlock("lime_wool"), true);
        registerFamily("magenta_concrete", vanillaBlock("magenta_concrete"), true);
        registerFamily("magenta_wool", vanillaBlock("magenta_wool"), true);
        registerFamily("orange_concrete", vanillaBlock("orange_concrete"), true);
        registerFamily("orange_wool", vanillaBlock("orange_wool"), true);
        registerFamily("pink_concrete", vanillaBlock("pink_concrete"), true);
        registerFamily("pink_wool", vanillaBlock("pink_wool"), true);
        registerFamily("purple_concrete", vanillaBlock("purple_concrete"), true);
        registerFamily("purple_wool", vanillaBlock("purple_wool"), true);
        registerFamily("red_concrete", vanillaBlock("red_concrete"), true);
        registerFamily("red_wool", vanillaBlock("red_wool"), true);
        registerFamily("white_concrete", vanillaBlock("white_concrete"), true);
        registerFamily("white_wool", vanillaBlock("white_wool"), true);
        registerFamily("yellow_concrete", vanillaBlock("yellow_concrete"), true);
        registerFamily("yellow_wool", vanillaBlock("yellow_wool"), true);
    }
}

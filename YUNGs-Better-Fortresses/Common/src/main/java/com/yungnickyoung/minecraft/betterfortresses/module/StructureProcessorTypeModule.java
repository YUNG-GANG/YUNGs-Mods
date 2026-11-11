package com.yungnickyoung.minecraft.betterfortresses.module;

import com.yungnickyoung.minecraft.betterfortresses.BetterFortressesCommon;
import com.yungnickyoung.minecraft.betterfortresses.world.ItemFrameChances;
import com.yungnickyoung.minecraft.betterfortresses.world.processor.*;
import com.yungnickyoung.minecraft.yungsapi.api.autoregister.AutoRegister;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import static com.yungnickyoung.minecraft.yungsapi.api.world.structure.processor.StructureEntityProcessorBuilder.*;

@AutoRegister(BetterFortressesCommon.MOD_ID)
public class StructureProcessorTypeModule {
    @AutoRegister("pillar_processor")
    public static StructureProcessorType<PillarProcessor> PILLAR_PROCESSOR = () -> PillarProcessor.CODEC;

    @AutoRegister("stair_pillar_processor")
    public static StructureProcessorType<StairPillarProcessor> STAIR_PILLAR_PROCESSOR = () -> StairPillarProcessor.CODEC;

    @AutoRegister("red_sandstone_stairs_processor")
    public static StructureProcessorType<RedSandstoneStairsProcessor> RED_SANDSTONE_STAIRS_PROCESSOR = () -> RedSandstoneStairsProcessor.CODEC;

    @AutoRegister("bridge_arch_processor")
    public static StructureProcessorType<BridgeArchProcessor> BRIDGE_ARCH_PROCESSOR = () -> BridgeArchProcessor.CODEC;

    @AutoRegister("liquid_block_processor")
    public static StructureProcessorType<LiquidBlockProcessor> LIQUID_BLOCK_PROCESSOR = () -> LiquidBlockProcessor.CODEC;

    @AutoRegister("nether_wart_processor")
    public static StructureProcessorType<NetherWartProcessor> NETHER_WART_PROCESSOR = () -> NetherWartProcessor.CODEC;

    @AutoRegister("item_frame_processor")
    public static StructureProcessorType<StructureProcessor> ITEM_FRAME_PROCESSOR = ItemFrameProcessor.create();
}

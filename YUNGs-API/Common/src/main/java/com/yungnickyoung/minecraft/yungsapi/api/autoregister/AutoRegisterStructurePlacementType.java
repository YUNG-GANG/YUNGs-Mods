package com.yungnickyoung.minecraft.yungsapi.api.autoregister;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/**
 * Wrapper for registering a custom {@link StructurePlacement} type with AutoRegister.
 * <p>
 * Since Minecraft 26.3, vanilla's {@code StructurePlacementType} class no longer exists. Instead, structure placements
 * are serialized through a {@link MapCodec} that is registered in the {@code STRUCTURE_PLACEMENT} registry.
 * </p>
 * <br />
 * Example usage:
 * <pre>
 * {@code
 *  @AutoRegister("my_random_spread")
 *  public static final AutoRegisterStructurePlacementType MY_RANDOM_SPREAD = () -> MyRandomSpread.CODEC;
 * }
 * </pre>
 */
@FunctionalInterface
public interface AutoRegisterStructurePlacementType {
    MapCodec<? extends StructurePlacement> codec();
}

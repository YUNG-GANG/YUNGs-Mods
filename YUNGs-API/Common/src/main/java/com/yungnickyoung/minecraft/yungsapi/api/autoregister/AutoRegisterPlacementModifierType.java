package com.yungnickyoung.minecraft.yungsapi.api.autoregister;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

/**
 * Wrapper for registering a custom {@link PlacementModifier} type with AutoRegister.
 * <p>
 * Since Minecraft 26.3, vanilla's {@code PlacementModifierType} class no longer exists. Instead, placement modifiers
 * are serialized through a {@link MapCodec} that is registered in the {@code PLACEMENT_MODIFIER_TYPE} registry.
 * </p>
 * <br />
 * Example usage:
 * <pre>
 * {@code
 *  @AutoRegister("my_placement")
 *  public static final AutoRegisterPlacementModifierType MY_PLACEMENT = () -> MyPlacement.CODEC;
 * }
 * </pre>
 */
@FunctionalInterface
public interface AutoRegisterPlacementModifierType {
    MapCodec<? extends PlacementModifier> codec();
}

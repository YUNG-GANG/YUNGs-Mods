package com.yungnickyoung.minecraft.yungsapi.api.autoregister;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Wrapper for registering a custom {@link Feature} type with AutoRegister.
 * <p>
 * Since Minecraft 26.3, vanilla no longer registers {@link Feature} instances in a registry. Instead, features are
 * serialized through a {@link MapCodec} that is registered in the {@code FEATURE_TYPE} registry.
 * </p>
 * <br />
 * Example usage:
 * <pre>
 * {@code
 *  @AutoRegister("my_feature")
 *  public static final AutoRegisterFeatureType MY_FEATURE = () -> MyFeature.CODEC;
 * }
 * </pre>
 */
@FunctionalInterface
public interface AutoRegisterFeatureType {
    MapCodec<? extends Feature> codec();
}

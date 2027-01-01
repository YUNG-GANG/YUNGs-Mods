package com.yungnickyoung.minecraft.yungsapi.api.autoregister;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;

/**
 * Wrapper for registering a custom {@link StructureProcessor} type with AutoRegister.
 * <p>
 * Since Minecraft 26.3, vanilla's {@code StructureProcessorType} is no longer generic. Instead, structure processors
 * are serialized through a {@link MapCodec} that is registered in the {@code STRUCTURE_PROCESSOR} registry.
 * </p>
 * <br />
 * Example usage:
 * <pre>
 * {@code
 *  @AutoRegister("my_processor")
 *  public static final AutoRegisterStructureProcessorType MY_PROCESSOR = () -> MyProcessor.CODEC;
 * }
 * </pre>
 */
@FunctionalInterface
public interface AutoRegisterStructureProcessorType {
    MapCodec<? extends StructureProcessor> codec();
}

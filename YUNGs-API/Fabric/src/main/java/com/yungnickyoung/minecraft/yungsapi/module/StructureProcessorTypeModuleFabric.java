package com.yungnickyoung.minecraft.yungsapi.module;

import com.yungnickyoung.minecraft.yungsapi.api.autoregister.AutoRegisterStructureProcessorType;
import com.yungnickyoung.minecraft.yungsapi.autoregister.AutoRegistrationManager;
import com.yungnickyoung.minecraft.yungsapi.autoregister.AutoRegisterField;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Registration of StructureProcessorTypes.
 * Since Minecraft 26.3, the {@code STRUCTURE_PROCESSOR} registry holds codecs instead of type instances.
 */
public class StructureProcessorTypeModuleFabric {
    public static void processEntries() {
        AutoRegistrationManager.STRUCTURE_PROCESSOR_TYPES.stream()
                .filter(data -> !data.processed())
                .forEach(StructureProcessorTypeModuleFabric::register);
    }

    private static void register(AutoRegisterField data) {
        Registry.register(BuiltInRegistries.STRUCTURE_PROCESSOR, data.name(), ((AutoRegisterStructureProcessorType) data.object()).codec());
        data.markProcessed();
    }
}

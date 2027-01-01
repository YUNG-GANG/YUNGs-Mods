package com.yungnickyoung.minecraft.yungsapi.module;

import com.yungnickyoung.minecraft.yungsapi.api.autoregister.AutoRegisterStructurePlacementType;
import com.yungnickyoung.minecraft.yungsapi.autoregister.AutoRegistrationManager;
import com.yungnickyoung.minecraft.yungsapi.autoregister.AutoRegisterField;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Registration of StructurePlacementTypes.
 * Since Minecraft 26.3, the {@code STRUCTURE_PLACEMENT} registry holds codecs instead of type instances.
 */
public class StructurePlacementTypeModuleFabric {
    public static void processEntries() {
        AutoRegistrationManager.STRUCTURE_PLACEMENT_TYPES.stream()
                .filter(data -> !data.processed())
                .forEach(StructurePlacementTypeModuleFabric::register);
    }

    private static void register(AutoRegisterField data) {
        Registry.register(BuiltInRegistries.STRUCTURE_PLACEMENT, data.name(), ((AutoRegisterStructurePlacementType) data.object()).codec());
        data.markProcessed();
    }
}

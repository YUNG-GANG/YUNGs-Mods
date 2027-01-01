package com.yungnickyoung.minecraft.yungsapi.services;

import com.yungnickyoung.minecraft.yungsapi.YungsApiCommon;
import com.yungnickyoung.minecraft.yungsapi.api.autoregister.AutoRegister;
import com.yungnickyoung.minecraft.yungsapi.autoregister.AutoRegisterField;
import com.yungnickyoung.minecraft.yungsapi.autoregister.AutoRegisterFieldRouter;
import com.yungnickyoung.minecraft.yungsapi.module.*;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import org.reflections.Reflections;
import org.reflections.scanners.Scanners;
import org.reflections.util.ConfigurationBuilder;
import org.reflections.util.FilterBuilder;

import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.Set;
import java.util.function.Supplier;

public class FabricAutoRegisterHelper implements IAutoRegisterHelper {
    @Override
    public void collectAllAutoRegisterFieldsInPackage(String packageName) {
        // Collect all AutoRegister annotated classes in package
        Reflections reflections = new Reflections(
                new ConfigurationBuilder()
                        .forPackage(packageName)
                        .filterInputsBy(new FilterBuilder().includePackage(packageName))
                        .setScanners(Scanners.TypesAnnotated));
        Set<Class<?>> annotatedClasses = reflections.getTypesAnnotatedWith(AutoRegister.class);

        annotatedClasses.forEach(clazz -> {
            String modId = clazz.getAnnotation(AutoRegister.class).value();

            // Scan each class for AutoRegister annotated fields and queue them for registration
            Arrays.stream(clazz.getDeclaredFields())
                    .filter(field -> field.isAnnotationPresent(AutoRegister.class))
                    .forEach(field -> {
                        field.setAccessible(true);
                        String name = field.getAnnotation(AutoRegister.class).value();
                        Object o;
                        try {
                            o = field.get(null);
                        } catch (IllegalAccessException e) {
                            // Impossible?
                            throw new RuntimeException(e);
                        }
                        Identifier identifier = Identifier.fromNamespaceAndPath(modId, name);
                        AutoRegisterField autoRegisterField = new AutoRegisterField(o, identifier);
                        AutoRegisterFieldRouter.queueField(autoRegisterField);
                    });
        });
    }

    @Override
    public void invokeAllAutoRegisterMethods(String packageName) {
        // Collect all AutoRegister annotated classes in package
        Reflections reflections = new Reflections(
                new ConfigurationBuilder()
                        .forPackage(packageName)
                        .filterInputsBy(new FilterBuilder().includePackage(packageName))
                        .setScanners(Scanners.TypesAnnotated));
        Set<Class<?>> annotatedClasses = reflections.getTypesAnnotatedWith(AutoRegister.class);

        // Scan each class for AutoRegister annotated methods and invoke them
        annotatedClasses.forEach(clazz -> Arrays.stream(clazz.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(AutoRegister.class))
                .forEach(method -> {
                    method.setAccessible(true);
                    try {
                        method.invoke(null);
                    } catch (IllegalAccessException | InvocationTargetException e) {
                        YungsApiCommon.LOGGER.error("Unable to invoke method {} - make sure it's static and has no args!", method.getName());
                        throw new RuntimeException(e);
                    }
                }));
    }

    @Override
    public void processQueuedAutoRegEntries() {
        SoundEventModuleFabric.processEntries();
        StructurePieceTypeModuleFabric.processEntries();
        StructurePoolElementTypeModuleFabric.processEntries();
        CriteriaModuleFabric.processEntries();
        StructureTypeModuleFabric.processEntries();
        FeatureModuleFabric.processEntries();
        PlacementModifierTypeModuleFabric.processEntries();
        ItemModuleFabric.processEntries();
        BlockModuleFabric.processEntries();
        CreativeModeTabModuleFabric.processEntries();
        BlockEntityTypeModuleFabric.processEntries();
        StructureProcessorTypeModuleFabric.processEntries();
        StructurePlacementTypeModuleFabric.processEntries();
        ParticleTypeModuleFabric.processEntries();
        EntityTypeModuleFabric.processEntries();
        EntityDataSerializerModuleFabric.processEntries();
        MobEffectModuleFabric.processEntries();
        PotionModuleFabric.processEntries();
        CommandModuleFabric.processEntries();
    }

    @Override
    public void registerBrewingRecipe(Holder<Potion> inputPotion, Supplier<Item> ingredient, Holder<Potion> outputPotion) {
        // Since Minecraft 26.3, brewing recipes are data-driven recipes (see net.minecraft.world.item.crafting.BrewingRecipe).
        // The Fabric API builders used previously no longer exist, so this legacy AutoRegister helper is a no-op.
        YungsApiCommon.LOGGER.warn("AutoRegister brewing recipes are not supported on Minecraft 26.3+ - "
                + "please define your brewing recipe as a datapack recipe instead!");
    }

    @Override
    public void addCompostableItem(Supplier<Item> ingredient, float compostChance) {
        // Since Minecraft 26.3, compostability is an item data component (net.minecraft.world.item.component.Compostable)
        // and can no longer be registered at runtime. The Fabric API builder used previously no longer exists.
        YungsApiCommon.LOGGER.warn("AutoRegister compostable items are not supported on Minecraft 26.3+ - "
                + "please set the 'minecraft:compostable' data component on your item instead!");
    }
}
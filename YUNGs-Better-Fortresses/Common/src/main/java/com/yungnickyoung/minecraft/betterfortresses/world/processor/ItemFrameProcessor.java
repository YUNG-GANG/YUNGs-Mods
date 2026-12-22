package com.yungnickyoung.minecraft.betterfortresses.world.processor;

import com.yungnickyoung.minecraft.betterfortresses.world.ItemFrameChances;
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
import static com.yungnickyoung.minecraft.yungsapi.api.world.structure.processor.StructureEntityProcessorBuilder.createBlockPosFixProcessor;
import static com.yungnickyoung.minecraft.yungsapi.api.world.structure.processor.StructureEntityProcessorBuilder.createRandomItemStackRotationProcessor;
import static com.yungnickyoung.minecraft.yungsapi.api.world.structure.processor.StructureEntityProcessorBuilder.extract;
import static com.yungnickyoung.minecraft.yungsapi.api.world.structure.processor.StructureEntityProcessorBuilder.guard;
import static com.yungnickyoung.minecraft.yungsapi.api.world.structure.processor.StructureEntityProcessorBuilder.is;
import static com.yungnickyoung.minecraft.yungsapi.api.world.structure.processor.StructureEntityProcessorBuilder.onlyIf;
import static com.yungnickyoung.minecraft.yungsapi.api.world.structure.processor.StructureEntityProcessorBuilder.processor;

public final class ItemFrameProcessor {
    private ItemFrameProcessor() {}

    public static StructureProcessorType<StructureProcessor> create() {
        Map<Item, Function<RandomSource, Item>> basicItems = Map.of(
                Items.STONE_SWORD, ItemFrameChances.get()::getWeaponItem,
                Items.IRON_INGOT, ItemFrameChances.get()::getLootItem,
                Items.APPLE, ItemFrameChances.get()::getMessHallItem,
                Items.NETHER_WART, ItemFrameChances.get()::getAlchemyItem,
                Items.GLOWSTONE_DUST, r -> r.nextBoolean() ? Items.BLAZE_POWDER : Items.AIR,
                Items.COBWEB, ItemFrameChances.get()::getStudyItem
        );
        return build(seq(
                guard(
                        onlyIf(is(EntityType.ITEM_FRAME)),
                        processor(instance -> instance.group(
                                extract(ItemStackTemplate.CODEC.fieldOf("Item"))
                        ).apply(instance, key -> (level, _, _, globalEntityInfo, structurePlaceSettings) -> {
                            RandomSource random = structurePlaceSettings.getRandom(globalEntityInfo.blockPos);
                            Item item = basicItems.getOrDefault(key.item().value(), _ -> key.item().value()).apply(random);
                            ItemStackTemplate template;
                            if (item == Items.AIR) {
                                return _ -> {};
                            }
                            if (key.is(Items.COBWEB) && item == Items.ENCHANTED_BOOK) {
                                float f = random.nextFloat();
                                ResourceKey<Enchantment> enchantment;
                                if (f < 0.2f) enchantment = Enchantments.FIRE_ASPECT;
                                else if (f < 0.4f) enchantment = Enchantments.FIRE_PROTECTION;
                                else if (f < 0.6f) enchantment = Enchantments.FLAME;
                                else if (f < 0.8f) enchantment = Enchantments.SMITE;
                                else enchantment = Enchantments.BINDING_CURSE;
                                int lvl;

                                // Flame and Binding Curse can only be level 1
                                if (enchantment == Enchantments.FLAME || enchantment == Enchantments.BINDING_CURSE) {
                                    lvl = 1;
                                } else {
                                    lvl = random.nextFloat() < 0.75f ? 1 : 2;
                                }

                                var t = level.registryAccess().get(enchantment).map(enchantmentRef -> {
                                    var itemEnchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
                                    itemEnchantments.set(enchantmentRef, lvl);
                                    return new ItemStackTemplate(item, DataComponentPatch.builder()
                                            .set(DataComponents.STORED_ENCHANTMENTS, itemEnchantments.toImmutable())
                                            .build());
                                }).orElse(null);

                                if (t == null) {
                                    return _ -> {};
                                } else {
                                    template = t;
                                }
                            } else {
                                template = new ItemStackTemplate(item);
                            }
                            return valueOutput -> {
                                valueOutput.store("Item", ItemStackTemplate.CODEC, template);
                            };
                        }))),
                createBlockPosFixProcessor(),
                guard(
                        // don't do random rotation if the key item is chiseled nether bricks (for puzzle room)
                        extract(ItemStackTemplate.CODEC.fieldOf("Item")).flatMap(ist -> ist.is(Items.CHISELED_NETHER_BRICKS) ? Optional.<Unit>empty() : Optional.of(Unit.INSTANCE)),
                        createRandomItemStackRotationProcessor())));
    }
}

package com.yungnickyoung.minecraft.yungsbridges.api;

import com.yungnickyoung.minecraft.yungsbridges.module.FeatureProcessorModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

/**
 * Optional integration for roads planned before feature placement. Each entry maps the distance
 * between two banks to an intact template. Both banks are outside the template.
 */
public final class RoadBridgeApiV1 {
    private static final ResourceLocation COVERED_BRIDGE = template("wood/17_0");
    private static final ResourceLocation LONG_ARCH = template("stone/31_0");

    private static final Map<Block, Block> SUPPORTS = Map.of(
            Blocks.MAGENTA_STAINED_GLASS, Blocks.COBBLESTONE,
            Blocks.PRISMARINE_WALL, Blocks.COBBLESTONE_WALL,
            Blocks.PINK_STAINED_GLASS, Blocks.STONE_BRICKS,
            Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.POLISHED_ANDESITE,
            Blocks.GRAY_STAINED_GLASS, Blocks.POLISHED_ANDESITE);

    private static final Map<Block, Block> DECK = Map.ofEntries(
            Map.entry(Blocks.WARPED_SLAB, Blocks.COBBLESTONE_SLAB),
            Map.entry(Blocks.DARK_PRISMARINE_SLAB, Blocks.COBBLESTONE_SLAB),
            Map.entry(Blocks.PRISMARINE_BRICK_SLAB, Blocks.COBBLESTONE_SLAB),
            Map.entry(Blocks.WARPED_STAIRS, Blocks.COBBLESTONE_STAIRS),
            Map.entry(Blocks.DARK_PRISMARINE_STAIRS, Blocks.COBBLESTONE_STAIRS),
            Map.entry(Blocks.PURPUR_SLAB, Blocks.STONE_BRICK_SLAB),
            Map.entry(Blocks.PURPUR_STAIRS, Blocks.STONE_BRICK_STAIRS),
            Map.entry(Blocks.END_STONE_BRICK_WALL, Blocks.STONE_BRICK_WALL),
            Map.entry(Blocks.END_STONE_BRICK_SLAB, Blocks.POLISHED_ANDESITE_SLAB),
            Map.entry(Blocks.END_STONE_BRICKS, Blocks.POLISHED_ANDESITE),
            Map.entry(Blocks.BLUE_STAINED_GLASS, Blocks.CHISELED_STONE_BRICKS),
            Map.entry(Blocks.BROWN_STAINED_GLASS, Blocks.STONE_BRICKS),
            Map.entry(Blocks.RED_STAINED_GLASS, Blocks.COBBLESTONE),
            Map.entry(Blocks.DARK_PRISMARINE, Blocks.COBBLESTONE));

    private static volatile BiPredicate<WorldGenLevel, BoundingBox> reserved;

    private RoadBridgeApiV1() {
    }

    /** The callback lets freestanding bridges avoid crossings that Roads has already planned. */

    public static Map<Integer, ResourceLocation> register(BiPredicate<WorldGenLevel, BoundingBox> crossesRoadBridge) {
        reserved = crossesRoadBridge;
        return Map.of(
                16, template("stone/15_1"),
                17, template("stone/16_0"),
                18, COVERED_BRIDGE,
                23, template("stone/22_0"),
                25, template("stone/24_0"),
                28, template("wood/27_0"),
                32, LONG_ARCH);
    }

    private static ResourceLocation template(String path) {
        return ResourceLocation.fromNamespaceAndPath("yungsbridges", "bridge/" + path);
    }

    public static boolean overlaps(WorldGenLevel level, BlockPos start, BlockPos end, int radius) {
        var crossesRoad = reserved;
        if (crossesRoad == null) {
            return false;
        }

        BoundingBox footprint = BoundingBox.fromCorners(start, end).inflatedBy(radius, 0, radius);
        return crossesRoad.test(level, footprint);
    }

    /**
     * Writes one chunk of an agreed crossing through the caller's block log. The origin is the
     * lower-coordinate bank at sea level. Use the same biome and palette in every chunk.
     * Unlike freestanding bridges, none of the deck or railing markers can decay into air.
     */
    public static void place(WorldGenLevel level, ChunkPos chunk, BlockPos origin, boolean alongX,
                             ResourceLocation design, StructureTemplate.Palette palette, int width,
                             Holder<Biome> biome,
                             BiConsumer<BlockPos, BlockState> writer) {
        Wood wood = Wood.forBiome(biome);
        boolean covered = COVERED_BRIDGE.equals(design) && width == 4;
        boolean arch = LONG_ARCH.equals(design) && width == 9;

        for (var info : palette.blocks()) {
            BlockState state = info.state();
            if (state.is(Blocks.STRUCTURE_VOID)) {
                continue;
            }

            // Templates run along +Z. Row zero sits one block beyond the bank.
            int across = info.pos().getX() - width / 2;
            int along = info.pos().getZ() + 1;
            int height = info.pos().getY();

            // Widen the covered bridge by copying the inner lane into the center.
            // Raise its roof one block for mounted players and extend the posts to meet it.
            if (covered && across >= 0) {
                across++;
            }
            if (covered && height >= 2) {
                height++;
            }
            if (arch) {
                state = repairArch(state, across, along, height);
            }

            int copies = covered && across == -1 ? 2 : 1;
            for (int copy = 0; copy < copies; copy++) {
                int offset = across + copy;
                int x = origin.getX() + (alongX ? along : offset);
                int z = origin.getZ() + (alongX ? -offset : along);
                if ((x >> 4) != chunk.x || (z >> 4) != chunk.z) {
                    continue;
                }

                BlockPos pos = new BlockPos(x, origin.getY() + height, z);
                if (state.isAir() && level.isEmptyBlock(pos)) {
                    continue;
                }

                if (covered && height == 1 && (state.is(Blocks.OAK_FENCE) || state.is(Blocks.COBBLESTONE_WALL))) {
                    placeBlock(level, pos.above(), state, alongX, wood, writer);
                }
                placeBlock(level, pos, state, alongX, wood, writer);
            }
        }
    }

    /** Fill the worn steps across the three center lanes of the long stone arch. */
    private static BlockState repairArch(BlockState state, int across, int along, int height) {
        if (Math.abs(across) > 1 || along < 10 || along > 22) {
            return state;
        }

        if (height == 4 && (along <= 11 || along >= 21)) {
            return Blocks.COBBLESTONE_SLAB.defaultBlockState();
        }
        if (height == 3 || height == 4) {
            return Blocks.COBBLESTONE.defaultBlockState();
        }
        return state;
    }

    private static void placeBlock(WorldGenLevel level, BlockPos pos, BlockState state, boolean alongX,
                                   Wood wood, BiConsumer<BlockPos, BlockState> writer) {
        Block marker = state.getBlock();
        Block support = supportMaterial(marker, wood);
        Block material = support != null ? support : deckMaterial(marker, wood);
        BlockState placed = material == marker ? state : material.withPropertiesOf(state);
        writer.accept(pos, alongX ? placed.rotate(Rotation.COUNTERCLOCKWISE_90) : placed);

        if (support != null) {
            extendToBed(level, pos, placed, writer);
        }
    }

    private static void extendToBed(WorldGenLevel level, BlockPos top, BlockState state,
                                    BiConsumer<BlockPos, BlockState> writer) {
        for (BlockPos pos = top.below(); pos.getY() > level.getMinBuildHeight(); pos = pos.below()) {
            BlockState below = level.getBlockState(pos);

            // Grow through seagrass and kelp, but stop at solid waterlogged blocks.
            if (!below.isAir() && !below.liquid()
                    && (below.getFluidState().isEmpty() || !below.getCollisionShape(level, pos).isEmpty())) {
                break;
            }
            writer.accept(pos, state);
        }
    }

    /** Only these markers continue down through the water. All other blocks stay at template height. */
    private static Block supportMaterial(Block marker, Wood wood) {
        if (marker == Blocks.WARPED_FENCE) {
            return wood.fence();
        }
        if (marker == Blocks.YELLOW_STAINED_GLASS) {
            return wood.log();
        }
        return SUPPORTS.get(marker);
    }

    private static Block deckMaterial(Block marker, Wood wood) {
        if (marker == Blocks.OAK_LOG) {
            return wood.log();
        }
        if (marker == Blocks.OAK_SLAB || marker == Blocks.CRIMSON_SLAB) {
            return wood.slab();
        }
        if (marker == Blocks.OAK_STAIRS || marker == Blocks.CRIMSON_STAIRS) {
            return wood.stairs();
        }
        if (marker == Blocks.OAK_FENCE) {
            return wood.fence();
        }
        return DECK.getOrDefault(marker, marker);
    }

    private record Wood(Block log, Block slab, Block stairs, Block fence) {
        static Wood forBiome(Holder<Biome> biome) {
            var processor = FeatureProcessorModule.LOG_BIOME_PROCESSOR;
            return new Wood(processor.getLogBiomeVariant(biome).getBlock(),
                    processor.getSlabBiomeVariant(biome).getBlock(),
                    processor.getStairsBiomeVariant(biome).getBlock(),
                    processor.getFenceBiomeVariant(biome).getBlock());
        }
    }
}

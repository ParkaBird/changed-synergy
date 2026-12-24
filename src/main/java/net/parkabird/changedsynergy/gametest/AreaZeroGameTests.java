package net.parkabird.changedsynergy.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.data.worldgen.features.CaveFeatures;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraftforge.gametest.*;
import net.parkabird.changedsynergy.world.ResearchLabStructure;

@GameTestHolder("changed_synergy")
@PrefixGameTestTemplate(false)
public final class AreaZeroGameTests {
    @GameTest(templateNamespace = "changed_synergy", template = "hyena_camp_open", timeoutTicks = 120)
    public static void areaZeroDecoration(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var id = ResourceLocation.parse("changed_synergy:area_zero");
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id);
        for (String name : List.of("area_zero", "area_zero_fd")) {
            // Synthetic chunks only. The template starts in the center and extends into the east and south neighbors.
            List<ChunkAccess> chunks = new ArrayList<>();
            for (int z = -1; z <= 1; z++) for (int x = -1; x <= 1; x++) {
                var chunk = new ProtoChunk(new ChunkPos(x, z), UpgradeData.EMPTY, level,
                    level.registryAccess().registryOrThrow(Registries.BIOME), null);
                chunk.setStatus(ChunkStatus.CARVERS);
                chunks.add(chunk);
            }
            var center = chunks.get(4);
            var origin = new BlockPos(0, 0, 0);
            var piece = new ResearchLabStructure.Piece(level.getStructureManager(), ResourceLocation.parse("changed_synergy:" + name),
                origin, Rotation.NONE, false, 0, false, 71);
            var start = new StructureStart(structure, center.getPos(), 0, new PiecesContainer(List.of(piece)));
            center.setStartForStructure(structure, start);
            for (var c : chunks) c.addReferenceForStructure(structure, center.getPos().toLong());
            var region = new WorldGenRegion(level, chunks, ChunkStatus.FEATURES, 1);
            var random = RandomSource.create(1);
            var place = new PlacedFeature(Holder.direct(new ConfiguredFeature<>(Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(BlockStateProvider.simple(Blocks.AMETHYST_BLOCK)))), List.of());
            var room = new BlockPos(16, 23, 16);
            var wall = new BlockPos(0, 23, 26);
            var cave = new BlockPos(0, 23, 0);
            var surface = new BlockPos(16, 80, 16);
            region.setBlock(wall, Blocks.OBSIDIAN.defaultBlockState(), 2);
            for (var p:List.of(room, wall, cave, surface)) place.placeWithBiomeCheck(region, generator, random, p);
            helper.assertTrue(region.getBlockState(room).isAir(), name + " indoor air overwritten");
            helper.assertTrue(region.getBlockState(wall).is(Blocks.OBSIDIAN), name + " wall overwritten");
            helper.assertTrue(region.getBlockState(cave).is(Blocks.AMETHYST_BLOCK), name + " exterior blocked");
            helper.assertTrue(region.getBlockState(surface).is(Blocks.AMETHYST_BLOCK), name + " surface blocked");
            helper.assertTrue(region.setBlock(room, Blocks.CALCITE.defaultBlockState(), 2), name + " structure blocked");

            // Same seed, with the biome pass guarded and direct placement as the positive control.
            var features = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
            var vine = new PlacedFeature(features.getHolderOrThrow(CaveFeatures.CAVE_VINE), List.of());
            var vinePos = new BlockPos(16, 30, 16);
            region.setBlock(vinePos.above(), Blocks.STONE.defaultBlockState(), 2);
            vine.placeWithBiomeCheck(region, generator, RandomSource.create(3), vinePos);
            helper.assertTrue(region.getBlockState(vinePos).isAir(), name + " vine grew inside");
            vine.place(region, generator, RandomSource.create(3), vinePos);
            helper.assertTrue(!region.getBlockState(vinePos).isAir(), name + " vine control failed");

            var geode = new PlacedFeature(features.getHolderOrThrow(CaveFeatures.AMETHYST_GEODE), List.of());
            var centerPos = new BlockPos(14, 22, 14);
            var volume = BlockPos.betweenClosed(12, 13, 12, 30, 34, 30);
            for (var p : volume) region.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
            geode.placeWithBiomeCheck(region, generator, RandomSource.create(77), centerPos);
            for (var p : volume) helper.assertTrue(region.getBlockState(p).is(Blocks.STONE), name + " geode wrote into room");
            geode.place(region, generator, RandomSource.create(77), centerPos);
            int crystals = 0;
            for (var p : volume) if (region.getBlockState(p).is(Blocks.AMETHYST_BLOCK)) crystals++;
            helper.assertTrue(crystals > 0, name + " geode control failed");
        }
        helper.succeed();
    }
}

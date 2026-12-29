package net.parkabird.changedsynergy.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.Optional;
import java.util.WeakHashMap;
import net.ltxprogrammer.changed.world.features.structures.HangingBlockFixerProcessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.parkabird.changedsynergy.ChangedSynergyMod;

/** Contributed surface and sea-level templates, using Changed's template cover support. */
public final class ResearchLabStructure extends Structure {
    public static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, ChangedSynergyMod.MOD_ID);
    public static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, ChangedSynergyMod.MOD_ID);
    public static final RegistryObject<StructureType<ResearchLabStructure>> TYPE =
            TYPES.register("research_lab", () -> () -> ResearchLabStructure.CODEC);
    public static final RegistryObject<StructurePieceType> PIECE = PIECES.register("research_lab",
            () -> (StructurePieceType.StructureTemplateType) Piece::new);
    public static final Codec<ResearchLabStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance),
            ResourceLocation.CODEC.fieldOf("template").forGetter(s -> s.template),
            Codec.STRING.optionalFieldOf("farmersdelight_template", "").forGetter(s -> s.farmersDelightTemplate),
            Codec.STRING.optionalFieldOf("required_mod", "").forGetter(s -> s.requiredMod),
            Codec.intRange(-1, 64).optionalFieldOf("waterline", -1).forGetter(s -> s.waterline),
            Codec.intRange(0, 128).optionalFieldOf("ground_level", 0).forGetter(s -> s.groundLevel),
            Codec.intRange(0, 16).optionalFieldOf("max_terrain_slope", 6).forGetter(s -> s.maxTerrainSlope),
            Codec.intRange(0, 8).optionalFieldOf("clearing_radius", 0).forGetter(s -> s.clearingRadius),
            Codec.BOOL.optionalFieldOf("underground", false).forGetter(s -> s.underground)
    ).apply(instance, ResearchLabStructure::new));

    private final ResourceLocation template;
    private final String farmersDelightTemplate;
    private final String requiredMod;
    private final int waterline;
    private final int groundLevel;
    private final int maxTerrainSlope;
    private final int clearingRadius;
    private final boolean underground;

    public ResearchLabStructure(StructureSettings settings, ResourceLocation template, String farmersDelightTemplate,
                                String requiredMod, int waterline, int groundLevel, int maxTerrainSlope,
                                int clearingRadius, boolean underground) {
        super(settings);
        this.template = template;
        this.farmersDelightTemplate = farmersDelightTemplate;
        this.requiredMod = requiredMod;
        this.waterline = waterline;
        this.groundLevel = groundLevel;
        this.maxTerrainSlope = maxTerrainSlope;
        this.clearingRadius = clearingRadius;
        this.underground = underground;
    }

    private ResourceLocation effectiveTemplate(StructureTemplateManager manager) {
        if (!farmersDelightTemplate.isEmpty() && ModList.get().isLoaded("farmersdelight")) {
            ResourceLocation parsed = ResourceLocation.tryParse(farmersDelightTemplate);
            if (parsed != null && manager.get(parsed).isPresent()) return parsed;
        }
        return template;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        // Check before reading the palette: missing optional blocks must never become air.
        if (!requiredMod.isEmpty() && !ModList.get().isLoaded(requiredMod)) return Optional.empty();
        var chosenTemplate = effectiveTemplate(context.structureTemplateManager());
        var loaded = context.structureTemplateManager().get(chosenTemplate);
        if (loaded.isEmpty()) return Optional.empty();
        var size = loaded.get().getSize();
        if (groundLevel >= size.getY()) return Optional.empty();
        var rotation = taigaLandmark() ? Rotation.NONE : Rotation.getRandom(context.random());
        boolean nether = netherCamp();
        // A snowy mountain, cave chamber, Nether shelf, or broad lab rarely aligns on the candidate chunk center.
        int[][] offsets = underground || snowyCamp()
                ? new int[][]{{0, 0}, {-16, 0}, {16, 0}, {0, -16}, {0, 16}}
                : mountainCamp() || redSandCamp() || shoalCamp() || taigaLandmark() || swampMainCamp() || jungleCamp() || nether
                ? new int[][]{{0, 0}, {0, -16}, {0, 16}, {-16, 0}, {-16, -16}, {-16, 16}, {16, 0}, {16, -16}, {16, 16}}
                : new int[][]{{0, 0}};
        for (int[] offset : offsets) {
            var anchor = context.chunkPos().getMiddleBlockPosition(0).offset(offset[0], 0, offset[1]);
            if (underground || nether) {
                // Underground and Nether biomes are 3D noise slices; probe representative depths before terrain queries.
                boolean biomeOk = false;
                int[] probeYs = nether
                        ? new int[]{64, 48, 84, 36}
                        : isDeepCaveCamp() ? new int[]{-16, -32, -48, 0} : new int[]{16, 0, -24, 36};
                for (int probeY : probeYs) {
                    var sampled = context.biomeSource().getNoiseBiome(
                            net.minecraft.core.QuartPos.fromBlock(anchor.getX()), net.minecraft.core.QuartPos.fromBlock(probeY),
                            net.minecraft.core.QuartPos.fromBlock(anchor.getZ()), context.randomState().sampler());
                    if (context.validBiome().test(sampled) && (!underground || validUndergroundBiome(sampled))) {
                        biomeOk = true;
                        break;
                    }
                }
                if (!biomeOk) continue;
            } else {
                int probeY = waterline >= 0
                        ? context.chunkGenerator().getSeaLevel() - 1 - waterline
                        : Math.min(context.heightAccessor().getMaxBuildHeight() - 1, 256);
                if (!context.validBiome().test(context.biomeSource().getNoiseBiome(
                        net.minecraft.core.QuartPos.fromBlock(anchor.getX()), net.minecraft.core.QuartPos.fromBlock(probeY),
                        net.minecraft.core.QuartPos.fromBlock(anchor.getZ()), context.randomState().sampler()))) continue;
            }
            var position = underground ? undergroundPosition(context, size, rotation, anchor)
                    : nether ? netherPosition(context, size, rotation, anchor)
                    : groundPosition(context, size, rotation, anchor);
            if (position.isEmpty()) continue;
            var pos = position.get();
            int biomeY = underground ? pos.getY() + size.getY() / 2 : nether ? pos.getY() + 2 : pos.getY() + groundLevel;
            var finalBiome = context.biomeSource().getNoiseBiome(
                    net.minecraft.core.QuartPos.fromBlock(anchor.getX()), net.minecraft.core.QuartPos.fromBlock(biomeY),
                    net.minecraft.core.QuartPos.fromBlock(anchor.getZ()), context.randomState().sampler());
            if (!context.validBiome().test(finalBiome) || (underground && !validUndergroundBiome(finalBiome))) continue;
            return Optional.of(new GenerationStub(anchor.atY(biomeY), builder -> builder.addPiece(
                    new Piece(context.structureTemplateManager(), chosenTemplate, pos, rotation, waterline >= 0,
                            clearingRadius, underground, groundLevel))));
        }
        return Optional.empty();
    }

    private boolean isDeepCaveCamp() { return template.getPath().equals("stiger_hut"); }

    private boolean validUndergroundBiome(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
        if (!isDeepCaveCamp()) return true;
        return !biome.is(net.minecraft.world.level.biome.Biomes.DEEP_DARK)
                && !biome.is(net.minecraft.tags.BiomeTags.IS_OCEAN)
                && !biome.is(net.minecraft.tags.BiomeTags.IS_DEEP_OCEAN);
    }

    private boolean mountainCamp() { return CampPlacementRules.isMountainCamp(template.getPath()); }
    private boolean snowyCamp() { return !taigaLandmark() && CampPlacementRules.isSnowyCamp(template.getPath()); }
    private boolean redSandCamp() { return CampPlacementRules.canonicalPath(template.getPath()).equals("muddy_campsite"); }
    private boolean shoalCamp() { return CampPlacementRules.isShoalCamp(template.getPath()); }
    boolean taigaLandmark() { return CampPlacementRules.isTaigaLandmark(template.getPath()); }
    private boolean swampMainCamp() { return CampPlacementRules.usesSwampGridRetry(template.getPath()); }
    private boolean swampCamp() { return CampPlacementRules.isSwampCamp(template.getPath()); }
    boolean jungleCamp() { return CampPlacementRules.isJungleCamp(template.getPath()); }
    boolean netherCamp() { return CampPlacementRules.isNetherCamp(template.getPath()); }

    /**
     * Find an open Nether shelf strictly above the lava sea (Y=31) and below the bedrock ceiling (Y=127),
     * avoiding lava lakes, sheer ledges, and low ceilings where a house would feel embedded or floating.
     */
    private Optional<BlockPos> netherPosition(GenerationContext context, net.minecraft.core.Vec3i size,
                                              Rotation rotation, BlockPos anchor) {
        var center = StructureTemplate.transform(new BlockPos(size.getX() / 2, 0, size.getZ() / 2),
                Mirror.NONE, rotation, BlockPos.ZERO);
        var origin = anchor.subtract(center);
        int minFloor = CampPlacementRules.NETHER_MIN_FLOOR_Y;
        int maxFloor = Math.min(CampPlacementRules.NETHER_MAX_CEILING_Y - size.getY(), 96);
        if (maxFloor <= minFloor) return Optional.empty();
        var centerColumn = context.chunkGenerator().getBaseColumn(anchor.getX(), anchor.getZ(),
                context.heightAccessor(), context.randomState());
        int[] floors = new int[32];
        int floorCount = 0;
        for (int y = minFloor; y <= maxFloor && floorCount < floors.length; y++) {
            var below = centerColumn.getBlock(y - 1);
            if (!below.canOcclude() || !below.getFluidState().isEmpty() || below.is(Blocks.BEDROCK)) continue;
            if (centerColumn.getBlock(y).isAir()
                    && centerColumn.getBlock(y + 1).isAir()
                    && centerColumn.getBlock(y + 2).isAir()
                    && centerColumn.getBlock(y + 3).isAir()) {
                floors[floorCount++] = y;
            }
        }
        if (floorCount == 0) return Optional.empty();
        var random = context.random();
        for (int i = floorCount - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = floors[i];
            floors[i] = floors[j];
            floors[j] = tmp;
        }
        boolean dojo = CampPlacementRules.isSoulDojo(template.getPath());
        int[] xs = {0, size.getX() / 2, size.getX() - 1};
        int[] zs = {0, size.getZ() / 2, size.getZ() - 1};
        net.minecraft.world.level.NoiseColumn[][] columns = new net.minecraft.world.level.NoiseColumn[3][3];
        columns[1][1] = centerColumn;
        int midHead = Math.max(4, size.getY() / 2);
        int highHead = Math.max(midHead + 1, size.getY() - 3);
        int attempts = Math.min(floorCount, 16);
        for (int attempt = 0; attempt < attempts; attempt++) {
            int candY = floors[attempt];
            var candBiome = context.biomeSource().getNoiseBiome(
                    net.minecraft.core.QuartPos.fromBlock(anchor.getX()),
                    net.minecraft.core.QuartPos.fromBlock(candY + 1),
                    net.minecraft.core.QuartPos.fromBlock(anchor.getZ()),
                    context.randomState().sampler());
            if (!context.validBiome().test(candBiome)) continue;
            boolean centerClear = true;
            for (int hy = 0; hy <= size.getY() - 3; hy++) {
                if (!centerColumn.getBlock(candY + hy).isAir()) {
                    centerClear = false;
                    break;
                }
            }
            if (!centerClear) continue;
            int[] ground = new int[9];
            int idx = 0;
            int openHead = 0;
            int minSample = Integer.MAX_VALUE;
            int maxSample = Integer.MIN_VALUE;
            boolean ok = true;
            for (int ix = 0; ix < 3 && ok; ix++) {
                for (int iz = 0; iz < 3; iz++) {
                    var column = columns[ix][iz];
                    if (column == null) {
                        var sample = StructureTemplate.transform(new BlockPos(xs[ix], 0, zs[iz]),
                                Mirror.NONE, rotation, BlockPos.ZERO).offset(origin.getX(), 0, origin.getZ());
                        column = context.chunkGenerator().getBaseColumn(sample.getX(), sample.getZ(),
                                context.heightAccessor(), context.randomState());
                        columns[ix][iz] = column;
                    }
                    int found = -1;
                    for (int d = 0; d <= maxTerrainSlope; d++) {
                        int yUp = candY + d;
                        if (yUp <= maxFloor + 2 && isNetherShelfFloor(column, yUp)) {
                            found = yUp;
                            break;
                        }
                        if (d > 0) {
                            int yDown = candY - d;
                            if (yDown >= minFloor && isNetherShelfFloor(column, yDown)) {
                                found = yDown;
                                break;
                            }
                        }
                    }
                    if (found < 0) {
                        ok = false;
                        break;
                    }
                    // Reject any fluid (lava) near the floor or inside the lower building volume.
                    for (int fy = found - 2; fy <= found + 4; fy++) {
                        if (!column.getBlock(fy).getFluidState().isEmpty()) {
                            ok = false;
                            break;
                        }
                    }
                    if (!ok || !column.getBlock(found + 3).isAir()) {
                        ok = false;
                        break;
                    }
                    openHead++;
                    if (column.getBlock(found + midHead).isAir()) openHead++;
                    if (column.getBlock(found + highHead).isAir()) openHead++;
                    minSample = Math.min(minSample, found);
                    maxSample = Math.max(maxSample, found);
                    if (maxSample - minSample > maxTerrainSlope) {
                        ok = false;
                        break;
                    }
                    ground[idx++] = found;
                }
            }
            if (!ok || openHead < 24) continue;
            Arrays.sort(ground);
            int y = CampPlacementRules.netherAnchorY(ground[4], groundLevel);
            if (y < minFloor - 1 || y + size.getY() > CampPlacementRules.NETHER_MAX_CEILING_Y) continue;
            BlockPos base = origin.atY(y);
            if (dojo && !dojoClearance(context, base, rotation)) continue;
            return Optional.of(base);
        }
        return Optional.empty();
    }

    // Local probes follow the ridge, eaves and east gate through all four rotations.
    // Only sample these extra columns after a shelf passes the normal Nether checks.
    private static final int[][] DOJO_CLEARANCE = {
            {7, 2, 14}, {7, 8, 14}, {7, 14, 14},
            {3, 4, 9}, {3, 12, 9}, {12, 4, 9}, {12, 12, 9}, {15, 8, 5}
    };

    private static boolean dojoClearance(GenerationContext context, BlockPos base, Rotation rotation) {
        for (int[] probe : DOJO_CLEARANCE) {
            BlockPos at = StructureTemplate.transform(new BlockPos(probe[0], 0, probe[1]),
                    Mirror.NONE, rotation, BlockPos.ZERO).offset(base);
            var column = context.chunkGenerator().getBaseColumn(at.getX(), at.getZ(),
                    context.heightAccessor(), context.randomState());
            boolean supported = false;
            for (int dy = -4; dy <= probe[2]; dy++) {
                var state = column.getBlock(base.getY() + dy);
                if (!state.getFluidState().isEmpty() || state.is(Blocks.BEDROCK)) return false;
                if (dy <= 0 && state.canOcclude()) supported = true;
                if (dy >= 3 && !state.isAir()) return false;
            }
            if (!supported) return false;
        }
        return true;
    }

    private static boolean isNetherShelfFloor(net.minecraft.world.level.NoiseColumn column, int y) {
        var below = column.getBlock(y - 1);
        return below.canOcclude()
                && below.getFluidState().isEmpty()
                && !below.is(Blocks.BEDROCK)
                && column.getBlock(y).isAir()
                && column.getBlock(y + 1).isAir();
    }

    /**
     * Sit the authored living floor on a real cave floor inside an open chamber.
     * Requiring solid embedding carved rectangular voids next to lush caves; open-air
     * sampling keeps the cabin in the cavern instead of inside neighboring stone.
     */
    private Optional<BlockPos> undergroundPosition(GenerationContext context, net.minecraft.core.Vec3i size,
                                                   Rotation rotation, BlockPos anchor) {
        var center = StructureTemplate.transform(new BlockPos(size.getX() / 2, 0, size.getZ() / 2),
                Mirror.NONE, rotation, BlockPos.ZERO);
        var origin = anchor.subtract(center);
        int livingFloor = Math.max(1, groundLevel > 0 ? groundLevel : 6);
        int surface = context.chunkGenerator().getBaseHeight(anchor.getX(), anchor.getZ(),
                Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
        int minBuild = context.heightAccessor().getMinBuildHeight() + 8;
        int maxLiving = surface - (size.getY() - livingFloor) - 8;
        if (isDeepCaveCamp()) maxLiving = Math.min(maxLiving, 0);
        if (maxLiving <= minBuild + livingFloor) return Optional.empty();
        var centerColumn = context.chunkGenerator().getBaseColumn(anchor.getX(), anchor.getZ(),
                context.heightAccessor(), context.randomState());
        int[] floors = new int[64];
        int floorCount = 0;
        for (int y = minBuild + livingFloor; y <= maxLiving && floorCount < floors.length; y++) {
            var below = centerColumn.getBlock(y - 1);
            var here = centerColumn.getBlock(y);
            if (below.canOcclude() && below.getFluidState().isEmpty() && here.isAir()
                    && centerColumn.getBlock(y + 1).isAir()
                    && centerColumn.getBlock(y + 2).isAir()) floors[floorCount++] = y;
        }
        if (floorCount == 0) return Optional.empty();
        // Prefer mid-depth chambers; try a shuffled sample of discovered floors.
        var random = context.random();
        for (int i = floorCount - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = floors[i];
            floors[i] = floors[j];
            floors[j] = tmp;
        }
        int attempts = Math.min(floorCount, 24);
        int[] xs = {size.getX() / 2, size.getX() / 4, (size.getX() * 3) / 4, 0, size.getX() - 1};
        int[] zs = {size.getZ() / 2, size.getZ() / 4, (size.getZ() * 3) / 4, 0, size.getZ() - 1};
        net.minecraft.world.level.NoiseColumn[][] columns = new net.minecraft.world.level.NoiseColumn[5][5];
        columns[0][0] = centerColumn;
        int lowOffset = 1;
        int midOffset = Math.max(1, Math.min(8, (size.getY() - livingFloor) / 2));
        int highOffset = Math.max(1, Math.min(14, size.getY() - livingFloor - 2));
        for (int attempt = 0; attempt < attempts; attempt++) {
            int livingY = floors[attempt];
            int y = livingY - livingFloor;
            if (y < minBuild || y + size.getY() > surface - 5) continue;
            var livingBiome = context.biomeSource().getNoiseBiome(
                    net.minecraft.core.QuartPos.fromBlock(anchor.getX()), net.minecraft.core.QuartPos.fromBlock(livingY),
                    net.minecraft.core.QuartPos.fromBlock(anchor.getZ()), context.randomState().sampler());
            if (!context.validBiome().test(livingBiome) || !validUndergroundBiome(livingBiome)) continue;
            int solidFloor = 0;
            int openAir = 0;
            int remaining = 25;
            boolean possible = true;
            for (int ix = 0; ix < 5 && possible; ix++) {
                for (int iz = 0; iz < 5; iz++) {
                    var column = columns[ix][iz];
                    if (column == null) {
                        var sample = StructureTemplate.transform(new BlockPos(xs[ix], 0, zs[iz]),
                                Mirror.NONE, rotation, BlockPos.ZERO).offset(origin.getX(), 0, origin.getZ());
                        column = context.chunkGenerator().getBaseColumn(sample.getX(), sample.getZ(),
                                context.heightAccessor(), context.randomState());
                        columns[ix][iz] = column;
                    }
                    var support = column.getBlock(livingY - 1);
                    var subSupport = column.getBlock(livingY - 2);
                    var low = column.getBlock(livingY + lowOffset);
                    var mid = column.getBlock(livingY + midOffset);
                    var high = column.getBlock(livingY + highOffset);
                    if (!support.getFluidState().isEmpty() || !subSupport.getFluidState().isEmpty()
                            || !low.getFluidState().isEmpty() || !mid.getFluidState().isEmpty()) {
                        possible = false;
                        break;
                    }
                    if (support.canOcclude() || (support.isAir() && subSupport.canOcclude())) solidFloor++;
                    if (low.isAir()) openAir++;
                    if (mid.isAir()) openAir++;
                    if (high.isAir()) openAir++;
                    remaining--;
                    if (solidFloor + remaining < 18 || openAir + remaining * 3 < 45) {
                        possible = false;
                        break;
                    }
                }
            }
            // 5x5 footprint samples: need a real floor and an open chamber, not a solid wall pocket.
            if (possible) return Optional.of(new BlockPos(origin.getX(), y, origin.getZ()));
        }
        return Optional.empty();
    }

    private boolean drySurface(GenerationContext context, BlockPos sample, int floor, int surface) {
        if (surface == floor) return true;
        if (swampCamp()) {
            return surface - floor <= 2 && surface <= context.chunkGenerator().getSeaLevel() + 1;
        }
        if (!mountainCamp() && !snowyCamp() && !taigaLandmark() || surface - floor > 4) return false;
        var top = context.chunkGenerator().getBaseColumn(sample.getX(), sample.getZ(), context.heightAccessor(),
                context.randomState()).getBlock(surface - 1);
        return top.is(Blocks.POWDER_SNOW) || top.is(Blocks.SNOW) || top.is(Blocks.SNOW_BLOCK);
    }

    private Optional<BlockPos> groundPosition(GenerationContext context, net.minecraft.core.Vec3i size,
                                              Rotation rotation, BlockPos anchor) {
        var center = StructureTemplate.transform(new BlockPos(size.getX() / 2, 0, size.getZ() / 2),
                Mirror.NONE, rotation, BlockPos.ZERO);
        var origin = anchor.subtract(center);
        BlockPos[] samples = new BlockPos[9];
        int[] ground = new int[9];
        int index = 0;
        int minFloor = Integer.MAX_VALUE;
        int maxFloor = Integer.MIN_VALUE;
        for (int x : new int[]{0, size.getX() / 2, size.getX() - 1}) {
            for (int z : new int[]{0, size.getZ() / 2, size.getZ() - 1}) {
                var sample = StructureTemplate.transform(new BlockPos(x, 0, z), Mirror.NONE, rotation, BlockPos.ZERO).offset(origin);
                int floor = context.chunkGenerator().getBaseHeight(sample.getX(), sample.getZ(),
                        Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                // Vanilla badlands turn to terracotta at the upper fringe of the red-sand lowlands.
                if (redSandCamp() && floor > 70) return Optional.empty();
                minFloor = Math.min(minFloor, floor);
                maxFloor = Math.max(maxFloor, floor);
                if (waterline < 0 && maxFloor - minFloor > maxTerrainSlope) return Optional.empty();
                samples[index] = sample;
                ground[index++] = floor;
            }
        }
        int[] sorted = ground.clone();
        Arrays.sort(sorted);
        int y;
        int seaLevel = context.chunkGenerator().getSeaLevel();
        if (waterline >= 0) {
            y = seaLevel - 1 - waterline;
            if (shoalCamp()) {
                if (sorted[8] > seaLevel - 2 || sorted[0] < seaLevel - 20) return Optional.empty();
            } else if (sorted[8] > y + 3 || sorted[0] < y - 24) {
                return Optional.empty();
            }
        } else {
            if (sorted[8] - sorted[0] > maxTerrainSlope) return Optional.empty();
            if (swampCamp()) {
                // Require at least half the footprint to rest on solid swamp shoreline (not open deep pond).
                if (sorted[4] < seaLevel) return Optional.empty();
                y = CampPlacementRules.swampAnchorY(sorted[4], seaLevel, groundLevel);
            } else if (jungleCamp()) {
                y = CampPlacementRules.jungleAnchorY(ground[4], sorted[5], groundLevel);
            } else {
                y = sorted[4] - 1 - groundLevel;
            }
        }
        if (y <= context.heightAccessor().getMinBuildHeight() + 1
                || y + size.getY() >= context.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        for (int i = 0; i < 9; i++) {
            int surface = context.chunkGenerator().getBaseHeight(samples[i].getX(), samples[i].getZ(),
                    Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
            if (shoalCamp()) {
                if (surface != seaLevel || surface - ground[i] < 2 || surface - ground[i] > 20) return Optional.empty();
            } else if (waterline < 0 ? !drySurface(context, samples[i], ground[i], surface) : surface - ground[i] < waterline - 2) {
                return Optional.empty();
            }
        }
        if (waterline < 0 && clearingRadius > 0) {
            // Sample across the whole clearing at a stride scaled to the structure footprint; check slope before surface columns.
            int step = Math.max(8, Math.min(12, Math.min(size.getX(), size.getZ()) / 5));
            for (int x = -clearingRadius; x < size.getX() + clearingRadius; x += step) {
                for (int z = -clearingRadius; z < size.getZ() + clearingRadius; z += step) {
                    var sample = StructureTemplate.transform(new BlockPos(x, 0, z), Mirror.NONE, rotation, BlockPos.ZERO).offset(origin);
                    int floor = context.chunkGenerator().getBaseHeight(sample.getX(), sample.getZ(),
                            Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                    if (Math.abs(floor - sorted[4]) > maxTerrainSlope) return Optional.empty();
                    int surface = context.chunkGenerator().getBaseHeight(sample.getX(), sample.getZ(),
                            Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
                    if (!drySurface(context, sample, floor, surface)) return Optional.empty();
                }
            }
        }
        return Optional.of(new BlockPos(origin.getX(), y, origin.getZ()));
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }
    public boolean hasClearing() { return clearingRadius > 0; }

    private static boolean isTreeBlock(BlockState state) {
        return state.is(BlockTags.LOGS)
                || state.is(BlockTags.LEAVES)
                || state.is(Blocks.VINE)
                || state.is(Blocks.BEE_NEST)
                || state.is(Blocks.NETHER_WART_BLOCK)
                || state.is(Blocks.WARPED_WART_BLOCK)
                || state.is(Blocks.SHROOMLIGHT)
                || state.is(Blocks.WEEPING_VINES)
                || state.is(Blocks.WEEPING_VINES_PLANT)
                || state.is(Blocks.TWISTING_VINES)
                || state.is(Blocks.TWISTING_VINES_PLANT);
    }

    public static boolean blocksTreePlacement(WorldGenLevel level, BlockPos origin) {
        return matchesLabStructure(level, origin.getX() >> 4, origin.getZ() >> 4, 0,
                start -> containsTreeOrigin(start, origin));
    }

    /** A source outside the template can still drop lava or a basalt pillar through the open courtyard. */
    public static boolean aboveSoulDojo(WorldGenLevel level, BlockPos origin) {
        if (!(level instanceof WorldGenRegion region) || !region.getLevel().dimension().equals(net.minecraft.world.level.Level.NETHER))
            return false;
        return matchesLabStructure(level, origin.getX() >> 4, origin.getZ() >> 4, 0, start -> {
            if (start == null || !start.isValid()) return false;
            for (var piece : start.getPieces()) {
                if (!(piece instanceof Piece lab) || !lab.soulDojo()) continue;
                var box = lab.footprintBox();
                if (origin.getY() >= box.minY() && origin.getX() >= box.minX() - 2 && origin.getX() <= box.maxX() + 2
                        && origin.getZ() >= box.minZ() - 2 && origin.getZ() <= box.maxZ() + 2) return true;
            }
            return false;
        });
    }

    public static boolean blocksHugeFungusPlacement(WorldGenLevel level, BlockPos origin) {
        // Check a 3x3 chunk neighborhood so structures sitting just across a chunk border still keep huge fungi clear.
        return matchesLabStructure(level, origin.getX() >> 4, origin.getZ() >> 4, 1,
                start -> containsHugeFungusOrigin(start, origin));
    }

    private static boolean matchesLabStructure(
            WorldGenLevel level,
            int centerChunkX,
            int centerChunkZ,
            int chunkRadius,
            java.util.function.Predicate<StructureStart> predicate) {
        if (!(level instanceof WorldGenRegion)) return false;
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int rx = centerChunkX + dx;
                int rz = centerChunkZ + dz;
                if (!level.hasChunk(rx, rz)) continue;
                var chunk = level.getChunk(rx, rz, ChunkStatus.STRUCTURE_REFERENCES, false);
                if (chunk == null) continue;
                for (var entry : chunk.getAllStarts().entrySet()) {
                    if (entry.getKey() instanceof ResearchLabStructure && predicate.test(entry.getValue())) {
                        return true;
                    }
                }
                for (var entry : chunk.getAllReferences().entrySet()) {
                    if (!(entry.getKey() instanceof ResearchLabStructure)) continue;
                    for (long packed : entry.getValue()) {
                        int sx = ChunkPos.getX(packed);
                        int sz = ChunkPos.getZ(packed);
                        if (!level.hasChunk(sx, sz)) continue;
                        var startChunk = level.getChunk(sx, sz, ChunkStatus.STRUCTURE_STARTS, false);
                        if (startChunk != null && predicate.test(startChunk.getStartForStructure(entry.getKey()))) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static boolean containsHugeFungusOrigin(StructureStart start, BlockPos origin) {
        if (start == null || !start.isValid()) return false;
        for (var piece : start.getPieces()) {
            boolean nether = piece instanceof Piece lab && lab.netherCamp();
            var box = piece instanceof Piece lab && (lab.areaZero() || lab.swampCamp() || nether)
                    ? lab.footprintBox() : piece.getBoundingBox();
            int margin = nether ? CampPlacementRules.NETHER_HUGE_FUNGUS_MARGIN : 0;
            if (CampPlacementRules.isWithinHorizontalMargin(
                    origin.getX(), origin.getY(), origin.getZ(),
                    box.minX(), box.minY(), box.minZ(),
                    box.maxX(), box.maxY(), box.maxZ(),
                    margin, 4, 8)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsTreeOrigin(StructureStart start, BlockPos origin) {
        if (start == null || !start.isValid()) return false;
        for (var piece : start.getPieces()) {
            var box = piece instanceof Piece lab && (lab.areaZero() || lab.swampCamp() || lab.netherCamp())
                    ? lab.footprintBox() : piece.getBoundingBox();
            if (origin.getX() >= box.minX() && origin.getX() <= box.maxX()
                    && origin.getZ() >= box.minZ() && origin.getZ() <= box.maxZ()
                    && origin.getY() >= box.minY() - 2 && origin.getY() <= box.maxY() + 8) {
                return true;
            }
        }
        return false;
    }

    public static final class Piece extends TemplateStructurePiece {
        private static final int SWAMP_SKIRT = 4;
        private static final WeakHashMap<StructureTemplate, boolean[]> SWAMP_FOOTPRINTS = new WeakHashMap<>();
        private static final WeakHashMap<StructureTemplate, boolean[]> PROTECTED_VOLUMES = new WeakHashMap<>();
        private final boolean ocean;
        private final int clearingRadius;
        private final boolean underground;
        private final int groundLevel;
        private final boolean skirtBlended;
        // Used only during placement; the piece saves its radius and rotation, not this processor.
        private static final BlockIgnoreProcessor RESTORE_CHANGED = new BlockIgnoreProcessor(java.util.List.of()) {
            @Override public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos origin, BlockPos pivot,
                    StructureTemplate.StructureBlockInfo original, StructureTemplate.StructureBlockInfo placed, StructurePlaceSettings settings) {
                if(settings.getBoundingBox()!=null && !settings.getBoundingBox().isInside(placed.pos()))return null;
                var expected=placed.state().mirror(settings.getMirror()).rotate(settings.getRotation());
                var current=level.getBlockState(placed.pos());
                return current.equals(expected) || placed.nbt()!=null && current.is(expected.getBlock()) ? null : placed;
            }
        };
        // Rebase world-space entity tags exported into templates onto the placed structure coordinates.
        private static final BlockIgnoreProcessor FIX_WORLD_ENTITY_COORDS = new BlockIgnoreProcessor(java.util.List.of()) {
            @Override
            public StructureTemplate.StructureEntityInfo processEntity(
                    LevelReader level, BlockPos origin, StructureTemplate.StructureEntityInfo raw,
                    StructureTemplate.StructureEntityInfo placed, StructurePlaceSettings settings, StructureTemplate template) {
                if (placed == null || placed.nbt == null) return placed;
                CompoundTag rebased = StructureNbtRebaser.rebaseEntityTag(
                        raw == null ? null : raw.nbt, placed.nbt, placed.blockPos,
                        settings.getMirror(), settings.getRotation());
                return rebased == null ? placed : new StructureTemplate.StructureEntityInfo(placed.pos, placed.blockPos, rebased);
            }
        };
        // Rebase Create multiblock, elevator, wireless redstone link, and fluid pipe open-end coordinates.
        private static final BlockIgnoreProcessor FIX_CREATE_BLOCK_ENTITIES = new BlockIgnoreProcessor(java.util.List.of()) {
            @Override
            public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos origin, BlockPos pivot,
                    StructureTemplate.StructureBlockInfo original, StructureTemplate.StructureBlockInfo placed, StructurePlaceSettings settings) {
                if (placed == null || placed.nbt() == null) return placed;
                CompoundTag rebased = StructureNbtRebaser.rebaseCreateBlockEntity(
                        placed.nbt(), original.pos(), placed.pos(),
                        settings.getMirror(), settings.getRotation());
                return rebased == null ? placed : new StructureTemplate.StructureBlockInfo(placed.pos(), placed.state(), rebased);
            }
        };

        public Piece(StructureTemplateManager manager, ResourceLocation template, BlockPos position, Rotation rotation, boolean ocean,
                     int clearingRadius, boolean underground, int groundLevel) {
            super(PIECE.get(), 0, manager, template, template.toString(), settings(rotation), position);
            this.ocean = ocean;
            this.clearingRadius = clearingRadius;
            this.underground = underground;
            this.groundLevel = groundLevel;
            this.skirtBlended = taigaLandmark();
            expandClearing();
            expandSkirt();
        }

        public Piece(StructureTemplateManager manager, CompoundTag tag) {
            super(PIECE.get(), tag, manager, location -> settings(Rotation.valueOf(tag.getString("Rot"))));
            this.ocean = tag.getBoolean("Ocean");
            this.clearingRadius = tag.getInt("Clearing");
            this.underground = tag.getBoolean("Underground");
            this.groundLevel = tag.getInt("GroundLevel");
            this.skirtBlended = tag.getBoolean("SkirtBlended");
            expandClearing();
            expandSkirt();
        }

        private void expandClearing() {
            if (clearingRadius > 0) boundingBox = new BoundingBox(boundingBox.minX() - clearingRadius, boundingBox.minY(),
                    boundingBox.minZ() - clearingRadius, boundingBox.maxX() + clearingRadius, boundingBox.maxY(), boundingBox.maxZ() + clearingRadius);
        }

        private void expandSkirt() {
            int skirt = taigaLandmark() ? AreaZeroTerrain.SKIRT : (swampCamp() || netherCamp()) ? SWAMP_SKIRT : 0;
            if (skirt <= 0) return;
            boundingBox = new BoundingBox(boundingBox.minX() - skirt, boundingBox.minY(), boundingBox.minZ() - skirt,
                    boundingBox.maxX() + skirt, boundingBox.maxY(), boundingBox.maxZ() + skirt);
        }

        boolean areaZero() { return taigaLandmark(); }

        java.util.function.Predicate<BlockPos> protectedInterior() {
            return AreaZeroTerrain.interior(this, groundLevel);
        }

        /** Nether buildings keep interior air too. The canopy leaves room for bamboo below its decks. */
        java.util.function.Predicate<BlockPos> protectedTemplateVolume() {
            boolean[] volume = templateVolume();
            var size = template.getSize();
            int sx = size.getX();
            int sy = size.getY();
            int sz = size.getZ();
            BoundingBox box = footprintBox();
            Rotation inv = inverseRotation(placeSettings.getRotation());
            BlockPos origin = templatePosition;
            return pos -> {
                if (!box.isInside(pos)) return false;
                var local = StructureTemplate.transform(
                        new BlockPos(pos.getX() - origin.getX(), pos.getY() - origin.getY(), pos.getZ() - origin.getZ()),
                        Mirror.NONE, inv, BlockPos.ZERO);
                int lx = local.getX();
                int ly = local.getY();
                int lz = local.getZ();
                if (lx < 0 || lx >= sx || ly < 0 || ly >= sy || lz < 0 || lz >= sz) return false;
                return volume[(ly * sx + lx) * sz + lz];
            };
        }

        private static ListTag firstPalette(CompoundTag saved) {
            ListTag palette = saved.getList("palette", Tag.TAG_COMPOUND);
            if (!palette.isEmpty()) return palette;
            return saved.getList("palettes", Tag.TAG_LIST).getList(0);
        }

        private boolean[] templateVolume() {
            synchronized (PROTECTED_VOLUMES) {
                var cached = PROTECTED_VOLUMES.get(template);
                if (cached != null) return cached;
            }
            var size = template.getSize();
            int sx = size.getX();
            int sy = size.getY();
            int sz = size.getZ();
            boolean[] mask = new boolean[sx * sy * sz];
            CompoundTag saved = template.save(new CompoundTag());
            // BambooFeature writes its tip at the first obstruction. Block that write while
            // still allowing the stalk and leaves to generate through empty space below.
            boolean canopy = jungleCamp();
            ListTag palette = firstPalette(saved);
            ListTag blocks = saved.getList("blocks", Tag.TAG_COMPOUND);
            for (int i = 0; i < blocks.size(); i++) {
                CompoundTag block = blocks.getCompound(i);
                if (canopy && !CampPlacementRules.protectCanopyBlock(
                        palette.getCompound(block.getInt("state")).getString("Name"))) continue;
                ListTag pos = block.getList("pos", Tag.TAG_INT);
                if (pos.size() != 3) continue;
                int lx = pos.getInt(0);
                int ly = pos.getInt(1);
                int lz = pos.getInt(2);
                if (lx >= 0 && lx < sx && ly >= 0 && ly < sy && lz >= 0 && lz < sz) {
                    mask[(ly * sx + lx) * sz + lz] = true;
                }
            }
            synchronized (PROTECTED_VOLUMES) {
                PROTECTED_VOLUMES.put(template, mask);
            }
            return mask;
        }

        boolean skirtBlended() { return skirtBlended; }

        BlockPos templateOrigin() { return templatePosition; }

        StructureTemplate structureTemplate() { return template; }

        Rotation placementRotation() { return placeSettings.getRotation(); }

        /** Template footprint. The piece box is larger by the blend skirt, which must still grow trees. */
        BoundingBox footprintBox() {
            var size = template.getSize();
            var rotated = StructureTemplate.transform(new BlockPos(size.getX() - 1, size.getY() - 1, size.getZ() - 1),
                    Mirror.NONE, placeSettings.getRotation(), BlockPos.ZERO);
            int minX = Math.min(templatePosition.getX(), templatePosition.getX() + rotated.getX());
            int maxX = Math.max(templatePosition.getX(), templatePosition.getX() + rotated.getX());
            int minZ = Math.min(templatePosition.getZ(), templatePosition.getZ() + rotated.getZ());
            int maxZ = Math.max(templatePosition.getZ(), templatePosition.getZ() + rotated.getZ());
            return new BoundingBox(minX, templatePosition.getY(), minZ, maxX,
                    templatePosition.getY() + size.getY() - 1, maxZ);
        }

        public boolean hasClearing() { return clearingRadius > 0; }
        private boolean mountainCamp() { return CampPlacementRules.isMountainCamp(templateName); }
        private boolean snowyCamp() { return CampPlacementRules.isSnowyCamp(templateName); }
        private boolean shoalCamp() { return CampPlacementRules.isShoalCamp(templateName); }
        private boolean taigaLandmark() { return CampPlacementRules.isTaigaLandmark(templateName); }
        private boolean swampCamp() { return CampPlacementRules.isSwampCamp(templateName); }
        boolean jungleCamp() { return CampPlacementRules.isJungleCamp(templateName); }
        boolean netherCamp() { return CampPlacementRules.isNetherCamp(templateName); }
        private boolean soulDojo() { return CampPlacementRules.isSoulDojo(templateName); }
        private boolean warpedNetherCamp() { return CampPlacementRules.isWarpedNetherCamp(templateName); }

        private static final BlockIgnoreProcessor PRESERVE_TREES_IN_AIR = new BlockIgnoreProcessor(java.util.List.of()) {
            @Override
            public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos origin, BlockPos pivot,
                    StructureTemplate.StructureBlockInfo original, StructureTemplate.StructureBlockInfo placed, StructurePlaceSettings settings) {
                if (placed.state().isAir() && isTreeBlock(level.getBlockState(placed.pos()))) return null;
                return placed;
            }
        };

        /**
         * Skip placing baked-in jungle bamboo stalks inside pre-existing solid ground so sloped hills
         * blend cleanly without 1x1 vertical shafts punched into the hillside.
         */
        private static final BlockIgnoreProcessor PRESERVE_GROUND_OVER_BAMBOO = new BlockIgnoreProcessor(java.util.List.of()) {
            @Override
            public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos origin, BlockPos pivot,
                    StructureTemplate.StructureBlockInfo original, StructureTemplate.StructureBlockInfo placed, StructurePlaceSettings settings) {
                if (placed != null && placed.state().is(Blocks.BAMBOO)) {
                    BlockState current = level.getBlockState(placed.pos());
                    if (!current.isAir() && current.getFluidState().isEmpty()
                            && current.isFaceSturdy(level, placed.pos(), Direction.UP) && !isTreeBlock(current)) {
                        return null;
                    }
                }
                return placed;
            }
        };

        private static final BlockIgnoreProcessor IGNORE_STRUCTURE_MARKERS =
                new BlockIgnoreProcessor(java.util.List.of(Blocks.STRUCTURE_BLOCK, Blocks.STRUCTURE_VOID));

        public static StructurePlaceSettings settings(Rotation rotation) {
            return new StructurePlaceSettings().setRotation(rotation).setMirror(Mirror.NONE)
                    .setKeepLiquids(false).setKnownShape(true).setIgnoreEntities(false)
                    .addProcessor(IGNORE_STRUCTURE_MARKERS)
                    .addProcessor(HangingBlockFixerProcessor.INSTANCE)
                    .addProcessor(PRESERVE_TREES_IN_AIR)
                    .addProcessor(FIX_CREATE_BLOCK_ENTITIES)
                    .addProcessor(FIX_WORLD_ENTITY_COORDS);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            super.addAdditionalSaveData(context, tag);
            tag.putString("Rot", placeSettings.getRotation().name());
            tag.putBoolean("Ocean", ocean);
            tag.putInt("Clearing", clearingRadius);
            tag.putBoolean("Underground", underground);
            tag.putInt("GroundLevel", groundLevel);
            tag.putBoolean("SkirtBlended", skirtBlended);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                                RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            // Neighbor shapes must wait until adjoining chunks finish their multipart furniture.
            var localSettings = settings(placeSettings.getRotation()).setBoundingBox(clip);
            // Underground rooms must also replace stray vines, leaves and logs from earlier steps.
            if (areaZero() || soulDojo()) localSettings.popProcessor(PRESERVE_TREES_IN_AIR);
            if (jungleCamp()) localSettings.addProcessor(PRESERVE_GROUND_OVER_BAMBOO);
            if (hasClearing()) clearLandscape(level, clip, false);
            template.placeInWorld(level, templatePosition, pivot, localSettings, random,
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (snowyCamp()) syncSnowyGrass(level, clip);
            // Cave shells already replace stone; do not pour deep foundations into neighboring voids.
            if (underground) {
                if (groundLevel == 1) {
                    int base = templatePosition.getY();
                    for (int x = Math.max(clip.minX(), boundingBox.minX()); x <= Math.min(clip.maxX(), boundingBox.maxX()); x++) {
                        for (int z = Math.max(clip.minZ(), boundingBox.minZ()); z <= Math.min(clip.maxZ(), boundingBox.maxZ()); z++) {
                            var top = new BlockPos(x, base, z);
                            var state = level.getBlockState(top);
                            if (!state.isFaceSturdy(level, top, Direction.DOWN) || !state.getFluidState().isEmpty()) continue;
                            for (int depth = 1; depth <= 3; depth++) {
                                var below = top.below(depth);
                                if (below.getY() <= level.getMinBuildHeight() || !clip.isInside(below)) break;
                                var old = level.getBlockState(below);
                                if (!old.isAir() && old.getFluidState().isEmpty()) break;
                                level.setBlock(below, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), 2);
                            }
                        }
                    }
                }
                return;
            }
            // Fill only beneath actual load-bearing base blocks, inside the current chunk.
            // The blend skirt enlarges the piece box; foundations stay on the template footprint.
            boolean shoal = shoalCamp();
            boolean swamp = swampCamp();
            boolean jungle = jungleCamp();
            boolean nether = netherCamp();
            int skirt = taigaLandmark() ? AreaZeroTerrain.SKIRT : (swamp || nether) ? SWAMP_SKIRT : 0;
            int footMinX = boundingBox.minX() + skirt;
            int footMaxX = boundingBox.maxX() - skirt;
            int footMinZ = boundingBox.minZ() + skirt;
            int footMaxZ = boundingBox.maxZ() - skirt;
            int base = templatePosition.getY() + (ocean && !shoal ? 1 : 0);
            for (int x = Math.max(clip.minX(), footMinX); x <= Math.min(clip.maxX(), footMaxX); x++) {
                for (int z = Math.max(clip.minZ(), footMinZ); z <= Math.min(clip.maxZ(), footMaxZ); z++) {
                    var top = new BlockPos(x, base, z);
                    var state = level.getBlockState(top);
                    if (jungle) {
                        groundJungleColumn(level, clip, top, state);
                        continue;
                    }
                    if (nether) {
                        if (!isInSwampFootprint(x, z)) continue;
                        if (!state.isFaceSturdy(level, top, Direction.DOWN) || !state.getFluidState().isEmpty()) continue;
                        var support = Blocks.NETHERRACK.defaultBlockState();
                        for (int depth = 1; depth <= 16; depth++) {
                            var below = top.below(depth);
                            if (below.getY() <= level.getMinBuildHeight() || !clip.isInside(below)) break;
                            var old = level.getBlockState(below);
                            if (!old.isAir() && old.getFluidState().isEmpty()
                                    && old.isFaceSturdy(level, below, Direction.UP) && !isTreeBlock(old)) break;
                            level.setBlock(below, support, 2);
                        }
                        continue;
                    }
                    if (shoal) {
                        if (!state.is(BlockTags.FENCES)) continue;
                        var baseSupport = state.getBlock().defaultBlockState();
                        for (int depth = 1; depth <= 32; depth++) {
                            var below = top.below(depth);
                            if (below.getY() <= level.getMinBuildHeight() || !clip.isInside(below)) break;
                            var old = level.getBlockState(below);
                            if (!old.isAir() && old.getFluidState().isEmpty()) break;
                            var columnState = baseSupport.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)
                                    ? baseSupport.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, !old.getFluidState().isEmpty())
                                    : baseSupport;
                            level.setBlock(below, columnState, 2);
                        }
                        continue;
                    }
                    if (swamp) {
                        if (!isInSwampFootprint(x, z)) continue;
                        boolean mangrove = level.getBiome(top).is(Biomes.MANGROVE_SWAMP);
                        if (mangrove && (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT))) {
                            state = Blocks.MUD.defaultBlockState();
                            level.setBlock(top, state, 2);
                        }
                        if (!state.isFaceSturdy(level, top, Direction.DOWN) || !state.getFluidState().isEmpty()) continue;
                        var support = mangrove ? Blocks.MUD.defaultBlockState() : Blocks.DIRT.defaultBlockState();
                        for (int depth = 1; depth <= 10; depth++) {
                            var below = top.below(depth);
                            if (below.getY() <= level.getMinBuildHeight() || !clip.isInside(below)) break;
                            var old = level.getBlockState(below);
                            if (!old.isAir() && old.getFluidState().isEmpty()
                                    && old.isFaceSturdy(level, below, Direction.UP) && !isTreeBlock(old)) break;
                            level.setBlock(below, support, 2);
                        }
                        continue;
                    }
                    if (!state.isFaceSturdy(level, top, Direction.DOWN) || !state.getFluidState().isEmpty()) continue;
                    // Gravel/sand must not also serve as their own unsupported foundation.
                    var support = state.getBlock() instanceof FallingBlock ? Blocks.DIRT.defaultBlockState() : state;
                    for (int depth = 1; depth <= (ocean ? 26 : mountainCamp() ? 16 : 8); depth++) {
                        var below = top.below(depth);
                        if (below.getY() <= level.getMinBuildHeight() || !clip.isInside(below)) break;
                        var old = level.getBlockState(below);
                        if (!old.isAir() && old.getFluidState().isEmpty()) break;
                        level.setBlock(below, support, 2);
                    }
                }
            }
            if (swamp) {
                var randomState = level.getLevel().getChunkSource().randomState();
                blendSwampSkirt(level, generator, randomState, clip);
            }
            if (nether) {
                blendNetherSkirt(level, clip);
            }
            if (taigaLandmark() && placeSettings.getRotation() == Rotation.NONE) {
                var randomState = level.getLevel().getChunkSource().randomState();
                AreaZeroTerrain.blend(template, templatePosition, level, generator, randomState, clip);
            }
        }

        private void groundJungleColumn(WorldGenLevel level, BoundingBox clip, BlockPos top, BlockState state) {
            boolean isLog = state.is(Blocks.JUNGLE_LOG);
            boolean isFence = state.is(Blocks.OAK_FENCE);
            boolean isBamboo = state.is(Blocks.BAMBOO);
            boolean isEntranceStep = state.is(Blocks.BAMBOO_SLAB) || state.is(Blocks.JUNGLE_SLAB);
            boolean isClimb = state.is(Blocks.LADDER)
                    || "farmersdelight:rope".equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
            if (!isLog && !isFence && !isBamboo && !isEntranceStep && !isClimb) return;
            BlockState fill = isEntranceStep
                    ? Blocks.JUNGLE_PLANKS.defaultBlockState()
                    : isBamboo ? Blocks.BAMBOO.defaultBlockState() : state;
            int maxDepth = isEntranceStep ? 16 : 20;
            for (int depth = 1; depth <= maxDepth; depth++) {
                var below = top.below(depth);
                if (below.getY() <= level.getMinBuildHeight() || !clip.isInside(below)) break;
                var old = level.getBlockState(below);
                boolean inFluid = !old.getFluidState().isEmpty();
                if ((isBamboo || isClimb) && inFluid) break;
                if (!old.isAir() && !inFluid && old.isFaceSturdy(level, below, Direction.UP) && !isTreeBlock(old)) {
                    break;
                }
                BlockState placed = fill;
                if (isFence && placed.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)) {
                    placed = placed.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, inFluid);
                }
                level.setBlock(below, placed, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }

        private static Rotation inverseRotation(Rotation rot) {
            return switch (rot) {
                case NONE -> Rotation.NONE;
                case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
                case CLOCKWISE_180 -> Rotation.CLOCKWISE_180;
                case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            };
        }

        private boolean[] swampFootprint() {
            synchronized (SWAMP_FOOTPRINTS) {
                var cached = SWAMP_FOOTPRINTS.get(template);
                if (cached != null) return cached;
            }
            var size = template.getSize();
            int sx = size.getX();
            int sz = size.getZ();
            boolean[] mask = new boolean[sx * sz];
            CompoundTag saved = template.save(new CompoundTag());
            ListTag palette = firstPalette(saved);
            ListTag blocks = saved.getList("blocks", Tag.TAG_COMPOUND);
            for (int i = 0; i < blocks.size(); i++) {
                CompoundTag block = blocks.getCompound(i);
                ListTag pos = block.getList("pos", Tag.TAG_INT);
                if (pos.size() != 3 || pos.getInt(1) != 0) continue;
                int stateIdx = block.getInt("state");
                if (stateIdx < 0 || stateIdx >= palette.size()) continue;
                String name = palette.getCompound(stateIdx).getString("Name");
                if ("minecraft:air".equals(name) || "minecraft:cave_air".equals(name)
                        || "minecraft:structure_void".equals(name)) continue;
                int lx = pos.getInt(0);
                int lz = pos.getInt(2);
                if (lx >= 0 && lx < sx && lz >= 0 && lz < sz) {
                    mask[lx * sz + lz] = true;
                }
            }
            synchronized (SWAMP_FOOTPRINTS) {
                SWAMP_FOOTPRINTS.put(template, mask);
            }
            return mask;
        }

        private boolean isInSwampFootprint(int worldX, int worldZ) {
            var size = template.getSize();
            var local = StructureTemplate.transform(
                    new BlockPos(worldX - templatePosition.getX(), 0, worldZ - templatePosition.getZ()),
                    Mirror.NONE, inverseRotation(placeSettings.getRotation()), BlockPos.ZERO);
            int lx = local.getX();
            int lz = local.getZ();
            if (lx < 0 || lx >= size.getX() || lz < 0 || lz >= size.getZ()) return false;
            return swampFootprint()[lx * size.getZ() + lz];
        }

        /** Smoothly ramps adjacent dry swamp banks toward y=0 without filling open swamp water. */
        private void blendSwampSkirt(WorldGenLevel level, ChunkGenerator generator,
                                     net.minecraft.world.level.levelgen.RandomState randomState, BoundingBox clip) {
            boolean[] mask = swampFootprint();
            var size = template.getSize();
            int sx = size.getX();
            int sz = size.getZ();
            Rotation inv = inverseRotation(placeSettings.getRotation());
            int edgeTop = templatePosition.getY();
            var cursor = new BlockPos.MutableBlockPos();
            int minX = Math.max(clip.minX(), boundingBox.minX());
            int maxX = Math.min(clip.maxX(), boundingBox.maxX());
            int minZ = Math.max(clip.minZ(), boundingBox.minZ());
            int maxZ = Math.min(clip.maxZ(), boundingBox.maxZ());
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    var local = StructureTemplate.transform(
                            new BlockPos(x - templatePosition.getX(), 0, z - templatePosition.getZ()),
                            Mirror.NONE, inv, BlockPos.ZERO);
                    int lx = local.getX();
                    int lz = local.getZ();
                    int dist = nearestMaskDistance(mask, sx, sz, lx, lz, SWAMP_SKIRT);
                    if (dist <= 0 || dist > SWAMP_SKIRT) continue;
                    int world = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, randomState);
                    int ocean = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState);
                    // Preserve open swamp water, lily pads, and submerged banks untouched.
                    if (world > ocean) continue;
                    int naturalTop = world - 1;
                    int target = AreaZeroTerrain.blendTop(edgeTop, naturalTop, dist, SWAMP_SKIRT);
                    if (target == naturalTop) continue;
                    int low = Math.max(level.getMinBuildHeight(), Math.min(target - 2, naturalTop));
                    int high = Math.min(level.getMaxBuildHeight() - 1, Math.max(target, naturalTop) + 1);
                    boolean allNatural = true;
                    for (int y = low; y <= high; y++) {
                        if (!clip.isInside(cursor.set(x, y, z))) continue;
                        BlockState cur = level.getBlockState(cursor);
                        if (!cur.isAir() && !AreaZeroTerrain.isNatural(cur)) {
                            allNatural = false;
                            break;
                        }
                    }
                    if (!allNatural) continue;
                    for (int y = high; y > target; y--) {
                        if (!clip.isInside(cursor.set(x, y, z))) continue;
                        BlockState cur = level.getBlockState(cursor);
                        if (cur.isAir() || AreaZeroTerrain.isNatural(cur)) {
                            level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                    cursor.set(x, target, z);
                    boolean mangrove = clip.isInside(cursor) && level.getBiome(cursor).is(Biomes.MANGROVE_SWAMP);
                    if (clip.isInside(cursor)) {
                        level.setBlock(cursor, mangrove ? Blocks.MUD.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                    }
                    BlockState subFill = mangrove ? Blocks.MUD.defaultBlockState() : Blocks.DIRT.defaultBlockState();
                    for (int y = target - 1; y >= low; y--) {
                        if (!clip.isInside(cursor.set(x, y, z))) break;
                        BlockState cur = level.getBlockState(cursor);
                        if (!cur.isAir() && cur.getFluidState().isEmpty()
                                && cur.isFaceSturdy(level, cursor, Direction.UP) && y < target - 2) break;
                        if (cur.isAir() || AreaZeroTerrain.isNatural(cur)) {
                            level.setBlock(cursor, subFill, 2);
                        }
                    }
                }
            }
        }

        private static int nearestMaskDistance(boolean[] mask, int sx, int sz, int lx, int lz, int radius) {
            if (lx >= 0 && lx < sx && lz >= 0 && lz < sz && mask[lx * sz + lz]) return 0;
            int bestD2 = Integer.MAX_VALUE;
            int x0 = Math.max(0, lx - radius);
            int x1 = Math.min(sx - 1, lx + radius);
            int z0 = Math.max(0, lz - radius);
            int z1 = Math.min(sz - 1, lz + radius);
            for (int nx = x0; nx <= x1; nx++) {
                for (int nz = z0; nz <= z1; nz++) {
                    if (!mask[nx * sz + nz]) continue;
                    int dx = nx - lx;
                    int dz = nz - lz;
                    int d2 = dx * dx + dz * dz;
                    if (d2 < bestD2) bestD2 = d2;
                }
            }
            return bestD2 == Integer.MAX_VALUE ? -1 : (int) Math.ceil(Math.sqrt(bestD2));
        }

        private static boolean isNaturalNetherGround(BlockState state) {
            return state.is(Blocks.NETHERRACK)
                    || state.is(Blocks.CRIMSON_NYLIUM)
                    || state.is(Blocks.WARPED_NYLIUM)
                    || state.is(Blocks.SOUL_SAND)
                    || state.is(Blocks.SOUL_SOIL)
                    || state.is(Blocks.BLACKSTONE)
                    || state.is(Blocks.BASALT)
                    || state.is(Blocks.GRAVEL)
                    || state.is(Blocks.NETHER_QUARTZ_ORE)
                    || state.is(Blocks.NETHER_GOLD_ORE)
                    || state.is(Blocks.MAGMA_BLOCK);
        }

        private static boolean isNaturalNetherFlora(BlockState state) {
            return state.is(Blocks.CRIMSON_ROOTS)
                    || state.is(Blocks.WARPED_ROOTS)
                    || state.is(Blocks.NETHER_SPROUTS)
                    || state.is(Blocks.CRIMSON_FUNGUS)
                    || state.is(Blocks.WARPED_FUNGUS)
                    || state.is(Blocks.TWISTING_VINES)
                    || state.is(Blocks.TWISTING_VINES_PLANT)
                    || state.is(Blocks.WEEPING_VINES)
                    || state.is(Blocks.WEEPING_VINES_PLANT);
        }

        private static boolean isNaturalNether(BlockState state) {
            return isNaturalNetherGround(state) || isNaturalNetherFlora(state);
        }

        /** Smoothly blends nearby Nether shelves around the organic y=0 house footprint without touching lava or ceilings. */
        private void blendNetherSkirt(WorldGenLevel level, BoundingBox clip) {
            boolean[] mask = swampFootprint();
            var size = template.getSize();
            int sx = size.getX();
            int sz = size.getZ();
            Rotation inv = inverseRotation(placeSettings.getRotation());
            int edgeTop = templatePosition.getY();
            BlockState surface = (soulDojo() ? Blocks.SOUL_SOIL
                    : warpedNetherCamp() ? Blocks.WARPED_NYLIUM : Blocks.CRIMSON_NYLIUM).defaultBlockState();
            BlockState subFill = Blocks.NETHERRACK.defaultBlockState();
            var cursor = new BlockPos.MutableBlockPos();
            int minX = Math.max(clip.minX(), boundingBox.minX());
            int maxX = Math.min(clip.maxX(), boundingBox.maxX());
            int minZ = Math.max(clip.minZ(), boundingBox.minZ());
            int maxZ = Math.min(clip.maxZ(), boundingBox.maxZ());
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    var local = StructureTemplate.transform(
                            new BlockPos(x - templatePosition.getX(), 0, z - templatePosition.getZ()),
                            Mirror.NONE, inv, BlockPos.ZERO);
                    int lx = local.getX();
                    int lz = local.getZ();
                    int dist = nearestMaskDistance(mask, sx, sz, lx, lz, SWAMP_SKIRT);
                    if (dist <= 0 || dist > SWAMP_SKIRT) continue;
                    // Locate the actual local Nether floor near edgeTop (never Overworld heightmap=128).
                    int naturalTop = Integer.MIN_VALUE;
                    for (int d = 0; d <= 8; d++) {
                        int yUp = edgeTop + d;
                        if (yUp < CampPlacementRules.NETHER_MAX_CEILING_Y - 2 && clip.isInside(cursor.set(x, yUp, z))) {
                            BlockState at = level.getBlockState(cursor);
                            BlockState above = level.getBlockState(cursor.setY(yUp + 1));
                            if (isNaturalNetherGround(at) && (above.isAir() || isNaturalNetherFlora(above))) {
                                naturalTop = yUp;
                                break;
                            }
                        }
                        if (d > 0) {
                            int yDown = edgeTop - d;
                            if (yDown >= CampPlacementRules.NETHER_MIN_FLOOR_Y - 2 && clip.isInside(cursor.set(x, yDown, z))) {
                                BlockState at = level.getBlockState(cursor);
                                BlockState above = level.getBlockState(cursor.setY(yDown + 1));
                                if (isNaturalNetherGround(at) && (above.isAir() || isNaturalNetherFlora(above))) {
                                    naturalTop = yDown;
                                    break;
                                }
                            }
                        }
                    }
                    if (naturalTop == Integer.MIN_VALUE) continue;
                    int target = AreaZeroTerrain.blendTop(edgeTop, naturalTop, dist, SWAMP_SKIRT);
                    if (target == naturalTop) continue;
                    int low = Math.max(CampPlacementRules.NETHER_MIN_FLOOR_Y - 2, Math.min(target - 2, naturalTop));
                    int high = Math.min(CampPlacementRules.NETHER_MAX_CEILING_Y - 1, Math.max(target, naturalTop) + 2);
                    boolean allNatural = true;
                    for (int y = low; y <= high; y++) {
                        if (!clip.isInside(cursor.set(x, y, z))) continue;
                        BlockState cur = level.getBlockState(cursor);
                        if (!cur.isAir() && !isNaturalNether(cur)) {
                            allNatural = false;
                            break;
                        }
                    }
                    if (!allNatural) continue;
                    for (int y = high; y > target; y--) {
                        if (!clip.isInside(cursor.set(x, y, z))) continue;
                        BlockState cur = level.getBlockState(cursor);
                        if (cur.isAir() || isNaturalNether(cur)) {
                            level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                    if (clip.isInside(cursor.set(x, target, z))) {
                        level.setBlock(cursor, surface, 2);
                    }
                    for (int y = target - 1; y >= low; y--) {
                        if (!clip.isInside(cursor.set(x, y, z))) break;
                        BlockState cur = level.getBlockState(cursor);
                        if (!cur.isAir() && cur.getFluidState().isEmpty()
                                && cur.isFaceSturdy(level, cursor, Direction.UP) && y < target - 2) break;
                        if (cur.isAir() || isNaturalNether(cur)) {
                            level.setBlock(cursor, subFill, 2);
                        }
                    }
                }
            }
        }

        private void clearLandscape(WorldGenLevel level, BoundingBox clip, boolean placed) {
            for (int x = Math.max(clip.minX(), boundingBox.minX()); x <= Math.min(clip.maxX(), boundingBox.maxX()); x++)
                for (int z = Math.max(clip.minZ(), boundingBox.minZ()); z <= Math.min(clip.maxZ(), boundingBox.maxZ()); z++) {
                    boolean inside = x >= boundingBox.minX() + clearingRadius && x <= boundingBox.maxX() - clearingRadius
                            && z >= boundingBox.minZ() + clearingRadius && z <= boundingBox.maxZ() - clearingRadius;
                    // Buried templates align living floors with ground_level; clear at that surface, not the piece origin.
                    int ground = templatePosition.getY() + groundLevel;
                    if (!inside) {
                        int distance = Math.max(Math.max(boundingBox.minX()+clearingRadius-x,x-(boundingBox.maxX()-clearingRadius)),
                                Math.max(boundingBox.minZ()+clearingRadius-z,z-(boundingBox.maxZ()-clearingRadius)));
                        int steps = Math.max(0, distance-1);
                        var server = level.getLevel();
                        int natural = server.getChunkSource().getGenerator().getBaseHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,
                                level,server.getChunkSource().randomState())-1;
                        ground += Math.max(-steps,Math.min(steps,natural-ground));
                    }
                    for (int y = ground + 1; y <= boundingBox.maxY() + 8; y++) {
                        var pos = new BlockPos(x, y, z);
                        if (placed && inside && y <= boundingBox.maxY()) continue;
                        if (clip.isInside(pos)) {
                            var current = level.getBlockState(pos);
                            if (!current.isAir() && !isTreeBlock(current))
                                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_CLIENTS);
                        }
                    }
                    var top = new BlockPos(x, ground, z);
                    if (clip.isInside(top) && !(placed && inside)) {
                        boolean placeSnow = taigaLandmark()
                                ? clip.isInside(top.above()) && level.getBiome(top).value().coldEnoughToSnow(top)
                                : snowyCamp() && !inside && clip.isInside(top.above());
                        var topState = mountainCamp() ? Blocks.SNOW_BLOCK.defaultBlockState()
                                : placeSnow ? Blocks.GRASS_BLOCK.defaultBlockState().setValue(net.minecraft.world.level.block.SnowyDirtBlock.SNOWY, true)
                                : Blocks.GRASS_BLOCK.defaultBlockState();
                        level.setBlock(top, topState, 2);
                        if (placeSnow && level.getBlockState(top.above()).isAir()) {
                            level.setBlock(top.above(), Blocks.SNOW.defaultBlockState(), 2);
                        }
                    }
                    if (!(placed && inside)) {
                        for (int depth = 1; depth <= (mountainCamp() ? 16 : 8); depth++) {
                            var below = top.below(depth);
                            if (!clip.isInside(below)) break;
                            var state = level.getBlockState(below);
                            if (state.isFaceSturdy(level, below, Direction.UP) && state.getFluidState().isEmpty()
                                    && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)) break;
                            level.setBlock(below, Blocks.DIRT.defaultBlockState(), 2);
                        }
                    }
                }
        }

        /** Trees decorate after surface structures; repair only newly generated chunks, without respawning entities. */
        public void finishLandscape(WorldGenLevel level, BoundingBox clip) {
            if (!hasClearing()) return;
            clearLandscape(level, clip, true);
            var restore = settings(placeSettings.getRotation()).setIgnoreEntities(true).setBoundingBox(clip).addProcessor(RESTORE_CHANGED);
            template.placeInWorld(level, templatePosition, templatePosition, restore, RandomSource.create(0),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (snowyCamp()) syncSnowyGrass(level, clip);
        }

        /** Keep GRASS_BLOCK's SNOWY property consistent with whether snow actually sits above it. */
        private void syncSnowyGrass(WorldGenLevel level, BoundingBox clip) {
            int ground = templatePosition.getY() + groundLevel;
            int minY = Math.max(level.getMinBuildHeight(), ground - 3);
            int maxY = Math.min(level.getMaxBuildHeight() - 2, Math.max(ground + 6, boundingBox.maxY()));
            int minX = Math.max(clip.minX(), boundingBox.minX());
            int maxX = Math.min(clip.maxX(), boundingBox.maxX());
            int minZ = Math.max(clip.minZ(), boundingBox.minZ());
            int maxZ = Math.min(clip.maxZ(), boundingBox.maxZ());
            var mutable = new BlockPos.MutableBlockPos();
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    for (int y = minY; y <= maxY; y++) {
                        mutable.set(x, y, z);
                        var state = level.getBlockState(mutable);
                        if (!state.is(Blocks.GRASS_BLOCK)) continue;
                        var above = level.getBlockState(mutable.setY(y + 1));
                        boolean hasSnow = above.is(Blocks.SNOW) || above.is(Blocks.SNOW_BLOCK) || above.is(Blocks.POWDER_SNOW);
                        if (state.getValue(net.minecraft.world.level.block.SnowyDirtBlock.SNOWY) != hasSnow) {
                            mutable.setY(y);
                            level.setBlock(mutable, state.setValue(net.minecraft.world.level.block.SnowyDirtBlock.SNOWY, hasSnow),
                                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        }
                    }
                }
            }
        }

        @Override
        protected void handleDataMarker(String marker, BlockPos position, ServerLevelAccessor level,
                                        RandomSource random, BoundingBox box) {
        }
    }
}

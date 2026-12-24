package net.parkabird.changedsynergy.world;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.ltxprogrammer.changed.block.LaserEmitterBlock;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.decoration.EmittedLaser;
import net.ltxprogrammer.changed.init.ChangedBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.SnowyDirtBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.ai.CreatureCommunityData;
import net.parkabird.changedsynergy.ai.PlayerOutpostService;
import net.parkabird.changedsynergy.ai.StructureResidentGoal;
import net.parkabird.changedsynergy.npc.StoryNpcService;

/**
 * Area Zero ships with the landscaping dirt it was saved on. That shell is the terrace the build sits in,
 * and a single anchor height makes its uneven rim cut the real hillside. Columns outside that shell ramp
 * from the nearest rim height to the natural surface.
 */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
final class AreaZeroTerrain {
    static final int SKIRT = 12;
    private static final int SHELL_MIN_Y = 60;
    private static final Set<String> COVER = Set.of(
            "minecraft:dirt", "minecraft:grass_block", "minecraft:podzol", "minecraft:coarse_dirt",
            "minecraft:rooted_dirt", "minecraft:dirt_path", "minecraft:snow_block", "minecraft:moss_block",
            "minecraft:mud", "minecraft:farmland");
    private static final WeakHashMap<StructureTemplate, Shell> SHELLS = new WeakHashMap<>();
    private static final Set<ServerLevel> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final java.util.Map<ServerLevel, Set<ChunkPos>> PENDING = new ConcurrentHashMap<>();

    private AreaZeroTerrain() {}

    static int blendTop(int edgeTop, int naturalTop, int distance, int radius) {
        if (distance <= 0 || radius <= 0) return edgeTop;
        if (distance >= radius) return naturalTop;
        double t = distance / (double) radius;
        t = t * t * (3.0 - 2.0 * t);
        return (int) Math.round(edgeTop + (naturalTop - edgeTop) * t);
    }

    static void blend(StructureTemplate template, BlockPos origin, LevelAccessor level, ChunkGenerator generator,
                      RandomState random, BoundingBox clip) {
        Shell shell = shell(template);
        var cursor = new BlockPos.MutableBlockPos();
        for (int x = clip.minX(); x <= clip.maxX(); x++) {
            for (int z = clip.minZ(); z <= clip.maxZ(); z++) {
                int lx = x - origin.getX();
                int lz = z - origin.getZ();
                if (shell.landscaped(lx, lz) || shell.interiorHole(lx, lz)) continue;
                int[] nearest = shell.nearest(lx, lz, SKIRT);
                if (nearest == null) continue;
                int distance = nearest[0];
                int edgeTop = origin.getY() + nearest[1];
                blendColumn(level, generator, random, clip, cursor, x, z, edgeTop, distance);
            }
        }
    }

    private static void blendColumn(LevelAccessor level, ChunkGenerator generator, RandomState random, BoundingBox clip,
                                    BlockPos.MutableBlockPos cursor, int x, int z, int edgeTop, int distance) {
        int world = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, random);
        int ocean = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
        if (world > ocean) return;
        int naturalTop = world - 1;
        int target = blendTop(edgeTop, naturalTop, distance, SKIRT);
        int low = Math.max(target - 24, Math.min(target - 3, naturalTop));
        int high = Math.max(target, naturalTop) + 1;
        if (high < level.getMinBuildHeight() || low >= level.getMaxBuildHeight()) return;
        low = Math.max(low, level.getMinBuildHeight());
        high = Math.min(high, level.getMaxBuildHeight() - 1);
        for (int y = low; y <= high; y++) {
            if (!clip.isInside(cursor.set(x, y, z))) continue;
            BlockState state = level.getBlockState(cursor);
            if (!state.isAir() && !isNatural(state)) return;
        }
        cursor.set(x, target, z);
        boolean snow = clip.isInside(cursor) && level.getBiome(cursor).value().coldEnoughToSnow(cursor);
        for (int y = high; y > target; y--) {
            if (!clip.isInside(cursor.set(x, y, z))) continue;
            BlockState state = level.getBlockState(cursor);
            if (state.isAir() || isNatural(state)) level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
        }
        if (clip.isInside(cursor.set(x, target, z))) {
            BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
            if (snow) grass = grass.setValue(SnowyDirtBlock.SNOWY, true);
            level.setBlock(cursor, grass, 2);
        }
        if (snow && clip.isInside(cursor.set(x, target + 1, z)) && level.getBlockState(cursor).isAir()) {
            level.setBlock(cursor, Blocks.SNOW.defaultBlockState(), 2);
        }
        for (int y = target - 1; y >= low; y--) {
            if (!clip.isInside(cursor.set(x, y, z))) break;
            BlockState state = level.getBlockState(cursor);
            if (y < target - 3 && !state.isAir() && state.getFluidState().isEmpty()
                    && state.isFaceSturdy(level, cursor, Direction.UP)) break;
            if (state.isAir() || isNatural(state)) {
                BlockState fill = y >= target - 3 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState();
                level.setBlock(cursor, fill, 2);
            }
        }
    }

    static boolean isNatural(BlockState state) {
        if (state.isAir()) return true;
        if (!state.getFluidState().isEmpty()) return false;
        var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (key == null || !"minecraft".equals(key.getNamespace())) return false;
        return state.is(BlockTags.DIRT)
                || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.SAND)
                || state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.REPLACEABLE)
                || state.is(Blocks.SNOW_BLOCK)
                || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.CLAY)
                || state.is(Blocks.MUD)
                || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.STONE)
                || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.COBBLED_DEEPSLATE)
                || state.is(Blocks.TUFF)
                || state.is(Blocks.CALCITE)
                || state.is(Blocks.ANDESITE)
                || state.is(Blocks.DIORITE)
                || state.is(Blocks.GRANITE)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.GRASS_BLOCK);
    }

    private static Shell shell(StructureTemplate template) {
        synchronized (SHELLS) {
            var cached = SHELLS.get(template);
            if (cached != null) return cached;
            var created = Shell.from(template);
            SHELLS.put(template, created);
            return created;
        }
    }

    @SubscribeEvent
    public static void unloaded(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            ACTIVE.remove(level);
            PENDING.remove(level);
        }
    }

    @SubscribeEvent
    public static void loaded(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var chunk = event.getChunk();
        boolean referenced = chunk.getAllReferences().keySet().stream()
                        .anyMatch(structure -> structure instanceof ResearchLabStructure lab && lab.taigaLandmark())
                || chunk.getAllStarts().keySet().stream()
                        .anyMatch(structure -> structure instanceof ResearchLabStructure lab && lab.taigaLandmark());
        if (!referenced && !Blended.near(level, chunk.getPos())) return;
        PENDING.computeIfAbsent(level, ignored -> ConcurrentHashMap.newKeySet()).add(chunk.getPos());
        ACTIVE.add(level);
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || !ACTIVE.contains(level)) return;
        var pending = PENDING.get(level);
        if (pending == null || pending.isEmpty()) {
            ACTIVE.remove(level);
            return;
        }
        int budget = 2;
        var iterator = pending.iterator();
        while (iterator.hasNext() && budget > 0) {
            ChunkPos pos = iterator.next();
            iterator.remove();
            if (level.getChunkSource().getChunkNow(pos.x, pos.z) == null) continue;
            budget--;
            maintain(level, pos);
        }
    }

    private static void maintain(ServerLevel level, ChunkPos pos) {
        var clip = new BoundingBox(pos.getMinBlockX(), level.getMinBuildHeight(), pos.getMinBlockZ(),
                pos.getMaxBlockX(), level.getMaxBuildHeight() - 1, pos.getMaxBlockZ());
        boolean area = false;
        for (var start : level.structureManager().startsForStructure(pos, structure -> structure instanceof ResearchLabStructure)) {
            for (var piece : start.getPieces()) {
                if (!(piece instanceof ResearchLabStructure.Piece lab) || !lab.areaZero()
                        || lab.placementRotation() != net.minecraft.world.level.block.Rotation.NONE) continue;
                area = true;
                if (lab.footprintBox().intersects(clip)) {
                    healLasers(level, clip, lab.footprintBox());
                    primeLampClock(level, lab.templateOrigin(), clip);
                    adoptResidents(level, lab.templateOrigin(), lab.structureTemplate().getSize(), clip, lab.footprintBox());
                }
                if (!lab.skirtBlended()) {
                    Blended.remember(level, lab.templateOrigin(), lab.structureTemplate().getSize());
                    if (!Blended.contains(level, pos) && skirtBox(lab).intersects(clip)) {
                        blend(lab.structureTemplate(), lab.templateOrigin(), level, level.getChunkSource().getGenerator(),
                                level.getChunkSource().randomState(), clip);
                        Blended.mark(level, pos);
                    }
                    queueLoadedSkirt(level, lab);
                }
            }
        }
        if (!area && Blended.near(level, pos) && !Blended.contains(level, pos)) {
            for (var site : Blended.sites(level)) {
                var origin = new BlockPos(site[0], site[1], site[2]);
                var shellBox = new BoundingBox(origin.getX() - SKIRT, origin.getY(), origin.getZ() - SKIRT,
                        origin.getX() + site[3] - 1 + SKIRT, origin.getY() + site[4] - 1, origin.getZ() + site[5] - 1 + SKIRT);
                if (!shellBox.intersects(clip)) continue;
                var template = resolveAreaZero(level);
                if (template == null) continue;
                blend(template, origin, level, level.getChunkSource().getGenerator(), level.getChunkSource().randomState(), clip);
                Blended.mark(level, pos);
                var footprint = new BoundingBox(origin.getX(), origin.getY(), origin.getZ(),
                        origin.getX() + site[3] - 1, origin.getY() + site[4] - 1, origin.getZ() + site[5] - 1);
                healLasers(level, clip, footprint);
                primeLampClock(level, origin, clip);
                adoptResidents(level, origin, new net.minecraft.core.Vec3i(site[3], site[4], site[5]), clip, footprint);
                break;
            }
        }
    }

    private static StructureTemplate resolveAreaZero(ServerLevel level) {
        var manager = level.getStructureManager();
        if (net.minecraftforge.fml.ModList.get().isLoaded("farmersdelight")) {
            var flavored = manager.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    ChangedSynergyMod.MOD_ID, "area_zero_fd")).orElse(null);
            if (flavored != null) return flavored;
        }
        return manager.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                ChangedSynergyMod.MOD_ID, "area_zero")).orElse(null);
    }

    private static void queueLoadedSkirt(ServerLevel level, ResearchLabStructure.Piece lab) {
        var box = skirtBox(lab);
        var pending = PENDING.computeIfAbsent(level, ignored -> ConcurrentHashMap.newKeySet());
        var source = level.getChunkSource();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                if (source.getChunkNow(cx, cz) == null || Blended.contains(level, new ChunkPos(cx, cz))) continue;
                pending.add(new ChunkPos(cx, cz));
            }
        }
        if (!pending.isEmpty()) ACTIVE.add(level);
    }

    private static BoundingBox skirtBox(ResearchLabStructure.Piece lab) {
        var box = lab.footprintBox();
        return new BoundingBox(box.minX() - SKIRT, box.minY(), box.minZ() - SKIRT,
                box.maxX() + SKIRT, box.maxY(), box.maxZ() + SKIRT);
    }

    private static void healLasers(ServerLevel level, BoundingBox clip, BoundingBox footprint) {
        var room = new net.minecraft.world.phys.AABB(clip.minX(), clip.minY(), clip.minZ(),
                clip.maxX() + 1.0, clip.maxY() + 1.0, clip.maxZ() + 1.0);
        for (EmittedLaser laser : level.getEntitiesOfClass(EmittedLaser.class, room)) {
            BlockPos expected = StructureNbtRebaser.emitterBlock(laser.blockPosition(), laser.getDirection());
            if (!expected.equals(laser.getEmitterPos())
                    && level.getBlockState(expected).is(ChangedBlocks.LASER_EMITTER.get())) {
                laser.getEntityData().set(EmittedLaser.DATA_EMITTER_POS_ID, expected);
            }
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int minX = Math.max(clip.minX(), footprint.minX());
        int maxX = Math.min(clip.maxX(), footprint.maxX());
        int minY = Math.max(clip.minY(), footprint.minY());
        int maxY = Math.min(clip.maxY(), footprint.maxY());
        int minZ = Math.max(clip.minZ(), footprint.minZ());
        int maxZ = Math.min(clip.maxZ(), footprint.maxZ());
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    cursor.set(x, y, z);
                    BlockState state = level.getBlockState(cursor);
                    if (state.is(ChangedBlocks.AIR_CONDITIONER.get())) {
                        Block air = state.getBlock();
                        if (!level.getBlockTicks().hasScheduledTick(cursor, air)) {
                            level.scheduleTick(cursor.immutable(), air, 1);
                        }
                    }
                    if (!state.is(ChangedBlocks.LASER_EMITTER.get()) || !state.getValue(LaserEmitterBlock.POWERED)) continue;
                    Direction facing = state.getValue(DirectionalBlock.FACING);
                    EmittedLaser.create(level, cursor.immutable(), facing).ifPresent(level::addFreshEntity);
                }
            }
        }
    }

    /** Clients only. Known-shape skips the neighbor pass, so a latched loop is not told to turn itself on. */
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private record Occupant(String id, double x, double y, double z) {}

    /** Authored latex in area_zero.nbt. Each species appears once. */
    private static final Occupant[] OCCUPANTS = {
            new Occupant("changed:latex_leaf", 16.5, 3.0, 40.2),
            new Occupant("changed:latex_mimic_plant", 15.3, 3.0, 45.5),
            new Occupant("changed:latex_bee", 25.7, 3.0, 59.5),
            new Occupant("changed:latex_shark", 45.7, 2.0, 16.5),
            new Occupant("changed:dark_latex_wolf_female", 55.5, 16.0, 37.8),
            new Occupant("changed:dark_latex_yufeng", 50.3, 3.3, 46.5),
            new Occupant("changed:dark_latex_double_yufeng", 53.7, 4.0, 50.5),
            new Occupant("changed:custom_latex", 50.84409404010061, 27.0, 69.73287663254034),
            new Occupant("changed:dark_latex_wolf_male", 63.9, 16.0, 16.2),
            new Occupant("changed:latex_squid_dog_female", 66.5, 26.0, 32.8),
            new Occupant("changed:latex_squid_dog_male", 69.6, 29.0, 31.4)
    };

    private static void adoptResidents(ServerLevel level, BlockPos origin, net.minecraft.core.Vec3i size,
            BoundingBox clip, BoundingBox footprint) {
        var missing = new ArrayList<Occupant>();
        for (Occupant occupant : OCCUPANTS) {
            Vec3 home = new Vec3(origin.getX() + occupant.x, origin.getY() + occupant.y, origin.getZ() + occupant.z);
            if (!StoryNpcService.hasBuiltInResidentRecord(level, occupant.id, home, origin)) {
                missing.add(occupant);
            }
        }
        if (missing.isEmpty()) return;
        var room = new AABB(
                Math.max(clip.minX(), footprint.minX()),
                Math.max(clip.minY(), footprint.minY()),
                Math.max(clip.minZ(), footprint.minZ()),
                Math.min(clip.maxX(), footprint.maxX()) + 1.0,
                Math.min(clip.maxY(), footprint.maxY()) + 1.0,
                Math.min(clip.maxZ(), footprint.maxZ()) + 1.0);
        var mobs = new ArrayList<>(level.getEntitiesOfClass(ChangedEntity.class, room,
                mob -> mob.getUnderlyingPlayer() == null
                        && !mob.getPersistentData().getCompound(StructureResidentGoal.DATA).getBoolean("Resolved")
                        && !CreatureCommunityData.isPlayerCompanion(mob)
                        && !PlayerOutpostService.hasAssignment(mob)
                        && !StoryNpcService.isNpc(mob)));
        if (mobs.isEmpty()) return;
        var claimed = new HashSet<ChangedEntity>();
        for (Occupant occupant : missing) {
            Vec3 home = new Vec3(origin.getX() + occupant.x, origin.getY() + occupant.y, origin.getZ() + occupant.z);
            ChangedEntity nearest = null;
            double bestDistance = Double.MAX_VALUE;
            for (ChangedEntity mob : mobs) {
                if (claimed.contains(mob)) continue;
                if (!occupant.id.equals(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString())) continue;
                double distance = mob.position().distanceToSqr(home);
                if (distance < bestDistance) {
                    nearest = mob;
                    bestDistance = distance;
                }
            }
            ChangedEntity best = bestDistance <= 16.0D * 16.0D ? nearest : null;
            if (best == null) continue;
            claimed.add(best);
            var resident = new CompoundTag();
            resident.putString("Template", "area_zero");
            resident.putString("Dimension", level.dimension().location().toString());
            resident.putDouble("HomeX", home.x);
            resident.putDouble("HomeY", home.y);
            resident.putDouble("HomeZ", home.z);
            resident.putDouble("MinX", origin.getX());
            resident.putDouble("MinY", origin.getY());
            resident.putDouble("MinZ", origin.getZ());
            resident.putDouble("MaxX", origin.getX() + size.getX());
            resident.putDouble("MaxY", origin.getY() + size.getY());
            resident.putDouble("MaxZ", origin.getZ() + size.getZ());
            resident.putLong("PlacementOrigin", origin.asLong());
            resident.putInt("PlacementRotation", 0);
            resident.putBoolean("Resolved", true);
            resident.putBoolean("Camp", false);
            resident.putBoolean("Character", false);
            resident.putBoolean("ReserveOnly", false);
            best.getPersistentData().put(StructureResidentGoal.DATA, resident);
            StoryNpcService.trackBuiltInResident(best);
        }
    }

    enum ClockPulse { LEAVE, RESTART }

    /**
     * A repeater loop keeps a short bright segment only while at least one repeater carries a pending tick
     * and the repeaters behind it are off. Scheduling every repeater latches the whole loop lit.
     */
    static ClockPulse clockPulse(int poweredRepeaters, boolean frontDustLit, boolean anyDustLit, boolean anyScheduledTick) {
        if (poweredRepeaters >= 3 || !anyScheduledTick) return ClockPulse.RESTART;
        if (poweredRepeaters == 0) return anyDustLit ? ClockPulse.LEAVE : ClockPulse.RESTART;
        if (poweredRepeaters == 1 && !frontDustLit) return ClockPulse.RESTART;
        return ClockPulse.LEAVE;
    }

    private static void primeLampClock(ServerLevel level, BlockPos origin, BoundingBox clip) {
        var clockBox = new BoundingBox(origin.getX() + 63, origin.getY() + 23, origin.getZ() + 36,
                origin.getX() + 69, origin.getY() + 23, origin.getZ() + 39);
        if (!clockBox.intersects(clip)) return;
        if (!level.hasChunkAt(origin.offset(63, 23, 36))
                || !level.hasChunkAt(origin.offset(69, 23, 36))
                || !level.hasChunkAt(origin.offset(63, 23, 39))
                || !level.hasChunkAt(origin.offset(69, 23, 39))) return;
        BlockPos anchor = origin.offset(68, 23, 38);
        var repeaters = new java.util.ArrayList<BlockPos>();
        var wires = new java.util.ArrayList<BlockPos>();
        BlockPos live = null;
        int powered = 0;
        boolean frontLit = false;
        boolean anyDust = false;
        boolean anyScheduled = false;
        for (int x = 63; x <= 69; x++) {
            for (int z = 36; z <= 39; z++) {
                BlockPos pos = origin.offset(x, 23, z);
                BlockState state = level.getBlockState(pos);
                if (state.is(Blocks.REPEATER)) {
                    repeaters.add(pos.immutable());
                    if (level.getBlockTicks().hasScheduledTick(pos, Blocks.REPEATER)) anyScheduled = true;
                    if (state.getValue(BlockStateProperties.POWERED)) {
                        powered++;
                        live = pos.immutable();
                        // RepeaterBlock.FACING points to the input (back); output is the opposite face.
                        Direction output = state.getValue(HorizontalDirectionalBlock.FACING).getOpposite();
                        BlockState front = level.getBlockState(pos.relative(output));
                        if (front.is(Blocks.REDSTONE_WIRE) && front.getValue(BlockStateProperties.POWER) > 0) frontLit = true;
                    }
                } else if (state.is(Blocks.REDSTONE_WIRE)) {
                    wires.add(pos.immutable());
                    if (state.getValue(BlockStateProperties.POWER) > 0) anyDust = true;
                }
            }
        }
        if (repeaters.isEmpty() || clockPulse(powered, frontLit, anyDust, anyScheduled) == ClockPulse.LEAVE) return;
        for (BlockPos pos : wires) {
            BlockState state = level.getBlockState(pos);
            if (state.getValue(BlockStateProperties.POWER) != 0) {
                level.setBlock(pos, state.setValue(BlockStateProperties.POWER, 0), SILENT);
            }
        }
        for (BlockPos pos : repeaters) {
            BlockState state = level.getBlockState(pos);
            if (state.getValue(BlockStateProperties.POWERED)) {
                level.setBlock(pos, state.setValue(BlockStateProperties.POWERED, false), SILENT);
            }
        }
        BlockPos pulse = level.getBlockState(anchor).is(Blocks.REPEATER) ? anchor : (live != null ? live : repeaters.get(0));
        BlockState state = level.getBlockState(pulse).setValue(BlockStateProperties.POWERED, true);
        level.setBlock(pulse, state, SILENT);
        // One lit repeater with a dead input. Its front dust lights, and the repeater schedules its own switch-off.
        level.updateNeighborsAt(pulse, state.getBlock());
    }

    static java.util.function.Predicate<BlockPos> interior(ResearchLabStructure.Piece piece, int groundLevel) {
        var origin = piece.templateOrigin();
        var shell = shell(piece.structureTemplate());
        int surface = origin.getY() + groundLevel;
        return pos -> pos.getY() < surface && shell.protectedCell(
                pos.getX() - origin.getX(), pos.getY() - origin.getY(), pos.getZ() - origin.getZ());
    }

    private static final class Shell {
        final int sx;
        final int sz;
        final int[] top;
        final boolean[] hole;
        final java.util.BitSet cells = new java.util.BitSet();

        boolean protectedCell(int x, int y, int z) {
            return y >= 0 && inside(x, z) && cells.get((y * sx + x) * sz + z);
        }

        Shell(int sx, int sz, int[] top, boolean[] hole) {
            this.sx = sx;
            this.sz = sz;
            this.top = top;
            this.hole = hole;
        }

        boolean inside(int x, int z) {
            return x >= 0 && z >= 0 && x < sx && z < sz;
        }

        boolean landscaped(int x, int z) {
            return inside(x, z) && top[x * sz + z] >= 0;
        }

        boolean interiorHole(int x, int z) {
            return inside(x, z) && hole[x * sz + z];
        }

        /** @return {@code [euclidean distance, template surface y]} or null when nothing is in range */
        int[] nearest(int x, int z, int radius) {
            int bestD = Integer.MAX_VALUE;
            int bestY = -1;
            int x0 = Math.max(0, x - radius);
            int x1 = Math.min(sx - 1, x + radius);
            int z0 = Math.max(0, z - radius);
            int z1 = Math.min(sz - 1, z + radius);
            for (int lx = x0; lx <= x1; lx++) {
                for (int lz = z0; lz <= z1; lz++) {
                    int y = top[lx * sz + lz];
                    if (y < 0) continue;
                    int dx = lx - x;
                    int dz = lz - z;
                    int d2 = dx * dx + dz * dz;
                    if (d2 == 0 || d2 >= bestD) continue;
                    bestD = d2;
                    bestY = y;
                }
            }
            if (bestY < 0) return null;
            int distance = (int) Math.ceil(Math.sqrt(bestD));
            if (distance > radius) return null;
            return new int[]{distance, bestY};
        }

        static Shell from(StructureTemplate template) {
            var size = template.getSize();
            int sx = size.getX();
            int sz = size.getZ();
            CompoundTag saved = template.save(new CompoundTag());
            int[] top = new int[sx * sz];
            Arrays.fill(top, -1);
            Shell shell = new Shell(sx, sz, top, new boolean[sx * sz]);
            ListTag palette = saved.getList("palette", Tag.TAG_COMPOUND);
            if (palette.isEmpty() && saved.contains("palettes", Tag.TAG_LIST)) {
                Tag first = saved.getList("palettes", Tag.TAG_LIST).get(0);
                if (first instanceof ListTag list) palette = list;
            }
            for (Tag entry : saved.getList("blocks", Tag.TAG_COMPOUND)) {
                CompoundTag block = (CompoundTag) entry;
                String name = palette.getCompound(block.getInt("state")).getString("Name");
                if (name.equals("minecraft:structure_void") || name.equals("minecraft:structure_block")) continue;
                ListTag pos = block.getList("pos", Tag.TAG_INT);
                int y = pos.getInt(1);
                // Explicit template air is part of the room. Omitted cells belong to the cave outside.
                shell.cells.set((y * sx + pos.getInt(0)) * sz + pos.getInt(2));
                if (y < SHELL_MIN_Y || !COVER.contains(name)) continue;
                int index = pos.getInt(0) * sz + pos.getInt(2);
                if (y > top[index]) top[index] = y;
            }
            boolean[] exterior = new boolean[sx * sz];
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            for (int x = 0; x < sx; x++) {
                for (int z = 0; z < sz; z++) {
                    int index = x * sz + z;
                    if (top[index] >= 0) continue;
                    if (x == 0 || z == 0 || x == sx - 1 || z == sz - 1) {
                        exterior[index] = true;
                        queue.add(index);
                    }
                }
            }
            int[] stepX = {1, -1, 0, 0};
            int[] stepZ = {0, 0, 1, -1};
            while (!queue.isEmpty()) {
                int index = queue.removeFirst();
                int x = index / sz;
                int z = index - x * sz;
                for (int dir = 0; dir < 4; dir++) {
                    int nx = x + stepX[dir];
                    int nz = z + stepZ[dir];
                    if (nx < 0 || nz < 0 || nx >= sx || nz >= sz) continue;
                    int next = nx * sz + nz;
                    if (exterior[next] || top[next] >= 0) continue;
                    exterior[next] = true;
                    queue.add(next);
                }
            }
            boolean[] hole = shell.hole;
            for (int i = 0; i < hole.length; i++) hole[i] = top[i] < 0 && !exterior[i];
            return shell;
        }
    }

    private static final class Blended extends SavedData {
        final Set<Long> chunks = ConcurrentHashMap.newKeySet();
        final java.util.List<int[]> sites = new java.util.ArrayList<>();

        static Blended load(CompoundTag tag) {
            var data = new Blended();
            for (long chunk : tag.getLongArray("Chunks")) data.chunks.add(chunk);
            ListTag sites = tag.getList("Sites", Tag.TAG_INT_ARRAY);
            for (Tag site : sites) data.sites.add(((net.minecraft.nbt.IntArrayTag) site).getAsIntArray());
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putLongArray("Chunks", chunks.stream().mapToLong(Long::longValue).toArray());
            ListTag sites = new ListTag();
            for (int[] site : this.sites) sites.add(new net.minecraft.nbt.IntArrayTag(site));
            tag.put("Sites", sites);
            return tag;
        }

        static Blended get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Blended::load, Blended::new, "changed_synergy_area_zero_blend");
        }

        private static Blended existing(ServerLevel level) {
            return level.getDataStorage().get(Blended::load, "changed_synergy_area_zero_blend");
        }

        static boolean contains(ServerLevel level, ChunkPos pos) {
            return get(level).chunks.contains(pos.toLong());
        }

        static void mark(ServerLevel level, ChunkPos pos) {
            var data = get(level);
            if (data.chunks.add(pos.toLong())) data.setDirty();
        }

        static void remember(ServerLevel level, BlockPos origin, net.minecraft.core.Vec3i size) {
            var data = get(level);
            for (int[] site : data.sites) {
                if (site[0] == origin.getX() && site[1] == origin.getY() && site[2] == origin.getZ()) return;
            }
            data.sites.add(new int[]{origin.getX(), origin.getY(), origin.getZ(), size.getX(), size.getY(), size.getZ()});
            data.setDirty();
        }

        static java.util.List<int[]> sites(ServerLevel level) {
            return get(level).sites;
        }

        static boolean near(ServerLevel level, ChunkPos pos) {
            var data = existing(level);
            if (data == null || data.sites.isEmpty()) return false;
            int x0 = pos.getMinBlockX();
            int z0 = pos.getMinBlockZ();
            int x1 = pos.getMaxBlockX();
            int z1 = pos.getMaxBlockZ();
            for (int[] site : data.sites) {
                if (x1 >= site[0] - SKIRT && x0 <= site[0] + site[3] + SKIRT
                        && z1 >= site[2] - SKIRT && z0 <= site[2] + site[5] + SKIRT) return true;
            }
            return false;
        }
    }
}

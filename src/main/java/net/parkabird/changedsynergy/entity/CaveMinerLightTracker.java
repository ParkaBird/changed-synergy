package net.parkabird.changedsynergy.entity;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.data.AccessorySlotType;
import net.ltxprogrammer.changed.data.AccessorySlots;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.init.ChangedAccessorySlots;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.item.CaveMinerOutfitItem;

/** Maintains transient vanilla LightBlock illumination around wearers with an active Cave Miner headlamp. */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class CaveMinerLightTracker {
    private static final int OUTFIT_LIGHT_LEVEL = 14;
    private static final Map<UUID, LightRecord> ACTIVE = new ConcurrentHashMap<>();
    private static final Set<LightKey> PENDING_CLEANUP = ConcurrentHashMap.newKeySet();

    private record LightKey(ResourceKey<Level> dimension, BlockPos pos) {}
    private record LightRecord(LightKey key, int level) {
        ResourceKey<Level> dimension() { return key.dimension(); }
        BlockPos pos() { return key.pos(); }
    }

    private CaveMinerLightTracker() {}

    public static void syncNow(LivingEntity wearer) {
        if (!(wearer.level() instanceof ServerLevel level)) return;
        int desired = isEligibleWearer(wearer) ? desiredLightLevel(wearer) : 0;
        if (desired > 0) updateLight(wearer, level, desired);
        else clear(wearer.getUUID(), level.getServer());
    }

    public static void syncNow(LivingEntity wearer, boolean active) {
        if (!(wearer.level() instanceof ServerLevel level)) return;
        int desired = active && isEligibleWearer(wearer) ? Math.max(OUTFIT_LIGHT_LEVEL, fireflyLightLevel(wearer)) : fireflyLightLevel(wearer);
        if (desired > 0 && isEligibleWearer(wearer)) updateLight(wearer, level, desired);
        else clear(wearer.getUUID(), level.getServer());
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) return;
        if (!(entity instanceof Player) && !(entity instanceof ChangedEntity)) return;
        UUID id = entity.getUUID();
        boolean tracked = ACTIVE.containsKey(id);
        if (!tracked && (entity.tickCount & 1) != 0) return;
        int desired = isEligibleWearer(entity) ? desiredLightLevel(entity) : 0;
        if (desired > 0) {
            if ((entity.tickCount & 1) == 0 || !tracked) updateLight(entity, level, desired);
        } else if (tracked) {
            clear(id, level.getServer());
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level() instanceof ServerLevel level) clear(event.getEntity().getUUID(), level.getServer());
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && ACTIVE.containsKey(event.getEntity().getUUID())) {
            clear(event.getEntity().getUUID(), level.getServer());
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        MinecraftServer server = event.getEntity().getServer();
        if (server != null) clear(event.getEntity().getUUID(), server);
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        MinecraftServer server = event.getEntity().getServer();
        if (server != null) clear(event.getEntity().getUUID(), server);
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        ResourceKey<Level> dim = level.dimension();
        ChunkPos chunkPos = chunk.getPos();
        for (Map.Entry<UUID, LightRecord> entry : ACTIVE.entrySet()) {
            LightRecord record = entry.getValue();
            if (record.dimension().equals(dim)
                    && (record.pos().getX() >> 4) == chunkPos.x
                    && (record.pos().getZ() >> 4) == chunkPos.z
                    && ACTIVE.remove(entry.getKey(), record)) {
                restoreInChunk(chunk, record.pos());
            }
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (PENDING_CLEANUP.isEmpty() || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getChunk() instanceof LevelChunk chunk)) return;
        ResourceKey<Level> dim = level.dimension();
        ChunkPos chunkPos = chunk.getPos();
        for (LightKey key : PENDING_CLEANUP) {
            if (key.dimension().equals(dim)
                    && (key.pos().getX() >> 4) == chunkPos.x
                    && (key.pos().getZ() >> 4) == chunkPos.z
                    && PENDING_CLEANUP.remove(key)) {
                if (!isTrackedPosition(dim, key.pos())) {
                    restoreInChunk(chunk, key.pos());
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        MinecraftServer server = event.getServer();
        for (UUID id : ACTIVE.keySet().toArray(UUID[]::new)) {
            clear(id, server);
        }
        ACTIVE.clear();
        PENDING_CLEANUP.clear();
    }

    private static boolean isEligibleWearer(LivingEntity entity) {
        return entity.isAlive() && !entity.isRemoved() && !entity.isSpectator();
    }

    private static boolean hasLitOutfit(LivingEntity entity) {
        return AccessorySlots.getForEntity(entity).map(slots ->
                isLitInSlot(slots, ChangedAccessorySlots.BODY.get())
                        || isLitInSlot(slots, ChangedAccessorySlots.FULL_BODY.get())
                        || isLitInSlot(slots, ChangedAccessorySlots.HEAD.get())
                        || isLitInSlot(slots, ChangedAccessorySlots.FACE.get()))
                .orElse(false);
    }

    private static boolean isLitInSlot(AccessorySlots slots, AccessorySlotType slot) {
        if (!slots.hasSlot(slot)) return false;
        ItemStack stack = slots.getItem(slot).orElse(ItemStack.EMPTY);
        return CaveMinerOutfitItem.lit(stack);
    }

    private static int desiredLightLevel(LivingEntity entity) {
        int outfit = hasLitOutfit(entity) ? OUTFIT_LIGHT_LEVEL : 0;
        int firefly = fireflyLightLevel(entity);
        return Math.max(outfit, firefly);
    }

    private static int fireflyLightLevel(LivingEntity entity) {
        if (entity instanceof AbstractLatexFirefly firefly) {
            return firefly.sampleLight(entity);
        }
        return IAbstractChangedEntity.forEitherSafe(entity)
                .map(IAbstractChangedEntity::getChangedEntity)
                .filter(AbstractLatexFirefly.class::isInstance)
                .map(AbstractLatexFirefly.class::cast)
                .map(firefly -> firefly.sampleLight(entity))
                .orElse(0);
    }

    private static void updateLight(LivingEntity entity, ServerLevel level, int lightLevel) {
        BlockPos target = findPlaceablePos(entity, level);
        UUID id = entity.getUUID();
        LightRecord prev = ACTIVE.get(id);
        ResourceKey<Level> dim = level.dimension();
        if (target == null) {
            clear(id, level.getServer());
            return;
        }
        int clamped = Math.max(1, Math.min(15, lightLevel));
        LightKey targetKey = new LightKey(dim, target.immutable());
        if (prev != null && prev.key().equals(targetKey)) {
            if (prev.level() != clamped) {
                ACTIVE.put(id, new LightRecord(targetKey, clamped));
            }
            ensureLightBlock(level, target, maxActiveLevel(targetKey, clamped));
            return;
        }
        clear(id, level.getServer());
        int effective = maxActiveLevel(targetKey, clamped);
        if (ensureLightBlock(level, target, effective)) {
            PENDING_CLEANUP.remove(targetKey);
            ACTIVE.put(id, new LightRecord(targetKey, clamped));
        }
    }

    private static int maxActiveLevel(LightKey key, int floorLevel) {
        int max = floorLevel;
        for (LightRecord record : ACTIVE.values()) {
            if (record.key().equals(key) && record.level() > max) {
                max = record.level();
            }
        }
        return max;
    }

    private static BlockPos findPlaceablePos(LivingEntity entity, ServerLevel level) {
        BlockPos eye = BlockPos.containing(entity.getX(), entity.getEyeY(), entity.getZ());
        BlockPos[] candidates = {
                eye,
                eye.above(),
                entity.blockPosition(),
                eye.relative(entity.getDirection())
        };
        for (BlockPos candidate : candidates) {
            if (!level.isLoaded(candidate) || !level.isInWorldBounds(candidate)) continue;
            BlockState state = level.getBlockState(candidate);
            if (isReplaceableForLight(level, candidate, state)) return candidate;
        }
        return null;
    }

    private static boolean isTrackedPosition(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension, BlockPos pos) {
        for (LightRecord record : ACTIVE.values()) {
            if (record.dimension().equals(dimension) && record.pos().equals(pos)) return true;
        }
        return false;
    }

    private static boolean isReplaceableForLight(ServerLevel level, BlockPos pos, BlockState state) {
        return state.isAir()
                || (state.is(Blocks.LIGHT) && isTrackedPosition(level.dimension(), pos))
                || (state.is(Blocks.WATER) && state.getFluidState().isSource());
    }

    private static boolean ensureLightBlock(ServerLevel level, BlockPos pos, int lightLevel) {
        if (!level.isLoaded(pos)) return false;
        int clamped = Math.max(1, Math.min(15, lightLevel));
        BlockState current = level.getBlockState(pos);
        if (!isReplaceableForLight(level, pos, current)) return false;
        boolean waterlogged = current.is(Blocks.LIGHT)
                ? current.getValue(BlockStateProperties.WATERLOGGED)
                : current.is(Blocks.WATER);
        if (current.is(Blocks.LIGHT)
                && current.getValue(LightBlock.LEVEL) == clamped
                && current.getValue(BlockStateProperties.WATERLOGGED) == waterlogged) {
            return true;
        }
        BlockState placed = Blocks.LIGHT.defaultBlockState()
                .setValue(LightBlock.LEVEL, clamped)
                .setValue(BlockStateProperties.WATERLOGGED, waterlogged);
        return level.setBlock(pos, placed, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static void restoreInChunk(LevelChunk chunk, BlockPos pos) {
        BlockState state = chunk.getBlockState(pos);
        if (state.is(Blocks.LIGHT)) {
            BlockState restored = state.getValue(BlockStateProperties.WATERLOGGED)
                    ? Blocks.WATER.defaultBlockState()
                    : Blocks.AIR.defaultBlockState();
            chunk.setBlockState(pos, restored, false);
        }
    }

    private static void clear(UUID id, MinecraftServer server) {
        LightRecord removed = ACTIVE.remove(id);
        if (removed == null || server == null) return;
        ServerLevel oldLevel = server.getLevel(removed.dimension());
        int remainingMax = maxActiveLevel(removed.key(), 0);
        if (remainingMax > 0) {
            if (oldLevel != null && oldLevel.isLoaded(removed.pos())) {
                ensureLightBlock(oldLevel, removed.pos(), remainingMax);
            }
            return;
        }
        if (oldLevel == null) return;
        if (!oldLevel.isLoaded(removed.pos())) {
            PENDING_CLEANUP.add(removed.key());
            return;
        }
        BlockState state = oldLevel.getBlockState(removed.pos());
        if (state.is(Blocks.LIGHT)) {
            BlockState restored = state.getValue(BlockStateProperties.WATERLOGGED)
                    ? Blocks.WATER.defaultBlockState()
                    : Blocks.AIR.defaultBlockState();
            oldLevel.setBlock(removed.pos(), restored, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }
}

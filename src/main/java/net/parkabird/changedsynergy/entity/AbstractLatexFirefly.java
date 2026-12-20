package net.parkabird.changedsynergy.entity;

import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.entity.GenderedEntity;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.entity.beast.LatexMoth;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.network.ChangedSynergyNetwork;
import net.parkabird.changedsynergy.network.FireflyGlowStatePacket;

/**
 * Swamp-faction four-armed bioluminescent insect latex (Latex Firefly).
 * Supports OFF / BLINK / STEADY body glow modes synced across client rendering and server dynamic light.
 */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public abstract class AbstractLatexFirefly extends LatexMoth implements GenderedEntity, WingFlapper {
    public static final int PRIMARY_COLOR = 0x383844;
    public static final int SECONDARY_COLOR = 0xFFE054;
    public static final int SCLERA_COLOR = 0x1B1B1B;

    private static final String TAG_GLOW_MODE = "FireflyGlowMode";
    private static final EntityDataAccessor<Integer> DATA_GLOW_MODE =
            SynchedEntityData.defineId(AbstractLatexFirefly.class, EntityDataSerializers.INT);

    private int lastLight = -1;
    private FireflyGlowMode lastMode;
    private long wingFlapStart = Long.MIN_VALUE;

    protected AbstractLatexFirefly(EntityType<? extends AbstractLatexFirefly> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_GLOW_MODE, FireflyGlowMode.BLINK.id());
    }

    public FireflyGlowMode getGlowMode() {
        return FireflyGlowMode.fromId(entityData.get(DATA_GLOW_MODE));
    }

    public void setGlowMode(FireflyGlowMode mode) {
        entityData.set(DATA_GLOW_MODE, (mode == null ? FireflyGlowMode.BLINK : mode).id());
    }

    // Sample the real actor, not the temporary Changed model representing a player.
    // Send phase only on light transitions, so client time corrections cannot skip a flash.
    int sampleLight(LivingEntity actor) {
        FireflyGlowMode mode = getGlowMode();
        int phase = FireflyGlowMode.phase(actor.level().getGameTime(), actor.getId());
        int light = FireflyGlowMode.computeDynamicLightLevel(mode, phase, 0);
        if (light != lastLight || mode != lastMode) {
            lastLight = light;
            lastMode = mode;
            ChangedSynergyNetwork.CHANNEL.send(
                    PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> actor),
                    new FireflyGlowStatePacket(actor.getId(), mode.id(), phase));
        }
        return light;
    }

    private static void syncFireflyTo(LivingEntity actor, ServerPlayer recipient) {
        IAbstractChangedEntity.forEitherSafe(actor).ifPresent(changed -> {
            if (changed.getChangedEntity() instanceof AbstractLatexFirefly firefly) {
                int phase = FireflyGlowMode.phase(actor.level().getGameTime(), actor.getId());
                ChangedSynergyNetwork.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> recipient),
                        new FireflyGlowStatePacket(actor.getId(), firefly.getGlowMode().id(), phase));
            }
        });
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncFireflyTo(player, player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncFireflyTo(player, player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncFireflyTo(player, player);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer tracker && event.getTarget() instanceof LivingEntity target) {
            syncFireflyTo(target, tracker);
        }
    }

    public void flapWings() {
        wingFlapStart = level().getGameTime();
    }

    public float getWingFlapTime(float partialTicks) {
        return wingFlapStart == Long.MIN_VALUE
                ? Float.POSITIVE_INFINITY
                : level().getGameTime() - wingFlapStart + partialTicks;
    }

    @Override
    public CompoundTag savePlayerVariantData() {
        CompoundTag tag = super.savePlayerVariantData();
        tag.putInt(TAG_GLOW_MODE, getGlowMode().id());
        return tag;
    }

    @Override
    public void readPlayerVariantData(CompoundTag tag) {
        super.readPlayerVariantData(tag);
        if (tag != null && tag.contains(TAG_GLOW_MODE)) {
            setGlowMode(FireflyGlowMode.fromId(tag.getInt(TAG_GLOW_MODE)));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TAG_GLOW_MODE, getGlowMode().id());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(TAG_GLOW_MODE)) {
            setGlowMode(FireflyGlowMode.fromId(tag.getInt(TAG_GLOW_MODE)));
        }
    }

    @Override
    public Color3 getTransfurColor(TransfurCause cause) {
        return Color3.fromInt(PRIMARY_COLOR);
    }
}

package net.parkabird.changedsynergy.block;

import com.mojang.datafixers.util.Pair;
import java.util.UUID;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.block.Pillow;
import net.ltxprogrammer.changed.block.entity.PillowBlockEntity;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.TransfurCause;
import net.ltxprogrammer.changed.entity.TransfurContext;
import net.ltxprogrammer.changed.entity.ai.LatexAssimilationDecision;
import net.ltxprogrammer.changed.entity.variant.TransfurVariant;
import net.ltxprogrammer.changed.init.ChangedBlocks;
import net.ltxprogrammer.changed.init.ChangedParticles;
import net.ltxprogrammer.changed.init.ChangedRegistry;
import net.ltxprogrammer.changed.init.ChangedSounds;
import net.ltxprogrammer.changed.init.ChangedTransfurVariants;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.parkabird.changedsynergy.ai.BondedRevivalService;
import net.parkabird.changedsynergy.client.PillowLatexDripParticle;
import net.parkabird.changedsynergy.event.TransfurVisualEvents;
import net.parkabird.changedsynergy.init.ChangedSynergyBlockEntities;
import net.parkabird.changedsynergy.init.ChangedSynergyItems;

/**
 * Stores the soaked latex species (and optional bonded revival identity) for a
 * {@link TrappedPillowBlock}, emits species-colored drip visuals, applies continuous transfur
 * damage while a human or humanoid sits on it, and reverts the block to a normal Changed pillow
 * once transfur finishes.
 */
public final class TrappedPillowBlockEntity extends PillowBlockEntity {
    /** Matches Changed's AbstractPuddle transfur damage per pulse (6.0F). */
    private static final float TRANSFUR_DAMAGE_PER_PULSE = 6.0F;

    @Nullable
    private DyeColor colorOverride;
    @Nullable
    private ResourceLocation formId;
    private boolean hasSafe;
    private boolean safe;
    @Nullable
    private UUID owner;
    @Nullable
    private CompoundTag revivalRoot;

    public TrappedPillowBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public BlockEntityType<?> getType() {
        return ChangedSynergyBlockEntities.TRAPPED_PILLOW.get();
    }

    @Override
    public DyeColor getColor() {
        if (colorOverride != null) {
            return colorOverride;
        }
        if (getBlockState().getBlock() instanceof Pillow pillow) {
            return pillow.getColor();
        }
        return DyeColor.WHITE;
    }

    @Override
    public void setColor(DyeColor color) {
        this.colorOverride = color;
    }

    public TransfurVariant<?> getVariant() {
        if (formId != null) {
            TransfurVariant<?> resolved = ChangedRegistry.TRANSFUR_VARIANT.get().getValue(formId);
            if (resolved != null) {
                return resolved;
            }
        }
        return ChangedTransfurVariants.FALLBACK_VARIANT.get();
    }

    public Color3 getPrimaryLatexColor() {
        TransfurVariant<?> variant = getVariant();
        if (variant == null) {
            return Color3.WHITE;
        }
        Pair<Color3, Color3> colors = variant.getColors();
        return colors != null && colors.getFirst() != null ? colors.getFirst() : Color3.WHITE;
    }

    @Nullable
    public CompoundTag copyRevivalRoot() {
        return revivalRoot != null ? revivalRoot.copy() : null;
    }

    public boolean hasRevivalToken() {
        return revivalRoot != null;
    }

    public void setRevivalRoot(@Nullable CompoundTag root) {
        this.revivalRoot = TrappedPillowTagRules.validatedRevivalCopy(root);
    }

    public void applyItemTag(@Nullable CompoundTag tag) {
        if (tag == null) {
            formId = null;
            hasSafe = false;
            safe = false;
            owner = null;
            revivalRoot = null;
            return;
        }
        formId = TrappedPillowData.readFormId(tag);
        hasSafe = tag.contains(TrappedPillowData.TAG_SAFE, Tag.TAG_BYTE);
        safe = hasSafe && tag.getBoolean(TrappedPillowData.TAG_SAFE);
        owner = tag.hasUUID(TrappedPillowData.TAG_OWNER) ? tag.getUUID(TrappedPillowData.TAG_OWNER) : null;
        revivalRoot = TrappedPillowTagRules.copyRevivalRoot(tag);
    }

    public CompoundTag writeVariantPayload(CompoundTag tag) {
        TransfurVariant<?> variant = getVariant();
        ResourceLocation effectiveForm = formId != null
                ? formId
                : (variant != null ? variant.getFormId() : null);
        if (effectiveForm != null) {
            TrappedPillowData.writeVariantTag(tag, effectiveForm, hasSafe, safe, owner, revivalRoot);
        }
        return tag;
    }

    public ItemStack toItemStack() {
        ItemStack stack = new ItemStack(ChangedSynergyItems.TRAPPED_PILLOWS.get(getColor()).get());
        return TrappedPillowData.applyBlockEntityTag(stack, writeVariantPayload(new CompoundTag()));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        writeVariantPayload(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        applyItemTag(tag);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public static void tick(
            Level level, BlockPos pos, BlockState state, TrappedPillowBlockEntity entity) {
        if (level.isClientSide) {
            tickClient(level, pos, state, entity);
        } else if (level instanceof ServerLevel serverLevel) {
            tickServer(serverLevel, pos, state, entity);
        }
    }

    private static void tickClient(
            Level level, BlockPos pos, BlockState state, TrappedPillowBlockEntity entity) {
        RandomSource random = level.random;
        boolean seated = entity.getSeatedEntity() != null;
        if (entity.hasRevivalToken() && random.nextInt(seated ? 16 : 44) == 0) {
            level.addParticle(
                    ParticleTypes.GLOW,
                    pos.getX() + 0.25D + random.nextDouble() * 0.5D,
                    pos.getY() + 0.28D + random.nextDouble() * 0.12D,
                    pos.getZ() + 0.25D + random.nextDouble() * 0.5D,
                    0.0D,
                    0.01D,
                    0.0D);
        }
        if (random.nextInt(seated ? 10 : 24) != 0) {
            return;
        }
        Color3 color = entity.getPrimaryLatexColor();
        DistExecutor.unsafeRunWhenOn(
                Dist.CLIENT,
                () -> () -> PillowLatexDripParticle.trySpawn(level, pos, state, color));
    }

    private static void tickServer(
            ServerLevel level, BlockPos pos, BlockState state, TrappedPillowBlockEntity entity) {
        LivingEntity seated = entity.getSeatedEntity();
        if (seated == null || !seated.isAlive()) {
            return;
        }
        if (seated instanceof ServerPlayer player) {
            if (player.isCreative()
                    || player.isSpectator()
                    || ProcessTransfur.isPlayerTransfurred(player)) {
                return;
            }
        } else if (seated instanceof ChangedEntity) {
            return;
        }

        TransfurVariant<?> variant = entity.getVariant();
        if (variant == null) {
            return;
        }

        if (seated instanceof ServerPlayer player) {
            TransfurVisualEvents.applyVisual(player, null, variant);
        }
        LatexAssimilationDecision<?> decision = LatexAssimilationDecision.fromBlockOrItem(
                variant,
                TransfurContext.hazard(TransfurCause.FLOOR_HAZARD),
                TRANSFUR_DAMAGE_PER_PULSE);
        if (BondedRevivalService.triggerTrap(level, pos, seated, decision, entity.revivalRoot)) {
            entity.convertToNormalPillow(level, pos, state, seated);
        }
    }

    private void convertToNormalPillow(
            ServerLevel level, BlockPos pos, BlockState state, LivingEntity victim) {
        if (victim.getVehicle() == entityHolder) {
            victim.stopRiding();
        }
        if (entityHolder != null && !entityHolder.isRemoved()) {
            entityHolder.discard();
            entityHolder = null;
        }

        var normalPillowReg = ChangedBlocks.PILLOWS.get(getColor());
        if (normalPillowReg == null) {
            return;
        }
        BlockState normalState = TrappedPillowBlock.copyPillowProperties(state, normalPillowReg.get().defaultBlockState());

        Color3 dripColor = getPrimaryLatexColor();
        level.setBlock(pos, normalState, Block.UPDATE_ALL);
        level.playSound(null, pos, ChangedSounds.LATEX_DRIP.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        level.playSound(null, pos, SoundEvents.SLIME_BLOCK_STEP, SoundSource.BLOCKS, 0.45F, 1.15F);
        level.sendParticles(
                ChangedParticles.drippingLatex(dripColor),
                pos.getX() + 0.5D,
                pos.getY() + 0.34D,
                pos.getZ() + 0.5D,
                14,
                0.28D,
                0.08D,
                0.28D,
                0.02D);
    }
}

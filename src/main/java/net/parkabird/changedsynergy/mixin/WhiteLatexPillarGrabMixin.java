package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.block.WhiteLatexPillar;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.ltxprogrammer.changed.util.LevelUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.parkabird.changedsynergy.ai.WhiteLatexPillarGrabService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces vanilla WhiteLatexPillar's near-instant human transfur contact with
 * Synergy's struggle-escape pillar grab, and keeps a pillar extended while it
 * is actively restraining a player.
 */
@Mixin(value = WhiteLatexPillar.class)
public abstract class WhiteLatexPillarGrabMixin {
    @Inject(method = {"entityInside", "m_7892_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void changedSynergy$replaceHumanPillarTransfurWithGrab(
            BlockState state,
            Level level,
            BlockPos pos,
            Entity entity,
            CallbackInfo callback) {
        if (!WhiteLatexPillarGrabService.isEnabled()
                || !state.getValue(WhiteLatexPillar.EXTENDED)
                || !(entity instanceof Player player)
                || ProcessTransfur.isPlayerTransfurred(player)) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        // Cancel on both logical sides so client prediction does not flash
        // fake transfur progress while the server owns the restraint grab.
        if (player instanceof ServerPlayer serverPlayer) {
            if (WhiteLatexPillarGrabService.isGrabbed(serverPlayer)
                    || WhiteLatexPillarGrabService.isImmune(serverPlayer)) {
                callback.cancel();
                return;
            }
            if (LevelUtil.isTouchingBlockCollision(level, pos, state, entity)) {
                WhiteLatexPillarGrabService.onPillarContact(serverPlayer, pos, state);
                callback.cancel();
            }
            return;
        }
        if (LevelUtil.isTouchingBlockCollision(level, pos, state, entity)) {
            callback.cancel();
        }
    }

    @Inject(method = {"randomTick", "m_213898_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void changedSynergy$keepExtendedWhileHoldingPlayer(
            BlockState state,
            ServerLevel level,
            BlockPos pos,
            RandomSource random,
            CallbackInfo callback) {
        if (state.getValue(WhiteLatexPillar.HALF) == DoubleBlockHalf.LOWER
                && state.getValue(WhiteLatexPillar.EXTENDED)
                && WhiteLatexPillarGrabService.isHoldingAt(level, pos)) {
            callback.cancel();
        }
    }
}

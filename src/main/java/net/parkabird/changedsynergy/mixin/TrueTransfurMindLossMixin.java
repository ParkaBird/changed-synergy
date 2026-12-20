package net.parkabird.changedsynergy.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.parkabird.changedsynergy.origin.NativeOriginPolicy;
import net.parkabird.changedsynergy.origin.NativeOriginService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Aligns TrueTransfur 2.1+'s MindLoss runtime with origin policy and restores native birth forms on retry. */
@Pseudo
@Mixin(targets = "com.lugert.true_transfur.mindloss.MindLoss", remap = false)
public abstract class TrueTransfurMindLossMixin {
    @Shadow public static void sync(ServerPlayer player, boolean lost) { throw new AssertionError(); }

    @Inject(method = {"tick", "restore"}, at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void changedSynergy$clearDisallowedMindLoss(ServerPlayer player, CallbackInfo callback) {
        if (NativeOriginPolicy.allows(player)) return;
        CompoundTag root = player.getPersistentData();
        if (root.contains(Player.PERSISTED_NBT_TAG)) {
            CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
            boolean wasLost = persisted.getBoolean("tt_mindlost");
            persisted.remove("tt_mindlost");
            persisted.remove("tt_mindloss_pending");
            persisted.remove("tt_mindloss_retry");
            persisted.remove("tt_mindloss_died");
            if (wasLost) sync(player, false);
        }
        callback.cancel();
    }

    @Inject(method = "respawnWithoutDeath", at = @At("TAIL"), require = 0, remap = false)
    private static void changedSynergy$restoreNativeBirthForm(ServerPlayer player, CallbackInfo callback) {
        NativeOriginService.onMindLossRespawn(player);
    }
}

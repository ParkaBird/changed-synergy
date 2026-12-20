package net.parkabird.changedsynergy.mixin;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.parkabird.changedsynergy.ai.InstinctConfinementService;
import net.parkabird.changedsynergy.ai.LatexCreatureCombatRules;
import net.parkabird.changedsynergy.ai.NativeRoleplayService;
import net.parkabird.changedsynergy.ai.PlayerControlLocks;
import net.parkabird.changedsynergy.ai.PlayerFriendshipData;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo
@Mixin(targets="com.lugert.true_transfur.transfur.InstinctRuntime",remap=false)
public abstract class TrueTransfurRoleplayTargetMixin {
    @Inject(method="canAcceptTarget",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private static void changedSynergy$nativeHumanDisposition(ChangedEntity body,LivingEntity target,CallbackInfoReturnable<Boolean> callback) {
        if (body == null || target == null) return;
        if (target instanceof ChangedEntity changed && LatexCreatureCombatRules.mustRejectTarget(body, changed)) {
            callback.setReturnValue(false);
            return;
        }
        ServerPlayer owner = TrueTransfurCompat.bodyOwner(body);
        if (owner != null && target instanceof ServerPlayer human) {
            if (PlayerControlLocks.isControlLocked(human) || TrueTransfurCompat.isNonInteractive(human)
                    || PlayerFriendshipData.friends(owner, human)) {
                callback.setReturnValue(false);
                return;
            }
            if (NativeRoleplayService.active(owner)) {
                callback.setReturnValue(InstinctConfinementService.canTarget(body, human));
            }
        }
    }
}

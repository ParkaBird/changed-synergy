package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.parkabird.changedsynergy.compat.PointBlankCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.vicmatskiv.pointblank.network.MainHeldSimplifiedStateSyncRequest", remap = false)
public abstract class PointBlankReloadMixin {
    @WrapOperation(method = "handleEnqueued", at = @At(value = "INVOKE",
            target = "Lcom/vicmatskiv/pointblank/network/MainHeldSimplifiedStateSyncRequest;isHeldGunState(Lnet/minecraft/server/level/ServerPlayer;Ljava/util/UUID;)Z"),
            require = 0, remap = false)
    private boolean changedSynergy$heldState(ServerPlayer sender, UUID id, Operation<Boolean> original) {
        boolean valid = original.call(sender, id);
        if (valid) PointBlankCompat.onState(sender, id, this);
        return valid;
    }
}

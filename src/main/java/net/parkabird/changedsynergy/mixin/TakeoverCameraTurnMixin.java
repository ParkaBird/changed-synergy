package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.entity.LivingEntityDataExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.parkabird.changedsynergy.client.TakeoverClientState;
import net.parkabird.changedsynergy.network.FriendlySocialHugState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class TakeoverCameraTurnMixin {
    @Inject(method={"turn(DD)V","m_19884_(DD)V"}, at=@At("HEAD"), cancellable=true, remap=false, require=1)
    private void takeover$observe(double yaw,double pitch,CallbackInfo callback) {
        var player = Minecraft.getInstance().player;
        if ((Object)this != player) return;
        if (TakeoverClientState.movementLocked()) {
            // Let MouseHandler drain its deltas even in first person, so F5
            // cannot apply a backlog of ignored mouse movement all at once.
            TakeoverClientState.turnObservation(yaw,pitch);
            callback.cancel();
            return;
        }
        if (player instanceof LivingEntityDataExtension ext
                && ext.getGrabbedBy() != null
                && FriendlySocialHugState.isCameraLockedGrab(
                        ext.getGrabbedBy().getId(), player.getId())) {
            // Drain mouse deltas without mutating player rotation during locked Story NPC holds,
            // matching normal Changed grab camera lock without F5 head jitter or post-release snap.
            callback.cancel();
        }
    }
}

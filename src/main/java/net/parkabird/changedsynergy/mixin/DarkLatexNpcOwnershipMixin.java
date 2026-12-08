package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Changed 0.16 moved taming and copyTraitsFrom onto ChangedEntity and copies
 * tame/ownerUUID instead of calling setUnderlyingPlayer. Keep spawned world
 * NPCs from inheriting a render body's pet ownership or player label.
 */
@Mixin(value = ChangedEntity.class, remap = false)
public abstract class DarkLatexNpcOwnershipMixin {
    @Inject(method = "copyTraitsFrom", at = @At("RETURN"), remap = false)
    private void changedSynergy$keepNpcIndependent(
            IAbstractChangedEntity source, CallbackInfo callback) {
        ChangedEntity self = (ChangedEntity) (Object) this;
        if (self.getUnderlyingPlayer() != null
                || !(self.level() instanceof ServerLevel level)
                || level.getEntity(self.getUUID()) != self) {
            return;
        }
        if (!source.isPlayer() && !self.isTame()) {
            return;
        }
        self.setCustomName(null);
        self.setCustomNameVisible(false);
        if (self.isTame()) {
            self.untame();
        }
    }
}

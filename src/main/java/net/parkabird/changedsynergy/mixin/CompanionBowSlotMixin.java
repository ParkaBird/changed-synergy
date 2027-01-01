package net.parkabird.changedsynergy.mixin;

import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.parkabird.changedsynergy.ai.CompanionBow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native inventories expose the selected storage slot as the main hand. Keep job tools independent. */
@Pseudo
@Mixin(targets = {"net.ltxprogrammer.changed.entity.beast.AbstractDarkLatexEntity",
        "net.foxyas.changedaddon.entity.defaults.tamable.AbstractCanTameChangedEntityFavors",
        "net.foxyas.changedaddon.entity.defaults.tamable.AbstractCanTameSnepChangedEntityFavors",
        "net.foxyas.changedaddon.entity.defaults.tamable.AbstractExp2SnepChangedEntityFavors"}, remap = false)
public abstract class CompanionBowSlotMixin {
    @Inject(method = {"findSlotForCombat", "findSlotForTransfur"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void changedSynergy$keepPlayerWeapon(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this instanceof ChangedEntity mob && CompanionBow.managed(mob)) {
            int slot = CompanionBow.combatSlot(mob);
            if (slot >= 0 && slot < 24) cir.setReturnValue(slot);
        }
    }
}

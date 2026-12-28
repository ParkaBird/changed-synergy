package net.parkabird.changedsynergy.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.parkabird.changedsynergy.ai.FirearmThreatService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.vicmatskiv.pointblank.feature.SoundFeature", remap = false)
public abstract class PointBlankFireSoundMixin {
    // Both server fire paths reach this once after validation, before pellet iteration.
    @Inject(method = "playFireSound", at = @At(value = "INVOKE",
            target = "Lcom/vicmatskiv/pointblank/util/MiscUtil;getLevel(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/level/Level;"),
            require = 0, remap = false)
    private static void changedSynergy$shot(Player player, ItemStack gun, CallbackInfo ci,
            @Local SoundEvent sound, @Local float volume) {
        if (player instanceof ServerPlayer shooter) {
            // 2.2.0 selects volume 1 for suppressors, 5 or 6 for loud shots.
            FirearmThreatService.onGunshot(shooter, sound.getRange(volume), volume <= 1.0F);
        }
    }
}

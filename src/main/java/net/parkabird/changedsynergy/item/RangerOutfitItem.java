package net.parkabird.changedsynergy.item;

import java.util.List;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.data.AccessorySlotContext;
import net.ltxprogrammer.changed.data.AccessorySlotType;
import net.ltxprogrammer.changed.data.AccessorySlots;
import net.ltxprogrammer.changed.init.ChangedAccessorySlots;
import net.ltxprogrammer.changed.item.ShirtItem;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.parkabird.changedsynergy.ChangedSynergyMod;

public final class RangerOutfitItem extends ShirtItem {
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ChangedSynergyMod.MOD_ID, "textures/models/ranger_outfit.png");

    public static boolean fits(@Nullable LivingEntity wearer) {
        if (wearer == null) return false;
        if (HyenaTrailclothItem.body(wearer) != null && EagleOwlAviatorItem.juvenile(wearer)) {
            return true;
        }
        return HoneyVestOutfitItem.fits(wearer);
    }

    @Override
    public boolean allowedInSlot(ItemStack stack, LivingEntity wearer, AccessorySlotType slot) {
        if (!fits(wearer)) return false;
        boolean young = EagleOwlAviatorItem.juvenile(wearer);
        if (young ? slot != ChangedAccessorySlots.HEAD.get() && slot != ChangedAccessorySlots.FACE.get()
                : slot != ChangedAccessorySlots.BODY.get() && slot != ChangedAccessorySlots.FULL_BODY.get()) {
            return false;
        }
        return AccessorySlots.getForEntity(wearer).map(slots -> slots.getSlotTypes().filter(type -> type != slot)
                .noneMatch(type -> slots.getItem(type).filter(item -> item.getItem() == this).isPresent())
                && (slot == ChangedAccessorySlots.HEAD.get()
                        || !slots.hasSlot(ChangedAccessorySlots.HEAD.get())
                        || AccessorySlots.isSlotAvailable(wearer, ChangedAccessorySlots.HEAD.get()))
                && (young || !HoneyVestOutfitItem.hasLowerSection(wearer)
                        || !slots.hasSlot(ChangedAccessorySlots.LEGS.get())
                        || AccessorySlots.isSlotAvailable(wearer, ChangedAccessorySlots.LEGS.get())))
                .orElse(false);
    }

    @Override
    public boolean shouldDisableSlot(AccessorySlotContext<?> context, AccessorySlotType other) {
        if (EagleOwlAviatorItem.juvenile(context.wearer())) {
            return other == ChangedAccessorySlots.HEAD.get() && context.slotType() != ChangedAccessorySlots.HEAD.get();
        }
        return other == ChangedAccessorySlots.HEAD.get()
                || other == ChangedAccessorySlots.LEGS.get() && HoneyVestOutfitItem.hasLowerSection(context.wearer());
    }

    @Override
    public ResourceLocation getTexture(ItemStack stack, Entity entity) {
        return TEXTURE;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flags) {
        OutfitPerks.appendDescription(lines, "item.changed_synergy.ranger_outfit");
        super.appendHoverText(stack, level, lines, flags);
    }
}

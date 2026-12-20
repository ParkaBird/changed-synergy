package net.parkabird.changedsynergy.item;

import java.util.List;
import javax.annotation.Nullable;
import net.ltxprogrammer.changed.data.AccessorySlotContext;
import net.ltxprogrammer.changed.data.AccessorySlotType;
import net.ltxprogrammer.changed.data.AccessorySlots;
import net.ltxprogrammer.changed.entity.beast.MilkPudding;
import net.ltxprogrammer.changed.entity.variant.ClothingShape;
import net.ltxprogrammer.changed.entity.variant.EntityShape;
import net.ltxprogrammer.changed.init.ChangedAccessorySlots;
import net.ltxprogrammer.changed.init.ChangedTags;
import net.ltxprogrammer.changed.item.ShirtItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.parkabird.changedsynergy.ChangedSynergyMod;

/**
 * Honey Vest Outfit: tailored for Latex Bee, bipedal, Synergy female, and Changed female bodies;
 * taur, legless, and tail-legged forms wear only the upper vest and flower crown; juveniles wear only the flower crown.
 */
public final class HoneyVestOutfitItem extends ShirtItem {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ChangedSynergyMod.MOD_ID, "textures/models/honey_vest_outfit.png");

    public static boolean fits(@Nullable LivingEntity wearer) {
        if (wearer == null || wearer.isBaby()) return false;
        var standShape = HyenaTrailclothItem.standShape(wearer);
        if (standShape != null) {
            return standShape == EntityShape.TAUR || standShape.torsoShape == ClothingShape.Torso.ANTHRO;
        }
        var body = HyenaTrailclothItem.body(wearer);
        if (body == null) return wearer instanceof Player;
        if (EagleOwlAviatorItem.juvenile(wearer) || body instanceof MilkPudding || CaveMinerOutfitItem.isTaur(wearer)) {
            return true;
        }
        return !body.getType().is(ChangedTags.EntityTypes.ARMLESS)
                && body.getEntityShape().torsoShape == ClothingShape.Torso.ANTHRO;
    }

    public static boolean hasLowerSection(@Nullable LivingEntity wearer) {
        if (wearer == null || EagleOwlAviatorItem.juvenile(wearer) || CaveMinerOutfitItem.isTaur(wearer)) {
            return false;
        }
        if (HyenaTrailclothItem.body(wearer) instanceof MilkPudding) {
            return false;
        }
        return HyenaTrailclothItem.hasLowerSection(wearer);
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
                        || AccessorySlots.isSlotAvailable(wearer, ChangedAccessorySlots.HEAD.get())))
                .orElse(false);
    }

    @Override
    public boolean shouldDisableSlot(AccessorySlotContext<?> context, AccessorySlotType other) {
        return other == ChangedAccessorySlots.HEAD.get() && context.slotType() != ChangedAccessorySlots.HEAD.get();
    }

    @Override
    public ResourceLocation getTexture(ItemStack stack, Entity entity) {
        return TEXTURE;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flags) {
        lines.add(Component.translatable("item.changed_synergy.honey_vest_outfit.desc").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, lines, flags);
    }
}

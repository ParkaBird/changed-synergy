package net.parkabird.changedsynergy.ai;

import java.util.ArrayList;
import java.util.List;
import net.ltxprogrammer.changed.ability.GrabEntityAbility;
import net.ltxprogrammer.changed.ability.GrabEntityAbilityInstance;
import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.variant.ClothingShape;
import net.ltxprogrammer.changed.item.ExtendedItemProperties;
import net.ltxprogrammer.changed.item.QuadrupedalArmor;
import net.ltxprogrammer.changed.world.enchantments.FormFittingEnchantment;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.event.NpcDispositionEvents;
import net.parkabird.changedsynergy.init.ChangedSynergyGameRules;
import net.parkabird.changedsynergy.world.inventory.BondedCreatureInventory;
import net.parkabird.changedsynergy.world.inventory.BondedInventoryService;

/** Shared checks and direct interactions for creature equipment. */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class CreatureArmorService {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private CreatureArmorService() {
    }

    @SubscribeEvent
    public static void onPlayerHurtInBondedSuit(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || event.getAmount() <= 0.0F
                || event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)
                || TakeoverService.active(player)) {
            return;
        }
        IAbstractChangedEntity grabber = GrabEntityAbility.getGrabber(player);
        if (grabber == null || !(grabber.getEntity() instanceof ChangedEntity carrier)) {
            return;
        }
        GrabEntityAbilityInstance ability = BondedSuitService.ability(carrier);
        if (ability == null || !ability.suited || ability.grabbedEntity != player) {
            return;
        }
        if (!LatexSocialMemory.isBonded(carrier, player)
                && !LatexSocialMemory.isPetOwner(carrier, player)) {
            return;
        }

        double extraArmor = 0.0D;
        double extraToughness = 0.0D;
        List<EquipmentSlot> borrowed = new ArrayList<>(4);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (!player.getItemBySlot(slot).isEmpty()) continue;
            ItemStack partnerPiece = carrier.getItemBySlot(slot);
            if (partnerPiece.isEmpty()) continue;
            double slotArmor = additionModifierTotal(partnerPiece, slot, Attributes.ARMOR);
            double slotToughness = additionModifierTotal(partnerPiece, slot, Attributes.ARMOR_TOUGHNESS);
            if (slotArmor > 0.0D || slotToughness > 0.0D) {
                extraArmor += slotArmor;
                extraToughness += slotToughness;
                borrowed.add(slot);
            }
        }
        if (borrowed.isEmpty()) {
            return;
        }

        float rawAmount = event.getAmount();
        float scaled = scaleDamageWithBorrowedArmor(
                rawAmount,
                player.getArmorValue(),
                player.getAttributeValue(Attributes.ARMOR_TOUGHNESS),
                extraArmor,
                extraToughness);
        if (scaled < rawAmount) {
            event.setAmount(scaled);
        }
        int durabilityDamage = Math.max(1, (int) (rawAmount / 4.0F));
        for (EquipmentSlot slot : borrowed) {
            ItemStack piece = carrier.getItemBySlot(slot);
            if (!piece.isEmpty() && piece.isDamageableItem()) {
                piece.hurtAndBreak(durabilityDamage, carrier, entity -> entity.broadcastBreakEvent(slot));
            }
        }
    }

    private static double additionModifierTotal(ItemStack stack, EquipmentSlot slot, Attribute attribute) {
        double total = 0.0D;
        for (AttributeModifier modifier : stack.getAttributeModifiers(slot).get(attribute)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                total += modifier.getAmount();
            }
        }
        return total;
    }

    static float scaleDamageWithBorrowedArmor(
            float amount,
            double playerArmor,
            double playerToughness,
            double extraArmor,
            double extraToughness) {
        if (amount <= 0.0F || (extraArmor <= 0.0D && extraToughness <= 0.0D)) {
            return amount;
        }
        float afterPlayer = CombatRules.getDamageAfterAbsorb(
                amount, (float) Math.max(0.0D, playerArmor), (float) Math.max(0.0D, playerToughness));
        if (afterPlayer <= 0.0F) {
            return amount;
        }
        float afterCombined = CombatRules.getDamageAfterAbsorb(
                amount,
                (float) Math.max(0.0D, playerArmor + extraArmor),
                (float) Math.max(0.0D, playerToughness + extraToughness));
        return afterCombined < afterPlayer ? amount * (afterCombined / afterPlayer) : amount;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseQuadrupedalArmor(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getItemStack().getItem() instanceof QuadrupedalArmor armor)) return;
        EquipmentSlot slot = armor.getEquipmentSlot();
        ItemStack fitted = FormFittingEnchantment.getFormFitted(event.getEntity(), event.getItemStack(), slot);
        if (fitted.getItem() instanceof ExtendedItemProperties properties
                && !properties.allowedInSlot(fitted, event.getEntity(), slot)) {
            // Riding changes neither the rider's body nor their equipment slots.
            // Reject on both sides before native wear ticks can return an invalid
            // equipped copy independently on the client and server.
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    public static boolean canWear(ChangedEntity creature, ItemStack original, EquipmentSlot slot) {
        if (original.isEmpty()) {
            return true;
        }
        ItemStack fitted = FormFittingEnchantment.getFormFitted(creature, original, slot);
        if (fitted.getItem() instanceof ExtendedItemProperties properties) {
            if (!properties.allowedInSlot(fitted, creature, slot)) {
                return false;
            }
        } else {
            var shape = creature.getEntityShape();
            boolean compatible = switch (slot) {
                case HEAD -> shape.getHeadShape() == ClothingShape.Head.ANTHRO;
                case CHEST -> shape.getTorsoShape() == ClothingShape.Torso.ANTHRO;
                case LEGS -> shape.getLegsShape() == ClothingShape.Legs.BIPEDAL;
                case FEET -> shape.getFeetShape() == ClothingShape.Feet.BIPEDAL;
                default -> true;
            };
            if (!compatible) {
                return false;
            }
        }
        return creature.isItemAllowedInSlot(fitted, slot);
    }

    /**
     * Includes ordinary and modded melee weapons which advertise positive
     * main-hand attack damage. Ranged weapons and shields never count as melee weapons.
     */
    public static boolean isMeleeWeapon(ItemStack stack) {
        if (stack.isEmpty()
                || stack.getItem() instanceof ProjectileWeaponItem
                || stack.getItem() instanceof ShieldItem) {
            return false;
        }
        if (stack.getItem() instanceof SwordItem
                || stack.getItem() instanceof AxeItem
                || stack.getItem() instanceof TridentItem) {
            return true;
        }
        return stack.getAttributeModifiers(EquipmentSlot.MAINHAND)
                .get(Attributes.ATTACK_DAMAGE)
                .stream()
                .anyMatch(modifier -> modifier.getAmount() > 0.0D);
    }

    /** Changed can remove a bonded body before its ordinary equipment-drop pass. */
    public static void dropBondedEquipment(ChangedEntity creature) {
        if (creature.level().isClientSide) return;
        CompanionBow.forget(creature);
        CompanionAutoEatGoal.cleanup(creature);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack equipped = creature.getItemBySlot(slot);
            if (equipped.isEmpty()) continue;
            if (creature.spawnAtLocation(equipped.copy()) != null) {
                creature.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        if (creature.getPersistentData().contains("ChangedSynergyBondedInventory")) {
            new BondedCreatureInventory(creature).dropStorage();
        }
    }

    private static boolean isWeapon(ItemStack stack) {
        return CompanionBow.isRangedWeapon(stack) || isMeleeWeapon(stack);
    }

    /** Consumes shift+equipment interactions, including refusals, before native handlers. */
    public static boolean handleInteraction(PlayerInteractEvent.EntityInteract event) {
        ItemStack offered = event.getItemStack();
        ArmorItem armor = offered.getItem() instanceof ArmorItem item ? item : null;
        boolean weapon = armor == null && isWeapon(offered);
        boolean retrieveWeapon = offered.isEmpty()
                && event.getTarget() instanceof ChangedEntity candidate
                && isWeapon(candidate.getMainHandItem())
                && !(candidate.getMainHandItem().hasTag()
                        && candidate.getMainHandItem().getTag().getBoolean(
                                "ChangedSynergyTemporaryGatheringTool"));
        if (!(event.getTarget() instanceof ChangedEntity creature)
                || !event.getEntity().isShiftKeyDown()
                || event.getEntity().isSpectator()
                || armor == null && !weapon && !retrieveWeapon
                || TakeoverService.carrying(creature)
                || creature.getUnderlyingPlayer() != null
                || !CreatureSocialProfile.allowsPersonalRelationship(creature)) {
            return false;
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return true;
        }
        boolean owner = LatexSocialMemory.isPetOwner(creature, player);
        if (!ChangedSynergyGameRules.enabled(player.level(), owner
                        ? ChangedSynergyGameRules.BOND_SYSTEM
                        : ChangedSynergyGameRules.FRIENDSHIP_SYSTEM)
                || !owner && !CreaturePersonality.hasTrustedRelationship(creature, player)
                || NpcDispositionEvents.hasHostileDisposition(creature, player)) {
            tell(player, weapon || retrieveWeapon, "requires_friend");
            return true;
        }
        var grab = BondedSuitService.ability(creature);
        if (!creature.isAlive() || creature.isRemoved()
                || creature.level() != player.level() || player.distanceToSqr(creature) > 64.0D
                || creature.getTarget() != null || creature.noPhysics
                || creature.isPassenger() || creature.isVehicle()
                || grab != null && grab.grabbedEntity != null) {
            tell(player, weapon || retrieveWeapon, "busy");
            return true;
        }
        if (weapon || retrieveWeapon) {
            if (CompanionBow.isRangedWeapon(offered) && !BondedInventoryService.canAccess(player, creature)) {
                tell(player, true, "requires_inventory");
                return true;
            }
            // A provisioner's displayed work tool is only a temporary copy.
            // Restore the real main hand before deciding whether it is free.
            GatheringToolPresentation.restore(creature);
        }
        if (retrieveWeapon) {
            ItemStack removed = creature.getMainHandItem();
            if (!isWeapon(removed)) return true;
            CompanionBow.forget(creature);
            creature.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            player.getInventory().placeItemBackInInventory(removed);
            return true;
        }
        EquipmentSlot slot = weapon
                ? EquipmentSlot.MAINHAND : armor.getEquipmentSlot();
        if (!creature.getItemBySlot(slot).isEmpty()) {
            tell(player, weapon, "occupied");
            return true;
        }
        ItemStack held = player.getItemInHand(event.getHand());
        boolean valid = !held.isEmpty()
                && (weapon
                        ? isWeapon(held)
                                && creature.isItemAllowedInSlot(held, slot)
                        : held.getItem() == armor
                                && held.canEquip(slot, creature)
                                && canWear(creature, held, slot));
        if (!valid) {
            tell(player, weapon, "incompatible");
            return true;
        }
        // Take the item from the authoritative hand before equipping it. If another
        // handler changes the creature during this interaction, rollback the exact
        // extracted stack instead of ever creating a second copy.
        ItemStack equipped = player.getAbilities().instabuild
                ? held.copyWithCount(1) : held.split(1);
        if (!creature.getItemBySlot(slot).isEmpty()) {
            restore(player, event, equipped);
            tell(player, weapon, "occupied");
            return true;
        }
        try {
            creature.setItemSlot(slot, equipped);
        } catch (RuntimeException failure) {
            if (creature.getItemBySlot(slot).isEmpty()) restore(player, event, equipped);
            throw failure;
        }
        creature.setDropChance(slot, 2.0F);
        creature.setPersistenceRequired();
        if (weapon) CompanionBow.equipped(creature, equipped);
        // setItemSlot already invokes vanilla's equip sound and equipment synchronization.
        if (!weapon) {
            player.displayClientMessage(Component.translatable(
                    "message.changed_synergy.armor.equipped",
                    creature.getDisplayName(), equipped.getHoverName()), true);
        }
        return true;
    }

    private static void restore(ServerPlayer player, PlayerInteractEvent.EntityInteract event,
            ItemStack extracted) {
        if (player.getAbilities().instabuild || extracted.isEmpty()) return;
        ItemStack hand = player.getItemInHand(event.getHand());
        if (hand.isEmpty()) player.setItemInHand(event.getHand(), extracted);
        else if (ItemStack.isSameItemSameTags(hand, extracted)
                && hand.getCount() < hand.getMaxStackSize()) hand.grow(extracted.getCount());
        else player.getInventory().placeItemBackInInventory(extracted);
    }

    private static void tell(ServerPlayer player, boolean weapon, String reason) {
        player.displayClientMessage(Component.translatable(
                "message.changed_synergy." + (weapon ? "weapon" : "armor") + "." + reason),
                true);
    }
}

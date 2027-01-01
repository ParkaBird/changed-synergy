package net.parkabird.changedsynergy.ai;

import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.init.ChangedItems;
import net.ltxprogrammer.changed.item.Syringe;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingGetProjectileEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.world.inventory.BondedInventoryService;

/** A player's weapon choice. Slots 24 through 28 are armor and offhand, never supplies. */
@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class CompanionBow {
    private static final String KEY = "ChangedSynergyBow";
    private static final String CONVERTED_BY = "ChangedSynergyArrowConvertedBy";
    private static final int STORAGE = 24;
    private static final double MELEE_RANGE_SQR = 3 * 3;
    private static final double RESUME_BOW_RANGE_SQR = 5 * 5;

    private CompanionBow() {}

    public static boolean managed(ChangedEntity mob) {
        return mob.getPersistentData().contains(KEY);
    }

    static void forget(ChangedEntity mob) {
        mob.getPersistentData().remove(KEY);
    }

    static Container inventory(ChangedEntity mob) {
        return BondedInventoryService.inventory(mob, null);
    }

    static boolean isRangedWeapon(ItemStack stack) {
        return stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem;
    }

    static void equipped(ChangedEntity mob, ItemStack weapon) {
        forget(mob);
        if (!isRangedWeapon(weapon)) return;
        var data = new CompoundTag();
        if (weapon.getItem() instanceof CrossbowItem) data.putBoolean("Crossbow", true);
        // Dark latex and Addon pets alias their main hand to a selected storage slot.
        var bag = inventory(mob);
        for (int i = 0; i < Math.min(STORAGE, bag.getContainerSize()); i++) {
            if (bag.getItem(i) == weapon) {
                data.putInt("Hand", i);
                break;
            }
        }
        data.putBoolean("Check", true);
        mob.getPersistentData().put(KEY, data);
    }

    /** A manual change to the chosen weapon or the put-away bow ends automatic switching. */
    public static void playerEdited(ChangedEntity mob, Container bag, int index) {
        var stack = bag.getItem(index);
        if (isRangedWeapon(stack) && stack == mob.getMainHandItem()) {
            equipped(mob, stack);
        } else if (managed(mob)) {
            var data = mob.getPersistentData().getCompound(KEY);
            // Shift-click can put the arrows straight into the native inventory's now empty hand.
            boolean reload = data.contains("Stored") && stack.getItem() instanceof ArrowItem;
            if ((data.contains("Stored") && data.getInt("Stored") == index)
                    || (combatSlot(mob) == index && !reload)) forget(mob);
            else data.putBoolean("Check", true);
        }
    }

    public static int combatSlot(ChangedEntity mob) {
        var data = mob.getPersistentData().getCompound(KEY);
        return data.contains("Hand") ? data.getInt("Hand") : -1;
    }

    static boolean supplied(Container bag, ItemStack weapon) {
        return weapon.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(weapon)
                || weapon.getItem() instanceof ProjectileWeaponItem item && ammo(bag, item) >= 0;
    }

    static int ammo(Container bag, ProjectileWeaponItem bow) {
        for (int i = 0; i < Math.min(STORAGE, bag.getContainerSize()); i++) {
            var stack = bag.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof ArrowItem
                    && bow.getAllSupportedProjectiles().test(stack)
                    && (!stack.is(ChangedItems.LATEX_TIPPED_ARROW.get()) || Syringe.getVariant(stack) != null)) return i;
        }
        return -1;
    }

    // Monster.getProjectile supplies a free arrow by default. Vanilla loads from this
    // single copy; the goal debits the real inventory only after loading succeeds.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void crossbowAmmo(LivingGetProjectileEvent event) {
        var weapon = event.getProjectileWeaponItemStack();
        if (!(weapon.getItem() instanceof CrossbowItem bow) || !(event.getEntity() instanceof ChangedEntity mob)
                || mob.level().isClientSide || !managed(mob) || mob.getMainHandItem() != weapon) return;
        var bag = inventory(mob);
        int slot = ammo(bag, bow);
        event.setProjectileItemStack(slot < 0 ? ItemStack.EMPTY : bag.getItem(slot).copyWithCount(1));
    }

    /** Hit confirmation, including in-place assimilation and replacement entities. */
    public static void converted(ChangedEntity shooter, LivingEntity victim) {
        if (shooter == victim || shooter.level().isClientSide) return;
        if (!victim.isRemoved()) victim.getPersistentData().putUUID(CONVERTED_BY, shooter.getUUID());
        if ((shooter.getTarget() == victim || shooter.getTarget() == null)
                && shooter.isUsingItem() && isRangedWeapon(shooter.getUseItem())) shooter.stopUsingItem();
        if (victim instanceof ServerPlayer player) LatexSocialMemory.clearHostilityToward(shooter, player);
        LatexCreatureCombatRules.disengage(shooter, victim);
    }

    // A transformed monster can still qualify for the owner's attack-all policy.
    public static boolean convertedBy(ChangedEntity shooter, LivingEntity target) {
        var data = target.getPersistentData();
        if (!data.hasUUID(CONVERTED_BY) || !shooter.getUUID().equals(data.getUUID(CONVERTED_BY))) return false;
        if (target instanceof ChangedEntity || ProcessTransfur.isMobAssimilated(target)
                || target instanceof ServerPlayer player && ProcessTransfur.isPlayerTransfurred(player)) return true;
        data.remove(CONVERTED_BY);
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void stopFollowUpHit(LivingAttackEvent event) {
        // A second projectile may already be in flight when the first converts the target.
        if (event.getSource().getDirectEntity() instanceof AbstractArrow && !event.getEntity().level().isClientSide
                && event.getSource().getEntity() instanceof ChangedEntity shooter
                && convertedBy(shooter, event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ChangedEntity || event.getEntity() instanceof ServerPlayer)
                || !(event.getEntity().level() instanceof ServerLevel level) || event.getAmount() <= 0
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        var origin = attacker.getPersistentData();
        if (origin.hasUUID(CONVERTED_BY) && level.getEntity(origin.getUUID(CONVERTED_BY)) instanceof ChangedEntity shooter
                && (event.getEntity() == shooter || event.getEntity() == LatexSocialMemory.getPetOwner(shooter))) {
            origin.remove(CONVERTED_BY);
        }
        if (!(event.getEntity() instanceof ChangedEntity mob) || !managed(mob)
                || event.getSource().getDirectEntity() != attacker || attacker == mob
                || event.getSource().is(DamageTypeTags.IS_PROJECTILE) || event.getSource().is(DamageTypes.THORNS)
                || mob.distanceToSqr(attacker) > MELEE_RANGE_SQR) return;
        var data = mob.getPersistentData().getCompound(KEY);
        if (data.getBoolean("Crossbow")) {
            data.putUUID("CloseHit", attacker.getUUID());
            // Target selection can run several ticks after the first hit of a fight.
            data.putLong("CloseHitUntil", level.getGameTime() + 10);
        }
    }

    static void afterShot(ChangedEntity mob, boolean broken) {
        var data = mob.getPersistentData().getCompound(KEY);
        data.putBoolean("Check", true);
        if (broken) data.putBoolean("Broken", true);
    }

    // Only the existing combat target counts. Keep the current weapon in the gap between ranges.
    static boolean prefersMelee(ChangedEntity mob) {
        var target = mob.getTarget();
        if (target == null || !target.isAlive() || target.level() != mob.level()) return false;
        double distance = mob.distanceToSqr(target);
        var data = mob.getPersistentData().getCompound(KEY);
        if (data.getBoolean("Crossbow")) {
            return distance < RESUME_BOW_RANGE_SQR && data.hasUUID("CloseHit")
                    && target.getUUID().equals(data.getUUID("CloseHit"));
        }
        return distance <= MELEE_RANGE_SQR || (distance < RESUME_BOW_RANGE_SQR
                && data.getBoolean("Melee"));
    }

    // Run outside GoalSelector iteration: some mobs rebuild their goals in setItemSlot.
    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof ChangedEntity mob) || !(mob.level() instanceof ServerLevel)
                || !managed(mob) || !mob.isAlive() || mob.getUnderlyingPlayer() != null
                || mob.isUsingItem() && !isRangedWeapon(mob.getUseItem())
                || mob.getPersistentData().contains("ChangedSynergyGatheringTool")) return;
        var data = mob.getPersistentData().getCompound(KEY);
        boolean stored = data.contains("Stored");
        boolean melee = prefersMelee(mob);
        if (!melee && data.hasUUID("CloseHit") && (data.getBoolean("Melee")
                || mob.level().getGameTime() > data.getLong("CloseHitUntil")
                || mob.getTarget() != null && mob.distanceToSqr(mob.getTarget()) >= RESUME_BOW_RANGE_SQR)) {
            data.remove("CloseHit");
            data.remove("CloseHitUntil");
        }
        // Respond immediately to a rush or retreat without scanning the inventory every tick.
        if (melee != data.getBoolean("Melee")) {
            data.putBoolean("Melee", melee);
        } else if (!data.getBoolean("Check") && ((!stored && mob.getTarget() == null) || mob.tickCount % 20 != 0)) {
            return;
        }
        data.remove("Check");
        var bag = inventory(mob);
        int hand = combatSlot(mob);
        int size = Math.min(STORAGE, bag.getContainerSize());
        if (hand >= size) { forget(mob); return; }
        var held = hand >= 0 ? bag.getItem(hand) : mob.getMainHandItem();
        if (stored) {
            int slot = data.getInt("Stored");
            if (slot < 0 || slot >= size || slot == hand) { forget(mob); return; }
            var bow = bag.getItem(slot);
            // The saved tag is only an identity check. Never recreate a missing item from it.
            if (!isRangedWeapon(bow) || !data.getCompound("Bow").equals(bow.save(new CompoundTag()))
                    || !held.isEmpty() && !(held.getItem() instanceof ArrowItem)
                            && !itemId(held).equals(data.getString("Backup"))) {
                forget(mob);
                return;
            }
            if (melee) {
                // A native inventory can receive a shift-clicked refill in its selected slot.
                // Keep those arrows in storage while the bow must stay put.
                if (hand >= 0 && held.getItem() instanceof ArrowItem) {
                    int spare = backupSlot(mob, bag, hand, size);
                    if (spare >= 0) {
                        data.putString("Backup", itemId(bag.getItem(spare)));
                        swap(mob, bag, hand, spare, held);
                    }
                }
                return;
            }
            if (!supplied(bag, bow)) return;
            swap(mob, bag, hand, slot, held);
            data.remove("Stored");
            data.remove("Bow");
            data.remove("Backup");
            return;
        }
        boolean broken = data.getBoolean("Broken");
        if (broken ? !held.isEmpty() : !isRangedWeapon(held)) {
            forget(mob);
            return;
        }
        if (!broken && !melee && supplied(bag, held)) return;
        if (mob.isUsingItem() && mob.getUseItem() == held) mob.stopUsingItem();
        int slot = backupSlot(mob, bag, hand, size);
        if (slot >= 0) {
            if (!broken) {
                data.putInt("Stored", slot);
                data.put("Bow", held.save(new CompoundTag()));
                data.putString("Backup", itemId(bag.getItem(slot)));
            }
            swap(mob, bag, hand, slot, held);
        }
        if (broken) forget(mob);
    }

    private static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static int backupSlot(ChangedEntity mob, Container bag, int hand, int size) {
        int empty = -1, other = -1;
        for (int i = 0; i < size; i++) {
            if (i == hand) continue;
            var candidate = bag.getItem(i);
            if (candidate.isEmpty()) {
                if (empty < 0) empty = i;
            } else if (candidate.getCount() == 1 && mob.isItemAllowedInSlot(candidate, EquipmentSlot.MAINHAND)) {
                if (candidate.getItem() instanceof SwordItem) return i;
                if (other < 0 && (candidate.getItem() instanceof AxeItem || candidate.getItem() instanceof TridentItem))
                    other = i;
            }
        }
        return other >= 0 ? other : empty;
    }

    private static void swap(ChangedEntity mob, Container bag, int hand, int slot, ItemStack held) {
        var next = bag.getItem(slot);
        bag.setItem(slot, held.isEmpty() ? ItemStack.EMPTY : held);
        if (hand >= 0) bag.setItem(hand, next);
        else mob.setItemSlot(EquipmentSlot.MAINHAND, next);
        bag.setChanged();
    }
}

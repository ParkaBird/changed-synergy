package net.parkabird.changedsynergy.ai;

import java.util.EnumSet;
import net.ltxprogrammer.changed.ability.GrabEntityAbility;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.init.ChangedSynergyGameRules;
import net.parkabird.changedsynergy.npc.NpcConversations;

/** Uses the existing combat target. This goal neither acquires targets nor creates ammunition. */
public final class CompanionBowGoal extends Goal {
    private final ChangedEntity mob;
    private int visibleTicks, strafeTicks;
    private boolean clockwise, outOfAmmo;
    private long nextShot;
    private ItemStack drawing = ItemStack.EMPTY;
    private LivingEntity aimingAt;
    private int aimTicks = -1;

    public CompanionBowGoal(ChangedEntity mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean ready(LivingEntity target) {
        if (target == null || !target.isAlive() || target.level() != mob.level() || !CompanionBow.managed(mob)
                || !CompanionBow.isRangedWeapon(mob.getMainHandItem())
                || CompanionBow.convertedBy(mob, target)
                || CompanionBow.prefersMelee(mob)
                || mob.getUnderlyingPlayer() != null || !mob.isAlive() || mob.isNoAi() || mob.isSleeping()
                || mob.isPassenger() || mob.isVehicle() || TrueTransfurCompat.isInstinctBody(mob)
                || !ChangedSynergyGameRules.enabled(mob.level(), ChangedSynergyGameRules.NPC_AI)
                || StructureResidentGoal.migrating(mob) || SocialAudienceGoal.isActive(mob) || NpcConversations.holds(mob)
                || CompanionAutoEatGoal.active(mob) || TakeoverService.carrying(mob)
                || CreatureGrabService.isGrabberBusy(mob) || GrabEntityAbility.getGrabberSafe(mob).isPresent()
                || mob.isUsingItem() && mob.getUseItem() != drawing) return false;
        if (target instanceof ServerPlayer player && (LatexSocialMemory.isOwnedOrBonded(mob, player)
                || LatexFusionIntent.mayInitiate(mob, player))) return false;
        if (target instanceof ChangedEntity other && LatexFusionIntent.mayInitiateMobFusion(mob, other)) return false;
        return !mob.isAlliedTo(target) && PlayerOutpostService.mayAttackTarget(mob, target) && mob.canAttack(target);
    }

    @Override public boolean canUse() {
        return ready(mob.getTarget())
                && CompanionBow.supplied(CompanionBow.inventory(mob), mob.getMainHandItem());
    }

    @Override public boolean canContinueToUse() {
        return !outOfAmmo && ready(mob.getTarget()) && (drawing.isEmpty() || drawing == mob.getMainHandItem());
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void start() {
        outOfAmmo = false;
        mob.setAggressive(true);
        clockwise = mob.getRandom().nextBoolean();
    }

    @Override public void stop() {
        stopDrawing();
        mob.setAggressive(false);
        mob.getNavigation().stop();
        visibleTicks = strafeTicks = 0;
        aimingAt = null;
        aimTicks = -1;
    }

    private void stopDrawing() {
        if (!drawing.isEmpty() && mob.isUsingItem() && mob.getUseItem() == drawing) mob.stopUsingItem();
        drawing = ItemStack.EMPTY;
    }

    @Override public void tick() {
        var target = mob.getTarget();
        var weapon = mob.getMainHandItem();
        if (target == null || !target.isAlive() || !CompanionBow.isRangedWeapon(weapon)) {
            stopDrawing();
            return;
        }
        if (aimingAt != target) {
            stopDrawing();
            aimingAt = target;
            visibleTicks = 0;
            aimTicks = -1;
        }
        // The target selector can change targets after the living tick, even on the release tick.
        if (CompanionBow.prefersMelee(mob)) {
            stopDrawing();
            return;
        }
        double distance = mob.distanceToSqr(target);
        boolean visible = mob.getSensing().hasLineOfSight(target);
        visibleTicks = visible ? visibleTicks + 1 : 0;
        mob.getLookControl().setLookAt(target, 30, 30);
        if (weapon.getItem() instanceof CrossbowItem crossbow) {
            crossbowTick(target, weapon, crossbow, distance);
            return;
        }
        if (!(weapon.getItem() instanceof BowItem bow)) return;
        double range = bow.getDefaultProjectileRange();
        if (distance > range * range || !visible) {
            stopDrawing();
            if (mob.getNavigation().isDone() || mob.tickCount % 10 == 0) mob.getNavigation().moveTo(target, .3);
            return;
        }
        mob.getNavigation().stop();
        if (++strafeTicks >= 20) {
            strafeTicks = 0;
            if (mob.getRandom().nextFloat() < .3F) clockwise = !clockwise;
        }
        mob.getMoveControl().strafe(distance < range * range * .25 ? -.25F : 0, clockwise ? .2F : -.2F);
        if (mob.level().getGameTime() < nextShot) return;
        if (!mob.isUsingItem()) {
            mob.startUsingItem(InteractionHand.MAIN_HAND);
            drawing = mob.getUseItem();
            return;
        }
        if (mob.getUseItem() != drawing || mob.getTicksUsingItem() < 20 || visibleTicks < 20) return;
        if (blocked(target, 0)) return;
        stopDrawing();
        if (ready(target)) shoot(target, bow);
    }

    // Check the two side shots as well when a loaded crossbow contains a volley.
    private boolean blocked(LivingEntity target, float angle) {
        Vec3 from = mob.getEyePosition(), center = target.getBoundingBox().getCenter();
        Vec3 to = angle == 0 ? center : from.add(center.subtract(from).yRot(angle));
        return !mob.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(.4),
                e -> e != mob && e != target && e.isAlive() && !e.isSpectator()
                        && (e.getBoundingBox().inflate(.35).contains(from)
                            || e.getBoundingBox().inflate(.35).clip(from, to).isPresent())).isEmpty();
    }

    private void crossbowTick(LivingEntity target, ItemStack weapon, CrossbowItem crossbow, double distance) {
        boolean loaded = CrossbowItem.isCharged(weapon);
        int range = crossbow.getDefaultProjectileRange();
        boolean inPosition = distance <= range * range && visibleTicks >= 5;
        if (!inPosition && aimTicks <= 0) {
            if (mob.getNavigation().isDone() || mob.tickCount % 10 == 0)
                mob.getNavigation().moveTo(target, loaded || mob.isUsingItem() ? .15 : .3);
        } else mob.getNavigation().stop();

        if (!loaded) {
            aimTicks = -1;
            if (!mob.isUsingItem()) {
                if (inPosition) {
                    mob.startUsingItem(InteractionHand.MAIN_HAND);
                    drawing = mob.getUseItem();
                }
                return;
            }
            if (mob.getUseItem() != drawing || mob.getTicksUsingItem() < CrossbowItem.getChargeDuration(weapon)) return;
            var bag = CompanionBow.inventory(mob);
            int slot = CompanionBow.ammo(bag, crossbow);
            if (slot < 0 || !ready(target)) {
                stopDrawing();
                if (slot < 0) outOfAmmo = true;
                CompanionBow.afterShot(mob, false);
                return;
            }
            mob.releaseUsingItem();
            drawing = ItemStack.EMPTY;
            if (!CrossbowItem.isCharged(weapon)) return;
            bag.removeItem(slot, 1);
            bag.setChanged();
        }
        // A loaded crossbow stays loaded when switching weapons or losing the target.
        if (aimTicks < 0) aimTicks = 20 + mob.getRandom().nextInt(20);
        if (aimTicks > 0) {
            aimTicks--;
            return;
        }
        if (visibleTicks == 0 || !ready(target) || blocked(target, 0)) return;
        float spread = (float) Math.toRadians(10);
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MULTISHOT, weapon) > 0
                && (blocked(target, spread) || blocked(target, -spread))) return;
        // ChangedEntity isn't a CrossbowAttackMob. Aim its view along the pillager
        // trajectory before vanilla applies spread, piercing, sounds and durability.
        double lift = mob.position().subtract(target.position()).horizontalDistance() * .2;
        mob.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(target.getX(), target.getY(1D / 3) + lift + .1, target.getZ()));
        CrossbowItem.performShooting(mob.level(), mob, InteractionHand.MAIN_HAND, weapon,
                1.6F, 14 - mob.level().getDifficulty().getId() * 4);
        if (!weapon.isEmpty()) CrossbowItem.setCharged(weapon, false);
        aimTicks = -1;
        CompanionBow.afterShot(mob, weapon.isEmpty());
    }

    private void shoot(LivingEntity target, BowItem bow) {
        var bag = CompanionBow.inventory(mob);
        int slot = CompanionBow.ammo(bag, bow);
        if (slot < 0) {
            outOfAmmo = true;
            CompanionBow.afterShot(mob, false);
            return;
        }
        ItemStack weapon = mob.getMainHandItem(), ammo = bag.getItem(slot);
        boolean infinite = ammo.is(Items.ARROW) && EnchantmentHelper.getItemEnchantmentLevel(
                Enchantments.INFINITY_ARROWS, weapon) > 0;
        // Forge routes creation through the real ArrowItem, preserving potion effects and latex form data.
        var arrow = bow.customArrow(ProjectileUtil.getMobArrow(mob, ammo.copyWithCount(1), 1F));
        if (infinite) arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        else if (ammo.is(Items.ARROW) || ammo.is(Items.TIPPED_ARROW) || ammo.is(Items.SPECTRAL_ARROW))
            arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        double dx = target.getX() - mob.getX(), dz = target.getZ() - mob.getZ();
        double dy = target.getY(1D / 3) - arrow.getY() + Math.sqrt(dx * dx + dz * dz) * .2;
        var difficulty = mob.level().getDifficulty();
        arrow.shoot(dx, dy, dz, 1.6F, 14 - difficulty.getId() * 4);
        nextShot = mob.level().getGameTime() + (difficulty == Difficulty.HARD ? 30 : 60);
        if (!mob.level().addFreshEntity(arrow)) return;
        if (!infinite) {
            bag.removeItem(slot, 1);
            bag.setChanged();
        }
        weapon.hurtAndBreak(1, mob, entity -> entity.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        CompanionBow.afterShot(mob, weapon.isEmpty());
        mob.playSound(SoundEvents.ARROW_SHOOT, 1F, 1F / (mob.getRandom().nextFloat() * .4F + .8F));
    }
}

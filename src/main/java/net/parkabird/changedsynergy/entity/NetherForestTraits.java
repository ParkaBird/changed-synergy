package net.parkabird.changedsynergy.entity;

import java.util.ArrayList;
import java.util.List;
import net.ltxprogrammer.changed.ability.IAbstractChangedEntity;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.init.ChangedSynergyEntities;

@Mod.EventBusSubscriber(modid = ChangedSynergyMod.MOD_ID)
public final class NetherForestTraits {
    public static final float GOLD_ARMOR_SPAWN_CHANCE = 0.50F;
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private NetherForestTraits() {}

    /** Piglins and Zombified Piglins are left alone unless they provoke retaliation. */
    public static boolean isPiglinKin(LivingEntity target) {
        return target instanceof AbstractPiglin || target instanceof ZombifiedPiglin;
    }

    /** Rolls 0 pieces (50%) or 1-4 distinct armor slots (weighted toward 1-3 pieces) for scavenged gold armor. */
    public static List<EquipmentSlot> rollGoldArmorSlots(RandomSource random) {
        if (random.nextFloat() >= GOLD_ARMOR_SPAWN_CHANCE) {
            return List.of();
        }
        int roll = random.nextInt(10);
        int count = roll < 3 ? 1 : roll < 7 ? 2 : roll < 9 ? 3 : 4;
        List<EquipmentSlot> pool = new ArrayList<>(List.of(ARMOR_SLOTS));
        List<EquipmentSlot> chosen = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            chosen.add(pool.remove(random.nextInt(pool.size())));
        }
        return chosen;
    }

    public static void equipRandomGoldArmor(ChangedEntity mob, RandomSource random) {
        for (EquipmentSlot slot : rollGoldArmorSlots(random)) {
            if (!mob.getItemBySlot(slot).isEmpty()) continue;
            Item piece = switch (slot) {
                case HEAD -> Items.GOLDEN_HELMET;
                case CHEST -> Items.GOLDEN_CHESTPLATE;
                case LEGS -> Items.GOLDEN_LEGGINGS;
                case FEET -> Items.GOLDEN_BOOTS;
                default -> null;
            };
            if (piece != null) {
                mob.setItemSlot(slot, new ItemStack(piece));
            }
        }
    }

    // Changed's surface spawn check assumes overworld soil and a minimum sea-level height.
    public static boolean canSpawn(EntityType<? extends ChangedEntity> type, ServerLevelAccessor level,
            MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (level.getLevel().dimension() != Level.NETHER) return false;
        boolean crimson = type == ChangedSynergyEntities.LATEX_CRIMSON_CAT_MALE.get()
                || type == ChangedSynergyEntities.LATEX_CRIMSON_CAT_FEMALE.get();
        if (!level.getBiome(pos).is(crimson ? Biomes.CRIMSON_FOREST : Biomes.WARPED_FOREST)) return false;
        // Throttle natural spawns (especially in Warped Forest where vanilla monster pool weight is only 1).
        if (reason == MobSpawnType.NATURAL && random.nextInt(crimson ? 2 : 4) != 0) return false;
        var floor = level.getBlockState(pos.below());
        return (floor.is(Blocks.NETHERRACK) || floor.is(crimson ? Blocks.CRIMSON_NYLIUM : Blocks.WARPED_NYLIUM))
                && Monster.checkAnyLightMonsterSpawnRules(type, level, reason, pos, random);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        var actor = event.getEntity();
        if (actor.level().isClientSide || !event.getSource().is(DamageTypeTags.IS_FIRE)) return;
        var body = actor instanceof Player ? IAbstractChangedEntity.forEitherSafe(actor)
                .map(IAbstractChangedEntity::getChangedEntity).orElse(null) : actor;
        if (body instanceof LatexCrimsonCat || body instanceof LatexWarpedFox) {
            event.setAmount(event.getAmount() * 0.5F);
        }
    }
}

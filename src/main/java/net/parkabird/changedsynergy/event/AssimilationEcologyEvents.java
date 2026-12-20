package net.parkabird.changedsynergy.event;

import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.ltxprogrammer.changed.entity.ai.LatexAssimilationDecision;
import net.ltxprogrammer.changed.process.TransfurEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.ChangedSynergyConfig;
import net.parkabird.changedsynergy.ai.BondedSuitService;
import net.parkabird.changedsynergy.ai.EquipmentInheritance;
import net.parkabird.changedsynergy.ai.EquipmentInheritance.EquipmentSnapshot;
import net.parkabird.changedsynergy.ai.LatexCreatureCombatRules;
import net.parkabird.changedsynergy.compat.ChangedVanillaCompat;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;

/** Limits NPC replication without overriding a player's chosen transfur method. */
@Mod.EventBusSubscriber(
        modid = ChangedSynergyMod.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AssimilationEcologyEvents {
    private static final TagKey<EntityType<?>> SENTIENT_TARGETS =
            tag("sentient_assimilation_targets");
    private static final TagKey<EntityType<?>> MINDLESS_TARGETS =
            tag("mindless_absorption_targets");

    private AssimilationEcologyEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLatexAssimilation(
            TransfurEvents.LatexAssimilationDecisionEvent event) {
        LivingEntity victim = event.getEntity();
        LatexAssimilationDecision<?> decision = event.getDecision();
        if (victim instanceof Player || decision == null
                || !(event.getSourceEntity() instanceof ChangedEntity source) || isPlayerBody(source)) {
            return;
        }
        if (ChangedVanillaCompat.protectsAnimalNearRespectedHuman(source, victim)) {
            event.setCanceled(true);
            LatexCreatureCombatRules.disengage(source, victim);
            return;
        }

        if (restrictMindless(victim)
                && decision.method() != LatexAssimilationDecision.Method.ABSORPTION
                && !ChangedVanillaCompat.suppliesDedicatedConversion(decision)) {
            event.setDecision(forceAbsorption(decision));
            decision = event.getDecision();
        }
        if (decision.method() == LatexAssimilationDecision.Method.ABSORPTION && victim instanceof Mob) {
            EquipmentSnapshot equipment = EquipmentInheritance.capture(victim);
            event.appendTransfurListener(ignored -> EquipmentInheritance.transfer(equipment, source));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onOrganicAssimilation(
            TransfurEvents.NonLatexAssimilationDecisionEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof Player || event.getDecision() == null) {
            return;
        }
        if (event.getSourceEntity() instanceof ChangedEntity source && !isPlayerBody(source)
                && restrictMindless(victim)) {
            event.setCanceled(true);
        }
    }

    private static boolean isPlayerBody(ChangedEntity source) {
        return source.getUnderlyingPlayer() != null || TrueTransfurCompat.isInstinctBody(source)
                || BondedSuitService.getSuitController(source) != null;
    }

    private static boolean restrictMindless(LivingEntity victim) {
        return !ChangedSynergyConfig.COMMON.allowMindlessMobTransfur.get()
                && victim.getType().is(MINDLESS_TARGETS) && !victim.getType().is(SENTIENT_TARGETS);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static LatexAssimilationDecision<?> forceAbsorption(
            LatexAssimilationDecision<?> decision) {
        return new LatexAssimilationDecision(
                decision.decisionStrength(),
                LatexAssimilationDecision.Method.ABSORPTION,
                decision.transfurVariant(),
                decision.context(),
                decision.transfurProgress(),
                decision.postTransfurListener());
    }

    private static TagKey<EntityType<?>> tag(String path) {
        return TagKey.create(
                Registries.ENTITY_TYPE,
                ResourceLocation.fromNamespaceAndPath(
                        ChangedSynergyMod.MOD_ID, path));
    }
}

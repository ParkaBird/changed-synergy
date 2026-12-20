package net.parkabird.changedsynergy.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.parkabird.changedsynergy.ai.PlayerRelationshipSettings;
import net.parkabird.changedsynergy.ai.TelepathyService;
import net.parkabird.changedsynergy.ai.TransfurConsciousness;
import net.parkabird.changedsynergy.compat.curios.CuriosCompat;
import net.parkabird.changedsynergy.event.LatexSocialEvents;
import org.junit.jupiter.api.Test;

class CompatAndProtectionFixesTest {

    @Test
    void curiosCompatRejectsAccessoriesCclayerAndMissingInternalHandler() {
        assertTrue(CuriosCompat.isGenuineCurios(true, false, true));
        assertFalse(CuriosCompat.isGenuineCurios(true, true, false));
        assertFalse(CuriosCompat.isGenuineCurios(true, true, true));
        assertFalse(CuriosCompat.isGenuineCurios(true, false, false));
        assertFalse(CuriosCompat.isGenuineCurios(false, false, true));
    }

    @Test
    void damageFilterProtectsFriendsAndAllLatexes() {
        assertTrue(LatexSocialEvents.isDamageFiltered(PlayerRelationshipSettings.DamageFilter.ALL, false));
        assertTrue(LatexSocialEvents.isDamageFiltered(PlayerRelationshipSettings.DamageFilter.ALL, true));
        assertFalse(LatexSocialEvents.isDamageFiltered(PlayerRelationshipSettings.DamageFilter.FRIENDS, false));
        assertTrue(LatexSocialEvents.isDamageFiltered(PlayerRelationshipSettings.DamageFilter.FRIENDS, true));
        assertFalse(LatexSocialEvents.isDamageFiltered(PlayerRelationshipSettings.DamageFilter.NONE, false));
        assertFalse(LatexSocialEvents.isDamageFiltered(PlayerRelationshipSettings.DamageFilter.NONE, true));
    }

    @Test
    void sweepProtectionMixinIsRegisteredAndSupportsSrgTargets() throws Exception {
        String mixinsJson = Files.readString(Path.of("src/main/resources/changed_synergy.mixins.json"));
        assertTrue(mixinsJson.contains("\"PlayerSweepProtectionMixin\""),
                "PlayerSweepProtectionMixin must be registered in changed_synergy.mixins.json");
        String mixinSrc = Files.readString(Path.of(
                "src/main/java/net/parkabird/changedsynergy/mixin/PlayerSweepProtectionMixin.java"));
        assertTrue(mixinSrc.contains("m_5706_(Lnet/minecraft/world/entity/Entity;)V"),
                "Must target SRG Player.attack (m_5706_) for production Forge");
        assertTrue(mixinSrc.contains("Lnet/minecraft/world/level/Level;m_45976_(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"),
                "Must target SRG Level.getEntitiesOfClass (m_45976_) for production Forge");
    }

    @Test
    void keepConsciousListenerRunsBeforeAddonPlusLowPriorityMinigame() throws Exception {
        Method method = TransfurConsciousness.class.getMethod(
                "onKeepConscious", ProcessTransfur.KeepConsciousEvent.class);
        SubscribeEvent annotation = method.getAnnotation(SubscribeEvent.class);
        assertNotNull(annotation);
        assertEquals(EventPriority.NORMAL, annotation.priority(),
                "onKeepConscious must run at NORMAL priority (strictly before Addon Plus FTKC at LOW)");
        assertTrue(annotation.priority().ordinal() < EventPriority.LOW.ordinal());

        assertFalse(TransfurConsciousness.resolveKeepConscious(false, false, false, false));
        assertTrue(TransfurConsciousness.resolveKeepConscious(true, false, false, false));
        assertTrue(TransfurConsciousness.resolveKeepConscious(false, true, false, false));
        assertTrue(TransfurConsciousness.resolveKeepConscious(false, false, true, false));
        assertTrue(TransfurConsciousness.resolveKeepConscious(false, false, false, true));
    }

    @Test
    void telepathyProgressSkipsLethalAndTemporarySuitTransfurs() {
        assertFalse(TelepathyService.isEligibleTransfur(false, false, true));
        assertFalse(TelepathyService.isEligibleTransfur(true, true, true));
        assertFalse(TelepathyService.isEligibleTransfur(true, false, false));
        assertTrue(TelepathyService.isEligibleTransfur(true, false, true));
    }
}

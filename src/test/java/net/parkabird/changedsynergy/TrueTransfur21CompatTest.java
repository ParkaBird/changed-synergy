package net.parkabird.changedsynergy;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.parkabird.changedsynergy.compat.TrueTransfurCompat;
import net.parkabird.changedsynergy.mixin.ChangedSynergyMixinPlugin;
import org.junit.jupiter.api.Test;

class TrueTransfur21CompatTest {
    @Test
    void voidDimensionDetectionMatchesExactTrueTransfurVoidId() {
        assertEquals(ResourceLocation.fromNamespaceAndPath("true_transfur", "void"),
                TrueTransfurCompat.VOID_DIMENSION_ID);
        assertTrue(TrueTransfurCompat.isVoidDimensionId(
                ResourceLocation.fromNamespaceAndPath("true_transfur", "void")));
        assertFalse(TrueTransfurCompat.isVoidDimensionId(
                ResourceLocation.fromNamespaceAndPath("minecraft", "overworld")));
        assertFalse(TrueTransfurCompat.isVoidDimensionId(
                ResourceLocation.fromNamespaceAndPath("minecraft", "void")));
        assertFalse(TrueTransfurCompat.isVoidDimensionId(null));
        assertFalse(TrueTransfurCompat.isVoidDimension(null));
    }

    @Test
    void allTrueTransfurOptionalMixinsRemainPseudoAndOptional() throws IOException {
        Path mixinDir = Path.of("src/main/java/net/parkabird/changedsynergy/mixin");
        String[] optionalMixins = {
            "TrueTransfurVoidMixin.java",
            "TrueTransfurSanityMixin.java",
            "TrueTransfurMindLossEventsMixin.java",
            "TrueTransfurMindLossMixin.java",
            "TrueTransfurNativePolicyMixin.java",
            "TrueTransfurUpgradeMixin.java",
            "TrueTransfurNavMixin.java",
            "TrueTransfurNativeClientPolicyMixin.java",
            "TrueTransfurNavClientMixin.java"
        };
        for (String file : optionalMixins) {
            String src = Files.readString(mixinDir.resolve(file));
            assertTrue(src.contains("@Pseudo"), file + " must be @Pseudo for TT 2.0.x/absent safety");
            assertTrue(src.contains("require = 0"), file + " must use require = 0");
            assertTrue(src.contains("remap = false"), file + " must use remap = false");
        }
    }

    @Test
    void nullAndOptionalTrueTransfur21QueriesFailClosedWithoutThrowing() {
        assertFalse(assertDoesNotThrow(() -> TrueTransfurCompat.isInVoid((Level) null)));
        assertFalse(assertDoesNotThrow(() -> TrueTransfurCompat.isInVoid((net.minecraft.world.entity.Entity) null)));
        assertFalse(assertDoesNotThrow(() -> TrueTransfurCompat.isVoidBoss(null)));
        assertFalse(assertDoesNotThrow(() -> TrueTransfurCompat.isAbandonedPlayerBody(null)));
        assertFalse(assertDoesNotThrow(() -> TrueTransfurCompat.isExternalSpecialBody(null)));
        assertFalse(assertDoesNotThrow(() -> TrueTransfurCompat.isMindLost(null)));
        assertFalse(assertDoesNotThrow(() -> TrueTransfurCompat.isMindLossPending(null)));
        assertFalse(assertDoesNotThrow(() -> TrueTransfurCompat.isVoidOrMindLossActive(null)));
        assertFalse(assertDoesNotThrow(() -> TrueTransfurCompat.isNonInteractive(null)));
        assertFalse(assertDoesNotThrow(() -> TrueTransfurCompat.isSanityLocked(null)));
        assertFalse(assertDoesNotThrow(() -> TrueTransfurCompat.isTemporarySuit(null)));
        assertFalse(assertDoesNotThrow(() -> TrueTransfurCompat.isForcedFatalTransfur(null)));
    }

    @Test
    void mixinPluginGatesOptionalTrueTransfurTargetsCleanlyWithoutModList() {
        ChangedSynergyMixinPlugin plugin = new ChangedSynergyMixinPlugin();
        assertFalse(assertDoesNotThrow(() -> plugin.shouldApplyMixin(
                "com.lugert.true_transfur.voidworld.VoidService",
                "net.parkabird.changedsynergy.mixin.TrueTransfurVoidMixin")));
        assertFalse(assertDoesNotThrow(() -> plugin.shouldApplyMixin(
                "com.lugert.true_transfur.mindloss.MindLoss",
                "net.parkabird.changedsynergy.mixin.TrueTransfurMindLossMixin")));
        assertTrue(assertDoesNotThrow(() -> plugin.shouldApplyMixin(
                "net.ltxprogrammer.changed.process.ProcessTransfur",
                "net.parkabird.changedsynergy.mixin.NativeOriginReversalMixin")));
    }
}

package net.parkabird.changedsynergy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.parkabird.changedsynergy.ai.WhiteLatexPillarGrabService;
import net.parkabird.changedsynergy.ai.WhiteLatexPillarGrabService.StruggleResult;
import net.parkabird.changedsynergy.network.WhiteLatexPillarGrabInputPacket;
import net.parkabird.changedsynergy.network.WhiteLatexPillarGrabStatePacket;
import org.junit.jupiter.api.Test;

class WhiteLatexPillarGrabTest {
    @Test
    void correctStruggleInputsDrainGripAndEscape() {
        float strength = 1.0F;
        int presses = 0;
        boolean escaped = false;
        while (!escaped && presses < 20) {
            StruggleResult result = WhiteLatexPillarGrabService.applyStruggleInput(
                    strength, 20, 2, 2, 0.12F, 1.0F);
            assertTrue(result.matched());
            strength = result.newStrength();
            escaped = result.escaped();
            presses++;
        }
        assertTrue(escaped);
        assertEquals(0.0F, strength, 1.0E-5F);
        assertEquals(9, presses);
    }

    @Test
    void wrongKeyIsForgivenDuringReactionGraceAndPenalizedAfterward() {
        StruggleResult duringGrace = WhiteLatexPillarGrabService.applyStruggleInput(
                0.70F, WhiteLatexPillarGrabService.REACTION_GRACE_TICKS - 1, 1, 3, 0.12F, 1.0F);
        assertFalse(duringGrace.matched());
        assertFalse(duringGrace.escaped());
        assertEquals(0.70F, duringGrace.newStrength(), 1.0E-5F);

        StruggleResult afterGrace = WhiteLatexPillarGrabService.applyStruggleInput(
                0.70F, WhiteLatexPillarGrabService.REACTION_GRACE_TICKS, 1, 3, 0.12F, 1.0F);
        assertFalse(afterGrace.matched());
        assertFalse(afterGrace.escaped());
        assertEquals(0.70F + WhiteLatexPillarGrabService.WRONG_KEY_PENALTY, afterGrace.newStrength(), 1.0E-5F);

        StruggleResult clampedTop = WhiteLatexPillarGrabService.applyStruggleInput(
                0.99F, 40, 0, 2, 0.12F, 1.0F);
        assertEquals(1.0F, clampedTop.newStrength(), 1.0E-5F);

        StruggleResult invalidKey = WhiteLatexPillarGrabService.applyStruggleInput(
                0.50F, 40, 0, 99, 0.12F, 1.0F);
        assertEquals(0.50F, invalidKey.newStrength(), 1.0E-5F);
    }

    @Test
    void attributeScaleAndIdleRecoveryStayBounded() {
        assertEquals(1.0F, WhiteLatexPillarGrabService.computeAttributeScale(0.075D, 0.075D), 1.0E-5F);
        assertEquals(WhiteLatexPillarGrabService.MIN_ATTRIBUTE_SCALE,
                WhiteLatexPillarGrabService.computeAttributeScale(0.01D, 0.075D), 1.0E-5F);
        assertEquals(WhiteLatexPillarGrabService.MAX_ATTRIBUTE_SCALE,
                WhiteLatexPillarGrabService.computeAttributeScale(0.50D, 0.075D), 1.0E-5F);
        assertEquals(1.0F, WhiteLatexPillarGrabService.computeAttributeScale(0.1D, 0.0D), 1.0E-5F);
        assertEquals(1.0F, WhiteLatexPillarGrabService.computeAttributeScale(Double.NaN, 0.075D), 1.0E-5F);

        assertEquals(0.5F, WhiteLatexPillarGrabService.applyIdleTick(0.5F, 5, 30), 1.0E-5F);
        assertEquals(0.5F, WhiteLatexPillarGrabService.applyIdleTick(
                0.5F, 30, WhiteLatexPillarGrabService.IDLE_RECOVERY_DELAY_TICKS), 1.0E-5F);
        assertEquals(0.5F + WhiteLatexPillarGrabService.IDLE_RECOVERY_PER_TICK,
                WhiteLatexPillarGrabService.applyIdleTick(
                        0.5F, 30, WhiteLatexPillarGrabService.IDLE_RECOVERY_DELAY_TICKS + 1),
                1.0E-5F);
        assertEquals(1.0F, WhiteLatexPillarGrabService.applyIdleTick(0.999F, 30, 50), 1.0E-5F);
    }

    @Test
    void nextExpectedKeyAlwaysAdvancesToDifferentValidDirection() {
        RandomSource random = RandomSource.create(123456L);
        int current = 0;
        for (int i = 0; i < 64; i++) {
            int next = WhiteLatexPillarGrabService.nextExpectedKey(current, random);
            assertTrue(next >= 0 && next <= 3);
            assertNotEquals(current, next);
            current = next;
        }
    }

    @Test
    void computeAnchorPositionPinsToOuterPillarSurfaceWithoutNaN() {
        // Pillar SHAPE_WHOLE half-width (0.375) + player half-width (0.30) = 0.675.
        assertTrue(WhiteLatexPillarGrabService.ANCHOR_RADIAL_DISTANCE > 0.675D);
        BlockPos base = new BlockPos(10, 64, -20);
        Vec3 fromEast = WhiteLatexPillarGrabService.computeAnchorPosition(base, new Vec3(12.0D, 65.2D, -19.5D));
        assertEquals(10.5D + WhiteLatexPillarGrabService.ANCHOR_RADIAL_DISTANCE, fromEast.x, 1.0E-5D);
        assertEquals(64.0D, fromEast.y, 1.0E-5D);
        assertEquals(-19.5D, fromEast.z, 1.0E-5D);

        Vec3 fromExactCenter = WhiteLatexPillarGrabService.computeAnchorPosition(base, new Vec3(10.5D, 64.0D, -19.5D));
        assertEquals(10.5D, fromExactCenter.x, 1.0E-5D);
        assertEquals(64.0D, fromExactCenter.y, 1.0E-5D);
        assertEquals(-19.5D + WhiteLatexPillarGrabService.ANCHOR_RADIAL_DISTANCE, fromExactCenter.z, 1.0E-5D);
    }

    @Test
    void pillarGrabPacketsRoundTripCleanly() {
        UUID sessionId = UUID.randomUUID();
        BlockPos pos = new BlockPos(-42, 70, 128);
        WhiteLatexPillarGrabStatePacket active = new WhiteLatexPillarGrabStatePacket(
                true, sessionId, pos, 3, 0.64F, 17, true);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        WhiteLatexPillarGrabStatePacket.encode(active, buf);
        WhiteLatexPillarGrabStatePacket decodedActive = WhiteLatexPillarGrabStatePacket.decode(buf);
        assertEquals(active, decodedActive);

        FriendlyByteBuf clearBuf = new FriendlyByteBuf(Unpooled.buffer());
        WhiteLatexPillarGrabStatePacket.encode(WhiteLatexPillarGrabStatePacket.clear(), clearBuf);
        WhiteLatexPillarGrabStatePacket decodedClear = WhiteLatexPillarGrabStatePacket.decode(clearBuf);
        assertFalse(decodedClear.active());

        WhiteLatexPillarGrabInputPacket input = new WhiteLatexPillarGrabInputPacket(sessionId, 2);
        FriendlyByteBuf inputBuf = new FriendlyByteBuf(Unpooled.buffer());
        WhiteLatexPillarGrabInputPacket.encode(input, inputBuf);
        WhiteLatexPillarGrabInputPacket decodedInput = WhiteLatexPillarGrabInputPacket.decode(inputBuf);
        assertEquals(input, decodedInput);
    }

    @Test
    void inputRateLimitAllowsFirstPressAtAnyWorldTime() {
        assertFalse(WhiteLatexPillarGrabService.isInputRateLimited(0L, 0L));
        assertFalse(WhiteLatexPillarGrabService.isInputRateLimited(100_000L, 0L));
        assertFalse(WhiteLatexPillarGrabService.isInputRateLimited(Long.MAX_VALUE / 2L, 0L));

        long now = 50_000L;
        long nextAllowed = now + WhiteLatexPillarGrabService.MIN_INPUT_INTERVAL_TICKS;
        assertTrue(WhiteLatexPillarGrabService.isInputRateLimited(now, nextAllowed));
        assertTrue(WhiteLatexPillarGrabService.isInputRateLimited(nextAllowed - 1L, nextAllowed));
        assertFalse(WhiteLatexPillarGrabService.isInputRateLimited(nextAllowed, nextAllowed));
    }

    @Test
    void configAndMixinRegistrationExposeWhiteLatexPillarGrab() throws IOException {
        var options = ChangedSynergyConfig.options();
        assertTrue(options.values().contains(ChangedSynergyConfig.COMMON.whiteLatexPillarGrab));
        assertTrue(options.values().contains(ChangedSynergyConfig.COMMON.whiteLatexPillarEscapeStep));
        assertTrue(options.values().contains(ChangedSynergyConfig.COMMON.whiteLatexPillarRegrabImmunitySeconds));
        assertTrue(options.values().contains(ChangedSynergyConfig.COMMON.whiteLatexPillarAlertRadius));
        assertTrue(options.values().contains(ChangedSynergyConfig.COMMON.whiteLatexPillarNeutralContagion));
        assertTrue(options.values().contains(ChangedSynergyConfig.COMMON.whiteLatexPillarPursuerPickoff));
        assertTrue(options.values().contains(ChangedSynergyConfig.COMMON.whiteLatexPillarTransfurPerSecond));

        String mixinsJson = Files.readString(Path.of("src/main/resources/changed_synergy.mixins.json"));
        assertTrue(mixinsJson.contains("\"WhiteLatexPillarGrabMixin\""));
        assertTrue(mixinsJson.contains("\"WhiteLatexPillarContactMixin\""));
    }
}

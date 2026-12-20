package net.parkabird.changedsynergy.world;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import org.junit.jupiter.api.Test;

class ResearchLabStructureRebaseTest {

    private static CompoundTag xyz(int x, int y, int z) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("X", x);
        tag.putInt("Y", y);
        tag.putInt("Z", z);
        return tag;
    }

    private static ListTag posList(double x, double y, double z) {
        ListTag list = new ListTag();
        list.add(DoubleTag.valueOf(x));
        list.add(DoubleTag.valueOf(y));
        list.add(DoubleTag.valueOf(z));
        return list;
    }

    @Test
    void rebasesBeltControllerWithoutLastKnownPos() {
        CompoundTag belt = new CompoundTag();
        belt.putString("id", "create:belt");
        belt.put("Controller", xyz(30, 4, 72));
        belt.putInt("Length", 19);

        CompoundTag rebased = StructureNbtRebaser.rebaseCreateBlockEntity(
                belt, new BlockPos(48, 4, 72), new BlockPos(1048, -4, 7072), Mirror.NONE, Rotation.NONE);
        assertNotNull(rebased);
        CompoundTag ctrl = rebased.getCompound("Controller");
        assertEquals(1030, ctrl.getInt("X"));
        assertEquals(-4, ctrl.getInt("Y"));
        assertEquals(7072, ctrl.getInt("Z"));
        assertEquals(19, rebased.getInt("Length"));
    }

    @Test
    void rebasesFluidTankControllerAndLastKnownPos() {
        CompoundTag tank = new CompoundTag();
        tank.putString("id", "create:fluid_tank");
        tank.put("LastKnownPos", xyz(8, 5, 28));
        tank.put("Controller", xyz(6, 3, 26));

        CompoundTag rebased = StructureNbtRebaser.rebaseCreateBlockEntity(
                tank, new BlockPos(8, 5, 28), new BlockPos(508, 15, 928), Mirror.NONE, Rotation.NONE);
        assertNotNull(rebased);
        CompoundTag ctrl = rebased.getCompound("Controller");
        CompoundTag last = rebased.getCompound("LastKnownPos");
        assertEquals(506, ctrl.getInt("X"));
        assertEquals(13, ctrl.getInt("Y"));
        assertEquals(926, ctrl.getInt("Z"));
        assertEquals(508, last.getInt("X"));
        assertEquals(15, last.getInt("Y"));
        assertEquals(928, last.getInt("Z"));
    }

    @Test
    void rebasesElevatorContactRedstoneLinkAndFluidPipeOpenEnd() {
        CompoundTag elev = new CompoundTag();
        elev.putString("id", "create:elevator_contact");
        elev.putInt("ColumnTarget", 64);
        CompoundTag rebasedElev = StructureNbtRebaser.rebaseCreateBlockEntity(
                elev, new BlockPos(31, 5, 35), new BlockPos(1031, -3, 7035), Mirror.NONE, Rotation.NONE);
        assertNotNull(rebasedElev);
        assertEquals(56, rebasedElev.getInt("ColumnTarget"));

        CompoundTag link = new CompoundTag();
        link.putString("id", "create:redstone_link");
        BlockPos placedLink = new BlockPos(1011, 78, 7040);
        CompoundTag rebasedLink = StructureNbtRebaser.rebaseCreateBlockEntity(
                link, new BlockPos(11, 86, 40), placedLink, Mirror.NONE, Rotation.NONE);
        assertNotNull(rebasedLink);
        assertEquals(placedLink.asLong(), rebasedLink.getLong("LastKnownPosition"));

        CompoundTag pipe = new CompoundTag();
        pipe.putString("id", "create:fluid_pipe");
        CompoundTag loc = new CompoundTag();
        loc.put("Pos", xyz(10, 12, 14));
        CompoundTag oe = new CompoundTag();
        oe.put("Location", loc);
        CompoundTag west = new CompoundTag();
        west.put("OpenEnd", oe);
        pipe.put("west", west);
        BlockPos placedPipe = new BlockPos(210, 2, 314);
        CompoundTag rebasedPipe = StructureNbtRebaser.rebaseCreateBlockEntity(
                pipe, new BlockPos(10, 12, 14), placedPipe, Mirror.NONE, Rotation.NONE);
        assertNotNull(rebasedPipe);
        CompoundTag pipePos = rebasedPipe.getCompound("west").getCompound("OpenEnd").getCompound("Location").getCompound("Pos");
        assertEquals(210, pipePos.getInt("X"));
        assertEquals(2, pipePos.getInt("Y"));
        assertEquals(314, pipePos.getInt("Z"));
    }

    @Test
    void rebasesUpwardLaserExoskeletonAndHangingEntities() {
        CompoundTag rawLaser = new CompoundTag();
        rawLaser.putString("id", "changed:emitted_laser");
        rawLaser.putString("beamDirection", "up");
        rawLaser.put("Pos", posList(40.5, 28.0, 64.5));
        rawLaser.putIntArray("emitterPos", new int[]{40, 27, 64});
        CompoundTag rebasedLaser = StructureNbtRebaser.rebaseEntityTag(
                rawLaser, rawLaser.copy(), new BlockPos(1040, 20, 7064), Mirror.NONE, Rotation.NONE);
        assertNotNull(rebasedLaser);
        assertArrayEquals(new int[]{1040, 19, 7064}, rebasedLaser.getIntArray("emitterPos"));

        CompoundTag rawExo = new CompoundTag();
        rawExo.putString("id", "changed:exoskeleton");
        rawExo.put("Pos", posList(6.5, 24.0, 33.5));
        rawExo.putInt("SleepingX", 5);
        rawExo.putInt("SleepingY", 25);
        rawExo.putInt("SleepingZ", 33);
        CompoundTag rebasedExo = StructureNbtRebaser.rebaseEntityTag(
                rawExo, rawExo.copy(), new BlockPos(1006, 16, 7033), Mirror.NONE, Rotation.NONE);
        assertNotNull(rebasedExo);
        assertEquals(1005, rebasedExo.getInt("SleepingX"));
        assertEquals(17, rebasedExo.getInt("SleepingY"));
        assertEquals(7033, rebasedExo.getInt("SleepingZ"));

        CompoundTag painting = new CompoundTag();
        painting.putString("id", "minecraft:painting");
        painting.putInt("TileX", 15);
        painting.putInt("TileY", 22);
        painting.putInt("TileZ", 40);
        CompoundTag rebasedPainting = StructureNbtRebaser.rebaseEntityTag(
                painting, painting.copy(), new BlockPos(1015, 14, 7040), Mirror.NONE, Rotation.NONE);
        assertNotNull(rebasedPainting);
        assertEquals(1015, rebasedPainting.getInt("TileX"));
        assertEquals(14, rebasedPainting.getInt("TileY"));
        assertEquals(7040, rebasedPainting.getInt("TileZ"));
    }

    @Test
    void frameWithoutTileTagsUsesAlreadyTransformedBlockPosition() {
        var raw = new CompoundTag();
        raw.putString("id", "minecraft:item_frame");
        raw.putBoolean("Fixed", true);
        var placed = new BlockPos(-231, 32, 718);
        var frame = StructureNbtRebaser.rebaseEntityTag(raw, raw, placed, Mirror.NONE, Rotation.CLOCKWISE_90);
        assertNotNull(frame);
        assertEquals(placed, new BlockPos(frame.getInt("TileX"), frame.getInt("TileY"), frame.getInt("TileZ")));
        assertTrue(frame.getBoolean("Fixed"));
        assertEquals(2, raw.size());
    }

    @Test
    void downwardLaserUsesBeamBlockInsteadOfAbsoluteEmitterPos() {
        CompoundTag rawLaser = new CompoundTag();
        rawLaser.putString("id", "changed:emitted_laser");
        rawLaser.putString("beamDirection", "down");
        rawLaser.put("Pos", posList(2.5, 12.0, 42.5));
        rawLaser.putIntArray("emitterPos", new int[]{-15, 120, 12});
        BlockPos placed = new BlockPos(1002, 4, 7042);
        CompoundTag rebased = StructureNbtRebaser.rebaseEntityTag(
                rawLaser, rawLaser.copy(), placed, Mirror.NONE, Rotation.NONE);
        assertNotNull(rebased);
        assertArrayEquals(new int[]{1002, 4, 7042}, rebased.getIntArray("emitterPos"));
        assertEquals("down", rebased.getString("beamDirection"));
    }

    @Test
    void beamBlockStepsBackToTheEmitter() {
        assertEquals(new BlockPos(4, 4, 5), StructureNbtRebaser.emitterBlock(new BlockPos(4, 5, 5), Direction.UP));
        assertEquals(new BlockPos(4, 5, 5), StructureNbtRebaser.emitterBlock(new BlockPos(4, 5, 5), Direction.DOWN));
        assertEquals(new BlockPos(4, 5, 4), StructureNbtRebaser.emitterBlock(new BlockPos(4, 5, 5), Direction.SOUTH));
        assertEquals(new BlockPos(9, 5, 5), StructureNbtRebaser.emitterBlock(new BlockPos(10, 5, 5), Direction.EAST));
        assertEquals(new BlockPos(4, 5, 5), StructureNbtRebaser.emitterBlock(new BlockPos(4, 5, 5), Direction.NORTH));
        assertEquals(new BlockPos(4, 5, 5), StructureNbtRebaser.emitterBlock(new BlockPos(4, 5, 5), Direction.WEST));
    }

    @Test
    void skirtBlendMeetsTheRimAndTheHillside() {
        assertEquals(78, AreaZeroTerrain.blendTop(78, 70, 0, 12));
        assertEquals(70, AreaZeroTerrain.blendTop(78, 70, 12, 12));
        int mid = AreaZeroTerrain.blendTop(78, 70, 6, 12);
        assertTrue(mid > 70 && mid < 78);
        assertEquals(64, AreaZeroTerrain.blendTop(70, 64, 12, 12));
    }

    @Test
    void repeaterLoopRestartsWhenTheWholeRingIsLitOrFrozen() {
        assertEquals(AreaZeroTerrain.ClockPulse.RESTART, AreaZeroTerrain.clockPulse(8, true, true, true));
        assertEquals(AreaZeroTerrain.ClockPulse.RESTART, AreaZeroTerrain.clockPulse(1, true, true, false));
        assertEquals(AreaZeroTerrain.ClockPulse.RESTART, AreaZeroTerrain.clockPulse(1, false, true, true));
        assertEquals(AreaZeroTerrain.ClockPulse.RESTART, AreaZeroTerrain.clockPulse(0, false, false, false));
        assertEquals(AreaZeroTerrain.ClockPulse.LEAVE, AreaZeroTerrain.clockPulse(1, true, true, true));
        assertEquals(AreaZeroTerrain.ClockPulse.LEAVE, AreaZeroTerrain.clockPulse(2, true, true, true));
        assertEquals(AreaZeroTerrain.ClockPulse.LEAVE, AreaZeroTerrain.clockPulse(0, false, true, true));
    }

    @Test
    void reverseTransfurFamiliarityIsFifty() {
        assertEquals(50, net.parkabird.changedsynergy.ai.InvoluntaryTransfurNegotiation.REVERSE_FAMILIARITY);
    }
}

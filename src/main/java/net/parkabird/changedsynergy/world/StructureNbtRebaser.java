package net.parkabird.changedsynergy.world;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

/** Pure NBT coordinate rebasing for Create block entities and Changed/hanging template entities. */
final class StructureNbtRebaser {
    private static final String[] PIPE_SIDES = {"north", "south", "east", "west", "up", "down"};

    private StructureNbtRebaser() {}

    @Nullable
    static CompoundTag rebaseEntityTag(
            @Nullable CompoundTag rawNbt,
            CompoundTag placedNbt,
            BlockPos placedBlockPos,
            Mirror mirror,
            Rotation rotation) {
        String id = placedNbt.getString("id");
        if ("changed:emitted_laser".equals(id)) {
            // Template Pos is structure-relative, while emitterPos is still the absolute coordinate from the
            // build world. Subtracting them walks the beam to a random block and the laser deletes itself.
            // The beam entity always sits on the beam start, so the emitter is a fixed step from that block.
            CompoundTag nbt = placedNbt.copy();
            Direction dir = Direction.byName(nbt.getString("beamDirection"));
            if (dir == null) dir = Direction.UP;
            dir = mirror.mirror(rotation.rotate(dir));
            BlockPos emitter = emitterBlock(placedBlockPos, dir);
            nbt.putIntArray("emitterPos", new int[]{emitter.getX(), emitter.getY(), emitter.getZ()});
            nbt.putString("beamDirection", dir.getSerializedName());
            return nbt;
        }
        if ("changed:exoskeleton".equals(id) && placedNbt.contains("SleepingX", Tag.TAG_INT)) {
            CompoundTag nbt = placedNbt.copy();
            BlockPos delta = new BlockPos(0, 1, 0);
            if (rawNbt != null && rawNbt.contains("SleepingX", Tag.TAG_INT)) {
                BlockPos rawBase = readEntityBlockPos(rawNbt);
                if (rawBase != null) {
                    delta = new BlockPos(
                            rawNbt.getInt("SleepingX") - rawBase.getX(),
                            rawNbt.getInt("SleepingY") - rawBase.getY(),
                            rawNbt.getInt("SleepingZ") - rawBase.getZ());
                }
            }
            BlockPos charger = placedBlockPos.offset(transformOffset(delta, mirror, rotation));
            nbt.putInt("SleepingX", charger.getX());
            nbt.putInt("SleepingY", charger.getY());
            nbt.putInt("SleepingZ", charger.getZ());
            return nbt;
        }
        // Hand-placed frames in the Burrow have a template block position but no Tile tags.
        if ("minecraft:item_frame".equals(id) || "minecraft:glow_item_frame".equals(id)
                || "minecraft:painting".equals(id)
                || (placedNbt.contains("TileX", Tag.TAG_INT)
                    && placedNbt.contains("TileY", Tag.TAG_INT)
                    && placedNbt.contains("TileZ", Tag.TAG_INT))) {
            CompoundTag nbt = placedNbt.copy();
            nbt.putInt("TileX", placedBlockPos.getX());
            nbt.putInt("TileY", placedBlockPos.getY());
            nbt.putInt("TileZ", placedBlockPos.getZ());
            return nbt;
        }
        if ("create:super_glue".equals(id)
                && placedNbt.contains("From", Tag.TAG_LIST)
                && placedNbt.contains("To", Tag.TAG_LIST)
                && rotation != Rotation.NONE) {
            CompoundTag nbt = placedNbt.copy();
            ListTag from = nbt.getList("From", Tag.TAG_DOUBLE);
            ListTag to = nbt.getList("To", Tag.TAG_DOUBLE);
            if (from.size() == 3 && to.size() == 3) {
                double[] a = rotateOffset(from.getDouble(0), from.getDouble(1), from.getDouble(2), rotation);
                double[] b = rotateOffset(to.getDouble(0), to.getDouble(1), to.getDouble(2), rotation);
                nbt.put("From", doubleList(Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.min(a[2], b[2])));
                nbt.put("To", doubleList(Math.max(a[0], b[0]), Math.max(a[1], b[1]), Math.max(a[2], b[2])));
                return nbt;
            }
        }
        return null;
    }

    @Nullable
    static CompoundTag rebaseCreateBlockEntity(
            CompoundTag nbt,
            BlockPos originalPos,
            BlockPos placedPos,
            Mirror mirror,
            Rotation rotation) {
        String id = nbt.getString("id");
        if (!id.startsWith("create:")) return null;
        boolean hasLast = nbt.contains("LastKnownPos", Tag.TAG_COMPOUND);
        boolean hasCtrl = nbt.contains("Controller", Tag.TAG_COMPOUND);
        boolean isElevator = "create:elevator_contact".equals(id) && nbt.contains("ColumnTarget", Tag.TAG_INT);
        boolean isRedstoneLink = "create:redstone_link".equals(id);
        boolean hasOpenEnd = false;
        for (String side : PIPE_SIDES) {
            if (nbt.contains(side, Tag.TAG_COMPOUND)
                    && nbt.getCompound(side).contains("OpenEnd", Tag.TAG_COMPOUND)) {
                hasOpenEnd = true;
                break;
            }
        }
        if (!hasLast && !hasCtrl && !isElevator && !isRedstoneLink && !hasOpenEnd) return null;
        CompoundTag copy = nbt.copy();
        if (hasCtrl) {
            CompoundTag ctrl = copy.getCompound("Controller");
            BlockPos ref = hasLast ? readXyz(copy.getCompound("LastKnownPos")) : originalPos;
            BlockPos delta = new BlockPos(
                    ctrl.getInt("X") - ref.getX(),
                    ctrl.getInt("Y") - ref.getY(),
                    ctrl.getInt("Z") - ref.getZ());
            copy.put("Controller", writeXyz(placedPos.offset(transformOffset(delta, mirror, rotation))));
        }
        if (hasLast) {
            copy.put("LastKnownPos", writeXyz(placedPos));
        }
        if (isElevator) {
            copy.putInt("ColumnTarget", copy.getInt("ColumnTarget") + (placedPos.getY() - originalPos.getY()));
        }
        if (isRedstoneLink) {
            copy.putLong("LastKnownPosition", placedPos.asLong());
        }
        if (hasOpenEnd) {
            for (String side : PIPE_SIDES) {
                if (!copy.contains(side, Tag.TAG_COMPOUND)) continue;
                CompoundTag sideTag = copy.getCompound(side);
                if (!sideTag.contains("OpenEnd", Tag.TAG_COMPOUND)) continue;
                CompoundTag openEnd = sideTag.getCompound("OpenEnd");
                if (!openEnd.contains("Location", Tag.TAG_COMPOUND)) continue;
                CompoundTag loc = openEnd.getCompound("Location");
                if (loc.contains("Pos", Tag.TAG_COMPOUND)) {
                    loc.put("Pos", writeXyz(placedPos));
                }
            }
        }
        return copy;
    }

    /** Inverse of {@code EmittedLaser.getBeamStart}: the block that contains the beam entity. */
    static BlockPos emitterBlock(BlockPos beamBlock, Direction travel) {
        return switch (travel) {
            case UP -> beamBlock.below();
            case SOUTH -> beamBlock.north();
            case EAST -> beamBlock.west();
            default -> beamBlock;
        };
    }

    static BlockPos transformOffset(BlockPos delta, Mirror mirror, Rotation rotation) {
        int x = delta.getX();
        int y = delta.getY();
        int z = delta.getZ();
        if (mirror == Mirror.LEFT_RIGHT) z = -z;
        else if (mirror == Mirror.FRONT_BACK) x = -x;
        return switch (rotation) {
            case CLOCKWISE_90 -> new BlockPos(-z, y, x);
            case CLOCKWISE_180 -> new BlockPos(-x, y, -z);
            case COUNTERCLOCKWISE_90 -> new BlockPos(z, y, -x);
            default -> new BlockPos(x, y, z);
        };
    }

    private static double[] rotateOffset(double x, double y, double z, Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90 -> new double[]{-z, y, x};
            case CLOCKWISE_180 -> new double[]{-x, y, -z};
            case COUNTERCLOCKWISE_90 -> new double[]{z, y, -x};
            default -> new double[]{x, y, z};
        };
    }

    private static ListTag doubleList(double x, double y, double z) {
        ListTag list = new ListTag();
        list.add(DoubleTag.valueOf(x));
        list.add(DoubleTag.valueOf(y));
        list.add(DoubleTag.valueOf(z));
        return list;
    }

    @Nullable
    private static BlockPos readEntityBlockPos(CompoundTag nbt) {
        if (!nbt.contains("Pos", Tag.TAG_LIST)) return null;
        ListTag pos = nbt.getList("Pos", Tag.TAG_DOUBLE);
        if (pos.size() != 3) return null;
        return BlockPos.containing(pos.getDouble(0), pos.getDouble(1), pos.getDouble(2));
    }

    private static BlockPos readXyz(CompoundTag tag) {
        return new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"));
    }

    private static CompoundTag writeXyz(BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("X", pos.getX());
        tag.putInt("Y", pos.getY());
        tag.putInt("Z", pos.getZ());
        return tag;
    }
}

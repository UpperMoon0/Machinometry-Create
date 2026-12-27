package com.nstut.machinometry.create;

import com.melonstudios.createlegacy.block.kinetic.BlockBeltLegacy;
import com.melonstudios.createlegacy.tileentity.TileEntityBeltLegacy;
import com.nstut.machinometry.api.Reading;
import java.util.WeakHashMap;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

final class LegacyBelt {
    private final BeltWindow window = new BeltWindow();
    private final WeakHashMap<EntityItem, Track> tracked = new WeakHashMap<>();

    private static final class Track {
        long tick;
        double position;
        int count;
    }

    Reading sample(WorldServer world, TileEntityBeltLegacy belt) {
        BlockPos pos = belt.getPos();
        boolean x = world.getBlockState(pos).getValue(BlockBeltLegacy.AXIS) == EnumFacing.Axis.X;
        long tick = world.getTotalWorldTime();
        if (window.begin(tick, x)) {
            // Same contact area as TileEntityBeltLegacy.tick. World queries loaded chunks only.
            AxisAlignedBB surface = new AxisAlignedBB(0, .75, 0, 1, 1, 1).offset(pos);
            double center = (x ? pos.getX() : pos.getZ()) + .5;
            for (EntityItem item : world.getEntitiesWithinAABB(EntityItem.class, surface)) {
                if (item.isDead || item.getItem().isEmpty()) continue;
                double lane = x ? item.posZ - pos.getZ() : item.posX - pos.getX();
                if (lane < 0 || lane >= 1) continue;
                Track track = tracked.computeIfAbsent(item, key -> new Track());
                double previous = x ? item.prevPosX : item.prevPosZ;
                double now = x ? item.posX : item.posZ;
                int count = item.getItem().getCount();
                if (belt.speed() != 0 && track.tick == tick - 1 && track.position == previous
                        && track.count == count && item.ticksExisted > 0) {
                    window.observe(previous - center, now - center, count);
                }
                track.tick = tick;
                track.position = now;
                track.count = count;
            }
        }
        long rate = window.rate();
        return rate < 0 ? Reading.unavailable() : Reading.of(rate);
    }
}

package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;

public final class FabricFactoryTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 140)
    public void committedPumpDelivery(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 2, 3));
        var meter = BuiltInRegistries.BLOCK.get(new ResourceLocation(Gauge.ID, Gauge.PUMP_FLOW_METER.path));
        level.setBlockAndUpdate(pos.west(), AllBlocks.FLUID_TANK.getDefaultState());
        level.setBlockAndUpdate(pos.east(), AllBlocks.FLUID_TANK.getDefaultState());
        level.setBlockAndUpdate(pos, AllBlocks.MECHANICAL_PUMP.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(pos.south(), AllBlocks.COGWHEEL.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(pos.south().west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(pos.north(), meter.defaultBlockState().setValue(ProbeBlock.FACING, Direction.NORTH));
        var pump = (KineticBlockEntity) level.getBlockEntity(pos);
        var input = (FluidTankBlockEntity) level.getBlockEntity(pos.west());
        var output = (FluidTankBlockEntity) level.getBlockEntity(pos.east());
        helper.runAfterDelay(15, () -> {
            var tank = input.getTankInventory();
            var water = FluidVariant.of(Fluids.WATER);
            try (var tx = Transaction.openOuter()) {
                tank.insert(water, 100L * 81, tx);
            }
            helper.assertTrue(tank.getFluidAmount() == 0, "Rolled back water remained");
            try (var tx = Transaction.openOuter()) {
                long accepted = tank.insert(water, 7000L * 81, tx);
                helper.assertTrue(accepted == 7000L * 81, "Source tank fill failed");
                tx.commit();
            }
        });
        helper.runAfterDelay(80, () -> {
            long before = output.getTankInventory().getFluidAmount();
            helper.runAfterDelay(20, () -> {
                long delivered = output.getTankInventory().getFluidAmount() - before;
                var probe = (ProbeBlockEntity) level.getBlockEntity(pos.north());
                helper.assertTrue(pump.getSpeed() != 0 && delivered > 0 && probe.reading().available()
                                && probe.reading().value().longValueExact() == delivered,
                        "Delivered " + delivered + " droplets, dial " + probe.reading());
                helper.succeed();
            });
        });
    }
}

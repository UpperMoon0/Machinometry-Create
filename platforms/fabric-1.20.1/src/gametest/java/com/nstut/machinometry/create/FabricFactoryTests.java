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
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.world.item.Items;

public final class FabricFactoryTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void collarAxes(GameTestHelper helper) {
        IndustrialFixtures.collarAxes(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 130)
    public void beltCrossing(GameTestHelper helper) {
        IndustrialFixtures.beltCrossing(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 80)
    public void displayLink(GameTestHelper helper) {
        IndustrialFixtures.displayLink(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 240)
    public void millstoneProcessing(GameTestHelper helper) {
        IndustrialFixtures.processing(helper, false);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 240)
    public void mixerProcessing(GameTestHelper helper) {
        IndustrialFixtures.processing(helper, true);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void portableCargo(GameTestHelper helper) {
        IndustrialFixtures.portableCargo(helper, port -> {
            var cargo = port.getItemStorage(null);
            var iron = ItemVariant.of(Items.IRON_INGOT);
            try (var tx = Transaction.openOuter()) {
                helper.assertTrue(cargo.insert(iron, 9, tx) == 9, "Cargo preview failed");
            }
            try (var tx = Transaction.openOuter()) {
                helper.assertTrue(cargo.extract(iron, 1, tx) == 0, "Aborted cargo persisted");
                tx.commit();
            }
            try (var tx = Transaction.openOuter()) {
                long inserted = cargo.insert(iron, 9, tx);
                helper.assertTrue(inserted == 9, "Expected nine iron ingots inserted, got " + inserted);
                tx.commit();
            }
            helper.runAfterDelay(1, () -> {
                try (var tx = Transaction.openOuter()) {
                    long extracted = cargo.extract(iron, 4, tx);
                    helper.assertTrue(extracted == 4, "Expected four iron ingots extracted, got " + extracted);
                    tx.commit();
                }
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 145)
    public void boilerAndSteamEngine(GameTestHelper helper) {
        IndustrialFixtures.boilerAndSteamEngine(helper, (tank, execute) -> {
            // Create Fabric 1744 adds even aborted inserts to its boiler statistic.
            // Test dry operation first, then supply real water in a committed transaction.
            if (!execute) return;
            try (var tx = Transaction.openOuter()) {
                long amount = 100L * MachinometryCreate.UNITS;
                helper.assertTrue(tank.boiler.createHandler().insert(FluidVariant.of(Fluids.WATER), amount, tx)
                        == amount, "Boiler rejected water");
                tx.commit();
            }
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 180)
    public void factoryAndStockLink(GameTestHelper helper) {
        IndustrialFixtures.factoryAndStockLink(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 140)
    public void committedPumpDelivery(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 2, 3));
        var meter = BuiltInRegistries.BLOCK.get(new ResourceLocation(Gauge.ID, Gauge.PUMP_FLOW_METER.path));
        level.setBlockAndUpdate(pos.west(2), AllBlocks.FLUID_TANK.getDefaultState());
        level.setBlockAndUpdate(pos.east(2), AllBlocks.FLUID_TANK.getDefaultState());
        level.setBlockAndUpdate(pos, AllBlocks.MECHANICAL_PUMP.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        var pipe = AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.X);
        level.setBlockAndUpdate(pos.west(), pipe);
        level.setBlockAndUpdate(pos.east(), pipe);
        level.setBlockAndUpdate(pos.south(), AllBlocks.COGWHEEL.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(pos.south().west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(pos.east().north(), meter.defaultBlockState().setValue(ProbeBlock.FACING, Direction.NORTH));
        var pump = (KineticBlockEntity) level.getBlockEntity(pos);
        var input = (FluidTankBlockEntity) level.getBlockEntity(pos.west(2));
        var output = (FluidTankBlockEntity) level.getBlockEntity(pos.east(2));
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
                var probe = (ProbeBlockEntity) level.getBlockEntity(pos.east().north());
                helper.assertTrue(level.getBlockState(pos.east().north()).getValue(GaugeMount.CLAMP) == GaugeMount.Clamp.X
                                && level.getBlockState(pos.east()).equals(pipe),
                        "Flow meter should wrap the east-west pipe without changing its connections");
                helper.assertTrue(pump.getSpeed() != 0 && delivered > 0 && probe.reading().available()
                                && probe.reading().value().longValueExact() == delivered,
                        "Delivered " + delivered + " droplets, dial " + probe.reading());
                helper.succeed();
            });
        });
    }
}

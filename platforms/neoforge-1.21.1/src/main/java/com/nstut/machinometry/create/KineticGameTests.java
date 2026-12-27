package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Gauge.ID)
@PrefixGameTestTemplate(false)
public final class KineticGameTests {
    @GameTest(template = "workbench", timeoutTicks = 110)
    public static void motorAndPress(GameTestHelper helper) {
        var level = helper.getLevel();
        var motor = helper.absolutePos(new BlockPos(1, 1, 2));
        var shaft = motor.east();
        var probe = shaft.north();
        var gauge = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(
                Gauge.ID, Gauge.PRECISION_TACHOMETER.path));
        level.setBlockAndUpdate(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(shaft, AllBlocks.SHAFT.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(shaft.east(), AllBlocks.MECHANICAL_PRESS.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        level.setBlockAndUpdate(probe, gauge.defaultBlockState().setValue(ProbeBlock.FACING, Direction.NORTH));

        helper.runAfterDelay(30, () -> {
            var machine = (KineticBlockEntity) level.getBlockEntity(shaft);
            var tachometer = (ProbeBlockEntity) level.getBlockEntity(probe);
            helper.assertTrue(machine.getSpeed() != 0 && tachometer.reading().available()
                    && tachometer.reading().value().floatValue() == machine.getSpeed(), "Wrong live shaft speed");
            var stress = Gauge.STRESS_LOAD_GAUGE.sample(level, machine);
            helper.assertTrue(stress.value().signum() > 0 && stress.capacity().signum() > 0,
                    "Expected press demand and motor capacity");
            var source = (CreativeMotorBlockEntity) level.getBlockEntity(motor);
            source.generatedSpeed.setValue(-32);
        });
        helper.runAfterDelay(60, () -> {
            var gaugeEntity = (ProbeBlockEntity) level.getBlockEntity(probe);
            helper.assertTrue(gaugeEntity.reading().value().intValueExact() == -32, "Reversal missed");
            level.setBlockAndUpdate(shaft, Blocks.STONE.defaultBlockState());
        });
        helper.runAfterDelay(85, () -> {
            var gaugeEntity = (ProbeBlockEntity) level.getBlockEntity(probe);
            helper.assertTrue(!gaugeEntity.reading().available(), "Stale reading after machine replacement");
            helper.succeed();
        });
    }

    @GameTest(template = "workbench", timeoutTicks = 60)
    public static void partialTankFill(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        level.setBlockAndUpdate(pos, AllBlocks.FLUID_TANK.getDefaultState());
        helper.runAfterDelay(15, () -> {
            var tank = (FluidTankBlockEntity) level.getBlockEntity(pos);
            var contents = tank.getTankInventory();
            var water = new FluidStack(Fluids.WATER, contents.getCapacity() + 1);
            contents.fill(water, IFluidHandler.FluidAction.SIMULATE);
            var before = Gauge.FLUID_TANK_GAUGE.sample(level, tank);
            helper.assertTrue(before.available() && before.value().signum() == 0, "Simulated fill changed gauge");
            int inserted = contents.fill(water, IFluidHandler.FluidAction.EXECUTE);
            int rejected = contents.fill(water, IFluidHandler.FluidAction.EXECUTE);
            var after = Gauge.FLUID_TANK_GAUGE.sample(level, tank);
            helper.assertTrue(inserted == contents.getCapacity() && rejected == 0 &&
                    after.value().intValueExact() == inserted && after.capacity().intValueExact() == inserted,
                    "Committed amount differs from gauge");
            helper.succeed();
        });
    }

    @GameTest(template = "workbench", timeoutTicks = 100)
    public static void singlePackageAndRejectedRetry(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        level.setBlockAndUpdate(pos.west(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(pos, AllBlocks.PACKAGER.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        var packager = (PackagerBlockEntity) level.getBlockEntity(pos);
        var barrel = (BarrelBlockEntity) level.getBlockEntity(pos.west());
        barrel.setItem(0, new ItemStack(Items.IRON_INGOT, 7));
        helper.runAfterDelay(10, () -> Gauge.PACKAGE_LOGISTICS_METER.sample(level, packager));
        helper.runAfterDelay(35, () -> {
            packager.attemptToSend(null);
            packager.attemptToSend(null);
            helper.assertTrue(!packager.heldBox.isEmpty() && barrel.isEmpty(), "Packaging fixture failed");
        });
        helper.runAfterDelay(40, () -> {
            var meter = Gauge.PACKAGE_LOGISTICS_METER.sample(level, packager);
            helper.assertTrue(meter.available() && meter.value().intValueExact() == 1,
                    "Expected one completed package");
        });
        helper.runAfterDelay(65, () -> {
            var meter = Gauge.PACKAGE_LOGISTICS_METER.sample(level, packager);
            helper.assertTrue(meter.available() && meter.value().signum() == 0, "Old transfer did not expire");
            helper.succeed();
        });
    }
}

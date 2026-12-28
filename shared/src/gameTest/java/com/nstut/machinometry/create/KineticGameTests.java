package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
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
    @GameTest(template = "workbench", timeoutTicks = 240)
    public static void millstoneProcessing(GameTestHelper helper) {
        IndustrialFixtures.processing(helper, false);
    }

    @GameTest(template = "workbench", timeoutTicks = 240)
    public static void mixerProcessing(GameTestHelper helper) {
        IndustrialFixtures.processing(helper, true);
    }

    @GameTest(template = "workbench", timeoutTicks = 100)
    public static void portableCargo(GameTestHelper helper) {
        IndustrialFixtures.portableCargo(helper, port -> {
            var cargo = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, port.getBlockPos(), null);
            helper.assertTrue(cargo != null && cargo.getSlots() > 0, "Missing mounted storage");
            var stack = new ItemStack(Items.IRON_INGOT, 9);
            helper.assertTrue(cargo.insertItem(0, stack.copy(), true).isEmpty()
                    && cargo.getStackInSlot(0).isEmpty(), "Insert simulation changed cargo");
            helper.assertTrue(cargo.insertItem(0, stack, false).isEmpty(), "Cargo insert failed");
            helper.assertTrue(cargo.insertItem(0, new ItemStack(Items.GOLD_INGOT), false).getCount() == 1,
                    "Incompatible cargo was accepted");
            helper.assertTrue(cargo.extractItem(0, 9, true).getCount() == 9
                    && cargo.extractItem(0, 4, false).getCount() == 4 && cargo.getStackInSlot(0).getCount() == 5,
                    "Unexpected cargo extraction");
        });
    }

    @GameTest(template = "workbench", timeoutTicks = 145)
    public static void boilerAndSteamEngine(GameTestHelper helper) {
        IndustrialFixtures.boilerAndSteamEngine(helper, (tank, execute) -> {
            var action = execute ? IFluidHandler.FluidAction.EXECUTE : IFluidHandler.FluidAction.SIMULATE;
            int amount = execute ? 100 : 500;
            helper.assertTrue(tank.boiler.createHandler().fill(new FluidStack(Fluids.WATER, amount), action) == amount,
                    "Boiler rejected water");
        });
    }

    @GameTest(template = "workbench", timeoutTicks = 180)
    public static void factoryAndStockLink(GameTestHelper helper) {
        IndustrialFixtures.factoryAndStockLink(helper);
    }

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

    @GameTest(template = "workbench", timeoutTicks = 130)
    public static void pumpDelivery(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        level.setBlockAndUpdate(pos.west(), AllBlocks.FLUID_TANK.getDefaultState());
        level.setBlockAndUpdate(pos.east(), AllBlocks.FLUID_TANK.getDefaultState());
        level.setBlockAndUpdate(pos, AllBlocks.MECHANICAL_PUMP.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(pos.south(), AllBlocks.COGWHEEL.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(pos.south().west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        var pump = (KineticBlockEntity) level.getBlockEntity(pos);
        var input = (FluidTankBlockEntity) level.getBlockEntity(pos.west());
        var output = (FluidTankBlockEntity) level.getBlockEntity(pos.east());
        helper.runAfterDelay(10, () -> input.getTankInventory().fill(
                new FluidStack(Fluids.WATER, 7000), IFluidHandler.FluidAction.EXECUTE));
        helper.runAfterDelay(50, () -> Gauge.PUMP_FLOW_METER.sample(level, pump));
        helper.runAfterDelay(75, () -> {
            Gauge.PUMP_FLOW_METER.sample(level, pump);
            int before = output.getTankInventory().getFluidAmount();
            helper.runAfterDelay(20, () -> {
                int delivered = output.getTankInventory().getFluidAmount() - before;
                var rate = Gauge.PUMP_FLOW_METER.sample(level, pump);
                helper.assertTrue(delivered > 0 && rate.available() && rate.value().intValueExact() == delivered,
                        "Pump " + pump.getSpeed() + " RPM, delivered " + delivered + " mB, gauge " + rate);
                helper.succeed();
            });
        });
    }

    @GameTest(template = "workbench", timeoutTicks = 100)
    public static void beltCrossing(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        var belt = AllBlocks.BELT.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
                .setValue(BeltBlock.SLOPE, BeltSlope.HORIZONTAL);
        level.setBlockAndUpdate(pos.west(), belt.setValue(BeltBlock.PART, BeltPart.START));
        level.setBlockAndUpdate(pos, belt.setValue(BeltBlock.PART, BeltPart.MIDDLE));
        level.setBlockAndUpdate(pos.east(), belt.setValue(BeltBlock.PART, BeltPart.END));
        BeltBlock.initBelt(level, pos);
        level.setBlockAndUpdate(pos.west().north(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        var segment = (BeltBlockEntity) level.getBlockEntity(pos);
        helper.runAfterDelay(10, () -> Gauge.BELT_THROUGHPUT_METER.sample(level, segment));
        helper.runAfterDelay(35, () -> {
            var controller = segment.getControllerBE();
            float speed = controller.getDirectionAwareBeltMovementSpeed();
            helper.assertTrue(speed != 0, "Belt drive failed");
            var stack = new TransportedItemStack(new ItemStack(Items.IRON_INGOT, 13));
            stack.beltPosition = 1.5f - speed * 3;
            controller.getInventory().addItem(stack);
        });
        helper.runAfterDelay(49, () -> {
            var rate = Gauge.BELT_THROUGHPUT_METER.sample(level, segment);
            helper.assertTrue(rate.available() && rate.value().intValueExact() == 13,
                    "Expected one stack of thirteen across the midpoint, got " + rate);
            helper.succeed();
        });
    }
}

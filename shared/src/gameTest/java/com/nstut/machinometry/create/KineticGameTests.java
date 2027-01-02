package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ComputerReadings;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.core.RedstoneControl;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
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
    @GameTest(template = "workbench", timeoutTicks = 40)
    public static void serviceFaces(GameTestHelper helper) {
        var level = helper.getLevel();
        var target = helper.absolutePos(new BlockPos(2, 2, 2));
        for (var block : java.util.List.of(AllBlocks.CREATIVE_MOTOR, AllBlocks.MECHANICAL_PUMP,
                AllBlocks.PACKAGER, AllBlocks.PORTABLE_STORAGE_INTERFACE)) {
            level.setBlockAndUpdate(target, block.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST));
            helper.assertTrue(GaugeMount.reserved(level, target, Direction.EAST), "Working face open on " + block);
            helper.assertTrue(!GaugeMount.reserved(level, target, Direction.NORTH), "Side mount blocked on " + block);
            if (block.get() == AllBlocks.PACKAGER.get() || block.get() == AllBlocks.MECHANICAL_PUMP.get())
                helper.assertTrue(GaugeMount.reserved(level, target, Direction.WEST), "Rear port open on " + block);
        }
        level.setBlockAndUpdate(target, AllBlocks.MECHANICAL_PRESS.getDefaultState());
        helper.assertTrue(GaugeMount.reserved(level, target, Direction.DOWN), "Press stroke blocked");
        level.setBlockAndUpdate(target, AllBlocks.MECHANICAL_MIXER.getDefaultState());
        helper.assertTrue(GaugeMount.reserved(level, target, Direction.DOWN), "Mixer clearance blocked");
        level.setBlockAndUpdate(target, AllBlocks.MILLSTONE.getDefaultState());
        helper.assertTrue(GaugeMount.reserved(level, target, Direction.UP), "Millstone feed blocked");
        helper.succeed();
    }

    @GameTest(template = "workbench", timeoutTicks = 80)
    public static void displayLink(GameTestHelper helper) {
        IndustrialFixtures.displayLink(helper);
    }

    @GameTest(template = "workbench", timeoutTicks = 75)
    public static void inlineMeterDisplayLink(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse("machinometry:item_flow_meter"));
        level.setBlockAndUpdate(pos.east(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(ProbeBlock.FACING, Direction.EAST));
        var meter = level.getBlockEntity(pos);
        boolean intervals = ComputerReadings.read(meter).containsKey("windowTicks");
        if (intervals) ((RedstoneControl.Target) meter).control().configure("window=1s");
        var sign = pos.south();
        level.setBlockAndUpdate(sign.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(sign, Blocks.OAK_SIGN.defaultBlockState());
        level.setBlockAndUpdate(pos.above(), AllBlocks.DISPLAY_LINK.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
        var link = (DisplayLinkBlockEntity) level.getBlockEntity(pos.above());
        link.target(sign);
        link.activeSource = DisplaySource.get(ResourceLocation.tryParse("machinometry_create:instrument_reading"));
        var target = (SignBlockEntity) level.getBlockEntity(sign);
        helper.runAfterDelay(5, () -> {
            link.updateGatheredData();
            String text = target.getFrontText().getMessage(0, false).getString();
            helper.assertTrue(!intervals || "--".equals(text), "Incomplete window appeared as " + text);
        });
        helper.runAfterDelay(24, () -> {
            var input = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, pos, Direction.WEST);
            var stack = new ItemStack(Items.IRON_INGOT, 12);
            helper.assertTrue(input.insertItem(0, stack, true).isEmpty(), "Simulation rejected");
            helper.assertTrue(input.insertItem(0, stack, false).isEmpty(), "Transfer rejected");
        });
        helper.runAfterDelay(36, () -> {
            link.updateGatheredData();
            String text = target.getFrontText().getMessage(0, false).getString();
            String expected = intervals ? "12 items/s" : "0 items/t";
            helper.assertTrue(expected.equals(text), "Sign expected " + expected + ", got " + text);
            var barrel = (BarrelBlockEntity) level.getBlockEntity(pos.east());
            helper.assertTrue(barrel.getItem(0).getCount() == 12, "Display changed the delivered stack");
            helper.succeed();
        });
    }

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
        IndustrialFixtures.portableCargo(helper, (port, retained) -> {
            var cargo = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, port.getBlockPos(), null);
            helper.assertTrue(cargo != null && cargo.getSlots() > 0, "Missing mounted storage");
            var stack = new ItemStack(Items.IRON_INGOT, 9);
            helper.assertTrue(cargo.insertItem(0, stack.copy(), true).isEmpty()
                    && cargo.getStackInSlot(0).getCount() == retained, "Insert simulation changed cargo");
            helper.assertTrue(cargo.insertItem(0, stack, false).isEmpty(), "Cargo insert failed");
            helper.assertTrue(cargo.insertItem(0, new ItemStack(Items.GOLD_INGOT), false).getCount() == 1,
                    "Incompatible cargo was accepted");
            helper.assertTrue(cargo.extractItem(0, 9, true).getCount() == 9
                    && cargo.extractItem(0, 4, false).getCount() == 4 && cargo.getStackInSlot(0).getCount() == retained + 5,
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
        level.setBlockAndUpdate(motor, AllBlocks.MECHANICAL_BEARING.getDefaultState());
        helper.assertTrue(level.getBlockEntity(motor) != null
                && !Gauge.GENERATOR_OUTPUT_METER.accepts(level, level.getBlockEntity(motor)),
                "Ordinary bearing accepted as a generator");
        level.setBlockAndUpdate(motor, AllBlocks.WINDMILL_BEARING.getDefaultState());
        helper.assertTrue(Gauge.GENERATOR_OUTPUT_METER.accepts(level, level.getBlockEntity(motor)),
                "Idle windmill bearing rejected as a generator");
        level.setBlockAndUpdate(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(shaft, AllBlocks.SHAFT.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        var relay = level.getBlockEntity(shaft);
        helper.assertTrue(gauge.getStateForPlacement(new DirectionalPlaceContext(level, shaft.east(),
                Direction.WEST, new ItemStack(gauge), Direction.EAST)) == null,
                "Gauge must not cap the shaft output");
        level.setBlockAndUpdate(shaft.east(), AllBlocks.MECHANICAL_PRESS.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        var mounted = gauge.getStateForPlacement(new DirectionalPlaceContext(level, probe,
                Direction.SOUTH, new ItemStack(gauge), Direction.NORTH));
        helper.assertTrue(mounted != null && mounted.getValue(GaugeMount.CLAMP) == GaugeMount.Clamp.X,
                "Side mounting must leave an X bore");
        level.setBlockAndUpdate(probe, mounted);
        var upper = shaft.above();
        level.setBlockAndUpdate(upper, gauge.defaultBlockState().setValue(ProbeBlock.FACING, Direction.UP));

        helper.runAfterDelay(30, () -> {
            var machine = (KineticBlockEntity) level.getBlockEntity(shaft);
            var tachometer = (ProbeBlockEntity) level.getBlockEntity(probe);
            helper.assertTrue(machine == relay && machine.getSpeed() ==
                    ((KineticBlockEntity) level.getBlockEntity(shaft.east())).getSpeed(),
                    "Pickup replaced the shaft or interrupted the downstream press");
            helper.assertTrue(level.getBlockState(upper).getValue(GaugeMount.CLAMP) == GaugeMount.Clamp.NONE,
                    "Two collars overlapped");
            helper.assertTrue(machine.getSpeed() != 0 && tachometer.reading().available()
                    && tachometer.reading().value().floatValue() == machine.getSpeed(), "Wrong live shaft speed");
            var stress = Gauge.STRESS_LOAD_GAUGE.sample(level, machine);
            helper.assertTrue(stress.value().signum() > 0 && stress.capacity().signum() > 0,
                    "Expected press demand and motor capacity");
            var source = (CreativeMotorBlockEntity) level.getBlockEntity(motor);
            helper.assertTrue(Gauge.GENERATOR_OUTPUT_METER.accepts(level, source)
                    && !Gauge.GENERATOR_OUTPUT_METER.accepts(level, machine)
                    && !Gauge.GENERATOR_OUTPUT_METER.accepts(level, level.getBlockEntity(shaft.east())),
                    "Generator links must distinguish a source from its driven shaft and press");
            source.generatedSpeed.setValue(-32);
        });
        helper.runAfterDelay(60, () -> {
            var gaugeEntity = (ProbeBlockEntity) level.getBlockEntity(probe);
            helper.assertTrue(gaugeEntity.reading().value().intValueExact() == -32, "Reversal missed");
            helper.assertTrue(((KineticBlockEntity) level.getBlockEntity(shaft.east())).getSpeed() == -32,
                    "Press missed the reversed shaft speed");
            if (Boolean.getBoolean("machinometry.testOffsets")) {
                // Retarget a mounted probe to an independent idle shaft without
                // physically removing the first pickup or interrupting the press.
                var idle = shaft.south(2);
                level.setBlockAndUpdate(idle, AllBlocks.SHAFT.getDefaultState()
                        .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
                try {
                    var bind = ProbeBlockEntity.class.getMethod("bind", BlockPos.class, Direction.class);
                    helper.assertTrue((boolean) bind.invoke(gaugeEntity, idle, Direction.NORTH),
                            "Offset tachometer rejected the second shaft");
                } catch (ReflectiveOperationException failure) {
                    throw new IllegalStateException("Expected offset-capable Machinometry", failure);
                }
            } else {
                level.removeBlock(probe, false);
            }
        });
        helper.runAfterDelay(75, () -> {
            if (Boolean.getBoolean("machinometry.testOffsets")) {
                var linked = (ProbeBlockEntity) level.getBlockEntity(probe);
                helper.assertTrue(level.getBlockState(probe).getValue(GaugeMount.CLAMP) == GaugeMount.Clamp.NONE,
                        "Retargeted dial still claims a local bearing");
                helper.assertTrue(linked.reading().available() && linked.reading().value().signum() == 0,
                        "Retargeted dial did not report the idle shaft");
                var local = (ProbeBlockEntity) level.getBlockEntity(upper);
                helper.assertTrue(local.reading().available() && local.reading().value().intValueExact() == -32,
                        "Top dial changed networks with the offset dial");
            }
            helper.assertTrue(level.getBlockState(upper).getValue(GaugeMount.CLAMP) == GaugeMount.Clamp.X,
                    "Top dial did not inherit the bearing");
            helper.assertTrue(level.getBlockEntity(shaft) == relay &&
                    ((KineticBlockEntity) level.getBlockEntity(shaft.east())).getSpeed() == -32,
                    "Releasing the collar broke the drive");
            level.setBlockAndUpdate(shaft, Blocks.STONE.defaultBlockState());
        });
        helper.runAfterDelay(95, () -> {
            var gaugeEntity = (ProbeBlockEntity) level.getBlockEntity(upper);
            helper.assertTrue(level.getBlockState(upper).getValue(GaugeMount.CLAMP) == GaugeMount.Clamp.NONE,
                    "Bearing leaked onto replacement block");
            helper.assertTrue(!gaugeEntity.reading().available(), "Stale reading after machine replacement");
            helper.succeed();
        });
    }

    @GameTest(template = "workbench", timeoutTicks = 460)
    public static void reserveRetainsLowestHeadroom(GameTestHelper helper) {
        var level = helper.getLevel();
        var motor = helper.absolutePos(new BlockPos(1, 1, 2));
        var shaft = motor.east();
        var probe = shaft.north();
        var gauge = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(
                Gauge.ID, Gauge.STRESS_CAPACITY_GAUGE.path));
        level.setBlockAndUpdate(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(shaft, AllBlocks.SHAFT.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(shaft.east(), AllBlocks.MECHANICAL_PRESS.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        level.setBlockAndUpdate(probe, gauge.defaultBlockState().setValue(ProbeBlock.FACING, Direction.NORTH));
        var reserve = (ProbeBlockEntity) level.getBlockEntity(probe);
        helper.runAfterDelay(30, () -> helper.assertTrue(!reserve.reading().available(), "Premature reserve"));
        helper.runAfterDelay(220, () -> {
            var stress = Gauge.STRESS_LOAD_GAUGE.sample(level, level.getBlockEntity(shaft));
            var spare = stress.capacity().subtract(stress.value());
            helper.assertTrue(stress.available() && stress.value().signum() > 0 && reserve.reading().available()
                    && reserve.reading().value().compareTo(spare) == 0, "Missing press load from reserve");
            level.setBlockAndUpdate(shaft.east(), Blocks.AIR.defaultBlockState());
        });
        helper.runAfterDelay(245, () -> {
            var stress = Gauge.STRESS_LOAD_GAUGE.sample(level, level.getBlockEntity(shaft));
            helper.assertTrue(stress.available() && stress.value().signum() == 0 && reserve.reading().available()
                    && reserve.reading().value().compareTo(stress.capacity()) < 0, "Forgot recent load");
        });
        helper.runAfterDelay(440, () -> {
            var stress = Gauge.STRESS_LOAD_GAUGE.sample(level, level.getBlockEntity(shaft));
            helper.assertTrue(reserve.reading().available() && reserve.reading().value().signum() > 0
                    && reserve.reading().value().compareTo(stress.capacity()) == 0, "Old press load did not expire");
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
            helper.assertTrue(com.nstut.machinometry.api.TankAdapters.supports(level, tank, () -> false),
                    "Base tank gauge rejected a normal Create tank");
            helper.assertTrue(before.equals(com.nstut.machinometry.api.TankAdapters.read(level, tank)),
                    "Base tank gauge disagreed before filling");
            helper.assertTrue(before.available() && before.value().signum() == 0, "Simulated fill changed gauge");
            int inserted = contents.fill(water, IFluidHandler.FluidAction.EXECUTE);
            int rejected = contents.fill(water, IFluidHandler.FluidAction.EXECUTE);
            var after = Gauge.FLUID_TANK_GAUGE.sample(level, tank);
            helper.assertTrue(after.equals(com.nstut.machinometry.api.TankAdapters.read(level, tank)),
                    "Base tank gauge disagreed after filling");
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
        IndustrialFixtures.mount(helper, pos, Direction.NORTH, Gauge.PACKAGE_LOGISTICS_METER);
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

    @GameTest(template = "workbench", timeoutTicks = 240)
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
        helper.runAfterDelay(10, () -> {
            // A wrench reversal spends a few ticks rebuilding. Prime both ends
            // so the reverse intake stays wet throughout its full sample window.
            input.getTankInventory().fill(new FluidStack(Fluids.WATER, 4000), IFluidHandler.FluidAction.EXECUTE);
            output.getTankInventory().fill(new FluidStack(Fluids.WATER, 3000), IFluidHandler.FluidAction.EXECUTE);
        });
        helper.runAfterDelay(50, () -> Gauge.PUMP_FLOW_METER.sample(level, pump));
        helper.runAfterDelay(75, () -> {
            Gauge.PUMP_FLOW_METER.sample(level, pump);
            int before = output.getTankInventory().getFluidAmount();
            helper.runAfterDelay(20, () -> {
                int delivered = output.getTankInventory().getFluidAmount() - before;
                var rate = Gauge.PUMP_FLOW_METER.sample(level, pump);
                helper.assertTrue(delivered > 0 && rate.available() && rate.value().intValueExact() == delivered,
                        "Pump " + pump.getSpeed() + " RPM, delivered " + delivered + " mB, gauge " + rate);
                // This is the same facing change as a wrench rotation. The original
                // outlet becomes the intake, so no old deliveries may survive.
                level.setBlockAndUpdate(pos, level.getBlockState(pos)
                        .setValue(BlockStateProperties.FACING, Direction.WEST));
            });
        });
        helper.runAfterDelay(115, () -> Gauge.PUMP_FLOW_METER.sample(level, pump));
        helper.runAfterDelay(140, () -> Gauge.PUMP_FLOW_METER.sample(level, pump));
        helper.runAfterDelay(155, () -> {
            int before = input.getTankInventory().getFluidAmount();
            helper.runAfterDelay(20, () -> {
                int returned = input.getTankInventory().getFluidAmount() - before;
                var rate = Gauge.PUMP_FLOW_METER.sample(level, pump);
                helper.assertTrue(returned > 0 && rate.available() && rate.value().intValueExact() == returned,
                        "Reversed pump returned " + returned + " mB, got " + rate);
                var sink = input.getTankInventory();
                sink.fill(new FluidStack(Fluids.WATER, sink.getCapacity()), IFluidHandler.FluidAction.EXECUTE);
                helper.assertTrue(sink.getFluidAmount() == sink.getCapacity(), "Sink was not blocked");
                int remaining = output.getTankInventory().getFluidAmount();
                helper.runAfterDelay(30, () -> {
                    var blocked = Gauge.PUMP_FLOW_METER.sample(level, pump);
                    helper.assertTrue(output.getTankInventory().getFluidAmount() == remaining
                            && (!blocked.available() || blocked.value().signum() == 0),
                            "Blocked outlet counted a transfer: " + blocked);
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(template = "workbench", timeoutTicks = 140)
    public static void pumpDeliveryAtSplit(GameTestHelper helper) {
        var level = helper.getLevel();
        var pump = helper.absolutePos(new BlockPos(2, 1, 2));
        var split = pump.east();
        var branch = split.north();
        for (var pos : new BlockPos[] {pump.west(), split.east(), branch.north()})
            level.setBlockAndUpdate(pos, AllBlocks.FLUID_TANK.getDefaultState());
        level.setBlockAndUpdate(pump, AllBlocks.MECHANICAL_PUMP.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(branch, AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.Z));
        level.setBlockAndUpdate(split, AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.X)
                .setValue(BlockStateProperties.NORTH, true));
        level.setBlockAndUpdate(pump.south(), AllBlocks.COGWHEEL.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(pump.south().west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        var inlet = (FluidTankBlockEntity) level.getBlockEntity(pump.west());
        var first = (FluidTankBlockEntity) level.getBlockEntity(split.east());
        var second = (FluidTankBlockEntity) level.getBlockEntity(branch.north());
        helper.runAfterDelay(10, () -> inlet.getTankInventory().fill(
                new FluidStack(Fluids.WATER, 7000), IFluidHandler.FluidAction.EXECUTE));
        helper.runAfterDelay(50, () -> Gauge.PUMP_FLOW_METER.sample(level, level.getBlockEntity(pump)));
        helper.runAfterDelay(75, () -> {
            Gauge.PUMP_FLOW_METER.sample(level, level.getBlockEntity(pump));
            int a = first.getTankInventory().getFluidAmount();
            int b = second.getTankInventory().getFluidAmount();
            helper.runAfterDelay(20, () -> {
                int left = first.getTankInventory().getFluidAmount() - a;
                int right = second.getTankInventory().getFluidAmount() - b;
                var total = Gauge.PUMP_FLOW_METER.sample(level, level.getBlockEntity(pump));
                helper.assertTrue(left > 0 && right > 0 && total.available() && total.value().intValueExact() == left + right,
                        "Expected both outlets " + left + " + " + right + ", got " + total);
                helper.assertTrue(!Gauge.PUMP_FLOW_METER.sample(level, level.getBlockEntity(branch)).available(),
                        "An outlet beyond a split cannot report the intake total as its own");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "workbench", timeoutTicks = 170)
    public static void pipeClamps(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        var pipe = AllBlocks.FLUID_PIPE.get().getAxisState(Direction.Axis.X);
        var flowPos = pos.east().north();
        var pressurePos = pos.west().north();
        var flow = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(Gauge.ID, Gauge.PUMP_FLOW_METER.path));
        var pressure = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(Gauge.ID, Gauge.PUMP_PRESSURE_GAUGE.path));
        level.setBlockAndUpdate(pos.west(2), AllBlocks.FLUID_TANK.getDefaultState());
        level.setBlockAndUpdate(pos.east(2), AllBlocks.FLUID_TANK.getDefaultState());
        level.setBlockAndUpdate(pos, AllBlocks.MECHANICAL_PUMP.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(pos.west(), pipe);
        level.setBlockAndUpdate(pos.east(), pipe);
        level.setBlockAndUpdate(pos.south(), AllBlocks.COGWHEEL.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(pos.south().west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(flowPos, flow.defaultBlockState().setValue(ProbeBlock.FACING, Direction.NORTH));
        level.setBlockAndUpdate(pressurePos, pressure.defaultBlockState().setValue(ProbeBlock.FACING, Direction.NORTH));
        var input = (FluidTankBlockEntity) level.getBlockEntity(pos.west(2));
        var output = (FluidTankBlockEntity) level.getBlockEntity(pos.east(2));
        helper.runAfterDelay(10, () -> input.getTankInventory().fill(
                new FluidStack(Fluids.WATER, 7000), IFluidHandler.FluidAction.EXECUTE));
        helper.runAfterDelay(80, () -> {
            int before = output.getTankInventory().getFluidAmount();
            helper.runAfterDelay(20, () -> {
                int delivered = output.getTankInventory().getFluidAmount() - before;
                var meter = (ProbeBlockEntity) level.getBlockEntity(flowPos);
                var gauge = (ProbeBlockEntity) level.getBlockEntity(pressurePos);
                var pump = (KineticBlockEntity) level.getBlockEntity(pos);
                var pumpRate = Gauge.PUMP_FLOW_METER.sample(level, pump);
                helper.assertTrue(delivered > 0 && meter.reading().available()
                        && meter.reading().value().intValueExact() == delivered
                        && pumpRate.available() && pumpRate.value().intValueExact() == delivered,
                        "Pipe delivery " + delivered + ", dial " + meter.reading() + ", pump " + pumpRate);
                helper.assertTrue(gauge.reading().available() && gauge.reading().value().signum() > 0,
                        "Expected active pressure on inlet pipe: " + gauge.reading());
                helper.assertTrue(level.getBlockState(pos.west()).equals(pipe) && level.getBlockState(pos.east()).equals(pipe),
                        "Clamping changed the pipe connections");
                helper.assertTrue(level.getBlockState(flowPos).getValue(GaugeMount.CLAMP) == GaugeMount.Clamp.X
                                && level.getBlockState(pressurePos).getValue(GaugeMount.CLAMP) == GaugeMount.Clamp.X,
                        "Clamps did not align with the native east-west pipes");
                var inlet = com.simibubi.create.content.fluids.FluidPropagator.getPipe(level, pos.west());
                inlet.getConnection(Direction.WEST).resetNetwork();
                helper.assertTrue(!Gauge.PUMP_FLOW_METER.sample(level, pump).available(),
                        "Route rebuild reused deliveries from the previous topology");
                level.removeBlock(pos.west(), false);
                helper.runAfterDelay(32, () -> {
                    helper.assertTrue(level.getBlockState(pressurePos).getValue(GaugeMount.CLAMP) == GaugeMount.Clamp.NONE,
                            "Clamp did not release after pipe removal");
                    helper.assertTrue(!gauge.reading().available() && !meter.reading().available(),
                            "Detached source left a stale pipe measurement");
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(template = "workbench", timeoutTicks = 100)
    public static void collarAxes(GameTestHelper helper) {
        IndustrialFixtures.collarAxes(helper);
    }

    @GameTest(template = "workbench", timeoutTicks = 130)
    public static void beltCrossing(GameTestHelper helper) {
        IndustrialFixtures.beltCrossing(helper);
    }
}

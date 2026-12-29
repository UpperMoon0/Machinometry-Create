package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import com.simibubi.create.content.contraptions.AssemblyException;
import com.simibubi.create.content.contraptions.OrientedContraptionEntity;
import com.simibubi.create.content.contraptions.actors.psi.PortableItemInterfaceBlockEntity;
import com.simibubi.create.content.contraptions.mounted.MountedContraption;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import com.simibubi.create.content.trains.display.FlapDisplayBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.function.BiConsumer;

final class IndustrialFixtures {
    static void displayLink(GameTestHelper helper) {
        var level = helper.getLevel();
        var shaft = helper.absolutePos(new BlockPos(2, 1, 2));
        var probe = shaft.north();
        var source = DisplaySource.get(ResourceLocation.tryParse("machinometry_create:instrument_reading"));
        helper.assertTrue(source != null, "Display Link source not registered");
        for (String id : new String[] {"inventory_gauge", "tank_gauge", "energy_gauge",
                "item_flow_meter", "fluid_flow_meter", "energy_flow_meter"}) {
            var block = BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse("machinometry:" + id));
            level.setBlockAndUpdate(probe, block.defaultBlockState());
            helper.assertTrue(DisplaySource.getAll(level, probe).contains(source), "Missing Display Link on " + id);
        }
        level.setBlockAndUpdate(shaft.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(shaft, AllBlocks.SHAFT.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(probe, BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse(
                Gauge.ID + ":" + Gauge.PRECISION_TACHOMETER.path)).defaultBlockState()
                .setValue(ProbeBlock.FACING, Direction.NORTH));
        var sign = probe.east();
        level.setBlockAndUpdate(sign.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(sign, Blocks.OAK_SIGN.defaultBlockState());
        level.setBlockAndUpdate(probe.above(), AllBlocks.DISPLAY_LINK.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
        var link = (DisplayLinkBlockEntity) level.getBlockEntity(probe.above());
        link.target(sign);
        link.activeSource = source;
        link.getSourceConfig().putString("Label", "A");
        // A separate drive keeps the board running even while the sensed shaft is stopped.
        var board = shaft.south().above();
        for (int i = 0; i < 3; ++i)
            level.setBlockAndUpdate(board.west(i), AllBlocks.DISPLAY_BOARD.getDefaultState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        var cog = board.west(2).below();
        level.setBlockAndUpdate(cog, AllBlocks.COGWHEEL.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        level.setBlockAndUpdate(cog.south(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.NORTH));
        ((CreativeMotorBlockEntity) level.getBlockEntity(cog.south())).generatedSpeed.setValue(64);
        helper.runAfterDelay(40, () -> {
            var tachometer = (ProbeBlockEntity) level.getBlockEntity(probe);
            var target = (SignBlockEntity) level.getBlockEntity(sign);
            helper.assertTrue(tachometer.reading().available() && link.activeSource == source,
                    "No live tachometer or source");
            String actual = target.getFrontText().getMessage(0, false).getString();
            String expected = "A " + tachometer.reading().value().toPlainString() + " RPM";
            helper.assertTrue(expected.equals(actual), "Sign expected " + expected + ", got " + actual);
            var controller = (FlapDisplayBlockEntity) level.getBlockEntity(board);
            helper.assertTrue(controller.isController && controller.xSize == 3 && controller.isRunning,
                    "The independent three-tile board must be powered");
            link.target(board);
            link.getSourceConfig().remove("Label");
            link.updateGatheredData();
            // The client goggles mixin displays this exact component.
            helper.assertTrue(boardText(controller).equals(tachometer.display().getString())
                    && boardText(controller).equals(expected.substring(2)), "Board, sign and dial disagree");
            link.getSourceConfig().putString("Label", "123456789");
            link.updateGatheredData();
            helper.assertTrue("#".equals(boardText(controller)), "Narrow value lost its overflow marker");
            link.getSourceConfig().putString("Label", "A very long shaft label");
            link.updateGatheredData();
            helper.assertTrue(boardText(controller).equals(tachometer.display().getString()),
                    "An oversized label hid the reading");
            link.getSourceConfig().remove("Label");
            level.removeBlock(shaft.west(), false);
        });
        helper.runAfterDelay(55, () -> {
            var controller = (FlapDisplayBlockEntity) level.getBlockEntity(board);
            link.updateGatheredData();
            var tachometer = (ProbeBlockEntity) level.getBlockEntity(probe);
            helper.assertTrue(tachometer.reading().available() && tachometer.reading().value().signum() == 0
                    && controller.isRunning && boardText(controller).equals(tachometer.reading().value().toPlainString() + " RPM"),
                    "Stopped shaft should report zero RPM, got " + boardText(controller));
            level.removeBlock(shaft, false);
        });
        helper.runAfterDelay(70, () -> {
            var controller = (FlapDisplayBlockEntity) level.getBlockEntity(board);
            link.updateGatheredData();
            helper.assertTrue("--".equals(boardText(controller)), "Removed shaft left stale RPM on the board");
            helper.succeed();
        });
    }

    private static String boardText(FlapDisplayBlockEntity board) {
        var sections = board.getLines().get(0).getSections();
        return sections.get(sections.size() - 1).getText().getString();
    }

    static void processing(GameTestHelper helper, boolean mixing) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        var drive = mixing ? pos.east() : pos;
        var probe = pos.north();
        level.setBlockAndUpdate(drive.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
        ((CreativeMotorBlockEntity) level.getBlockEntity(drive.below())).generatedSpeed.setValue(128);
        if (mixing) {
            level.setBlockAndUpdate(drive, AllBlocks.COGWHEEL.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
            level.setBlockAndUpdate(pos.below(2), AllBlocks.BASIN.getDefaultState());
        }
        level.setBlockAndUpdate(pos, mixing ? AllBlocks.MECHANICAL_MIXER.getDefaultState()
                : AllBlocks.MILLSTONE.getDefaultState());
        level.setBlockAndUpdate(probe, BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse(
                Gauge.ID + ":" + Gauge.MECHANICAL_PROCESSING_METER.path)).defaultBlockState()
                .setValue(ProbeBlock.FACING, Direction.NORTH));
        var meter = (ProbeBlockEntity) level.getBlockEntity(probe);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(((KineticBlockEntity) level.getBlockEntity(pos)).getSpeed() != 0, "No drive");
            helper.assertTrue(meter.reading().available() && meter.reading().value().signum() == 0,
                    "Empty machine counted cycles");
            if (mixing) {
                var basin = (BasinBlockEntity) level.getBlockEntity(pos.below(2));
                basin.getInputInventory().setStackInSlot(0, new ItemStack(Items.RED_DYE));
                basin.getInputInventory().setStackInSlot(1, new ItemStack(Items.YELLOW_DYE));
                basin.notifyChangeOfContents();
            } else {
                var mill = (MillstoneBlockEntity) level.getBlockEntity(pos);
                mill.inputInv.setStackInSlot(0, new ItemStack(Items.WHEAT));
            }
        });
        helper.succeedWhen(() -> {
            var output = mixing ? ((BasinBlockEntity) level.getBlockEntity(pos.below(2))).getOutputInventory()
                    .getStackInSlot(0) : ((MillstoneBlockEntity) level.getBlockEntity(pos)).outputInv.getStackInSlot(0);
            helper.assertTrue(mixing ? output.is(Items.ORANGE_DYE) && output.getCount() == 2 : !output.isEmpty(),
                    "Machine produced no result");
            helper.assertTrue(meter.reading().available() && meter.reading().value().intValueExact() == 1,
                    "Expected one successful recipe " + meter.reading());
        });
    }

    static ProbeBlockEntity mount(GameTestHelper helper, BlockPos host, Direction face, Gauge gauge) {
        var level = helper.getLevel();
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse(Gauge.ID + ":" + gauge.path));
        var pos = host.relative(face);
        // The template only supplies a floor. At low test origins untouched
        // cells can still contain terrain. Never replace part of the rig.
        helper.assertTrue(!GaugeMount.reserved(level, host, face) && level.getBlockEntity(pos) == null,
                "Occupied service position for " + gauge);
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        var state = block.getStateForPlacement(new DirectionalPlaceContext(level, pos,
                face.getOpposite(), new ItemStack(block), face));
        helper.assertTrue(state != null, "Placement rejected for " + gauge);
        level.setBlockAndUpdate(pos, state);
        return (ProbeBlockEntity) level.getBlockEntity(pos);
    }

    static void portableCargo(GameTestHelper helper, BiConsumer<PortableItemInterfaceBlockEntity, Integer> transfer) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        var assembler = pos.east();
        level.setBlockAndUpdate(pos, AllBlocks.PORTABLE_STORAGE_INTERFACE.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        var meter = mount(helper, pos, Direction.NORTH, Gauge.RAILWAY_CARGO_METER);
        level.setBlockAndUpdate(assembler.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(assembler, AllBlocks.CART_ASSEMBLER.getDefaultState());
        level.setBlockAndUpdate(assembler.above(), Blocks.BARREL.defaultBlockState());
        var port = (PortableItemInterfaceBlockEntity) level.getBlockEntity(pos);
        helper.runAfterDelay(5, () -> Gauge.RAILWAY_CARGO_METER.sample(level, port));
        var cart = new MountedContraption();
        helper.runAfterDelay(30, () -> {
            try {
                helper.assertTrue(cart.assemble(level, assembler), "Failed to mount barrel");
            } catch (AssemblyException failure) {
                throw new IllegalStateException("Cart assembly failed", failure);
            }
            cart.removeBlocksFromWorld(level, BlockPos.ZERO);
            OrientedContraptionEntity.create(level, cart, Direction.NORTH);
            port.startTransferringTo(cart, 1);
        });
        helper.runAfterDelay(36, () -> {
            helper.assertTrue(port.canTransfer(), "Cargo interface did not connect");
            transfer.accept(port, 0);
        });
        helper.runAfterDelay(40, () -> {
            var reading = Gauge.RAILWAY_CARGO_METER.sample(level, port);
            helper.assertTrue(reading.available() && reading.value().intValueExact() == 2,
                    "Expected exactly one insertion and one extraction " + reading);
        });
        helper.runAfterDelay(49, () -> {
            helper.assertTrue(meter.reading().available() && meter.reading().value().intValueExact() == 2,
                    "Panel missed first docking");
            port.keepAlive = 1;
        });
        helper.runAfterDelay(65, () -> {
            var reading = Gauge.RAILWAY_CARGO_METER.sample(level, port);
            helper.assertTrue(reading.available() && reading.value().signum() == 0, "Old cargo operations remained");
            helper.assertTrue(!port.canTransfer(), "Interface never released first docking");
            port.startTransferringTo(cart, 1);
        });
        helper.runAfterDelay(72, () -> {
            helper.assertTrue(port.canTransfer(), "Second docking failed");
            transfer.accept(port, 5);
        });
        helper.runAfterDelay(86, () -> {
            helper.assertTrue(meter.reading().available() && meter.reading().value().intValueExact() == 2,
                    "Panel missed second docking");
            helper.succeed();
        });
    }

    static void boilerAndSteamEngine(GameTestHelper helper, BiConsumer<FluidTankBlockEntity, Boolean> feed) {
        var level = helper.getLevel();
        var base = helper.absolutePos(new BlockPos(0, 2, 1));
        var engine = base.east(2);
        var shaft = engine.east(2);
        level.setBlockAndUpdate(base, AllBlocks.CREATIVE_FLUID_TANK.getDefaultState());
        var creative = level.getBlockEntity(base);
        for (Gauge gauge : new Gauge[]{Gauge.FLUID_TANK_GAUGE, Gauge.BOILER_WATER_GAUGE,
                Gauge.BOILER_HEAT_GAUGE, Gauge.BOILER_LEVEL_GAUGE, Gauge.ENGINE_EFFICIENCY_METER}) {
            helper.assertTrue(creative != null && !gauge.accepts(level, creative),
                    "Creative tank accepted by " + gauge);
        }
        level.setBlockAndUpdate(base.below(), Blocks.CAMPFIRE.defaultBlockState());
        for (int x = 0; x < 2; x++)
            for (int z = 0; z < 2; z++)
                level.setBlockAndUpdate(base.offset(x, 0, z), AllBlocks.FLUID_TANK.getDefaultState());
        helper.runAfterDelay(15, () -> {
            level.setBlockAndUpdate(shaft, AllBlocks.SHAFT.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            level.setBlockAndUpdate(engine, AllBlocks.STEAM_ENGINE.getDefaultState()
                    .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            level.setBlockAndUpdate(engine.north(), BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse(
                    Gauge.ID + ":" + Gauge.ENGINE_EFFICIENCY_METER.path)).defaultBlockState()
                    .setValue(ProbeBlock.FACING, Direction.NORTH));
        });
        helper.runAfterDelay(30, () -> {
            var tank = (FluidTankBlockEntity) level.getBlockEntity(base);
            helper.assertTrue(tank.isController() && tank.getTotalTankSize() == 4 && tank.boiler.attachedEngines == 1,
                    "Expected boiler with four tanks and one attached engine");
            helper.assertTrue(!Gauge.FLUID_TANK_GAUGE.sample(level, tank).available(), "Boiler reported stored volume");
            feed.accept(tank, false);
        });
        helper.runAfterDelay(45, () -> {
            var tank = (FluidTankBlockEntity) level.getBlockEntity(base);
            var water = Gauge.BOILER_WATER_GAUGE.sample(level, tank);
            helper.assertTrue(water.available() && water.value().signum() == 0, "Dry boiler reported water");
            feed.accept(tank, true);
        });
        helper.runAfterDelay(63, () -> {
            var part = level.getBlockEntity(base.south());
            var water = Gauge.BOILER_WATER_GAUGE.sample(level, part);
            var heat = Gauge.BOILER_HEAT_GAUGE.sample(level, part);
            var boiler = Gauge.BOILER_LEVEL_GAUGE.sample(level, part);
            helper.assertTrue(water.available() && water.value().intValueExact() == 20 * MachinometryCreate.UNITS && heat.available()
                    && heat.value().intValueExact() == 1 && boiler.available() && boiler.value().intValueExact() == 1,
                    "Expected passive boiler and 20 mB/t peak, got " + heat + " " + water + " " + boiler);
            var drive = (KineticBlockEntity) level.getBlockEntity(shaft);
            helper.assertTrue(drive.getSpeed() != 0, "No steam-driven rotation");
            var meter = (ProbeBlockEntity) level.getBlockEntity(engine.north());
            helper.assertTrue(meter.reading().available() && meter.reading().value().doubleValue() == 12.5,
                    "Engine probe missed passive efficiency " + meter.reading());
            for (var target : new BlockEntity[]{part, drive}) {
                var efficiency = Gauge.ENGINE_EFFICIENCY_METER.sample(level, target);
                helper.assertTrue(efficiency.available() && efficiency.value().doubleValue() == 12.5,
                        "Boiler and shaft disagree " + efficiency);
            }
            level.removeBlock(shaft, false);
        });
        helper.runAfterDelay(90, () -> {
            var meter = (ProbeBlockEntity) level.getBlockEntity(engine.north());
            helper.assertTrue(!meter.reading().available(), "Engine retained removed shaft");
            level.removeBlock(engine, false);
        });
        helper.runAfterDelay(115, () -> {
            var tank = level.getBlockEntity(base);
            helper.assertTrue(!Gauge.BOILER_HEAT_GAUGE.sample(level, tank).available()
                    && Gauge.FLUID_TANK_GAUGE.sample(level, tank).available(), "Stale boiler after engine removal");
            helper.succeed();
        });
    }

    static void factoryAndStockLink(GameTestHelper helper) {
        var level = helper.getLevel();
        var packager = helper.absolutePos(new BlockPos(2, 1, 1));
        var boardPos = packager.south(2);
        level.setBlockAndUpdate(packager.west(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(packager, AllBlocks.PACKAGER.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(packager.above(), AllBlocks.STOCK_LINK.getDefaultState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        level.setBlockAndUpdate(boardPos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(boardPos, AllBlocks.FACTORY_GAUGE.getDefaultState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        helper.assertTrue(GaugeMount.reserved(level, boardPos, Direction.UP), "Panel slots unprotected");
        mount(helper, boardPos, Direction.WEST, Gauge.FACTORY_STATUS_GAUGE);
        mount(helper, boardPos, Direction.EAST, Gauge.STOCK_LINK_INDICATOR);
        var board = (FactoryPanelBlockEntity) level.getBlockEntity(boardPos);
        var link = (PackagerLinkBlockEntity) level.getBlockEntity(packager.above());
        var barrel = (BarrelBlockEntity) level.getBlockEntity(packager.west());
        barrel.setItem(0, new ItemStack(Items.IRON_INGOT, 7));
        for (var slot : new PanelSlot[]{PanelSlot.TOP_LEFT, PanelSlot.TOP_RIGHT}) {
            board.addPanel(slot, link.behaviour.freqId);
            var panel = board.panels.get(slot);
            panel.setFilter(new ItemStack(slot == PanelSlot.TOP_LEFT ? Items.IRON_INGOT : Items.GOLD_INGOT));
            panel.count = 1;
            panel.upTo = true;
        }
        helper.runAfterDelay(65, () -> {
            var status = Gauge.FACTORY_STATUS_GAUGE.sample(level, board);
            var links = Gauge.STOCK_LINK_INDICATOR.sample(level, board);
            helper.assertTrue(status.available() && status.value().intValueExact() == 1
                    && status.capacity().intValueExact() == 2, "Expected only iron demand satisfied " + status);
            helper.assertTrue(links.available() && links.value().signum() == 0
                    && links.capacity().intValueExact() == 2, "Waiting for loaded stock link " + links);
            barrel.setItem(1, new ItemStack(Items.GOLD_INGOT, 4));
        });
        helper.runAfterDelay(145, () -> {
            var status = Gauge.FACTORY_STATUS_GAUGE.sample(level, board);
            helper.assertTrue(status.available() && status.value().intValueExact() == 2,
                    "Factory missed new gold stock " + status);
            board.removePanel(PanelSlot.TOP_LEFT);
            board.removePanel(PanelSlot.TOP_RIGHT);
            helper.assertTrue(!Gauge.FACTORY_STATUS_GAUGE.sample(level, board).available()
                    && !Gauge.STOCK_LINK_INDICATOR.sample(level, board).available(), "Empty panel reported status");
            helper.succeed();
        });
    }

    static void collarAxes(GameTestHelper helper) {
        var level = helper.getLevel();
        var center = helper.absolutePos(new BlockPos(2, 2, 2));
        var remote = center.east(4096);
        helper.assertTrue(!level.hasChunkAt(remote), "Expected an unloaded test location");
        var pump = AllBlocks.MECHANICAL_PUMP.get();
        var detached = pump.newBlockEntity(remote, pump.defaultBlockState());
        helper.assertTrue(detached != null && !Gauge.PUMP_FLOW_METER.sample(level, detached).available()
                && !Gauge.PUMP_PRESSURE_GAUGE.sample(level, detached).available()
                && !level.hasChunkAt(remote), "An unavailable pump triggered a chunk load or a stale reading");
        for (var axis : Direction.Axis.values()) {
            for (var gauge : new Gauge[]{Gauge.PRECISION_TACHOMETER, Gauge.PUMP_FLOW_METER}) {
                var host = gauge == Gauge.PRECISION_TACHOMETER
                        ? AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, axis)
                        : AllBlocks.FLUID_PIPE.get().getAxisState(axis);
                level.setBlockAndUpdate(center, host);
                var block = BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse(Gauge.ID + ":" + gauge.path));
                for (var face : Direction.values()) {
                    var pos = center.relative(face);
                    var state = block.getStateForPlacement(new DirectionalPlaceContext(level, pos,
                            face.getOpposite(), new ItemStack(block), face));
                    if (axis == face.getAxis()) {
                        helper.assertTrue(state == null, "Host end cap accepted on " + face);
                        continue;
                    }
                    helper.assertTrue(state != null && state.getValue(ProbeBlock.FACING) == face
                            && state.getValue(GaugeMount.CLAMP).name().equals(axis.name()),
                            "Incorrect collar on " + gauge + " " + axis + " facing " + face);
                    level.setBlockAndUpdate(pos, state);
                    helper.assertTrue(level.getBlockState(center).equals(host), "Native connections changed");
                    level.removeBlock(pos, false);
                }
                level.removeBlock(center, false);
            }
        }
        helper.succeed();
    }

    static void beltCrossing(GameTestHelper helper) {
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
        var meter = BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse(
                Gauge.ID + ":" + Gauge.BELT_THROUGHPUT_METER.path));
        helper.assertTrue(meter.getStateForPlacement(new DirectionalPlaceContext(level, pos.above(),
                Direction.DOWN, new ItemStack(meter), Direction.UP)) == null, "Never block the cargo path");
        var mounted = meter.getStateForPlacement(new DirectionalPlaceContext(level, pos.north(),
                Direction.SOUTH, new ItemStack(meter), Direction.NORTH));
        helper.assertTrue(mounted != null && mounted.getValue(GaugeMount.CLAMP) == GaugeMount.Clamp.X,
                "Belt fork must fit transverse to the moving belt");
        level.setBlockAndUpdate(pos.north(), mounted);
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
            var probe = (ProbeBlockEntity) level.getBlockEntity(pos.north());
            helper.assertTrue(probe != null && probe.reading().available() && probe.reading().value().intValueExact() == 13,
                    "The mounted sensor must register the passing stack");
            helper.assertTrue(rate.available() && rate.value().intValueExact() == 13,
                    "Expected one stack of thirteen across the midpoint, got " + rate);
            var motor = (CreativeMotorBlockEntity) level.getBlockEntity(pos.west().north());
            var controller = segment.getControllerBE();
            float forward = controller.getDirectionAwareBeltMovementSpeed();
            motor.generatedSpeed.setValue(-motor.generatedSpeed.getValue());
            helper.runAfterDelay(42, () -> {
                float reverse = controller.getDirectionAwareBeltMovementSpeed();
                helper.assertTrue(forward * reverse < 0, "Belt failed to reverse");
                var stack = new TransportedItemStack(new ItemStack(Items.COPPER_INGOT, 7));
                stack.beltPosition = 1.5f - reverse * 3;
                controller.getInventory().addItem(stack);
            });
            helper.runAfterDelay(58, () -> {
                var reversed = probe.reading();
                helper.assertTrue(reversed.available() && reversed.value().intValueExact() == 7,
                        "Expected seven reverse crossings after the first stack expired, got " + reversed);
                helper.succeed();
            });
        });
    }
}

package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.content.contraptions.base.KineticTileEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import com.simibubi.create.content.contraptions.fluids.tank.FluidTankTileEntity;
import com.simibubi.create.content.contraptions.fluids.PumpTileEntity;
import com.simibubi.create.content.contraptions.relays.belt.BeltBlock;
import com.simibubi.create.content.contraptions.relays.belt.BeltPart;
import com.simibubi.create.content.contraptions.relays.belt.BeltTileEntity;
import com.simibubi.create.content.contraptions.relays.belt.transport.TransportedItemStack;
import net.minecraft.tileentity.FurnaceTileEntity;
import com.simibubi.create.content.contraptions.components.flywheel.engine.EngineBlock;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import net.minecraftforge.registries.ForgeRegistries;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllEntityTypes;
import com.simibubi.create.content.contraptions.components.millstone.MillstoneTileEntity;
import com.simibubi.create.content.contraptions.processing.BasinTileEntity;
import com.simibubi.create.foundation.tileEntity.behaviour.scrollvalue.ScrollValueBehaviour;
import com.simibubi.create.content.contraptions.components.actors.PortableItemInterfaceTileEntity;
import com.simibubi.create.content.contraptions.components.structureMovement.bearing.BearingContraption;
import com.simibubi.create.content.contraptions.components.structureMovement.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.components.structureMovement.Contraption.ContraptionInvWrapper;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

@Mod.EventBusSubscriber(modid = Gauge.ID)
public final class KineticSmoke {
    private static int age;
    private static BlockPos shaft;
    static volatile boolean passed;
    private static ItemEntity workpiece;
    private static boolean sawCycle;
    private static boolean sawIdle;
    private static boolean milled;
    private static boolean mixed;
    private static int volume;
    private static BlockPos outlet;

    private static void motor(ServerWorld level, BlockPos pos) {
        level.setBlockAndUpdate(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
        ((KineticTileEntity) level.getBlockEntity(pos)).getBehaviour(ScrollValueBehaviour.TYPE).setValue(128);
    }

    private static boolean completed(ServerWorld level, BlockPos pos, boolean observed) {
        ProbeBlockEntity meter = (ProbeBlockEntity) level.getBlockEntity(pos.north());
        if (!meter.reading().available()) return observed;
        int rate = meter.reading().value().intValueExact();
        check(rate == 0 || rate == 1, "Duplicated processing event");
        return observed || rate == 1;
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !Boolean.getBoolean("machinometry_create.smoke") || passed) return;
        ServerWorld level = ServerLifecycleHooks.getCurrentServer().overworld();
        if (level == null || (!level.getServer().isDedicatedServer() && level.players().isEmpty())) return;
        if (shaft == null) shaft = level.getSharedSpawnPos().offset(3, 4, 0);
        BlockPos press = shaft.east();
        BlockPos engine = shaft.south(5);
        BlockPos dock = shaft.west(4);
        BlockPos mixer = shaft.north(5);
        BlockPos mill = mixer.west(3);
        BlockPos belt = shaft.east(4).north(4);
        BlockPos pump = shaft.east(5).south(3);
        if (++age == 1) {
            BlockState span = AllBlocks.BELT.getDefaultState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
            level.setBlockAndUpdate(belt.west(), span.setValue(BeltBlock.PART, BeltPart.START));
            level.setBlockAndUpdate(belt, span.setValue(BeltBlock.PART, BeltPart.MIDDLE));
            level.setBlockAndUpdate(belt.east(), span.setValue(BeltBlock.PART, BeltPart.END));
            BeltBlock.initBelt(level, belt);
            level.setBlockAndUpdate(belt.west().north(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.SOUTH));
            level.setBlockAndUpdate(belt.north(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Gauge.ID, "belt_throughput_meter")).defaultBlockState());
            level.setBlockAndUpdate(pump.west(), AllBlocks.FLUID_TANK.getDefaultState());
            level.setBlockAndUpdate(pump.east(), AllBlocks.FLUID_TANK.getDefaultState());
            level.setBlockAndUpdate(pump, AllBlocks.MECHANICAL_PUMP.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.EAST));
            level.setBlockAndUpdate(pump.south(), AllBlocks.COGWHEEL.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            level.setBlockAndUpdate(pump.south().west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.EAST));
            level.setBlockAndUpdate(pump.north(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Gauge.ID, "pump_flow_meter")).defaultBlockState());
            motor(level, mill.below());
            level.setBlockAndUpdate(mill, AllBlocks.MILLSTONE.getDefaultState());
            motor(level, mixer.east().below());
            level.setBlockAndUpdate(mixer.east(), AllBlocks.COGWHEEL.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
            level.setBlockAndUpdate(mixer.below(2), AllBlocks.BASIN.getDefaultState());
            level.setBlockAndUpdate(mixer, AllBlocks.MECHANICAL_MIXER.getDefaultState());
            for (BlockPos machine : new BlockPos[]{mill, mixer})
                level.setBlockAndUpdate(machine.north(), ForgeRegistries.BLOCKS.getValue(
                        new ResourceLocation(Gauge.ID, "mechanical_processing_meter")).defaultBlockState());
            level.setBlockAndUpdate(dock, ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("create:portable_storage_interface")).defaultBlockState());
            level.setBlockAndUpdate(dock.north(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Gauge.ID, "railway_cargo_meter")).defaultBlockState());
            level.setBlockAndUpdate(engine.west(), Blocks.FURNACE.defaultBlockState());
            FurnaceTileEntity furnace = (FurnaceTileEntity) level.getBlockEntity(engine.west());
            furnace.setItem(0, new ItemStack(Items.IRON_ORE, 3));
            furnace.setItem(1, new ItemStack(Items.COAL));
            level.setBlockAndUpdate(engine, ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("create:furnace_engine")).defaultBlockState()
                    .setValue(EngineBlock.FACING, Direction.EAST));
            level.setBlockAndUpdate(engine.east(2), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("create:flywheel")).defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
            level.setBlockAndUpdate(engine.north(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Gauge.ID, "generator_output_meter")).defaultBlockState());
            level.setBlockAndUpdate(shaft.west(), AllBlocks.MECHANICAL_BEARING.getDefaultState());
            check(level.getBlockEntity(shaft.west()) != null
                    && !Gauge.GENERATOR_OUTPUT_METER.accepts(level, level.getBlockEntity(shaft.west())),
                    "Ordinary bearing accepted as a generator");
            level.setBlockAndUpdate(shaft.west(), AllBlocks.WINDMILL_BEARING.getDefaultState());
            check(Gauge.GENERATOR_OUTPUT_METER.accepts(level, level.getBlockEntity(shaft.west())),
                    "Idle windmill bearing rejected as a generator");
            level.setBlockAndUpdate(shaft.west(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("create:creative_motor")).defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.EAST));
            level.setBlockAndUpdate(shaft, ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("create:shaft")).defaultBlockState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            level.setBlockAndUpdate(shaft.north(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Gauge.ID, "precision_tachometer")).defaultBlockState());
            level.setBlockAndUpdate(shaft.south(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Gauge.ID, "stress_load_gauge")).defaultBlockState()
                    .setValue(ProbeBlock.FACING, Direction.SOUTH));
            level.setBlockAndUpdate(press, ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation("create:mechanical_press")).defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            level.setBlockAndUpdate(press.north(), ForgeRegistries.BLOCKS.getValue(
                    new ResourceLocation(Gauge.ID, "mechanical_processing_meter")).defaultBlockState());
            level.setBlockAndUpdate(press.below(2), Blocks.STONE.defaultBlockState());
        } else if (age == 26) {
            check(Gauge.GENERATOR_OUTPUT_METER.accepts(level, level.getBlockEntity(shaft.west()))
                    && Gauge.GENERATOR_OUTPUT_METER.accepts(level, level.getBlockEntity(engine))
                    && !Gauge.GENERATOR_OUTPUT_METER.accepts(level, level.getBlockEntity(shaft))
                    && !Gauge.GENERATOR_OUTPUT_METER.accepts(level, level.getBlockEntity(press)),
                    "Generator link target mismatch");
            // Create 0.3.2g reverses suction when the motor turns the other
            // way. The meshing cog reverses rotation before it reaches the pump.
            PumpTileEntity driven = (PumpTileEntity) level.getBlockEntity(pump);
            check(driven.getSpeed() != 0, "Mechanical pump did not start");
            Direction intake = driven.isPullingOnSide(true) ? Direction.EAST : Direction.WEST;
            outlet = pump.relative(intake.getOpposite());
            int filled = ((FluidTankTileEntity) level.getBlockEntity(pump.relative(intake))).getTankInventory()
                    .fill(new FluidStack(Fluids.WATER, 7000), IFluidHandler.FluidAction.EXECUTE);
            check(filled == 7000, "Intake tank refused water");
            ((MillstoneTileEntity) level.getBlockEntity(mill)).inputInv.setStackInSlot(0, new ItemStack(Items.WHEAT));
            BasinTileEntity basin = (BasinTileEntity) level.getBlockEntity(mixer.below(2));
            basin.getInputInventory().setStackInSlot(0, new ItemStack(Items.RED_DYE));
            basin.getInputInventory().setStackInSlot(1, new ItemStack(Items.YELLOW_DYE));
            basin.notifyChangeOfContents();
            BearingContraption cargo = new BearingContraption(false, Direction.UP);
            cargo.entity = new ControlledContraptionEntity(AllEntityTypes.CONTROLLED_CONTRAPTION.get(), level);
            cargo.inventory = new ContraptionInvWrapper(new ItemStackHandler(1));
            ((PortableItemInterfaceTileEntity) level.getBlockEntity(dock)).startTransferringTo(cargo, 1);
        } else if (age == 40) {
            BeltTileEntity controller = ((BeltTileEntity) level.getBlockEntity(belt)).getControllerTE();
            float beltSpeed = controller.getDirectionAwareBeltMovementSpeed();
            check(beltSpeed != 0 && level.getBlockState(belt.north()).getValue(GaugeMount.CLAMP) == GaugeMount.Clamp.X,
                    "Missing belt drive or saddle");
            TransportedItemStack stack = new TransportedItemStack(new ItemStack(Items.IRON_INGOT, 7));
            stack.beltPosition = 1.5f - beltSpeed * 3;
            controller.getInventory().addItem(stack);
            IItemHandler handler = level.getBlockEntity(dock).getCapability(
                    CapabilityItemHandler.ITEM_HANDLER_CAPABILITY).orElseThrow(AssertionError::new);
            ItemStack parcel = new ItemStack(Items.IRON_INGOT, 42);
            check(handler.insertItem(0, parcel.copy(), true).isEmpty(), "Dock simulation failed");
            check(handler.insertItem(0, parcel.copy(), false).isEmpty(), "Dock rejected first load");
            check(handler.insertItem(0, parcel.copy(), false).getCount() == 20, "Dock partial insertion failed");
            check(handler.insertItem(0, parcel.copy(), false).getCount() == 42, "Full dock accepted items");
            check(handler.extractItem(0, 7, true).getCount() == 7, "Dock simulated extraction failed");
            check(handler.extractItem(0, 7, false).getCount() == 7, "Dock unloading failed");
            check(handler.getStackInSlot(0).getCount() == 57, "Dock final inventory mismatch");
            KineticTileEntity rotating = (KineticTileEntity) level.getBlockEntity(shaft);
            ProbeBlockEntity speed = (ProbeBlockEntity) level.getBlockEntity(shaft.north());
            ProbeBlockEntity load = (ProbeBlockEntity) level.getBlockEntity(shaft.south());
            check(Math.abs(rotating.getSpeed()) == 16, "Shaft did not start");
            check(speed.reading().available() && speed.reading().value().floatValue() == rotating.getSpeed(), "Bad RPM");
            check(load.reading().available() && load.reading().capacity().signum() > 0, "Missing network capacity");
            check(load.reading().value().signum() > 0, "Press did not draw stress");
            workpiece = new ItemEntity(level, press.getX() + .5, press.getY() - 1, press.getZ() + .5,
                    new ItemStack(Items.IRON_INGOT));
            workpiece.setDeltaMovement(0, 0, 0);
            workpiece.setNeverPickUp();
            level.addFreshEntity(workpiece);
        } else if (age == 55 || age == 75) {
            ProbeBlockEntity counter = (ProbeBlockEntity) level.getBlockEntity(belt.north());
            check(counter.reading().available() && counter.reading().value().intValueExact() == (age == 55 ? 7 : 0),
                    "Belt throughput at " + age + " ticks: " + counter.reading());
            ProbeBlockEntity meter = (ProbeBlockEntity) level.getBlockEntity(dock.north());
            check(meter.reading().available() && meter.reading().value().intValueExact() == (age == 55 ? 3 : 0),
                    "Wrong committed operation count at " + age + " ticks");
        } else if (age > 40 && age < 230) {
            if (age == 105 || age == 125) {
                int amount = ((FluidTankTileEntity) level.getBlockEntity(outlet)).getTankInventory().getFluidAmount();
                if (age == 105) volume = amount;
                else {
                    ProbeBlockEntity flow = (ProbeBlockEntity) level.getBlockEntity(pump.north());
                    check(amount > volume && flow.reading().available()
                            && flow.reading().value().intValueExact() == amount - volume,
                            "Expected " + (amount - volume) + " mB/s from driven pump, got " + flow.reading());
                }
            }
            milled = completed(level, mill, milled);
            mixed = completed(level, mixer, mixed);
            ProbeBlockEntity rate = (ProbeBlockEntity) level.getBlockEntity(press.north());
            if (rate.reading().available()) {
                int value = rate.reading().value().intValueExact();
                check(value == 0 || value == 1, "Duplicated press cycle");
                if (value == 1) sawCycle = true;
                if (sawCycle && value == 0) sawIdle = true;
            }
        } else if (age == 230) {
            check(milled && !((MillstoneTileEntity) level.getBlockEntity(mill)).outputInv.getStackInSlot(0)
                    .isEmpty(), "Millstone output or cycle missing");
            ItemStack dye = ((BasinTileEntity) level.getBlockEntity(mixer.below(2))).getOutputInventory().getStackInSlot(0);
            check(mixed && dye.getItem() == Items.ORANGE_DYE && dye.getCount() == 2, "Mixer output or cycle missing");
            ProbeBlockEntity output = (ProbeBlockEntity) level.getBlockEntity(engine.north());
            check(output.reading().available() && output.reading().value().signum() > 0,
                    "Furnace engine has no measured generator output");
            check(output.reading().value().compareTo(Gauge.GENERATOR_OUTPUT_METER.sample(level,
                    level.getBlockEntity(engine.east(2))).value()) == 0, "Generator differs from linked wheel");
            level.setBlockAndUpdate(engine.east(2), Blocks.AIR.defaultBlockState());
            check(workpiece.getItem().getItem() == ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation("create:iron_sheet")), "Missing iron sheet");
            check(sawCycle && sawIdle, "Failed to observe cycle and return to idle");
            level.setBlockAndUpdate(shaft.west(), Blocks.AIR.defaultBlockState());
        } else if (age == 250) {
            ProbeBlockEntity speed = (ProbeBlockEntity) level.getBlockEntity(shaft.north());
            check(speed.reading().available() && speed.reading().value().signum() == 0, "Stopped shaft lost zero RPM");
            level.setBlockAndUpdate(shaft, Blocks.AIR.defaultBlockState());
        } else if (age == 270) {
            check(!((ProbeBlockEntity) level.getBlockEntity(shaft.north())).reading().available(), "Stale shaft");
            check(!((ProbeBlockEntity) level.getBlockEntity(engine.north())).reading().available(), "Detached wheel");
            System.out.println("MACHINOMETRY_CREATE_1165_KINETICS_PASS");
            passed = true;
            if (level.getServer().isDedicatedServer()) level.getServer().halt(false);
        }
    }
}

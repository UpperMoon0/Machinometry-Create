package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.content.contraptions.base.KineticTileEntity;
import net.minecraft.block.Blocks;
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

@Mod.EventBusSubscriber(modid = Gauge.ID)
public final class KineticSmoke {
    private static int age;
    private static BlockPos shaft;
    static volatile boolean passed;
    private static ItemEntity workpiece;
    private static boolean sawCycle;
    private static boolean sawIdle;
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
        if (++age == 1) {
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
        } else if (age == 40) {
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
        } else if (age > 40 && age < 230) {
            ProbeBlockEntity rate = (ProbeBlockEntity) level.getBlockEntity(press.north());
            if (rate.reading().available()) {
                int value = rate.reading().value().intValueExact();
                check(value == 0 || value == 1, "Duplicated press cycle");
                if (value == 1) sawCycle = true;
                if (sawCycle && value == 0) sawIdle = true;
            }
        } else if (age == 230) {
            ProbeBlockEntity output = (ProbeBlockEntity) level.getBlockEntity(engine.north());
            check(output.reading().available() && output.reading().value().signum() > 0,
                    "Furnace engine has no measured generator output");
            check(output.reading().value().compareTo(Gauge.GENERATOR_OUTPUT_METER.sample(level,
                    level.getBlockEntity(engine.east(2))).value()) == 0, "Generator differs from linked wheel");
            level.setBlockAndUpdate(engine.east(2), Blocks.AIR.defaultBlockState());
            check(workpiece.getItem().getItem() == ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation("create:iron_sheet")), "Missing iron sheet");
            check(sawCycle && sawIdle, "Failed to observe cycle and return to idle");
            level.setBlockAndUpdate(shaft, Blocks.AIR.defaultBlockState());
        } else if (age == 260) {
            check(!((ProbeBlockEntity) level.getBlockEntity(shaft.north())).reading().available(), "Stale shaft");
            check(!((ProbeBlockEntity) level.getBlockEntity(engine.north())).reading().available(), "Detached wheel");
            System.out.println("MACHINOMETRY_CREATE_1165_KINETICS_PASS");
            passed = true;
            if (level.getServer().isDedicatedServer()) level.getServer().halt(false);
        }
    }
}

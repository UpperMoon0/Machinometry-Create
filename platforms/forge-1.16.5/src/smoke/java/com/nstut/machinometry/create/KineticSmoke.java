package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.content.contraptions.base.KineticTileEntity;
import net.minecraft.block.Blocks;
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
    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !Boolean.getBoolean("machinometry_create.smoke") || passed) return;
        ServerWorld level = ServerLifecycleHooks.getCurrentServer().overworld();
        if (level == null || (!level.getServer().isDedicatedServer() && level.players().isEmpty())) return;
        if (shaft == null) shaft = level.getSharedSpawnPos().offset(3, 4, 0);
        if (++age == 1) {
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
        } else if (age == 40) {
            KineticTileEntity rotating = (KineticTileEntity) level.getBlockEntity(shaft);
            ProbeBlockEntity speed = (ProbeBlockEntity) level.getBlockEntity(shaft.north());
            ProbeBlockEntity load = (ProbeBlockEntity) level.getBlockEntity(shaft.south());
            check(Math.abs(rotating.getSpeed()) == 16, "Shaft did not start");
            check(speed.reading().available() && speed.reading().value().floatValue() == rotating.getSpeed(), "Bad RPM");
            check(load.reading().available() && load.reading().capacity().signum() > 0, "Missing network capacity");
            level.setBlockAndUpdate(shaft, Blocks.AIR.defaultBlockState());
        } else if (age == 70) {
            check(!((ProbeBlockEntity) level.getBlockEntity(shaft.north())).reading().available(), "Stale shaft");
            System.out.println("MACHINOMETRY_CREATE_1165_KINETICS_PASS");
            passed = true;
            if (level.getServer().isDedicatedServer()) level.getServer().halt(false);
        }
    }
}

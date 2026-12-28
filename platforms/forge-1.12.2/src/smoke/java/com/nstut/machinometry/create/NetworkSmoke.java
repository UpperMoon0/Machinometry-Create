package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.melonstudios.createlegacy.tileentity.TileEntityMillstone;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

@Mod.EventBusSubscriber(modid = Dial.MOD)
public final class NetworkSmoke {
    private static int age;
    private static BlockPos logger;
    static volatile boolean passed;

    private static void install(WorldServer world, BlockPos pos, String id, int meta) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
        world.setBlockState(pos, block.getStateFromMeta(meta));
    }

    private static void assertReading(WorldServer world, BlockPos pos, int expected) {
        ProbeBlockEntity gauge = (ProbeBlockEntity) world.getTileEntity(pos);
        if (!gauge.reading().available() || Math.abs(gauge.reading().value().intValueExact()) != expected)
            throw new AssertionError(pos + " expected " + expected + " got " + gauge.display().getUnformattedText());
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || passed || !Boolean.getBoolean("machinometry_create.smoke")) return;
        WorldServer world = FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(0);
        if (world == null || world.playerEntities.isEmpty()) return;
        if (logger == null) logger = world.getSpawnPoint().add(3, 4, 0);
        BlockPos belt = logger.south(4);
        BlockPos mill = logger.north(4);
        if (++age == 1) {
            install(world, mill.down(), "create:creative_motor", 1);
            install(world, mill, "create:millstone", 0);
            install(world, mill.north(), "machinometry_create:mechanical_processing_meter", 2);
            install(world, belt.north(), "create:creative_motor", 3);
            install(world, belt, "create:belt_legacy", 2);
            install(world, belt.south(), "machinometry_create:belt_throughput_meter", 3);
            install(world, logger.west(), "create:creative_motor", 5);
            install(world, logger, "create:network_inspector", 2);
            install(world, logger.east(), "create:press", 0);
            install(world, logger.north(), "machinometry_create:stress_load_gauge", 2);
            install(world, logger.east().north(), "machinometry_create:precision_tachometer", 2);
            install(world, logger.west().north(), "machinometry_create:generator_output_meter", 2);
            install(world, logger.west().south(), "machinometry_create:network_activity_gauge", 3);
        } else if (age == 32) {
            assertReading(world, belt.south(), 0);
            assertReading(world, mill.north(), 0);
            ((TileEntityMillstone) world.getTileEntity(mill)).setInventorySlotContents(0, new ItemStack(Blocks.YELLOW_FLOWER));
            EntityItem stack = new EntityItem(world, belt.getX() + .8, belt.getY() + .875,
                    belt.getZ() + .5, new ItemStack(Items.IRON_INGOT, 7));
            stack.motionX = stack.motionY = stack.motionZ = 0;
            stack.setInfinitePickupDelay();
            world.spawnEntity(stack);
        } else if (age == 45) {
            assertReading(world, mill.north(), 1);
            ItemStack product = ((TileEntityMillstone) world.getTileEntity(mill)).getStackInSlot(1);
            if (product.getItem() != Items.DYE || product.getMetadata() != 11)
                throw new AssertionError("Millstone failed to produce dandelion yellow");
            assertReading(world, belt.south(), 7);
            assertReading(world, logger.north(), 16 * 64);
            assertReading(world, logger.east().north(), 64);
            assertReading(world, logger.west().north(), 32767 * 64);
            assertReading(world, logger.west().south(), 3);
            world.setBlockToAir(logger);
        } else if (age == 75) {
            assertReading(world, belt.south(), 0);
            assertReading(world, mill.north(), 0);
            ProbeBlockEntity probe = (ProbeBlockEntity) world.getTileEntity(logger.north());
            if (probe.reading().available()) throw new AssertionError("Stale stressometer");
            assertReading(world, logger.west().south(), 1);
            System.out.println("MACHINOMETRY_CREATE_1122_PASS");
            passed = true;
        }
    }
}

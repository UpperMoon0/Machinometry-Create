package com.nstut.machinometry.create;

import com.mojang.logging.LogUtils;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Arrays;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Keep the moving baseline identical. Establish 40 motor networks and add gauges in phases. */
@GameTestHolder(Gauge.ID)
@PrefixGameTestTemplate(false)
public final class FactoryGameTest {
    @GameTest(batch = "machinometry_factory", template = "factory", timeoutTicks = 750)
    public static void instrumentRows(GameTestHelper helper) {
        var level = helper.getLevel();
        var start = helper.absolutePos(new BlockPos(1, 1, 1));
        var shaft = AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        var motor = AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST);
        var sensor = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(
                Gauge.ID, Gauge.PRECISION_TACHOMETER.path)).defaultBlockState().setValue(ProbeBlock.FACING, Direction.UP);
        for (int row = 0; row < 40; row++) {
            for (int column = 1; column <= 25; column++)
                level.setBlockAndUpdate(start.offset(column, 0, row), shaft);
            level.setBlockAndUpdate(start.south(row), motor);
        }
        int[] sizes = {0, 10, 100, 1000};
        for (int i = 0; i < sizes.length; i++) {
            int count = sizes[i], previous = i == 0 ? 0 : sizes[i - 1];
            long delay = 40 + 160L * i;
            helper.runAfterDelay(delay, () -> {
                for (int n = previous; n < count; n++)
                    level.setBlockAndUpdate(start.offset(1 + n % 25, 1, n / 25), sensor);
            });
            // The 100-tick ring excludes placement and at least 40 ticks of settling.
            helper.runAfterDelay(delay + 145, () -> {
                var times = level.getServer().getTickTimesNanos().clone();
                Arrays.sort(times);
                var runtime = Runtime.getRuntime();
                LogUtils.getLogger().info("Create factory probes={} mean_ns={} p95_ns={} heap_used_bytes={}",
                        count, Arrays.stream(times).average().orElseThrow(), times[94],
                        runtime.totalMemory() - runtime.freeMemory());
                for (int n = 0; n < count; n++) {
                    var position = start.offset(1 + n % 25, 1, n / 25);
                    helper.assertTrue(level.getBlockEntity(position) instanceof ProbeBlockEntity entity
                                    && entity.reading().available() && entity.reading().value().intValueExact() == 16,
                            "Inactive tachometer at " + position);
                }
                if (count == 1000) helper.succeed();
            });
        }
    }
}

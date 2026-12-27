package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.AllBlocks;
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
}

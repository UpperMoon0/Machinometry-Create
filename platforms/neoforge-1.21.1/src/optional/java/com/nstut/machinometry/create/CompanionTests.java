package com.nstut.machinometry.create;

import com.createtiers.api.IAttachedTierBlockEntity;
import com.createtiers.api.Tier;
import com.createtiers.api.TierRegistry;
import com.createtiers.api.TierUpgradeRegistry;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.steampn.createhorsepower.blocks.crank.AbstractHorseCrankBlockEntity;
import net.steampn.createhorsepower.blocks.crank.HorseCrankEngine;
import net.steampn.createhorsepower.content.stats.WorkerResolver;
import net.steampn.createhorsepower.registry.BlockRegister;

/** Only present in an opt-in NeoForge test installation with both companion jars. */
@GameTestHolder(Gauge.ID)
@PrefixGameTestTemplate(false)
public final class CompanionTests {
    private static ProbeBlockEntity meter(GameTestHelper helper, BlockPos machine, Gauge gauge) {
        var level = helper.getLevel();
        var pos = machine.north();
        var id = ResourceLocation.fromNamespaceAndPath(Gauge.ID, gauge.path);
        level.setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.get(id).defaultBlockState()
                .setValue(ProbeBlock.FACING, Direction.NORTH));
        return (ProbeBlockEntity) level.getBlockEntity(pos);
    }

    @GameTest(batch = "companions", template = "factory", timeoutTicks = 160)
    public static void horseCrank(GameTestHelper helper) {
        var level = helper.getLevel();
        var center = helper.absolutePos(new BlockPos(8, 2, 8));
        for (var offset : HorseCrankEngine.generateOffsetsForRadius(HorseCrankEngine.DEFAULT_RADIUS)) {
            var path = center.offset(offset);
            level.setBlockAndUpdate(path.below(), Blocks.BEDROCK.defaultBlockState());
            level.setBlockAndUpdate(path, Blocks.COBBLESTONE.defaultBlockState());
        }
        level.setBlockAndUpdate(center.below(), AllBlocks.SHAFT.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        level.setBlockAndUpdate(center, BlockRegister.HORSE_CRANK.get().defaultBlockState());
        var crank = (AbstractHorseCrankBlockEntity) level.getBlockEntity(center);
        var output = meter(helper, center, Gauge.GENERATOR_OUTPUT_METER);
        helper.runAfterDelay(10, () -> {
            var horse = helper.spawn(EntityType.HORSE, new BlockPos(11, 2, 8));
            horse.setLeashedTo(LeashFenceKnotEntity.getOrCreateKnot(level, center), false);
            var worker = WorkerResolver.resolve(horse);
            helper.assertTrue(worker.isValid(), "Horse was not eligible to work");
            crank.engine().attachWorker(horse, worker);
        });
        helper.succeedWhen(() -> {
            double generation = Math.abs(crank.getGeneratedSpeed()) * crank.calculateAddedStressCapacity();
            helper.assertTrue(crank.engine().isWorking() && generation > 0, "Horse not generating");
            helper.assertTrue(output.reading().available()
                    && Math.abs(output.reading().value().doubleValue() - generation) < 0.01,
                    "Crank output meter disagrees with native generator");
        });
    }

    @GameTest(batch = "companions", template = "workbench", timeoutTicks = 100)
    public static void tierLimitedNetwork(GameTestHelper helper) {
        var level = helper.getLevel();
        var shaft = helper.absolutePos(new BlockPos(2, 1, 2));
        var id = ResourceLocation.fromNamespaceAndPath(Gauge.ID, "test_limit");
        // Register a test-only shaft upgrade before connecting a real motor.
        TierRegistry.unfreeze();
        TierUpgradeRegistry.unfreeze();
        try {
            TierRegistry.register(id, new Tier("test_limit", 128, 512));
            TierUpgradeRegistry.register(BuiltInRegistries.ITEM.getKey(AllBlocks.SHAFT.get().asItem()), id, false);
        } finally {
            TierUpgradeRegistry.freeze();
            TierRegistry.freeze();
        }
        level.setBlockAndUpdate(shaft, AllBlocks.SHAFT.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        var attachment = (IAttachedTierBlockEntity) level.getBlockEntity(shaft);
        attachment.setAttachedTier(TierRegistry.get(id));
        level.setBlockAndUpdate(shaft.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        var demand = meter(helper, shaft, Gauge.STRESS_LOAD_GAUGE);
        var generator = meter(helper, shaft.west(), Gauge.GENERATOR_OUTPUT_METER);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(demand.reading().available() && demand.reading().capacity().intValueExact() == 512,
                    "Missing tier cap");
            helper.assertTrue(generator.reading().available() && generator.reading().value().doubleValue() > 512,
                    "Individual source incorrectly capped");
            attachment.clearAttachedTier();
        });
        helper.runAfterDelay(65, () -> {
            helper.assertTrue(demand.reading().available() && demand.reading().capacity().doubleValue() > 512,
                    "Stale tier cap");
            helper.succeed();
        });
    }
}

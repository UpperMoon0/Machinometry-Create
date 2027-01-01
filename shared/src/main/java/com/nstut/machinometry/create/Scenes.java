package com.nstut.machinometry.create;

import com.simibubi.create.AllBlocks;
import java.util.Map;
import net.createmod.catnip.math.Pointing;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.nstut.machinometry.api.Reading;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/** Loaded only by the client entrypoint. */
public final class Scenes implements PonderPlugin {
    public static void register() {
        PonderIndex.addPlugin(new Scenes());
    }

    @Override public String getModId() {
        return Gauge.ID;
    }

    @Override public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        scene(helper, Gauge.PRECISION_TACHOMETER, 64, -128, 0);
        scene(helper, Gauge.STRESS_LOAD_GAUGE, 512, 1536, 2048);
        scene(helper, Gauge.STRESS_CAPACITY_GAUGE, 1536, 512, 2048);
        scene(helper, Gauge.KINETIC_LOAD_METER, 512, 1024, 0);
        scene(helper, Gauge.OVERSTRESS_INDICATOR, 0, 1, 0);
        scene(helper, Gauge.GENERATOR_OUTPUT_METER, 2048, 4096, 0);
        scene(helper, Gauge.NETWORK_ACTIVITY_GAUGE, 5, 0, 0);
        scene(helper, Gauge.BELT_THROUGHPUT_METER, 8, 32, 0);
        scene(helper, Gauge.PRESS_CYCLE_GAUGE, 0, 120, 0);
        scene(helper, Gauge.MECHANICAL_PROCESSING_METER, 0, 1, 0);
        scene(helper, Gauge.PUMP_FLOW_METER, 250 * MachinometryCreate.UNITS, 1000 * MachinometryCreate.UNITS, 0);
        scene(helper, Gauge.PUMP_PRESSURE_GAUGE, 64, 128, 0);
        scene(helper, Gauge.FLUID_TANK_GAUGE, 2000 * MachinometryCreate.UNITS, 6000 * MachinometryCreate.UNITS, 8000 * MachinometryCreate.UNITS);
        scene(helper, Gauge.BOILER_WATER_GAUGE, 5 * MachinometryCreate.UNITS, 10 * MachinometryCreate.UNITS, 0);
        scene(helper, Gauge.BOILER_HEAT_GAUGE, 1, 4, 0);
        scene(helper, Gauge.BOILER_LEVEL_GAUGE, 0, 1, 0);
        scene(helper, Gauge.ENGINE_EFFICIENCY_METER, 0, 100, 0);
        scene(helper, Gauge.FACTORY_STATUS_GAUGE, 1, 3, 4);
        scene(helper, Gauge.STOCK_LINK_INDICATOR, 3, 0, 4);
        scene(helper, Gauge.PACKAGE_LOGISTICS_METER, 0, 1, 0);
        scene(helper, Gauge.RAILWAY_CARGO_METER, 0, 3, 0);
        scene(helper, Gauge.MACHINE_UPTIME_METER, 100, 50, 0);
    }

    // Early 0.1.0 candidates only accepted the client NBT representation.
    private static final boolean DIRECT_READING = supportsDirectReading();

    private static boolean supportsDirectReading() {
        try {
            ProbeBlockEntity.class.getMethod("setPonderReading", Reading.class);
            return true;
        } catch (NoSuchMethodException olderFoundation) {
            return false;
        }
    }

    private static void reading(CreateSceneBuilder scene, BlockPos dial, Selection selection, Reading example) {
        if (!DIRECT_READING) {
            // Reset interpolation before applying a value on Ponder's paused clock.
            scene.world().modifyBlockEntityNBT(selection, ProbeBlockEntity.class, tag -> tag.putBoolean("Available", false));
            scene.world().modifyBlockEntityNBT(selection, ProbeBlockEntity.class, tag -> {
                tag.putBoolean("Available", true);
                tag.putString("Value", example.value().toPlainString());
                tag.putString("Capacity", example.capacity().toPlainString());
            });
            return;
        }
        scene.world().modifyBlockEntity(dial, ProbeBlockEntity.class,
                probe -> probe.setPonderReading(example));
    }

    private static void scene(PonderSceneRegistrationHelper<ResourceLocation> helper, Gauge gauge,
                              int initial, int next, int scale) {
        scene(helper, gauge, initial, next, scale, helper.asLocation(gauge.path));
        if (gauge == Gauge.FLUID_TANK_GAUGE)
            scene(helper, gauge, initial, next, scale, ResourceLocation.tryParse("machinometry:tank_gauge"));
    }

    private static void scene(PonderSceneRegistrationHelper<ResourceLocation> helper, Gauge gauge,
                              int initial, int next, int scale, ResourceLocation item) {
        helper.addStoryBoard(item, gauge.path, (builder, util) -> {
            var scene = new CreateSceneBuilder(builder);
            String key = Gauge.ID + ".ponder." + gauge.path + ".";
            Reading start = Reading.of(initial, scale);
            Reading end = Reading.of(next, scale);
            BlockPos probe = util.grid().at(3, 2, 2);
            var machine = util.select().fromTo(0, 1, 3, 6, 5, 6);
            var dial = util.select().position(3, 2, 2);
            scene.title(gauge.path, I18n.get(key + "header"));
            scene.configureBasePlate(0, 0, 7);
            scene.scaleSceneView(0.95f);
            scene.showBasePlate();
            scene.idle(8);
            scene.world().showSection(machine, Direction.DOWN);
            scene.world().setKineticSpeed(machine, 64);
            scene.idle(20);
            scene.world().showSection(dial, Direction.SOUTH);
            reading(scene, probe, dial, start);
            scene.idle(20);
            scene.overlay().showText(90).text(I18n.get(key + "text_1"))
                    .pointAt(util.vector().topOf(3, 2, 3));
            scene.idle(94);
            scene.overlay().showText(gauge == Gauge.MACHINE_UPTIME_METER ? 155 : 105).text(I18n.get(key + "text_2"))
                    .pointAt(util.vector().topOf(3, 2, 2));
            scene.idle(14);
            if (gauge == Gauge.PRECISION_TACHOMETER) {
                scene.world().setKineticSpeed(machine, -128);
                scene.effects().rotationDirectionIndicator(util.grid().at(4, 2, 3));
            } else if (gauge == Gauge.MACHINE_UPTIME_METER) {
                scene.world().setKineticSpeed(machine, 0);
                for (int seconds = 1; seconds <= 5; seconds++) {
                    scene.idle(20);
                    reading(scene, probe, dial, Reading.of(100 - seconds * 10));
                }
            } else if (gauge == Gauge.OVERSTRESS_INDICATOR || gauge == Gauge.NETWORK_ACTIVITY_GAUGE) {
                scene.world().setKineticSpeed(machine, 0);
            } else if (gauge == Gauge.GENERATOR_OUTPUT_METER || gauge == Gauge.KINETIC_LOAD_METER
                    || gauge == Gauge.PUMP_PRESSURE_GAUGE) {
                scene.world().setKineticSpeed(machine, 128);
            }
            reading(scene, probe, dial, end);
            if (gauge == Gauge.PRESS_CYCLE_GAUGE || gauge == Gauge.MECHANICAL_PROCESSING_METER) {
                scene.idle(90);
                reading(scene, probe, dial, start);
            }
            scene.idle(98);
            // The cog turns the west board tile. Meshed neighbours counter-rotate.
            var board = util.grid().at(2, 2, 2);
            var link = util.grid().at(3, 3, 2);
            var drive = util.select().fromTo(0, 1, 1, 0, 1, 2);
            var row = util.select().fromTo(0, 2, 2, 2, 2, 2);
            scene.world().showSection(drive, Direction.DOWN);
            scene.world().setKineticSpeed(drive, 32);
            scene.idle(12);
            scene.world().showSection(row, Direction.DOWN);
            scene.world().setKineticSpeed(row, -32);
            scene.world().setKineticSpeed(util.select().position(1, 2, 2), 32);
            scene.idle(20);
            scene.overlay().showText(110).text(I18n.get(key + "text_3"))
                    .attachKeyFrame().pointAt(util.vector().topOf(board));
            scene.idle(66);
            scene.overlay().showControls(util.vector().topOf(board), Pointing.DOWN, 40)
                    .withItem(AllBlocks.DISPLAY_LINK.asStack()).rightClick();
            scene.idle(50);
            scene.overlay().showText(95).text(I18n.get(key + "text_4"))
                    .pointAt(util.vector().topOf(3, 2, 2));
            scene.idle(36);
            scene.overlay().showControls(util.vector().topOf(3, 2, 2), Pointing.DOWN, 35)
                    .withItem(AllBlocks.DISPLAY_LINK.asStack()).rightClick();
            scene.idle(36);
            scene.world().showSection(util.select().position(link), Direction.DOWN);
            scene.idle(30);
            scene.overlay().showControls(util.vector().topOf(link), Pointing.DOWN, 35).rightClick();
            scene.idle(38);
            scene.overlay().showText(100).text(I18n.get(key + "text_5"))
                    .pointAt(util.vector().topOf(link));
            scene.idle(90);
            scene.effects().indicateSuccess(link);
            scene.world().flashDisplayLink(link);
            scene.world().setDisplayBoardText(board, 0, displayText(gauge, end));
            reading(scene, probe, dial, end);
            scene.idle(42);
            scene.overlay().showText(105).text(I18n.get(key + "text_6"))
                    .pointAt(util.vector().topOf(board));
            scene.idle(30);
            scene.world().setKineticSpeed(machine, 64);
            reading(scene, probe, dial, start);
            scene.world().flashDisplayLink(link);
            scene.world().setDisplayBoardText(board, 0, displayText(gauge, start));
            scene.idle(86);
            scene.markAsFinished();
        });
    }

    private static Component displayText(Gauge gauge, Reading example) {
        // A three-tile lesson board holds 13 characters. Keep the numeric
        // value and time base intact on Fabric, even for six-digit volumes.
        String unit = gauge.instrument.unit();
        return Component.literal(InstrumentDisplayText.fit(Map.of(
                "available", true, "valueExact", example.value().toPlainString(), "unit", unit), 13));
    }
}

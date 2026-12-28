package com.nstut.machinometry.create;

import net.minecraft.client.resources.I18n;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.foundation.ponder.PonderRegistrationHelper;
import com.simibubi.create.foundation.ponder.Selection;
import com.simibubi.create.foundation.ponder.SceneBuilder;
import net.minecraft.util.Direction;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Gauge.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Scenes {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(Scenes::register);
    }

    private static void register() {
        PonderRegistrationHelper helper = new PonderRegistrationHelper(Gauge.ID);
        scene(helper, Gauge.PRECISION_TACHOMETER, 64, -128, 0);
        scene(helper, Gauge.STRESS_LOAD_GAUGE, 512, 1536, 2048);
        scene(helper, Gauge.STRESS_CAPACITY_GAUGE, 1536, 512, 2048);
        scene(helper, Gauge.KINETIC_LOAD_METER, 512, 1024, 0);
        scene(helper, Gauge.OVERSTRESS_INDICATOR, 0, 1, 0);
        scene(helper, Gauge.GENERATOR_OUTPUT_METER, 2048, 4096, 0);
        scene(helper, Gauge.NETWORK_ACTIVITY_GAUGE, 5, 0, 0);
        scene(helper, Gauge.BELT_THROUGHPUT_METER, 8, 32, 0);
        scene(helper, Gauge.RAILWAY_CARGO_METER, 0, 3, 0);
        scene(helper, Gauge.PRESS_CYCLE_GAUGE, 0, 120, 0);
        scene(helper, Gauge.MECHANICAL_PROCESSING_METER, 0, 1, 0);
        scene(helper, Gauge.PUMP_FLOW_METER, 250, 1000, 0);
        scene(helper, Gauge.PUMP_PRESSURE_GAUGE, 64, 128, 0);
        scene(helper, Gauge.FLUID_TANK_GAUGE, 2000, 6000, 8000);
        scene(helper, Gauge.MACHINE_UPTIME_METER, 100, 50, 0);
    }

    private static void reading(SceneBuilder scene, Selection dials, String value, String capacity) {
        // Ponder pauses the world clock used by needle interpolation. Reset and
        // apply the full client reading in the same scene tick to snap to each step.
        scene.world.modifyTileNBT(dials, ProbeBlockEntity.class,
                tag -> tag.putBoolean("Available", false));
        scene.world.modifyTileNBT(dials, ProbeBlockEntity.class, tag -> {
            tag.putBoolean("Available", true);
            tag.putString("Value", value);
            tag.putString("Capacity", capacity);
        });
    }

    private static void scene(PonderRegistrationHelper helper, Gauge gauge,
                              int initial, int next, int scale) {
        helper.addStoryBoard(helper.asLocation(gauge.path), gauge.path, (scene, util) -> {
            String key = Gauge.ID + ".ponder." + gauge.path + ".";
            String start = Integer.toString(initial);
            String end = Integer.toString(next);
            String capacity = Integer.toString(scale);
            Selection machine = util.select.fromTo(0, 1, 3, 6, 5, 6);
            Selection dial = util.select.position(3, 2, 2);
            scene.title(gauge.path, I18n.get(key + "header"));
            scene.configureBasePlate(0, 0, 7);
            scene.scaleSceneView(0.95f);
            scene.showBasePlate();
            scene.idle(8);
            scene.world.showSection(machine, Direction.DOWN);
            scene.world.setKineticSpeed(machine, 64);
            scene.idle(20);
            scene.world.showSection(dial, Direction.SOUTH);
            reading(scene, dial, start, capacity);
            scene.idle(20);
            scene.overlay.showText(90).text(I18n.get(key + "text_1"))
                    .pointAt(util.vector.topOf(3, 2, 3));
            scene.idle(94);
            scene.overlay.showText(105).text(I18n.get(key + "text_2"))
                    .pointAt(util.vector.topOf(3, 2, 2));
            scene.idle(14);
            if (gauge == Gauge.PRECISION_TACHOMETER) {
                scene.world.setKineticSpeed(machine, -128);
                scene.effects.rotationDirectionIndicator(util.grid.at(4, 2, 3));
            } else if (gauge == Gauge.MACHINE_UPTIME_METER) {
                scene.world.setKineticSpeed(machine, 0);
                for (int seconds = 1; seconds <= 5; seconds++) {
                    scene.idle(20);
                    reading(scene, dial, Integer.toString(100 - seconds * 10), capacity);
                }
            } else if (gauge == Gauge.OVERSTRESS_INDICATOR || gauge == Gauge.NETWORK_ACTIVITY_GAUGE) {
                scene.world.setKineticSpeed(machine, 0);
            } else if (gauge == Gauge.GENERATOR_OUTPUT_METER || gauge == Gauge.KINETIC_LOAD_METER
                    || gauge == Gauge.PUMP_PRESSURE_GAUGE) {
                scene.world.setKineticSpeed(machine, 128);
            }
            reading(scene, dial, end, capacity);
            if (gauge == Gauge.PRESS_CYCLE_GAUGE || gauge == Gauge.MECHANICAL_PROCESSING_METER) {
                scene.idle(20);
                reading(scene, dial, start, capacity);
            }
            scene.idle(98);
            scene.markAsFinished();
        });
    }
}

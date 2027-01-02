package com.nstut.machinometry.create;

import net.minecraft.client.resources.I18n;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.nstut.machinometry.api.Reading;
import com.simibubi.create.foundation.ponder.PonderRegistrationHelper;
import com.simibubi.create.foundation.ponder.Selection;
import net.minecraft.util.math.BlockPos;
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

    private static void reading(SceneBuilder scene, BlockPos dial, Selection selection, Reading example) {
        if (!DIRECT_READING) {
            // Reset interpolation before applying a value on Ponder's paused clock.
            scene.world.modifyTileNBT(selection, ProbeBlockEntity.class, tag -> tag.putBoolean("Available", false));
            scene.world.modifyTileNBT(selection, ProbeBlockEntity.class, tag -> {
                tag.putBoolean("Available", true);
                tag.putString("Value", example.value().toPlainString());
                tag.putString("Capacity", example.capacity().toPlainString());
            });
            return;
        }
        scene.world.modifyTileEntity(dial, ProbeBlockEntity.class,
                probe -> probe.setPonderReading(example));
    }

    private static void scene(PonderRegistrationHelper helper, Gauge gauge,
                              int initial, int next, int scale) {
        scene(helper, gauge, initial, next, scale, helper.asLocation(gauge.path));
        if (gauge == Gauge.FLUID_TANK_GAUGE)
            scene(helper, gauge, initial, next, scale, new net.minecraft.util.ResourceLocation("machinometry", "tank_gauge"));
    }

    private static void scene(PonderRegistrationHelper helper, Gauge gauge,
                              int initial, int next, int scale, net.minecraft.util.ResourceLocation item) {
        helper.addStoryBoard(item, gauge.path, (scene, util) -> {
            String key = Gauge.ID + ".ponder." + gauge.path + ".";
            Reading start = Reading.of(initial, scale);
            Reading end = Reading.of(next, scale);
            BlockPos probe = util.grid.at(3, 2, 2);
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
            reading(scene, probe, dial, start);
            scene.idle(20);
            scene.overlay.showText(90).text(I18n.get(key + "text_1"))
                    .pointAt(util.vector.topOf(3, 2, 3));
            scene.idle(94);
            scene.overlay.showText(gauge == Gauge.MACHINE_UPTIME_METER ? 155 : 105).text(I18n.get(key + "text_2"))
                    .pointAt(util.vector.topOf(3, 2, 2));
            scene.idle(14);
            if (gauge == Gauge.PRECISION_TACHOMETER) {
                scene.world.setKineticSpeed(machine, -128);
                scene.effects.rotationDirectionIndicator(util.grid.at(4, 2, 3));
            } else if (gauge == Gauge.MACHINE_UPTIME_METER) {
                scene.world.setKineticSpeed(machine, 0);
                for (int seconds = 1; seconds <= 5; seconds++) {
                    scene.idle(20);
                    reading(scene, probe, dial, Reading.of(100 - seconds * 10));
                }
            } else if (gauge == Gauge.OVERSTRESS_INDICATOR || gauge == Gauge.NETWORK_ACTIVITY_GAUGE) {
                scene.world.setKineticSpeed(machine, 0);
            } else if (gauge == Gauge.GENERATOR_OUTPUT_METER || gauge == Gauge.KINETIC_LOAD_METER
                    || gauge == Gauge.PUMP_PRESSURE_GAUGE) {
                scene.world.setKineticSpeed(machine, 128);
            }
            reading(scene, probe, dial, end);
            if (gauge == Gauge.PRESS_CYCLE_GAUGE || gauge == Gauge.MECHANICAL_PROCESSING_METER) {
                scene.idle(90);
                reading(scene, probe, dial, start);
            }
            scene.idle(98);
            scene.markAsFinished();
        });
    }
}

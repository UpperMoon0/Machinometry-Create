package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.foundation.ponder.PonderRegistrationHelper;
import com.simibubi.create.foundation.ponder.Selection;
import com.simibubi.create.foundation.ponder.ElementLink;
import com.simibubi.create.foundation.ponder.elements.EntityElement;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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
        scene(helper, Gauge.PRECISION_TACHOMETER, "Checking shaft direction", "64", "-128", "0",
                "Mount the tachometer against a shaft. Its back touches the rotating block.",
                "Wear goggles to read signed RPM. Reversing a shaft changes the sign, while the needle shows magnitude.");
        scene(helper, Gauge.STRESS_LOAD_GAUGE, "Watching network load", "512", "2048", "2048",
                "Attach a stress gauge to a network member. The dial compares demand with generated capacity.",
                "Sneak and use the gauge to set its warning threshold. The red lamp signals the limit.");
        scene(helper, Gauge.MECHANICAL_PROCESSING_METER, "Counting completed recipes", "0", "1", "0",
                "Mount the meter against a millstone, mechanical mixer or press. Let it observe for a second.",
                "Each successful milling or mixing recipe adds one cycle. A press counts strokes, regardless of batch size.");
        scene(helper, Gauge.MACHINE_UPTIME_METER, "Checking machine uptime", "100", "50", "0",
                "A running shaft can turn between jobs. The uptime meter tracks rotation over the last ten seconds.",
                "Stop the shaft for five seconds and the reading falls from 100% to 50%.");
    }

    private static void scene(PonderRegistrationHelper helper, Gauge gauge,
                       String title, String start, String end, String capacity,
                       String first, String second) {
        helper.addStoryBoard(helper.asLocation(gauge.path), gauge.path, (scene, util) -> {
            Selection machine = util.select.fromTo(2, 1, 1, 2, 1, 3);
            Selection meter = util.select.position(1, 1, 2);
            boolean speed = gauge == Gauge.PRECISION_TACHOMETER;
            scene.title(gauge.path, title);
            scene.configureBasePlate(0, 0, 5);
            scene.showBasePlate();
            scene.idle(8);
            scene.world.showSection(machine, Direction.DOWN);
            scene.world.setKineticSpeed(machine, 64);
            scene.idle(15);
            scene.overlay.showText(70).text(first).pointAt(util.vector.topOf(2, 1, 2));
            scene.idle(35);
            scene.world.showSection(meter, Direction.EAST);
            scene.world.modifyTileNBT(meter, ProbeBlockEntity.class, tag -> {
                tag.putBoolean("Available", true);
                tag.putString("Value", start);
                tag.putString("Capacity", capacity);
            });
            scene.idle(45);
            scene.overlay.showText(90).text(second).pointAt(util.vector.topOf(1, 1, 2));
            scene.idle(26);
            if (speed) {
                scene.world.setKineticSpeed(machine, -128);
                scene.effects.rotationDirectionIndicator(util.grid.at(2, 1, 1));
            } else if (gauge == Gauge.MACHINE_UPTIME_METER) {
                scene.world.setKineticSpeed(machine, 0);
                for (int seconds = 1; seconds < 5; seconds++) {
                    String remaining = Integer.toString(100 - seconds * 10);
                    scene.idle(20);
                    scene.world.modifyTileNBT(meter, ProbeBlockEntity.class,
                            tag -> tag.putString("Value", remaining));
                }
                scene.idle(20);
            } else if (gauge == Gauge.MECHANICAL_PROCESSING_METER) {
                ElementLink<EntityElement> wheat = scene.world.createItemEntity(
                        util.vector.topOf(2, 3, 2), util.vector.of(0, 0, 0), new ItemStack(Items.WHEAT));
                scene.idle(10);
                scene.world.modifyEntity(wheat, Entity::remove);
                scene.idle(15);
                scene.effects.indicateSuccess(util.grid.at(2, 1, 2));
            } else if (gauge == Gauge.STRESS_LOAD_GAUGE) {
                scene.world.modifyBlock(util.grid.at(1, 1, 2),
                        state -> state.setValue(ProbeBlock.POWERED, true), false);
            }
            scene.world.modifyTileNBT(meter, ProbeBlockEntity.class, tag -> {
                tag.putBoolean("Available", true);
                tag.putString("Value", end);
                tag.putString("Capacity", capacity);
            });
            if (gauge == Gauge.MECHANICAL_PROCESSING_METER) {
                scene.idle(20);
                scene.world.modifyTileNBT(meter, ProbeBlockEntity.class,
                        tag -> tag.putString("Value", "0"));
            }
            scene.idle(64);
            scene.markAsFinished();
        });
    }
}

package com.nstut.machinometry.create;

import com.simibubi.create.foundation.ponder.elements.InputWindowElement;
import com.simibubi.create.foundation.utility.Pointing;
import net.minecraft.state.properties.BlockStateProperties;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.foundation.ponder.PonderRegistrationHelper;
import com.simibubi.create.foundation.ponder.Selection;
import com.simibubi.create.foundation.ponder.ElementLink;
import com.simibubi.create.foundation.ponder.elements.EntityElement;
import com.simibubi.create.foundation.ponder.SceneBuilder;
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
                "Clip the tachometer onto the side of a shaft. Leave both ends open for rotation.",
                "Wear goggles to read signed RPM. Reversing a shaft changes the sign, while the needle shows magnitude.");
        scene(helper, Gauge.STRESS_LOAD_GAUGE, "Watching network load", "512", "2048", "2048",
                "Attach a stress gauge to a network member. The dial compares demand with generated capacity.",
                "Sneak and use the gauge to set its warning threshold. The top window turns yellow at the limit.");
        scene(helper, Gauge.MECHANICAL_PROCESSING_METER, "Counting completed recipes", "0", "1", "0",
                "Mount the meter against a millstone, mechanical mixer or press. Let it observe for a second.",
                "Each successful milling or mixing recipe adds one cycle. A press counts strokes, regardless of batch size.");
        scene(helper, Gauge.MACHINE_UPTIME_METER, "Checking machine uptime", "100", "50", "0",
                "A running shaft can turn between jobs. The uptime meter tracks rotation over the last ten seconds.",
                "Stop the shaft for five seconds and the reading falls from full to half scale.");
        for (Gauge gauge : Gauge.values()) remotePanel(helper, gauge);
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

    private static void remotePanel(PonderRegistrationHelper helper, Gauge gauge) {
        String schematic = gauge == Gauge.PRECISION_TACHOMETER ? "remote_panel" : "remote_panel_" + gauge.path;
        helper.addStoryBoard(helper.asLocation(gauge.path), schematic, (scene, util) -> {
            Selection machine = util.select.fromTo(0, 1, 3, 6, 5, 6);
            // Sample needle positions in this instrument's own units (including Fabric droplets).
            int scale = gauge.instrument.fullScale().intValueExact();
            String low = Integer.toString(scale / 4);
            String high = Integer.toString((scale * 3 + 3) / 4);
            Selection source = util.select.position(3, 2, 2);
            Selection receiver = util.select.position(0, 2, 2);
            Selection both = source.copy().add(receiver);
            scene.title("remote_panel", "Linking a remote panel");
            scene.configureBasePlate(0, 0, 7);
            scene.scaleSceneView(0.95f);
            scene.showBasePlate();
            scene.idle(8);
            scene.world.showSection(machine, Direction.DOWN);
            scene.world.setKineticSpeed(machine, 64);
            scene.idle(12);
            scene.world.showSection(source, Direction.SOUTH);
            reading(scene, source, low, "0");
            scene.idle(15);
            scene.overlay.showText(75).text("Mount one dial against a machine. Use a compass on that dial first.")
                    .pointAt(util.vector.topOf(3, 2, 2));
            scene.idle(78);
            scene.overlay.showControls(new InputWindowElement(util.vector.topOf(3, 2, 2), Pointing.DOWN).rightClick().withItem(new ItemStack(Items.COMPASS)), 35);
            scene.idle(40);
            scene.world.showSection(receiver, Direction.SOUTH);
            scene.idle(15);
            scene.overlay.showText(95).text("Within one minute, use the compass on a second dial of the same type, up to 64 blocks away.")
                    .pointAt(util.vector.topOf(0, 2, 2));
            scene.idle(98);
            scene.overlay.showControls(new InputWindowElement(util.vector.topOf(0, 2, 2), Pointing.DOWN).rightClick().withItem(new ItemStack(Items.COMPASS)), 35);
            scene.idle(15);
            reading(scene, receiver, low, "0");
            scene.effects.indicateSuccess(util.grid.at(0, 2, 2));
            scene.idle(30);
            scene.overlay.showText(85).text("Both dials follow the machine. Keep both ends loaded in the same dimension.")
                    .pointAt(util.vector.topOf(0, 2, 2));
            scene.idle(20);
            scene.world.setKineticSpeed(machine, gauge == Gauge.OVERSTRESS_INDICATOR ? 0 : 192);
            reading(scene, both, high, "0");
            scene.idle(70);
            scene.overlay.showText(80).text("Sneak and use the panel dial with an empty hand until its alarm is set to 70 percent.")
                    .pointAt(util.vector.topOf(0, 2, 2));
            scene.idle(82);
            scene.overlay.showControls(new InputWindowElement(util.vector.topOf(0, 2, 2), Pointing.DOWN).rightClick().whileSneaking(), 35);
            scene.idle(18);
            scene.world.modifyBlock(util.grid.at(0, 2, 2),
                    state -> state.setValue(ProbeBlock.POWERED, true), false);
            scene.world.modifyBlock(util.grid.at(0, 2, 3),
                    state -> state.setValue(BlockStateProperties.LIT, true), false);
            scene.idle(35);
            scene.overlay.showText(95).text("Use the compass on the panel again to unlink it. The unlinked dial has no machine behind it, so the lamp goes out.")
                    .pointAt(util.vector.topOf(0, 2, 2));
            scene.idle(98);
            scene.overlay.showControls(new InputWindowElement(util.vector.topOf(0, 2, 2), Pointing.DOWN).rightClick().withItem(new ItemStack(Items.COMPASS)), 35);
            scene.idle(18);
            scene.world.modifyBlock(util.grid.at(0, 2, 2),
                    state -> state.setValue(ProbeBlock.POWERED, false), false);
            scene.world.modifyBlock(util.grid.at(0, 2, 3),
                    state -> state.setValue(BlockStateProperties.LIT, false), false);
            scene.world.modifyTileNBT(receiver, ProbeBlockEntity.class,
                    tag -> tag.putBoolean("Available", false));
            scene.idle(35);
            scene.markAsFinished();
        });
    }

    private static void scene(PonderRegistrationHelper helper, Gauge gauge,
                       String title, String start, String end, String capacity,
                       String first, String second) {
        helper.addStoryBoard(helper.asLocation(gauge.path), gauge.path, (scene, util) -> {
            Selection machine = util.select.fromTo(2, 1, 0, 2, 2, 4);
            Selection meter = util.select.position(1, 2, 2);
            boolean speed = gauge == Gauge.PRECISION_TACHOMETER;
            scene.title(gauge.path, title);
            scene.configureBasePlate(0, 0, 5);
            scene.showBasePlate();
            scene.idle(8);
            scene.world.showSection(machine, Direction.DOWN);
            scene.world.setKineticSpeed(machine, 64);
            scene.idle(15);
            scene.overlay.showText(70).text(first).pointAt(util.vector.topOf(2, 2, 2));
            scene.idle(35);
            scene.world.showSection(meter, Direction.EAST);
            reading(scene, meter, start, capacity);
            scene.idle(45);
            scene.overlay.showText(90).text(second).pointAt(util.vector.topOf(1, 2, 2));
            scene.idle(26);
            if (speed) {
                scene.world.setKineticSpeed(machine, -128);
                scene.effects.rotationDirectionIndicator(util.grid.at(2, 2, 1));
            } else if (gauge == Gauge.MACHINE_UPTIME_METER) {
                scene.world.setKineticSpeed(machine, 0);
                for (int seconds = 1; seconds < 5; seconds++) {
                    String remaining = Integer.toString(100 - seconds * 10);
                    scene.idle(20);
                    reading(scene, meter, remaining, capacity);
                }
                scene.idle(20);
            } else if (gauge == Gauge.MECHANICAL_PROCESSING_METER) {
                ElementLink<EntityElement> wheat = scene.world.createItemEntity(
                        util.vector.topOf(2, 3, 2), util.vector.of(0, 0, 0), new ItemStack(Items.WHEAT));
                scene.idle(10);
                scene.world.modifyEntity(wheat, Entity::remove);
                scene.idle(15);
                scene.effects.indicateSuccess(util.grid.at(2, 2, 2));
            } else if (gauge == Gauge.STRESS_LOAD_GAUGE) {
                scene.world.modifyBlock(util.grid.at(1, 2, 2),
                        state -> state.setValue(ProbeBlock.POWERED, true), false);
            }
            reading(scene, meter, end, capacity);
            if (gauge == Gauge.MECHANICAL_PROCESSING_METER) {
                scene.idle(20);
                reading(scene, meter, "0", capacity);
            }
            scene.idle(64);
            scene.markAsFinished();
        });
    }
}

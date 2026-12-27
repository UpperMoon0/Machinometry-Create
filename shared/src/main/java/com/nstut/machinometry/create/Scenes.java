package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.foundation.PonderIndex;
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
        scene(helper, Gauge.PRECISION_TACHOMETER, "Checking shaft direction",
                "Mount the tachometer against a shaft. Its back touches the rotating block.",
                "Wear goggles to read signed RPM. Reversing a shaft changes the sign, while the needle shows magnitude.");
        scene(helper, Gauge.STRESS_LOAD_GAUGE, "Watching network load",
                "Attach a stress gauge to a network member. The dial compares demand with generated capacity.",
                "Sneak and use the gauge to set its warning threshold. The red lamp signals the limit.");
    }

    private void scene(PonderSceneRegistrationHelper<ResourceLocation> helper, Gauge gauge,
                       String title, String first, String second) {
        helper.addStoryBoard(helper.asLocation(gauge.path), gauge.path, (builder, util) -> {
            var scene = new CreateSceneBuilder(builder);
            var shafts = util.select().fromTo(2, 1, 1, 2, 1, 3);
            var meter = util.select().position(1, 1, 2);
            boolean speed = gauge == Gauge.PRECISION_TACHOMETER;
            scene.title(gauge.path, title);
            scene.configureBasePlate(0, 0, 5);
            scene.showBasePlate();
            scene.idle(8);
            scene.world().showSection(shafts, Direction.DOWN);
            scene.world().setKineticSpeed(shafts, 64);
            scene.idle(15);
            scene.overlay().showText(70).text(first).pointAt(util.vector().topOf(2, 1, 2));
            scene.idle(35);
            scene.world().showSection(meter, Direction.EAST);
            scene.world().modifyBlockEntityNBT(meter, ProbeBlockEntity.class, tag -> {
                tag.putBoolean("Available", true);
                tag.putString("Value", speed ? "64" : "512");
                tag.putString("Capacity", speed ? "0" : "2048");
            });
            scene.idle(45);
            scene.overlay().showText(90).text(second).pointAt(util.vector().topOf(1, 1, 2));
            scene.idle(26);
            if (speed) {
                scene.world().setKineticSpeed(shafts, -128);
                scene.effects().rotationDirectionIndicator(util.grid().at(2, 1, 1));
            } else {
                scene.world().modifyBlock(util.grid().at(1, 1, 2),
                        state -> state.setValue(ProbeBlock.POWERED, true), false);
            }
            scene.world().modifyBlockEntityNBT(meter, ProbeBlockEntity.class, tag -> {
                tag.putBoolean("Available", true);
                tag.putString("Value", speed ? "-128" : "2048");
                tag.putString("Capacity", speed ? "0" : "2048");
            });
            scene.idle(64);
            scene.markAsFinished();
        });
    }
}

package com.nstut.machinometry.create;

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
        helper.addStoryBoard(helper.asLocation(gauge.path), gauge.path, (scene, util) -> {
            scene.title(gauge.path, title);
            scene.configureBasePlate(0, 0, 5);
            scene.showBasePlate();
            scene.idle(8);
            scene.world().showSection(util.select().fromTo(2, 1, 1, 2, 1, 3), Direction.DOWN);
            scene.idle(15);
            scene.overlay().showText(70).text(first).pointAt(util.vector().topOf(2, 1, 2));
            scene.idle(35);
            scene.world().showSection(util.select().position(1, 1, 2), Direction.EAST);
            scene.idle(45);
            scene.overlay().showText(90).text(second).pointAt(util.vector().topOf(1, 1, 2));
            scene.idle(90);
            scene.markAsFinished();
        });
    }
}
